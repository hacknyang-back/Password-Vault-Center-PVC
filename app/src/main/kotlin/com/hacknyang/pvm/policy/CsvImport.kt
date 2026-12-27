package com.hacknyang.pvm.policy

import com.hacknyang.pvm.domain.ItemField
import com.hacknyang.pvm.domain.ItemKind
import com.hacknyang.pvm.domain.VaultItem
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.time.Instant
import java.util.UUID

/**
 * Reads the password lists other apps export as CSV: Chrome, Edge and Samsung Internet
 * (name,url,username,password,note), Firefox, Bitwarden, 1Password, LastPass and similar. Columns
 * are found by their header names. Nothing is sent anywhere; the caller saves the result.
 *
 * The owner is told to delete the list afterwards, so nothing may be lost or changed without a word:
 * what cannot be moved is counted or named in the [Result].
 */
object CsvImport {
    /**
     * [leftOut]: header names of columns that hold something and are not moved.
     * [oddKeys]: two-step keys of a kind this app cannot use; they are kept as text in the item.
     */
    class Result(val items: List<VaultItem>, val skipped: Int, val duplicates: Int, val leftOut: List<String>, val oddKeys: Int)

    class NotAList : Exception()

    /**
     * The text of a list: UTF-8, UTF-16 with its mark, or the Korean code page that Excel on Windows
     * writes. A file that is none of them is refused rather than read with letters replaced.
     */
    fun decode(bytes: ByteArray): String {
        fun strict(charset: Charset): String? = try {
            charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (e: CharacterCodingException) {
            null
        }
        fun at(i: Int) = bytes.getOrNull(i)?.toInt()?.and(0xFF)
        val utf16 = (at(0) == 0xFF && at(1) == 0xFE) || (at(0) == 0xFE && at(1) == 0xFF)
        val text = if (utf16) {
            strict(Charsets.UTF_16)
        } else {
            strict(Charsets.UTF_8) ?: KOREAN.firstOrNull { runCatching { Charset.isSupported(it) }.getOrDefault(false) }?.let { strict(Charset.forName(it)) }
        }
        if (text == null || '\u0000' in text) throw NotAList()
        return text
    }

    private val KOREAN = listOf("windows-949", "x-windows-949", "ms949", "EUC-KR")

    /**
     * RFC 4180: commas, quotes with doubled quotes, line breaks inside quotes, an optional BOM. A
     * quote inside an unquoted cell is an ordinary letter (it may be part of a password). A quoted
     * cell that never ends would swallow the rest of the list, so such a file is refused.
     */
    fun rows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var fresh = true // nothing of this cell was read yet
        fun endCell() { row += cell.toString(); cell.clear(); fresh = true }
        fun endRow() { endCell(); if (row.any { it.isNotEmpty() }) rows += row; row = mutableListOf() }
        var i = if (text.startsWith("\uFEFF")) 1 else 0
        while (i < text.length) {
            val c = text[i]
            val next = text.getOrNull(i + 1)
            when {
                quoted -> when {
                    c == '"' && next == '"' -> { cell.append('"'); i++ }
                    c == '"' -> quoted = false
                    else -> cell.append(c)
                }
                c == '"' && fresh -> { quoted = true; fresh = false }
                c == ',' -> endCell()
                c == '\n' || c == '\r' -> { if (c == '\r' && next == '\n') i++; endRow() }
                else -> { cell.append(c); fresh = false }
            }
            i++
        }
        if (quoted) throw NotAList()
        endRow()
        return rows
    }

    private val TITLE = listOf("name", "title")
    private val URL = listOf("url", "login_uri", "website", "web site", "origin_url")
    private val USER = listOf("username", "login_username", "user name", "login", "user", "email")
    private val PASSWORD = listOf("password", "login_password")
    private val NOTES = listOf("note", "notes", "extra", "comments")
    private val TOTP = listOf("login_totp", "otpauth", "totp", "one-time password", "otp")
    private val FAVORITE = listOf("favorite", "fav")

    /** Bookkeeping of the other app. Nothing the owner wrote, so nothing to report as left out. */
    private val NO_LOSS = setOf(
        "type", "guid", "uuid", "id", "httprealm", "formactionorigin", "reprompt", "archived", "archiveddate",
        "timecreated", "timelastused", "timepasswordchanged",
    )

    /** The field that keeps a two-step key this app cannot turn into codes. */
    const val ODD_KEY_FIELD = "2단계 인증 키"

