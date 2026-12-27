package com.hacknyang.pvm.policy

import com.hacknyang.pvm.domain.ItemKind
import com.hacknyang.pvm.domain.PasswordHistoryEntry
import com.hacknyang.pvm.domain.VaultItem
import org.junit.Test
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals

class SiteNewsTest {
    private val old = Instant.parse("2015-01-01T00:00:00Z")
    private fun login(title: String, url: String, created: Instant = old, totp: String = "") =
        VaultItem(UUID.randomUUID(), ItemKind.LOGIN, title, "me", "pw-123456", url, createdAt = created, modifiedAt = created, totp = totp)

    @Test
    fun breachAfterThePasswordWasSetIsReported() {
        val adobe = login("Adobe", "https://account.adobe.com/login")
        val changed = login("Dropbox", "https://www.dropbox.com", created = Instant.parse("2020-01-01T00:00:00Z"))
        val other = login("Mine", "https://example.org")
        val card = VaultItem(UUID.randomUUID(), ItemKind.CARD, "adobe card", url = "adobe.com", createdAt = old, modifiedAt = old)
        val breaches = listOf(
            SiteNews.Breach("Adobe", "adobe.com", Instant.parse("2015-12-04T00:00:00Z")),
            SiteNews.Breach("Dropbox", "dropbox.com", Instant.parse("2016-08-31T00:00:00Z")),
            SiteNews.Breach("List", "", Instant.parse("2019-01-01T00:00:00Z")),
        )
        val found = SiteNews.compare(listOf(adobe, changed, other, card), breaches)
        assertEquals(listOf(adobe.id), found.unchanged.map { it.first.id })
        assertEquals(3, found.compared)
        // A password changed after the breach became known is not reported.
        val renewed = adobe.copy(history = listOf(PasswordHistoryEntry("old", Instant.parse("2016-01-01T00:00:00Z"))))
        val after = SiteNews.compare(listOf(renewed), breaches)
        assertEquals(0, after.unchanged.size + after.unknown.size)
    }

    /** A list moved in today can hold a password from before the breach. Saying "none" would be a guess. */
    @Test
    fun anItemMadeAfterTheBreachIsNotCalledSafe() {
        val breaches = listOf(SiteNews.Breach("Dropbox", "dropbox.com", Instant.parse("2016-08-31T00:00:00Z")))
        val moved = login("Dropbox", "https://www.dropbox.com", created = Instant.parse("2026-12-01T00:00:00Z"))
        val noAddress = login("이름만", "")
        val r = SiteNews.compare(listOf(moved, noAddress), breaches)
        assertEquals(0, r.unchanged.size)
        assertEquals(listOf(moved.id), r.unknown.map { it.first.id })
        // A login without a known site was not compared, and the count says so.
        assertEquals(1, r.compared)
    }

    @Test
    fun sitesThatOfferCodesAreSuggestedOnlyWithoutACode() {
        val gh = login("GitHub", "https://github.com")
        val withCode = login("GitLab", "https://gitlab.com", totp = "otpauth://totp/x?secret=JBSWY3DPEHPK3PXP")
        val naver = login("네이버", "")
        val none = login("Blog", "https://myblog.example")
        val found = SiteNews.canAddCodes(listOf(gh, withCode, naver, none), listOf("github.com", "gitlab.com", "naver.com"))
        assertEquals(setOf(gh.id, naver.id), found.map { it.id }.toSet())
    }
}