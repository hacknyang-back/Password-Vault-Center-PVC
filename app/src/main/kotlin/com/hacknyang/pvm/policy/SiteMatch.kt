package com.hacknyang.pvm.policy

import com.hacknyang.pvm.domain.VaultItem

/**
 * Which saved items belong to the site or app asking for a fill. A sure match needs a known browser,
 * an encrypted page and the same registrable domain ("login.naver.com" and "naver.com"); a look-alike
 * such as "naver-login.xyz" never matches. Everything an app says about itself is only a likely
 * match: Android does not check who may use a package name, and any app can show, or claim to show,
 * somebody else's page. The person still picks the item: nothing is filled without a tap.
 */
object SiteMatch {
    /** Second-level labels under which a country domain hands out names: "naver.co.kr" keeps three labels. */
    private val SECOND_LEVEL = setOf("co", "or", "go", "ac", "ne", "re", "pe", "com", "net", "org", "gov", "edu")

    /** More of them under .kr: schools, private institutes, the military and the regions. */
    private val KR_LEVEL = setOf(
        "hs", "ms", "es", "sc", "kg", "mil", "seoul", "busan", "daegu", "incheon", "gwangju", "daejeon", "ulsan",
        "gyeonggi", "gangwon", "chungbuk", "chungnam", "jeonbuk", "jeonnam", "gyeongbuk", "gyeongnam", "jeju",
    )

    /**
     * Hosts that hand out names to anyone: "a.github.io" and "b.github.io" belong to different
     * people. The common ones from the public suffix list, plus Korean blog and shop hosts.
     */
    private val SHARED_HOSTS = setOf(
        "github.io", "gitlab.io", "pages.dev", "workers.dev", "r2.dev", "web.app", "firebaseapp.com", "appspot.com", "run.app",
        "blogspot.com", "vercel.app", "netlify.app", "herokuapp.com", "onrender.com", "fly.dev", "up.railway.app", "azurewebsites.net",
        "azurestaticapps.net", "cloudfront.net", "amplifyapp.com", "s3.amazonaws.com", "surge.sh", "glitch.me", "replit.app", "repl.co",
        "ngrok.io", "ngrok.app", "ngrok-free.app", "trycloudflare.com", "ts.net", "myshopify.com", "wixsite.com", "wixstudio.com", "weebly.com",
        "wordpress.com", "webflow.io", "framer.website", "framer.app", "notion.site", "gitbook.io", "readthedocs.io", "neocities.org",
        "lovable.app", "streamlit.app", "hf.space", "translate.goog", "duckdns.org", "ddns.net", "synology.me", "myqnapcloud.com",
        "iptime.org", "tistory.com", "cafe24.com", "imweb.me", "modoo.at",
    )

    /** Browsers people type passwords into. Only their word about the page's address is taken as sure. */
    private val BROWSERS = setOf(
        "com.android.chrome", "com.chrome.beta", "com.chrome.dev", "com.chrome.canary", "org.chromium.chrome",
        "com.sec.android.app.sbrowser", "com.sec.android.app.sbrowser.beta", "com.naver.whale",
        "org.mozilla.firefox", "org.mozilla.firefox_beta", "org.mozilla.fenix", "org.mozilla.focus", "org.mozilla.klar", "org.mozilla.fennec_fdroid",
        "com.microsoft.emmx", "com.microsoft.emmx.beta", "com.brave.browser", "com.brave.browser_beta", "com.opera.browser", "com.opera.browser.beta",
        "com.opera.mini.native", "com.opera.gx", "com.vivaldi.browser", "com.duckduckgo.mobile.android", "com.kiwibrowser.browser",
        "com.ecosia.android", "org.torproject.torbrowser", "app.vanadium.browser",
    )

    /** Well-known services whose saved name is often Korean and has no address. */
    private val KNOWN: Map<String, Pair<String, List<String>>> = mapOf(
        "네이버" to ("naver.com" to listOf("com.nhn.android", "com.naver")),
        "카카오" to ("kakao.com" to listOf("com.kakao")),
        "카카오톡" to ("kakao.com" to listOf("com.kakao.talk")),
        "구글" to ("google.com" to listOf("com.google")),
        "다음" to ("daum.net" to listOf("net.daum")),
        "쿠팡" to ("coupang.com" to listOf("com.coupang")),
        "토스" to ("toss.im" to listOf("viva.republica.toss")),
        "배달의민족" to ("baemin.com" to listOf("com.sampleapp", "com.woowahan")),
        "당근" to ("daangn.com" to listOf("com.towneers")),
        "인스타그램" to ("instagram.com" to listOf("com.instagram")),
        "페이스북" to ("facebook.com" to listOf("com.facebook")),
        "유튜브" to ("youtube.com" to listOf("com.google.android.youtube")),
        "넷플릭스" to ("netflix.com" to listOf("com.netflix")),
    )

