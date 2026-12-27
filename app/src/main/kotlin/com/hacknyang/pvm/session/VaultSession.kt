package com.hacknyang.pvm.session

import com.hacknyang.pvm.crypto.Argon2Params
import com.hacknyang.pvm.crypto.AuthenticationFailedException
import com.hacknyang.pvm.domain.VaultData
import com.hacknyang.pvm.backup.BackupFormatException
import com.hacknyang.pvm.backup.BackupPreview
import com.hacknyang.pvm.backup.KdbxBackup
import com.hacknyang.pvm.domain.BackupAttempt
import com.hacknyang.pvm.domain.VaultDataCodec
import com.hacknyang.pvm.domain.VaultItem
import com.hacknyang.pvm.lock.AttemptThrottle
import com.hacknyang.pvm.lock.LockState
import com.hacknyang.pvm.lock.LockStateStore
import com.hacknyang.pvm.policy.RecoveryCode
import com.hacknyang.pvm.policy.VaultPasswordPolicy
import com.hacknyang.pvm.policy.WebAuthn
import com.hacknyang.pvm.vault.BioWrapper
import com.hacknyang.pvm.vault.DeviceBinder
import com.hacknyang.pvm.vault.DeviceKeyUnavailableException
import com.hacknyang.pvm.vault.FaultHook
import com.hacknyang.pvm.vault.NoUsableVaultException
import com.hacknyang.pvm.vault.OpenedVault
import com.hacknyang.pvm.vault.SealedVault
import com.hacknyang.pvm.vault.SlotType
import com.hacknyang.pvm.vault.UnlockedVault
import com.hacknyang.pvm.vault.VaultCorruptException
import com.hacknyang.pvm.vault.VaultCrypto
import com.hacknyang.pvm.vault.VaultFormat
import com.hacknyang.pvm.vault.VaultFormatException
import com.hacknyang.pvm.vault.VaultStore
import com.hacknyang.pvm.vault.WrongSecretException
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.time.Instant
import java.util.UUID

/** The device keys of this phone, as the session needs them. The real one is the Android Keystore. */
interface DeviceKeyring {
    class NewKey(val alias: String, val binder: DeviceBinder)

    /** Always a new key under a new name; an existing key is never replaced in place (ADR-016). */
    fun create(vaultId: ByteArray): NewKey

    fun binders(vaultId: ByteArray): List<DeviceBinder>

    fun delete(alias: String)

    /** Names of every key this phone holds for the vault id. */
    fun aliases(vaultId: ByteArray): List<String>
}

/** Restoring now would delete the vault kept from an earlier restore; the owner must confirm that first (ADR-005). */
class ArchiveWouldBeLostException : Exception("an archived vault would be deleted")

/** Wrong vault-password entries since the vault was last opened. Shown once after unlocking. */
data class FailureReport(val count: Int, val timesMs: List<Long>)

/** The encrypted backup file, ready to be copied out. Holds no plaintext. */
class PreparedBackup(val attemptId: UUID, val file: ByteArray, val sha256: String)

/** The backup that was just built did not open again with the same contents. Nothing was saved. */
class BackupVerificationException : Exception("backup did not verify")

/** This vault was replaced or got new keys in another window since it was opened here. Nothing was written. */
class VaultChangedElsewhereException : Exception("vault changed in another session")

private const val MAX_BACKUP_RECORDS = 20

sealed interface Startup {
    data object NoVault : Startup

    /** Files are there but none can be read. Nothing is deleted; restoring from a backup is the way out. */
    data object Damaged : Startup

    class Locked(val vaultId: ByteArray, val bioNonce: ByteArray?, val deviceBound: Boolean) : Startup
}

sealed interface UnlockResult {
    /** [usedPreviousFile]: the last save may be missing because the current file was damaged. */
    data class Opened(val usedPreviousFile: Boolean) : UnlockResult

    /** [waitMs] is how long the next attempt has to wait (0 while attempts are still free). */
    data class Wrong(val failuresInARow: Int, val waitMs: Long) : UnlockResult

    data class MustWait(val remainingMs: Long) : UnlockResult

    /** Right or wrong password cannot be told: this phone's key for the vault is not usable. */
    data object DeviceKeyUnavailable : UnlockResult

    data object Damaged : UnlockResult
}

sealed interface PasswordChange {
    data object Changed : PasswordChange
    data class Wrong(val failuresInARow: Int, val waitMs: Long) : PasswordChange
    data class MustWait(val remainingMs: Long) : PasswordChange
    data object DeviceKeyUnavailable : PasswordChange
}

sealed interface CardResult {
    /** [bioDropped]: the fingerprint slot went away with the old data key and can be enrolled again. */
    data class Confirmed(val bioDropped: Boolean) : CardResult

