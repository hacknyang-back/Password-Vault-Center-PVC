package com.hacknyang.pvm.autofill

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.autofill.Dataset
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import com.hacknyang.pvm.R
import com.hacknyang.pvm.domain.VaultItem
import com.hacknyang.pvm.keys.KeystoreBioKey
import com.hacknyang.pvm.keys.KeystoreKeyring
import com.hacknyang.pvm.policy.KoreanSearch
import com.hacknyang.pvm.policy.SiteMatch
import com.hacknyang.pvm.session.Startup
import com.hacknyang.pvm.session.UnlockResult
import com.hacknyang.pvm.session.VaultSession
import com.hacknyang.pvm.ui.AskedByHeader
import com.hacknyang.pvm.ui.BigButton
import com.hacknyang.pvm.ui.Body
import com.hacknyang.pvm.ui.Caution
import com.hacknyang.pvm.ui.LineIcons
import com.hacknyang.pvm.ui.Page
import com.hacknyang.pvm.ui.PinPad
import com.hacknyang.pvm.ui.PvmTheme
import com.hacknyang.pvm.ui.QuietButton
import com.hacknyang.pvm.ui.SearchBox
import com.hacknyang.pvm.ui.SeriesCard
import com.hacknyang.pvm.ui.SeriesRow
import com.hacknyang.pvm.ui.Warning
import com.hacknyang.pvm.ui.guardContents
import java.io.File
import java.util.concurrent.Executors
import javax.crypto.Cipher

/**
 * Opened by Android when the person taps "금고냥으로 채우기" in another app's login form. Opens the
 * vault with the fingerprint or the vault password, shows the items that fit the site first, and
 * returns the picked item's id and password to that form only. The vault is locked again as soon
 * as this screen closes or goes to the background. Nothing is written to the vault here.
 */
class FillActivity : FragmentActivity() {
    companion object {
        const val EXTRA_USERNAME_IDS = "pvm.usernameIds"
        const val EXTRA_PASSWORD_IDS = "pvm.passwordIds"
        const val EXTRA_WEB_DOMAIN = "pvm.webDomain"
        const val EXTRA_WEB_SCHEME = "pvm.webScheme"
        const val EXTRA_PACKAGE = "pvm.package"
    }

    private sealed interface State {
        data object Checking : State
        class Locked(val bioCipher: Cipher?) : State
        data object NoVault : State
        class Open(val sure: List<VaultItem>, val likely: List<VaultItem>, val others: List<VaultItem>) : State
    }

    private val session by lazy { VaultSession(File(noBackupFilesDir, "vault"), KeystoreKeyring) }
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var state by mutableStateOf<State>(State.Checking)
    private var busy by mutableStateOf(false)
    /** Why the last attempt did not open the vault. */
    private var refused by mutableStateOf<UnlockResult?>(null)
    private var attempts by mutableStateOf(0)
    private var query by mutableStateOf("")
    private var bioAsked = false

