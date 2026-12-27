package com.hacknyang.pvm.autofill

import android.text.InputType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LoginFormsTest {
    private fun user(id: String, domain: String? = null, focused: Boolean = false, scheme: String? = null) = SeenField(id, FieldKind.USERNAME, domain, scheme, focused)
    private fun pass(id: String, domain: String? = null, focused: Boolean = false, scheme: String? = null) = SeenField(id, FieldKind.PASSWORD, domain, scheme, focused)
    private fun text(id: String, domain: String? = null, focused: Boolean = false) = SeenField(id, FieldKind.TEXT, domain, null, focused)

    @Test
    fun anOrdinaryAppForm() {
        val form = LoginForms.pick(listOf(text("search"), text("id"), pass("pw", focused = true), text("memo")))!!
        assertEquals(listOf("id"), form.usernames)
        assertEquals(listOf("pw"), form.passwords)
        assertNull(form.domain)
        assertNull(LoginForms.pick(listOf(text("search", focused = true), user("id"))))
    }

    @Test
    fun aFrameOfAnotherSiteIsNeverFilledTogetherWithThePage() {
        val page = listOf(user("id", "nid.naver.com"), pass("pw", "nid.naver.com", focused = true))
        val ad = listOf(user("adId", "ad.evil.example"), pass("adPw", "ad.evil.example"))
        for (fields in listOf(page + ad, ad + page)) {
            val form = LoginForms.pick(fields)!!
            assertEquals("nid.naver.com", form.domain)
            assertEquals(listOf("id"), form.usernames)
            assertEquals(listOf("pw"), form.passwords)
        }
    }

    @Test
    fun aFrameThatIsBeingTypedInIsNamedByItsOwnAddress() {
        val fields = listOf(user("id", "naver.com"), text("frameId", "evil.example", focused = true), pass("framePw", "evil.example"))
        val form = LoginForms.pick(fields)!!
        assertEquals("evil.example", form.domain)
        assertEquals(listOf("framePw"), form.passwords)
        assertEquals(listOf("frameId"), form.usernames)
        // Typing on the page while only the frame asks for a password: nothing is offered.
        assertNull(LoginForms.pick(listOf(user("id", "naver.com", focused = true), pass("framePw", "evil.example"))))
    }

    @Test
    fun withoutAFocusTwoSitesAreTooMany() {
        assertNull(LoginForms.pick(listOf(pass("a", "one.example"), pass("b", "two.example"))))
        assertEquals("one.example", LoginForms.pick(listOf(text("q", "two.example"), pass("a", "one.example")))!!.domain)
        // Two hosts of the same owner are one site.
        assertEquals(listOf("a", "b"), LoginForms.pick(listOf(pass("a", "login.one.example"), pass("b", "one.example")))!!.passwords)
    }

    @Test
    fun oneUnencryptedPartMakesTheFormUnencrypted() {
        val form = LoginForms.pick(listOf(user("id", "one.example", scheme = "http"), pass("pw", "one.example", focused = true, scheme = "https")))!!
        assertEquals("http", form.scheme)
    }

    private fun kind(vararg names: String, type: Int = 0, html: String? = null, hints: List<String> = emptyList()) =
        LoginForms.kindOf(FieldFacts(hints, type, html, names.toList()))

    @Test
    fun onlyRealPasswordFieldsAreCalledPasswords() {
        for (name in listOf("password", "et_password", "userPassword", "loginPw", "pwd_1", "input-pass", "비밀번호", "암호", "암호 입력")) {
            assertEquals(FieldKind.PASSWORD, kind(name), name)
        }
        for (name in listOf("passenger_name", "passport_no", "compass", "암호화폐 주소", "암호문", "forgot_password_email", "passwordHint", "비밀번호 찾기 질문", "powder")) {
            assertEquals(false, kind(name) == FieldKind.PASSWORD, name)
        }
        assertEquals(FieldKind.PASSWORD, kind("x", type = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertEquals(FieldKind.PASSWORD, kind("x", type = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
        assertEquals(FieldKind.PASSWORD, kind("x", html = "password"))
        assertEquals(FieldKind.PASSWORD, kind(hints = listOf("current-password")))
    }

    @Test
    fun idFieldsAreFoundByWholeWords() {
        for (name in listOf("user_id", "loginId", "email", "아이디", "계정 이메일")) assertEquals(FieldKind.USERNAME, kind(name), name)
        for (name in listOf("video", "width", "idea", "메모")) assertEquals(FieldKind.TEXT, kind(name), name)
        assertEquals(FieldKind.USERNAME, kind(html = "email"))
    }
}