    enum class Fit { SURE, LIKELY, NONE }

    /** The host as written. A passkey is tied to it to the letter, "www." included. */
    fun exactHost(url: String): String {
        var s = url.trim().lowercase()
        s = s.substringAfter("://", s)
        s = s.substringBefore('/').substringBefore('?').substringBefore('#').substringAfter('@')
        s = if (s.startsWith("[")) s.substringBefore(']') + "]" else s.substringBefore(':')
        return s
    }

    fun host(url: String): String = exactHost(url).removePrefix("www.")

    private val NUMBER_ADDRESS = Regex("[0-9]{1,3}(\\.[0-9]{1,3}){3}")

    /** How many labels at the end of a name are not the owner's own: "com" 1, "co.kr" 2, "github.io" 2. */
    private fun suffixLabels(labels: List<String>): Int {
        for (n in minOf(3, labels.size) downTo 2) if (labels.takeLast(n).joinToString(".") in SHARED_HOSTS) return n
        if (labels.size < 2) return 1
        val second = labels[labels.size - 2]
        return if ((labels.last().length == 2 && second in SECOND_LEVEL) || (labels.last() == "kr" && second in KR_LEVEL)) 2 else 1
    }

    private fun labels(name: String) = name.trim('.').split('.').filter { it.isNotEmpty() }

    /** A name nobody can own as a whole: a top-level domain, or one like "co.kr" or "github.io". */
    fun isPublicSuffix(name: String): Boolean = labels(name).let { it.size <= suffixLabels(it) }

    fun registrable(host: String): String {
        // An address in numbers has no owner part: only the very same address is the same place.
        if (host.startsWith("[") || NUMBER_ADDRESS.matches(host)) return host
        val labels = labels(host)
        return labels.takeLast(suffixLabels(labels) + 1).joinToString(".")
    }

    /** The domain an item stands for: its address, or a known service by its name. */
    fun domainOf(item: VaultItem): String? =
        item.url.takeIf { it.isNotBlank() }?.let { registrable(host(it)) }?.takeIf { it.contains('.') }
            ?: KNOWN[item.title.trim()]?.first

    /**
     * [packageName] null means that the caller has already checked who is asking (passkeys).
     * [webScheme] null means that the browser did not say.
     */
    fun fit(item: VaultItem, webDomain: String?, packageName: String?, webScheme: String? = null): Fit {
        val domain = domainOf(item) ?: return Fit.NONE
        if (!webDomain.isNullOrBlank()) {
            if (registrable(host(webDomain)) != domain) return Fit.NONE
            val trusted = packageName == null || packageName in BROWSERS
            return if (trusted && !webScheme.equals("http", ignoreCase = true)) Fit.SURE else Fit.LIKELY
        }
        if (packageName.isNullOrBlank()) return Fit.NONE
        val pkg = packageName.lowercase()
        val prefixes = KNOWN[item.title.trim()]?.second.orEmpty() + KNOWN.values.filter { it.first == domain }.flatMap { it.second }
        if (prefixes.any { pkg == it || pkg.startsWith("$it.") }) return Fit.LIKELY
        return if (makerOf(pkg) == domain.substringBefore('.')) Fit.LIKELY else Fit.NONE
    }

    fun isBrowser(packageName: String?): Boolean = packageName in BROWSERS

    /** The maker's part of a package name: "coupang" in "com.coupang.mobile", "samsungcard" in "kr.co.samsungcard.mpocket". */
    private fun makerOf(pkg: String): String? {
        val parts = pkg.split('.')
        val top = parts.first()
        if (top.length != 2 && top !in setOf("com", "net", "org", "app", "dev")) return null
        val rest = parts.drop(1)
        return (if (rest.firstOrNull() in SECOND_LEVEL) rest.drop(1) else rest).firstOrNull()
    }
}