    private lateinit var usernameIds: List<AutofillId>
    private lateinit var passwordIds: List<AutofillId>
    private var webDomain: String? = null
    private var webScheme: String? = null
    private var target: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null)
        window.guardContents()
        // These extras come from this app's own PendingIntent (the activity is not exported).
        usernameIds = IntentCompat.getParcelableArrayExtra(intent, EXTRA_USERNAME_IDS, AutofillId::class.java)?.filterIsInstance<AutofillId>().orEmpty()
        passwordIds = IntentCompat.getParcelableArrayExtra(intent, EXTRA_PASSWORD_IDS, AutofillId::class.java)?.filterIsInstance<AutofillId>().orEmpty()
        webDomain = intent.getStringExtra(EXTRA_WEB_DOMAIN)
        webScheme = intent.getStringExtra(EXTRA_WEB_SCHEME)
        target = intent.getStringExtra(EXTRA_PACKAGE)
        setResult(Activity.RESULT_CANCELED)
        setContent { PvmTheme { Screen() } }
        run({
            when (val s = session.startup()) {
                is Startup.Locked -> {
                    val nonce = s.bioNonce
                    val bio = BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
                    val cipher = if (nonce != null && bio) {
                        (KeystoreBioKey.decryptCipher(KeystoreBioKey.aliasFor(s.vaultId), nonce) as? KeystoreBioKey.CipherResult.Ready)?.cipher
                    } else {
                        null
                    }
                    State.Locked(cipher)
                }
                else -> State.NoVault
            }
        }) { state = it }
    }

    override fun onStop() {
        super.onStop()
        // Leaving locks at once, as in the app itself; the form gets nothing.
        if (!isChangingConfigurations) {
            worker.execute { session.lock() }
            finish()
        }
    }

    override fun onDestroy() {
        worker.execute { session.lock() }
        worker.shutdown()
        super.onDestroy()
    }

    private fun <T> run(work: () -> T, then: (T) -> Unit) {
        busy = true
        worker.execute {
            val result = try { Result.success(work()) } catch (e: Exception) { Result.failure(e) }
            main.post {
                busy = false
                result.onSuccess(then).onFailure { state = State.NoVault }
            }
        }
    }

    private fun opened(): State.Open {
        // Accounts only: a card PIN or a door code never goes into a login form.
        val items = session.data().items.filter {
            it.trashedAt == null && it.password.isNotEmpty() && (it.kind == com.hacknyang.pvm.domain.ItemKind.LOGIN || it.kind == com.hacknyang.pvm.domain.ItemKind.DEVICE)
        }
        val fits = items.groupBy { SiteMatch.fit(it, webDomain, target, webScheme) }
        return State.Open(
            sure = fits[SiteMatch.Fit.SURE].orEmpty(),
            likely = fits[SiteMatch.Fit.LIKELY].orEmpty(),
            others = fits[SiteMatch.Fit.NONE].orEmpty().sortedBy { it.title.lowercase() },
        )
    }

    /** The next page, or null with [refused] saying why the vault stayed closed. */
    private fun openedOr(result: UnlockResult?): State? = when {
        result is UnlockResult.Opened -> if (session.mustSetPassword) State.NoVault else opened()
        else -> null.also { main.post { refused = result } }
    }

    private fun unlockWithPassword(pin: String) = run({ openedOr(session.unlockWithPassword(pin)) }) { next -> if (next == null) attempts++ else state = next }

    private fun askFingerprint(cipher: Cipher) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val unlocked = result.cryptoObject?.cipher ?: return
                run({ openedOr(session.unlockWithBio(KeystoreBioKey.AuthenticatedWrapper(unlocked))) }) { next -> if (next == null) attempts++ else state = next }
            }
        }
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.autofill_bio_title))
            .setSubtitle(getString(R.string.bio_prompt_subtitle))
            .setNegativeButtonText(getString(R.string.lock_password))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
        BiometricPrompt(this, ContextCompat.getMainExecutor(this), callback).authenticate(info, BiometricPrompt.CryptoObject(cipher))
    }

    /** Hands the picked item to the form: id into id fields, password into password fields. */
    private fun fill(item: VaultItem) {
        val views = RemoteViews(packageName, R.layout.autofill_item).apply { setTextViewText(R.id.autofill_text, item.title) }
        @Suppress("DEPRECATION")
        val dataset = Dataset.Builder(views).apply {
            for (id in usernameIds) setValue(id, AutofillValue.forText(item.username))
            for (id in passwordIds) setValue(id, AutofillValue.forText(item.password))
        }.build()
        setResult(Activity.RESULT_OK, Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, dataset))
        worker.execute { session.lock() }
        finish()
    }

    @Composable
    private fun Screen() {
        BackHandler { finish() }
        val where = webDomain ?: target.orEmpty()
        Page(
            stringResource(R.string.autofill_title),
            busy = busy,
            header = { AskedByHeader(stringResource(R.string.autofill_title), where) },
            bottom = {
                when (val s = state) {
                    is State.Locked -> {
                        if (s.bioCipher != null) BigButton(stringResource(R.string.lock_bio), enabled = !busy, icon = LineIcons.Fingerprint) { askFingerprint(s.bioCipher) }
                        PinPad(resetKey = attempts, enabled = !busy, actionLabel = stringResource(R.string.lock_password_open), minLength = 1) { unlockWithPassword(it) }
                    }
                    else -> QuietButton(stringResource(R.string.action_cancel)) { finish() }
                }
            },
        ) {
            when (val s = state) {
                State.Checking -> {}
                State.NoVault -> Body(stringResource(R.string.autofill_open_app))
                is State.Locked -> {
                    LaunchedEffect(s) {
                        if (s.bioCipher != null && !bioAsked) {
                            bioAsked = true
                            askFingerprint(s.bioCipher)
                        }
                    }
                    Body(stringResource(R.string.autofill_unlock_body))
                    if (attempts > 0) UnlockTrouble(refused)
                }
                is State.Open -> {
                    SearchBox(stringResource(R.string.home_search), stringResource(R.string.home_search_hint), query) { query = it }
                    val q = query.trim()
                    fun found(items: List<VaultItem>) = items.filter { q.isEmpty() || KoreanSearch.matches(it.title, q) || KoreanSearch.matches(it.username, q) }
                    val sure = found(s.sure)
                    val likely = found(s.likely)
                    val others = if (q.isEmpty()) emptyList() else found(s.others)
                    if (sure.isNotEmpty()) Choices(stringResource(R.string.autofill_fits), sure)
                    if (likely.isNotEmpty()) {
                        Caution(
                            when {
                                webDomain == null -> stringResource(R.string.autofill_app_note, target.orEmpty())
                                webScheme.equals("http", ignoreCase = true) -> stringResource(R.string.autofill_http_note, where)
                                else -> stringResource(R.string.autofill_page_in_app_note, target.orEmpty(), where)
                            },
                        )
                        Choices(stringResource(R.string.autofill_likely), likely)
                    }
                    if (sure.isEmpty() && likely.isEmpty() && q.isEmpty()) Body(stringResource(if (webDomain == null) R.string.autofill_none_fit_app else R.string.autofill_none_fit))
                    if (others.isNotEmpty()) {
                        Warning(if (webDomain == null) stringResource(R.string.autofill_others_app_warning, where) else stringResource(R.string.autofill_others_warning, where))
                        Choices(stringResource(R.string.autofill_others), others)
                    }
                }
            }
        }
    }

    @Composable
    private fun Choices(title: String, items: List<VaultItem>) = SeriesCard(title = title) {
        items.forEachIndexed { i, item -> SeriesRow(LineIcons.Key, item.title, item.username.ifEmpty { null }, first = i == 0, chevron = true) { fill(item) } }
    }
}