    /** What was typed is not the code that was shown. [checkDigitsOk] false means a typing slip for sure. */
    data class Mismatch(val checkDigitsOk: Boolean) : CardResult

    data object WrongPassword : CardResult
}

/**
 * The one vault of this phone and whether it is open. No Android types: screens and the Keystore
 * stay outside so this can be tested on the PC.
 *
 * One session is used from one worker thread. The app, autofill and passkeys each have their own
 * session on the same files, so everything that touches the files runs under one lock of the
 * process, and every change starts from what is in the file now (see [catchUp]).
 */
class VaultSession(
    dir: File,
    private val keyring: DeviceKeyring,
    private val pwParams: Argon2Params = Argon2Params.DEFAULT,
    private val rkParams: Argon2Params = Argon2Params.DEFAULT,
    /** For tests: a crash or a full disk at a chosen step. */
    hook: FaultHook = FaultHook.NONE,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val store = VaultStore(dir, hook)
    private val lockStore = LockStateStore(dir)
    private val pendingBackups = File(dir, "backup.pending")
    /** Names (not secrets) of the device keys the archived vault may need. Losing it only means the archive needs its card. */
    private val archiveKeysFile = File(dir, "vault.archive.keys")
    private companion object {
        /** One for the whole process: all sessions share the same files. */
        val FILES = Any()
    }

    /** Holds nothing. There while the owner has not been told that the save before the last one is in use. */
    private val fallbackNote = File(dir, "vault.fellback")

    private var unlocked: UnlockedVault? = null
    private var pendingCard: String? = null

    /** The key fitted but the contents of both files did not: they look like a vault and are not one any more. */
    private var foundDamaged = false

    /** True after opening with the recovery card: a new vault password must be set before anything else. */
    var mustSetPassword: Boolean = false
        private set

    val isUnlocked: Boolean get() = unlocked != null

    fun startup(): Startup = synchronized(FILES) {
        if (!store.exists()) return Startup.NoVault
        try {
            if (store.startupCheck()) noteFallback()
            val header = VaultFormat.parse(store.current.readBytes()).header
            Startup.Locked(header.vaultId, header.slot(SlotType.BIO)?.nonce, header.slot(SlotType.PW)?.deviceBound == true)
        } catch (e: NoUsableVaultException) {
            Startup.Damaged
        } catch (e: VaultFormatException) {
            Startup.Damaged
        }
    }

    // --- opening ---

    /** Milliseconds a password attempt still has to wait, 0 when it may start. */
    fun waitRemainingMs(): Long = synchronized(FILES) {
        when (val gate = AttemptThrottle.gate(lockStore.load(), now())) {
            AttemptThrottle.Gate.Open -> 0
            is AttemptThrottle.Gate.Wait -> {
                lockStore.save(gate.state)
                gate.remainingMs
            }
        }
    }

    fun unlockWithPassword(password: String): UnlockResult = synchronized(FILES) {
        val remaining = waitRemainingMs()
        if (remaining > 0) return UnlockResult.MustWait(remaining)
        // Booked as wrong before the slow part starts, so killing the app mid-attempt is not free.
        val booked = AttemptThrottle.begin(lockStore.load(), now())
        lockStore.save(booked)
        val secret = VaultPasswordPolicy.toKdfInput(password)
        try {
            val opened = store.open { parsed ->
                VaultCrypto.openWithPassword(parsed, secret, keyring.binders(parsed.header.vaultId)).vault
            }
            noteAttempts(AttemptThrottle.succeeded(booked))
            return opened(opened)
        } catch (e: WrongSecretException) {
            return UnlockResult.Wrong(booked.consecutiveFailures, AttemptThrottle.waitAfter(booked.consecutiveFailures))
        } catch (e: DeviceKeyUnavailableException) {
            lockStore.save(AttemptThrottle.refund(booked))
            return UnlockResult.DeviceKeyUnavailable
        } catch (e: Exception) {
            // Damage and anything unexpected is not the owner's typing: it does not count.
            lockStore.save(AttemptThrottle.refund(booked))
            if (e is NoUsableVaultException || e is VaultCorruptException || e is VaultFormatException) return damaged()
            throw e
        } finally {
            secret.fill(0)
        }
    }

    /** The recovery card is never slowed down by the attempt counter (ADR-017). */
    fun unlockWithRecoveryCode(canonical: String): UnlockResult = synchronized(FILES) {
        val secret = RecoveryCode.toKdfInput(canonical)
        try {
            val opened = store.open { VaultCrypto.openWithSecret(it, SlotType.RK, secret) }
            noteAttempts(AttemptThrottle.unlockedOtherwise(lockStore.load()))
            mustSetPassword = true
            opened(opened)
        } catch (e: WrongSecretException) {
            UnlockResult.Wrong(0, 0)
        } catch (e: NoUsableVaultException) {
            damaged()
        } catch (e: VaultCorruptException) {
            damaged()
        } catch (e: VaultFormatException) {
            damaged()
        }
    }

    /** [wrapper] holds a cipher that the fingerprint prompt has just unlocked. Returns null when it did not fit. */
    fun unlockWithBio(wrapper: BioWrapper): UnlockResult? = synchronized(FILES) {
        try {
            val opened = store.open { VaultCrypto.openWithBio(it, wrapper) }
            noteAttempts(AttemptThrottle.unlockedOtherwise(lockStore.load()))
            opened(opened)
        } catch (e: AuthenticationFailedException) {
            null
        } catch (e: java.security.GeneralSecurityException) {
            // The Keystore cipher did not fit this slot (for example a key from an earlier enrolment).
            null
        } catch (e: NoUsableVaultException) {
            damaged()
        } catch (e: VaultCorruptException) {
            damaged()
        } catch (e: VaultFormatException) {
            damaged()
        }
    }

    private fun damaged(): UnlockResult {
        foundDamaged = true
        return UnlockResult.Damaged
    }

    private fun opened(opened: OpenedVault): UnlockResult {
        foundDamaged = false
        unlocked?.wipe()
        unlocked = opened.vault
        // A backup that finished while locked is noted now. Failing to note it must not block the unlock.
        try { applyPendingBackups() } catch (e: Exception) { }
        if (opened.recoveredFromPrevious) noteFallback()
        return UnlockResult.Opened(opened.recoveredFromPrevious || fallbackNote.exists())
    }

    /** The damage is noticed before unlocking, and maybe by autofill, which has no place to tell it. */
    private fun noteFallback() {
        try { fallbackNote.createNewFile() } catch (e: IOException) { }
    }

    /** The owner has read that the last save may be missing. */
    fun acknowledgePreviousFile(): Unit = synchronized(FILES) { fallbackNote.delete() }

    /** For a note about attempts that comes after the vault was opened: a full disk must not shut it again. */
    private fun noteAttempts(state: LockState) {
        try { lockStore.save(state) } catch (e: IOException) { }
    }

    fun lock() {
        unlocked?.wipe()
        unlocked = null
        pendingCard = null
        mustSetPassword = false
    }

    /** Wrong entries the owner has not seen yet, or null. Call [acknowledgeFailures] once shown. */
    fun failureReport(): FailureReport? {
        val state = lockStore.load()
        if (state.unreportedFailures <= 0) return null
        return FailureReport(state.unreportedFailures, state.recentFailuresMs.takeLast(state.unreportedFailures))
    }

    fun acknowledgeFailures() = synchronized(FILES) { lockStore.save(AttemptThrottle.acknowledge(lockStore.load())) }

    // --- contents ---

    private fun state(): UnlockedVault = unlocked ?: throw IllegalStateException("vault is locked")

    /** Runs a change of the open vault: alone, and on top of whatever was saved last. */
    private inline fun <T> changing(block: () -> T): T = synchronized(FILES) {
        catchUp()
        block()
    }

    /**
     * Another session may have saved since this one opened the vault: a passkey stored from the
     * browser while the app was still copying its backup, for example. With the same data key its
     * contents are simply read on, so nothing it saved is lost. With another key (a restore, a new
     * card) this session is out of date and may not write.
     */
    private fun catchUp() {
        val mine = state()
        val parsed = try {
            VaultFormat.parse(store.current.readBytes())
        } catch (e: VaultFormatException) {
            return // damaged since: the next save puts a good file back, and the damaged one is not a source
        } catch (e: IOException) {
            return
        }
        if (parsed.headerBytes.contentEquals(mine.header.encode())) return
        val theirs = try {
            if (!parsed.header.vaultId.contentEquals(mine.header.vaultId)) throw VaultChangedElsewhereException()
            VaultCrypto.openWithSameKey(parsed, mine)
        } catch (e: VaultCorruptException) {
            throw VaultChangedElsewhereException()
        }
        // An older file means that a damaged one was replaced by the copy before it: what is open here is newer.
        if (parsed.header.fileRevision < mine.header.fileRevision) {
            theirs.wipe()
            return
        }
        unlocked = theirs
        mine.wipe()
    }

    fun data(): VaultData = VaultDataCodec.decode(state().body)

    val hasBioSlot: Boolean get() = state().header.slot(SlotType.BIO) != null

    val deviceBound: Boolean get() = state().header.slot(SlotType.PW)?.deviceBound == true

    val vaultId: ByteArray get() = state().header.vaultId

    /**
     * Adds the item, or replaces the one with the same id. A changed password moves the old one into
     * the item's history. "Saved" may be shown once this returns.
     */
    fun saveItem(item: VaultItem, now: Instant = Instant.ofEpochMilli(this.now())) = changing {
        require(item.title.isNotBlank()) { "an item needs a title" }
        val data = data()
        val old = data.items.firstOrNull { it.id == item.id }
        val next = if (old == null) {
            item.copy(createdAt = now, modifiedAt = now, history = emptyList(), trashedAt = null)
        } else {
            VaultData.changePassword(old, item.password, now).copy(
                kind = item.kind, title = item.title, username = item.username, url = item.url,
                notes = item.notes, favorite = item.favorite, fields = keepingPasskey(old, item), totp = item.totp, modifiedAt = now,
            )
        }
        commit(data.withItems(data.items.filter { it.id != item.id } + next))
    }

    /**
     * A passkey is never edited by hand, so an edit that does not have it did not remove it: it was
     * saved from the browser after the edit page was opened.
     */
    private fun keepingPasskey(old: VaultItem, edited: VaultItem) =
        if (edited.fields.any { it.name in WebAuthn.FIELD_NAMES }) edited.fields else edited.fields + old.fields.filter { it.name in WebAuthn.FIELD_NAMES }

    /** Adds many new items in one save (an import). Items whose id already exists are skipped. */
    fun addItems(items: List<VaultItem>, now: Instant = Instant.ofEpochMilli(this.now())) = changing {
        if (items.isEmpty()) return
        val data = data()
        val ids = data.items.map { it.id }.toSet()
        val fresh = items.filter { it.id !in ids && it.title.isNotBlank() }.map { it.copy(createdAt = now, modifiedAt = now, history = emptyList(), trashedAt = null) }
        commit(data.withItems(data.items + fresh))
    }

    fun setFavorite(id: UUID, favorite: Boolean) = change(id) { it.copy(favorite = favorite) }

    /** The trash is never emptied automatically. */
    fun moveToTrash(id: UUID, now: Instant = Instant.ofEpochMilli(this.now())) = change(id) { it.copy(trashedAt = now) }

    fun restoreFromTrash(id: UUID) = change(id) { it.copy(trashedAt = null) }

    /**
     * Notes that the item was just used (copied or opened) on this phone, for the "recently used"
     * order. Does not count as a change: no new data revision, so no "back up again" warning.
     */
    fun markUsed(id: UUID, now: Instant = Instant.ofEpochMilli(this.now())): Unit = changing {
        val data = data()
        if (data.items.none { it.id == id }) return
        commit(data.copy(lastUsed = data.lastUsed + (id to now)))
    }

    private fun change(id: UUID, edit: (VaultItem) -> VaultItem) = changing {
        val data = data()
        check(data.items.any { it.id == id }) { "no such item" }
        commit(data.withItems(data.items.map { if (it.id == id) edit(it) else it }))
    }

    /** Ordinary save of new contents under the same keys. */
    private fun commit(data: VaultData) {
        val sealed = VaultCrypto.save(state(), VaultDataCodec.encode(data))
        store.commit(sealed.fileBytes)
        adopt(sealed)
    }

    // --- backup ---

    /**
     * Step 1 of a backup (spec 3.3), done while unlocked: builds the encrypted file from the committed
     * state, opens it again with the recovery code to check every item, and notes the attempt in the
     * vault. The caller copies [PreparedBackup.file] to the place the owner picks and then calls
     * [recordBackupSaved], which also works after a lock (ADR-004).
     */
    fun prepareBackup(): PreparedBackup = changing {
        val data = data()
        check(data.recoveryCodeConfirmed) { "recovery card not confirmed" }
        val created = Instant.ofEpochMilli(now())
        val file = KdbxBackup.create(data.recoveryCode, vaultId, data.dataRevision, data.items, created)
        val readBack = try {
            KdbxBackup.read(file, data.recoveryCode)
        } catch (e: BackupFormatException) {
            throw BackupVerificationException()
        }
        if (readBack.dataRevision != data.dataRevision || !KdbxBackup.sameContents(data.items, readBack.items)) throw BackupVerificationException()
        val sha256 = MessageDigest.getInstance("SHA-256").digest(file).joinToString("") { "%02x".format(it) }
        val attempt = BackupAttempt(UUID.randomUUID(), data.dataRevision, created, Instant.ofEpochMilli(now()), sha256)
        commit(data.copy(backups = trimBackups(data.backups + attempt)))
        PreparedBackup(attempt.attemptId, file, sha256)
    }

    /** Keeps the newest records, and always the newest one that was confirmed as saved. */
    private fun trimBackups(all: List<BackupAttempt>): List<BackupAttempt> {
        val keep = all.takeLast(MAX_BACKUP_RECORDS)
        val lastSaved = all.lastOrNull { it.savedAt != null }
        return if (lastSaved != null && lastSaved !in keep) listOf(lastSaved) + keep else keep
    }

    /**
     * The copy to the chosen place succeeded. Written to a file that holds no secret, because the
     * vault may be locked by now; it reaches the vault at once if unlocked, else at the next unlock.
     * [readBackOk] null means the place could not be read again. False means that it holds something
     * else than what was written: that is not a backup, and nothing is recorded.
     */
    fun recordBackupSaved(attemptId: UUID, locationName: String, readBackOk: Boolean?): Unit = synchronized(FILES) {
        if (readBackOk == false) return
        val name = Base64.getEncoder().encodeToString(locationName.take(200).toByteArray(Charsets.UTF_8))
        val mark = when (readBackOk) { true -> "1"; false -> "0"; null -> "?" }
        pendingBackups.appendText("$attemptId|${now()}|$mark|$name\n", Charsets.UTF_8)
        if (unlocked != null) applyPendingBackups()
    }

    /** Moves waiting results into the vault. Lines that match no attempt of this vault are dropped. */
    private fun applyPendingBackups(): Unit = changing {
        if (!pendingBackups.exists()) return
        val lines = try { pendingBackups.readLines(Charsets.UTF_8) } catch (e: IOException) { return }
        val data = data()
        var backups = data.backups
        for (line in lines) {
            val parts = line.split("|")
            if (parts.size != 4) continue
            val id = try { UUID.fromString(parts[0]) } catch (e: IllegalArgumentException) { continue }
            val savedAt = parts[1].toLongOrNull() ?: continue
            val name = try { String(Base64.getDecoder().decode(parts[3]), Charsets.UTF_8) } catch (e: IllegalArgumentException) { continue }
            val readBack = when (parts[2]) { "1" -> true; "0" -> false; else -> null }
            backups = backups.map {
                if (it.attemptId == id && it.savedAt == null) it.copy(savedAt = Instant.ofEpochMilli(savedAt), locationName = name, readBackOk = readBack) else it
            }
        }
        // Bookkeeping only: the data revision stays as it is (ADR-003).
        if (backups != data.backups) commit(data.copy(backups = backups))
        pendingBackups.delete()
    }

    // --- restore ---

    /** Opens a backup file in memory to show what it holds. Changes nothing (also used for practice). */
    @Throws(BackupFormatException::class)
    fun previewBackup(file: ByteArray, canonicalCode: String): BackupPreview = KdbxBackup.read(file, canonicalCode)

    /**
     * Builds this phone's vault from a backup when there is none yet (new phone, reinstall) or when
     * the files that are here no longer open; those are kept aside, never deleted. The
     * vault keeps the backup's id (ADR-008), the card that opened the backup stays its card, and the
     * new password is bound to a new device key at once: typing the card just now is the card check
     * (ADR-016).
     */
    @Throws(BackupFormatException::class, ArchiveWouldBeLostException::class)
    fun restoreFromBackup(file: ByteArray, canonicalCode: String, newPassword: String, replaceArchive: Boolean = false): Unit = synchronized(FILES) {
        if (restoreKeepsVault) return restoreOverExisting(file, canonicalCode, newPassword, replaceArchive)
        check(VaultPasswordPolicy.check(newPassword, digitsOnly = false) == null) { "password not allowed" }
        val backup = KdbxBackup.read(file, canonicalCode)
        val vaultId = backup.vaultId?.let(::parseVaultId) ?: ByteArray(VaultFormat.VAULT_ID_LENGTH).also(SecureRandom()::nextBytes)
        val data = VaultData(
            dataRevision = maxOf(backup.dataRevision ?: 1, 1),
            recoveryCode = canonicalCode,
            recoveryCodeConfirmed = true,
            items = backup.items,
        )
        val secret = VaultPasswordPolicy.toKdfInput(newPassword)
        try {
            val key = keyring.create(vaultId)
            val sealed = try {
                val created = VaultCrypto.create(
                    secret, RecoveryCode.toKdfInput(canonicalCode), VaultDataCodec.encode(data), pwParams, rkParams,
                    vaultId = vaultId, binder = key.binder,
                )
                if (store.exists()) store.commitOverDamaged(created.fileBytes) else store.commit(created.fileBytes)
                created
            } catch (e: Exception) {
                keyring.delete(key.alias)
                throw e
            }
            dropOldKeys(vaultId, keep = key.alias)
            noteAttempts(LockState.EMPTY)
            fallbackNote.delete()
            foundDamaged = false
            unlocked = sealed.state
        } finally {
            secret.fill(0)
        }
    }

    /** True when a restore would keep the vault that is here as the archive; damaged files are only moved aside. */
    val restoreKeepsVault: Boolean get() = !foundDamaged && store.readable()

    /** True when a vault replaced by a restore is kept and can be brought back. Works while locked. */
    val hasArchive: Boolean get() = store.hasArchive()

    /**
     * Restore on a phone that already has a vault (spec 3.6). The vault that is there is not
     * overwritten: it is kept as it is, as the archive, and opens again with its own password and
     * card after [revertToArchive]. An archive that is already there is replaced only when
     * [replaceArchive] says the owner confirmed it, and only after the new vault opened again.
     */
    private fun restoreOverExisting(file: ByteArray, canonicalCode: String, newPassword: String, replaceArchive: Boolean) {
        check(VaultPasswordPolicy.check(newPassword, digitsOnly = false) == null) { "password not allowed" }
        store.startupCheck()
        if (store.hasArchive() && !replaceArchive) throw ArchiveWouldBeLostException()
        val backup = KdbxBackup.read(file, canonicalCode)
        val oldId = VaultFormat.parse(store.current.readBytes()).header.vaultId
        val vaultId = backup.vaultId?.let(::parseVaultId) ?: ByteArray(VaultFormat.VAULT_ID_LENGTH).also(SecureRandom()::nextBytes)
        val data = VaultData(
            dataRevision = maxOf(backup.dataRevision ?: 1, 1),
            recoveryCode = canonicalCode,
            recoveryCodeConfirmed = true,
            items = backup.items,
        )
        val keptBefore = archiveKeys()
        val oldKeys = keyring.aliases(oldId)
        // While swapping, every key either vault may need is kept.
        writeArchiveKeys(keptBefore + oldKeys)
        val secret = VaultPasswordPolicy.toKdfInput(newPassword)
        try {
            val key = keyring.create(vaultId)
            val sealed = try {
                val created = VaultCrypto.create(
                    secret, RecoveryCode.toKdfInput(canonicalCode), VaultDataCodec.encode(data), pwParams, rkParams,
                    vaultId = vaultId, binder = key.binder,
                )
                store.replaceKeepingArchive(created.fileBytes) { VaultCrypto.openWithSecret(it, SlotType.PW, secret, key.binder).wipe() }
                created
            } catch (e: Exception) {
                keyring.delete(key.alias)
                writeArchiveKeys(keptBefore)
                throw e
            }
            // The restore is done. If this list cannot be shortened, a few keys are kept for nothing.
            try { writeArchiveKeys(oldKeys) } catch (e: IOException) { }
            dropOldKeys(vaultId, keep = key.alias)
            noteAttempts(LockState.EMPTY)
            fallbackNote.delete()
            lock()
            unlocked = sealed.state
        } finally {
            secret.fill(0)
        }
    }

    /**
     * Swaps the open vault and the archive: the archive becomes the vault of this phone again and
     * the open vault becomes the archive. Then everything is locked; the vault that came back opens
     * with its own password or card.
     */
    fun revertToArchive() = changing {
        val curId = vaultId
        check(store.hasArchive()) { "no archived vault" }
        val archived = store.archive.readBytes()
        val archiveKeys = archiveKeys()
        val currentKeys = keyring.aliases(curId).filter { it !in archiveKeys }
        writeArchiveKeys(archiveKeys + currentKeys)
        store.replaceKeepingArchive(archived) { }
        try { writeArchiveKeys(currentKeys) } catch (e: IOException) { }
        lock()
    }

    /**
     * Deletes the archived vault, on the owner's separate confirmation. Returns its vault id when it
     * differs from the open vault's, so that the caller can remove its fingerprint key as well.
     * Its device keys go too when the ids differ; with the same id they are left for the next key
     * change, since which key belongs to which file cannot be told without the passwords.
     */
    fun deleteArchive(): ByteArray? = synchronized(FILES) {
        val curId = vaultId
        val archivedId = try { VaultFormat.parse(store.archive.readBytes()).header.vaultId } catch (e: Exception) { null }
        store.deleteArchive()
        archiveKeysFile.delete()
        if (archivedId == null || archivedId.contentEquals(curId)) return null
        keyring.aliases(archivedId).forEach(keyring::delete)
        archivedId
    }

    private fun archiveKeys(): Set<String> =
        if (!archiveKeysFile.exists()) emptySet()
        else try { archiveKeysFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }.toSet() } catch (e: IOException) { emptySet() }

    private fun writeArchiveKeys(aliases: Collection<String>) {
        val tmp = File(archiveKeysFile.path + ".new")
        tmp.writeText(aliases.joinToString("\n"), Charsets.UTF_8)
        java.nio.file.Files.move(tmp.toPath(), archiveKeysFile.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }

    /**
     * Removes the vault's other keys, but never one the archived vault may need. Only after the new
     * file was written and opened again.
     */
    private fun dropOldKeys(vaultId: ByteArray, keep: String) {
        val spared = archiveKeys()
        // The change is already done: a key that will not go now goes with the next change.
        try { keyring.aliases(vaultId).filter { it != keep && it !in spared }.forEach(keyring::delete) } catch (e: Exception) { }
    }

    private fun parseVaultId(hex: String): ByteArray? {
        if (hex.length != VaultFormat.VAULT_ID_LENGTH * 2 || !hex.all { it in "0123456789abcdef" }) return null
        return ByteArray(VaultFormat.VAULT_ID_LENGTH) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    // --- first run ---

    /**
     * Makes the vault, not yet tied to this phone and with a recovery code nobody has seen. The
     * code the owner writes down comes from [newCard] and takes effect in [confirmCard].
     */
    fun createVault(password: String) = synchronized(FILES) {
        check(!store.exists()) { "a vault already exists" }
        check(VaultPasswordPolicy.check(password, digitsOnly = false) == null) { "password not allowed" }
        val code = RecoveryCode.generate()
        val data = VaultData(dataRevision = 1, recoveryCode = code, recoveryCodeConfirmed = false, items = emptyList())
        val secret = VaultPasswordPolicy.toKdfInput(password)
        try {
            val sealed = VaultCrypto.create(secret, RecoveryCode.toKdfInput(code), VaultDataCodec.encode(data), pwParams, rkParams)
            store.commit(sealed.fileBytes)
            lockStore.save(LockState.EMPTY)
            unlocked = sealed.state
        } finally {
            secret.fill(0)
        }
    }

    /**
     * A fresh recovery code to write on the card. It lives only in memory until [confirmCard]
     * succeeds; leaving before that changes nothing, and the next card gets a new code. A code is
     * never shown a second time.
     */
    fun newCard(): String {
        state()
        return RecoveryCode.generate().also { pendingCard = it }
    }

    /**
     * The owner typed the whole card back. On success the card's code becomes the recovery code and,
     * for a vault that is not tied to this phone yet, the vault password is tied to a new device key
     * with a new data key (ADR-016). [password] is needed only for that second part.
     */
    fun confirmCard(typed: String, password: String?): CardResult = changing {
        val code = pendingCard ?: throw IllegalStateException("no card is waiting")
        when (val parsed = RecoveryCode.parse(typed)) {
            is RecoveryCode.ParseResult.Valid -> if (parsed.canonical != code) return CardResult.Mismatch(checkDigitsOk = true)
            else -> return CardResult.Mismatch(checkDigitsOk = false)
        }
        val state = state()
        val vaultId = state.header.vaultId
        val hadBio = state.header.slot(SlotType.BIO) != null
        // Counts as a change: every backup made so far opens only with the card before this one (ADR-003).
        val data = data()
        val body = VaultDataCodec.encode(data.copy(dataRevision = data.dataRevision + 1, recoveryCode = code, recoveryCodeConfirmed = true))
        val rk = RecoveryCode.toKdfInput(code)

        if (deviceBound) {
            val sealed = VaultCrypto.replaceRecoveryCode(state, rk, body, rkParams)
            store.commitKeyChange(sealed.fileBytes) { VaultCrypto.openWithSecret(it, SlotType.RK, rk).wipe() }
            adopt(sealed)
            return CardResult.Confirmed(bioDropped = false)
        }

        val secret = VaultPasswordPolicy.toKdfInput(password ?: return CardResult.WrongPassword)
        try {
            // The password given here must be the one the vault already has, or tying it to the
            // phone would silently change it.
            try {
                VaultCrypto.openWithSecret(VaultFormat.parse(store.current.readBytes()), SlotType.PW, secret).wipe()
            } catch (e: WrongSecretException) {
                return CardResult.WrongPassword
            }
            val key = keyring.create(vaultId)
            val sealed = try {
                VaultCrypto.rotateDek(state, secret, rk, body, pwParams, rkParams, binder = key.binder).also { sealed ->
                    store.commitKeyChange(sealed.fileBytes) { VaultCrypto.openWithSecret(it, SlotType.PW, secret, key.binder).wipe() }
                }
            } catch (e: Exception) {
                // The old file is back in place and never needed this key.
                keyring.delete(key.alias)
                throw e
            }
            dropOldKeys(vaultId, keep = key.alias)
            adopt(sealed)
            return CardResult.Confirmed(bioDropped = hadBio)
        } finally {
            secret.fill(0)
        }
    }

    /**
     * After opening with the recovery card: sets a new vault password on a new device key. The card
     * was just typed in full, so an unconfirmed card counts as confirmed from here on.
     */
    fun setPasswordAfterRecovery(newPassword: String) = changing {
        check(mustSetPassword) { "not opened with the recovery card" }
        check(VaultPasswordPolicy.check(newPassword, digitsOnly = false) == null) { "password not allowed" }
        val state = state()
        val vaultId = state.header.vaultId
        val secret = VaultPasswordPolicy.toKdfInput(newPassword)
        try {
            val key = keyring.create(vaultId)
            val sealed = try {
                val next = if (deviceBound) {
                    VaultCrypto.changePassword(state, secret, pwParams, binder = key.binder)
                } else {
                    val data = data().copy(recoveryCodeConfirmed = true)
                    VaultCrypto.rotateDek(
                        state, secret, RecoveryCode.toKdfInput(data.recoveryCode), VaultDataCodec.encode(data),
                        pwParams, rkParams, binder = key.binder,
                    )
                }
                store.commitKeyChange(next.fileBytes) { VaultCrypto.openWithSecret(it, SlotType.PW, secret, key.binder).wipe() }
                next
            } catch (e: Exception) {
                keyring.delete(key.alias)
                throw e
            }
            dropOldKeys(vaultId, keep = key.alias)
            adopt(sealed)
            mustSetPassword = false
        } finally {
            secret.fill(0)
        }
    }

    /**
     * Ordinary change from settings: the current password is asked again, and a wrong one counts
     * and waits like on the lock screen (ADR-017), because whoever holds an open phone could
     * otherwise try passwords here. Same data key, so the fingerprint slot keeps working. A bound
     * vault gets a new device key under a new name, as in every other key change (ADR-016).
     */
    fun changePassword(current: String, newPassword: String): PasswordChange = changing {
        check(VaultPasswordPolicy.check(newPassword, digitsOnly = false) == null) { "password not allowed" }
        val remaining = waitRemainingMs()
        if (remaining > 0) return PasswordChange.MustWait(remaining)
        val booked = AttemptThrottle.begin(lockStore.load(), now())
        lockStore.save(booked)
        val state = state()
        val vaultId = state.header.vaultId
        val old = VaultPasswordPolicy.toKdfInput(current)
        val secret = VaultPasswordPolicy.toKdfInput(newPassword)
        try {
            try {
                VaultCrypto.openWithPassword(VaultFormat.parse(store.current.readBytes()), old, keyring.binders(vaultId)).vault.wipe()
            } catch (e: WrongSecretException) {
                return PasswordChange.Wrong(booked.consecutiveFailures, AttemptThrottle.waitAfter(booked.consecutiveFailures))
            } catch (e: DeviceKeyUnavailableException) {
                lockStore.save(AttemptThrottle.refund(booked))
                return PasswordChange.DeviceKeyUnavailable
            } catch (e: Exception) {
                // Damage or anything unexpected is not the owner's typing.
                noteAttempts(AttemptThrottle.refund(booked))
                throw e
            }
            noteAttempts(AttemptThrottle.succeeded(booked))
            if (!deviceBound) {
                val sealed = VaultCrypto.changePassword(state, secret, pwParams)
                store.commitKeyChange(sealed.fileBytes) { VaultCrypto.openWithSecret(it, SlotType.PW, secret).wipe() }
                adopt(sealed)
                return PasswordChange.Changed
            }
            val key = keyring.create(vaultId)
            val sealed = try {
                VaultCrypto.changePassword(state, secret, pwParams, binder = key.binder).also { next ->
                    store.commitKeyChange(next.fileBytes) { VaultCrypto.openWithSecret(it, SlotType.PW, secret, key.binder).wipe() }
                }
            } catch (e: Exception) {
                keyring.delete(key.alias)
                throw e
            }
            dropOldKeys(vaultId, keep = key.alias)
            adopt(sealed)
            return PasswordChange.Changed
        } finally {
            old.fill(0)
            secret.fill(0)
        }
    }

    // --- fingerprint slot ---

    fun setBio(wrapper: BioWrapper) = changing {
        val sealed = VaultCrypto.setBioSlot(state(), wrapper)
        store.commit(sealed.fileBytes)
        adopt(sealed)
    }

    /** Removes a fingerprint slot whose Keystore key is gone or invalidated (ADR-002). */
    fun removeBio(): Unit = changing {
        if (!hasBioSlot) return
        val sealed = VaultCrypto.removeBioSlot(state())
        store.commit(sealed.fileBytes)
        adopt(sealed)
    }

    private fun adopt(sealed: SealedVault) {
        val old = unlocked
        unlocked = sealed.state
        if (old !== sealed.state) old?.wipe()
        pendingCard = null
    }
}