    fun read(text: String, existing: List<VaultItem>, now: Instant = Instant.now()): Result {
        val all = rows(text)
        if (all.isEmpty()) throw NotAList()
        val names = all.first().map { it.trim() }
        val header = names.map { it.lowercase() }
        fun col(names: List<String>) = names.firstNotNullOfOrNull { n -> header.indexOf(n).takeIf { it >= 0 } }
        val cTitle = col(TITLE); val cUrl = col(URL); val cUser = col(USER); val cPass = col(PASSWORD)
        val cNotes = col(NOTES); val cTotp = col(TOTP); val cFav = col(FAVORITE); val cType = header.indexOf("type").takeIf { it >= 0 }
        if (cPass == null && cNotes == null) throw NotAList()
        val moved = setOfNotNull(cTitle, cUrl, cUser, cPass, cNotes, cTotp, cFav)
        val leftOut = sortedSetOf<Int>()
        val seen = existing.filter { it.trashedAt == null }.groupByTo(HashMap()) { key(it.title, it.username, it.password) }
        val items = mutableListOf<VaultItem>()
        var skipped = 0
        var duplicates = 0
        var oddKeys = 0
        for (r in all.drop(1)) {
            fun at(c: Int?) = c?.let { r.getOrNull(it) }?.trim().orEmpty()
            // More cells than the header has: a comma was not quoted, so no cell can be trusted to be whole.
            if (r.drop(header.size).any { it.isNotBlank() }) { skipped++; continue }
            val url = at(cUrl)
            val user = at(cUser)
            val password = cPass?.let { r.getOrNull(it) }.orEmpty()
            val notes = cNotes?.let { r.getOrNull(it) }.orEmpty().trim()
            val type = at(cType).lowercase()
            val isNote = type == "note" || type == "securenote" || (password.isEmpty() && user.isEmpty() && url.isEmpty() && notes.isNotEmpty())
            val title = at(cTitle).ifEmpty { if (url.isNotEmpty()) SiteMatch.host(url) else user }
            if (title.isEmpty() || (!isNote && password.isEmpty() && user.isEmpty())) { skipped++; continue }
            if (type.isNotEmpty() && type != "login" && !isNote) { skipped++; continue }
            header.indices.filterTo(leftOut) { it !in moved && header[it] !in NO_LOSS && r.getOrNull(it).orEmpty().isNotBlank() }
            val favorite = at(cFav).lowercase() in setOf("1", "true", "yes")
            val item = if (isNote) {
                VaultItem(UUID.randomUUID(), ItemKind.NOTE, title, notes = notes, favorite = favorite, createdAt = now, modifiedAt = now)
            } else {
                val typed = at(cTotp)
                val totp = if (typed.isEmpty()) "" else runCatching { Totp.parse(typed, issuer = title, account = user).toUri() }.getOrDefault("")
                val odd = typed.isNotEmpty() && totp.isEmpty()
                VaultItem(
                    UUID.randomUUID(), ItemKind.LOGIN, title, user, password, url, notes, favorite, now, now, totp = totp,
                    fields = if (odd) listOf(ItemField(ODD_KEY_FIELD, typed, secret = true)) else emptyList(),
                )
            }
            val same = seen.getOrPut(key(title, user, password)) { mutableListOf() }
            if (same.any { addsNothing(item, it) }) { duplicates++; continue }
            same += item
            items += item
            if (item.fields.isNotEmpty()) oddKeys++
        }
        return Result(items, skipped, duplicates, leftOut.map { names[it].ifEmpty { "${it + 1}" } }, oddKeys)
    }

    /** True when [known], the same login by name, id and password, already has everything [row] holds. */
    private fun addsNothing(row: VaultItem, known: VaultItem): Boolean {
        val host = SiteMatch.host(row.url)
        val sameSite = row.url.isEmpty() || host == SiteMatch.host(known.url) || (known.url.isEmpty() && host == known.title.trim().lowercase())
        val sameKey = row.totp.isEmpty() || secretOf(row.totp)?.let { it == secretOf(known.totp) } == true
        return sameSite && (row.notes.isEmpty() || row.notes == known.notes.trim()) && sameKey && known.fields.containsAll(row.fields)
    }

    private fun secretOf(totp: String): List<Byte>? = runCatching { Totp.parse(totp).secret.toList() }.getOrNull()

    private fun key(title: String, user: String, password: String) = listOf(title.trim().lowercase(), user.trim().lowercase(), password).joinToString("\u0000")
}
