package com.hacknyang.pvm.policy

import com.hacknyang.pvm.domain.ItemKind
import com.hacknyang.pvm.domain.VaultItem
import com.hacknyang.pvm.policy.SiteMatch.Fit
import org.junit.Test
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SiteMatchTest {
    private fun item(title: String, url: String = "") =
        VaultItem(UUID.randomUUID(), ItemKind.LOGIN, title, url = url, createdAt = Instant.EPOCH, modifiedAt = Instant.EPOCH)

    private val chrome = "com.android.chrome"

    @Test
    fun registrableDomains() {
        assertEquals("naver.com", SiteMatch.registrable(SiteMatch.host("https://nid.naver.com/nidlogin.login?mode=form")))
        assertEquals("example.co.kr", SiteMatch.registrable(SiteMatch.host("http://www.shop.example.co.kr:8080/a")))
        assertEquals("gov.kr", SiteMatch.registrable(SiteMatch.host("https://www.gov.kr/portal")))
        assertEquals("bank.example", SiteMatch.registrable(SiteMatch.host("bank.example")))
        assertEquals("gangnam.hs.kr", SiteMatch.registrable(SiteMatch.host("https://www.gangnam.hs.kr")))
    }

    @Test
    fun websitesNeedTheSameDomain() {
        val naver = item("Naver", "https://www.naver.com")
        assertEquals(Fit.SURE, SiteMatch.fit(naver, "nid.naver.com", chrome))
        assertEquals(Fit.NONE, SiteMatch.fit(naver, "naver-login.xyz", chrome))
        assertEquals(Fit.NONE, SiteMatch.fit(naver, "naver.com.evil.example", chrome))
        // A Korean name with no address still knows its site.
        assertEquals(Fit.SURE, SiteMatch.fit(item("네이버"), "nid.naver.com", null))
        assertEquals(Fit.NONE, SiteMatch.fit(item("현관문"), "nid.naver.com", null))
    }

    @Test
    fun pagesOfDifferentPeopleOnOneHostAreDifferentSites() {
        val mine = item("My page", "https://mine.github.io")
        assertEquals(Fit.SURE, SiteMatch.fit(mine, "mine.github.io", chrome))
        assertEquals(Fit.NONE, SiteMatch.fit(mine, "evil.github.io", chrome))
        assertEquals(Fit.NONE, SiteMatch.fit(item("Tistory", "https://www.tistory.com"), "evil.tistory.com", chrome))
        assertEquals(Fit.SURE, SiteMatch.fit(item("Tistory", "https://www.tistory.com/auth/login"), "tistory.com", chrome))
        for (name in listOf("github.io", "pages.dev", "co.kr", "hs.kr", "kr", "web.app")) assertTrue(SiteMatch.isPublicSuffix(name), name)
        for (name in listOf("naver.com", "mine.github.io", "example.co.kr")) assertTrue(!SiteMatch.isPublicSuffix(name), name)
    }

    @Test
    fun numberAddressesMatchOnlyThemselves() {
        val router = item("공유기", "http://192.168.0.1/login")
        assertEquals("192.168.0.1", SiteMatch.registrable(SiteMatch.host("http://192.168.0.1:8080/login")))
        assertEquals(Fit.SURE, SiteMatch.fit(router, "192.168.0.1", chrome))
        assertEquals(Fit.NONE, SiteMatch.fit(router, "10.7.0.1", chrome))
        assertEquals("[fe80::1]", SiteMatch.registrable(SiteMatch.host("https://[fe80::1]:8443/x")))
    }

    @Test
    fun appsAreNeverASureMatch() {
        assertEquals(Fit.LIKELY, SiteMatch.fit(item("네이버"), null, "com.nhn.android.search"))
        assertEquals(Fit.LIKELY, SiteMatch.fit(item("Coupang", "coupang.com"), null, "com.coupang.mobile"))
        assertEquals(Fit.LIKELY, SiteMatch.fit(item("Card", "https://www.samsungcard.com"), null, "kr.co.samsungcard.mpocket"))
        assertEquals(Fit.NONE, SiteMatch.fit(item("Coupang", "coupang.com"), null, "com.example.other"))
        // Only the maker's part of the name counts, whole: anyone can put a famous name in the rest.
        assertEquals(Fit.NONE, SiteMatch.fit(item("Apple", "apple.com"), null, "com.pineapple.game"))
        assertEquals(Fit.NONE, SiteMatch.fit(item("Coupang", "coupang.com"), null, "xyz.free.coupang"))
        assertEquals(Fit.NONE, SiteMatch.fit(item("Android", "android.com"), null, "com.evil.android"))
    }

    @Test
    fun aPageInsideAnotherAppIsNotASureMatch() {
        val naver = item("Naver", "naver.com")
        assertEquals(Fit.SURE, SiteMatch.fit(naver, "nid.naver.com", "com.sec.android.app.sbrowser"))
        // Any app can show a page, or claim to, and can read what is typed there.
        assertEquals(Fit.LIKELY, SiteMatch.fit(naver, "nid.naver.com", "com.example.game"))
        assertEquals(Fit.NONE, SiteMatch.fit(naver, "naver-login.xyz", "com.example.game"))
    }

    @Test
    fun anUnencryptedPageIsNotASureMatch() {
        val naver = item("Naver", "naver.com")
        assertEquals(Fit.LIKELY, SiteMatch.fit(naver, "nid.naver.com", chrome, webScheme = "http"))
        assertEquals(Fit.SURE, SiteMatch.fit(naver, "nid.naver.com", chrome, webScheme = "https"))
        assertEquals(Fit.SURE, SiteMatch.fit(naver, "nid.naver.com", chrome, webScheme = null))
    }
}
