package com.hacknyang.pvm.autofill

import android.text.InputType
import com.hacknyang.pvm.policy.SiteMatch

/** What a text field of another app says about itself. Plain data, so the choice below is testable on the PC. */
class FieldFacts(
    val hints: List<String> = emptyList(),
    val inputType: Int = 0,
    /** The "type" attribute of an HTML input, or null when it is not one. */
    val htmlType: String? = null,
    /** Names a person or a developer gave the field: its resource id, hint and description. */
    val names: List<String> = emptyList(),
)

enum class FieldKind { USERNAME, PASSWORD, TEXT }

/** One visible text field. [domain] is the address of the page or frame it belongs to, null in an ordinary app. */
class SeenField<I>(val id: I, val kind: FieldKind, val domain: String?, val scheme: String?, val focused: Boolean)

/** The fields to fill, all from one page, and the page's address. */
class LoginForm<I>(val usernames: List<I>, val passwords: List<I>, val domain: String?, val scheme: String?)

object LoginForms {
    /**
     * Picks the one login form to fill. A page can hold a frame of somebody else's site, so fields
     * are taken only from the site the person is typing in; when that cannot be told and more than
     * one site asks for a password, nothing is offered.
     */
    fun <I> pick(fields: List<SeenField<I>>): LoginForm<I>? {
        val sites = fields.groupBy { f -> f.domain?.let { SiteMatch.registrable(SiteMatch.host(it)) } }
        val focused = fields.firstOrNull { it.focused }
        val site = if (focused != null) {
            sites.values.first { focused in it }
        } else {
            sites.values.singleOrNull { site -> site.any { it.kind == FieldKind.PASSWORD } } ?: return null
        }
        val passwords = site.filter { it.kind == FieldKind.PASSWORD }
        if (passwords.isEmpty()) return null
        val usernames = site.filter { it.kind == FieldKind.USERNAME }.ifEmpty {
            // The plain text field just before the first password field is the id field.
            listOfNotNull(site.takeWhile { it !== passwords.first() }.lastOrNull { it.kind == FieldKind.TEXT })
        }
        // One unencrypted part makes the whole form unencrypted.
        val used = usernames + passwords
        val scheme = used.firstOrNull { it.scheme.equals("http", ignoreCase = true) }?.scheme ?: passwords.first().scheme
        return LoginForm(usernames.map { it.id }, passwords.map { it.id }, passwords.first().domain, scheme)
    }

    private val PASSWORD_WORDS = setOf("password", "passwords", "passwd", "passcode", "pass", "pwd", "pw")
    private val USERNAME_WORDS = setOf("username", "user", "login", "email", "mail", "account", "id")

    /** With one of these the field is about a password but does not hold one ("forgot password e-mail", "password hint"). */
    private val ABOUT_WORDS = setOf("forgot", "find", "reset", "hint", "question", "search", "email", "mail")

    fun kindOf(field: FieldFacts): FieldKind {
        val hints = field.hints.map { it.lowercase() }
        // A field can carry several hints ("username" and "passwordAuto" in Naver's app). One that says
        // it holds an id must never get the password.
        val (aboutPassword, others) = hints.partition { it.contains("password") }
        if (others.any { it.contains("username") || it.contains("email") }) return FieldKind.USERNAME
        if (aboutPassword.isNotEmpty()) return FieldKind.PASSWORD

        val variation = field.inputType and InputType.TYPE_MASK_VARIATION
        when (field.inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_TEXT -> when (variation) {
                // Not VISIBLE_PASSWORD: apps use it on id fields to turn word suggestions off, and a
                // password must not land in a field that shows it. The names below decide those.
                InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD -> return FieldKind.PASSWORD
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> return FieldKind.USERNAME
            }
            InputType.TYPE_CLASS_NUMBER -> if (variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD) return FieldKind.PASSWORD
        }
        when (field.htmlType?.lowercase()) {
            "password" -> return FieldKind.PASSWORD
            "email" -> return FieldKind.USERNAME
        }

        // Only the names are left. Whole words count: "passenger" and "암호화폐" are not passwords, and
        // a password must not land in a field that shows it.
        val words = field.names.flatMap(::words)
        val korean = field.names.joinToString(" ")
        val password = words.any { it in PASSWORD_WORDS } || Regex("비밀번호|비번|암호(?![가-힣])").containsMatchIn(korean)
        val about = words.any { it in ABOUT_WORDS } || Regex("찾기|힌트|질문|이메일").containsMatchIn(korean)
        if (password && !about) return FieldKind.PASSWORD
        if (words.any { it in USERNAME_WORDS } || Regex("아이디|이메일|계정").containsMatchIn(korean)) return FieldKind.USERNAME
        return FieldKind.TEXT
    }

    /** "etUserPassword_2" is et, user, password. */
    private fun words(name: String): List<String> =
        name.replace(Regex("([a-z0-9])([A-Z])"), "$1 $2").lowercase().split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
}
