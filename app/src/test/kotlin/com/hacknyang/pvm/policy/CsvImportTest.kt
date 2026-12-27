package com.hacknyang.pvm.policy

import com.hacknyang.pvm.domain.ItemKind
import com.hacknyang.pvm.domain.VaultItem
import org.junit.Test
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CsvImportTest {
    @Test
    fun chromeListWithQuotesAndLineBreaks() {
        val csv = "\uFEFFname,url,username,password,note\r\n" +
            "naver.com,https://nid.naver.com/,me.fake,\"pa,ss\"\"word\",\"line1\nline2\"\r\n" +
            "example.com,https://example.com/,,,\r\n"
        val r = CsvImport.read(csv, emptyList())
        assertEquals(1, r.items.size)
        val item = r.items[0]
        assertEquals("naver.com", item.title)
        assertEquals("pa,ss\"word", item.password)
        assertEquals("line1\nline2", item.notes)
        assertEquals(ItemKind.LOGIN, item.kind)
        assertEquals(1, r.skipped)
    }

    @Test
    fun bitwardenWithNotesTotpAndFavorites() {
        val csv = "folder,favorite,type,name,notes,fields,reprompt,login_uri,login_username,login_password,login_totp\n" +
            ",1,login,GitHub,,,0,https://github.com,me,pw-1,JBSWY3DPEHPK3PXP\n" +
            ",,note,Wifi at home,the door code is elsewhere,,0,,,,\n" +
            ",,card,Visa,,,0,,,,\n"
        val r = CsvImport.read(csv, emptyList())
        assertEquals(listOf("GitHub", "Wifi at home"), r.items.map { it.title })
        assertTrue(r.items[0].favorite)
        assertTrue(r.items[0].totp.startsWith("otpauth://totp/"))
        assertEquals(ItemKind.NOTE, r.items[1].kind)
        assertEquals(1, r.skipped)
    }

    @Test
    fun firefoxListUsesTheHostAsTitleAndSkipsDuplicates() {
        val now = Instant.now()
        val existing = listOf(VaultItem(UUID.randomUUID(), ItemKind.LOGIN, "example.org", "a", "b", createdAt = now, modifiedAt = now))
        val csv = "\"url\",\"username\",\"password\",\"httpRealm\",\"formActionOrigin\",\"guid\"\n" +
            "\"https://www.example.org\",\"a\",\"b\",,\"\",\"{1}\"\n" +
            "\"https://shop.example.net\",\"c\",\"d\",,\"\",\"{2}\"\n"
        val r = CsvImport.read(csv, existing)
        assertEquals(listOf("shop.example.net"), r.items.map { it.title })
        assertEquals(1, r.duplicates)
    }

    @Test
    fun otherFilesAreRefused() {
        assertFailsWith<CsvImport.NotAList> { CsvImport.read("a,b,c\n1,2,3\n", emptyList()) }
        assertFailsWith<CsvImport.NotAList> { CsvImport.read("", emptyList()) }
    }

    /** The owner deletes the list after moving it, so nothing may go missing without a word. */
    @Test
    fun whatCannotBeMovedIsKeptAsTextOrNamed() {
        val csv = "folder,favorite,type,name,notes,fields,reprompt,login_uri,login_username,login_password,login_totp\n" +
            "일,,login,게임,,PIN: 0000,0,https://game.example,me,pw-1,steam://ABCDEFGH\n" +
            ",,login,가게,,,0,https://shop.example,me,pw-2,\n"
        val r = CsvImport.read(csv, emptyList())
        assertEquals(listOf("folder", "fields"), r.leftOut)
        assertEquals(1, r.oddKeys)
        assertEquals("", r.items[0].totp)
        val kept = r.items[0].fields.single()
        assertEquals("steam://ABCDEFGH", kept.value)
        assertTrue(kept.secret)
        assertTrue(r.items[1].fields.isEmpty())
    }

    @Test
    fun aQuoteInsideAnUnquotedPasswordIsPartOfIt() {
        val r = CsvImport.read("name,url,username,password\na,https://a.example,me,pa\"ss\nb,https://b.example,me,x\"y\"z\n", emptyList())
        assertEquals(listOf("pa\"ss", "x\"y\"z"), r.items.map { it.password })
    }

    @Test
    fun brokenRowsAreNeverHalfRead() {
        // A quote that never closes would swallow every login after it.
        assertFailsWith<CsvImport.NotAList> {
            CsvImport.read("name,url,username,password\na,https://a.example,me,\"pw-1\nb,https://b.example,me,pw-2\n", emptyList())
        }
        // An unquoted comma in the password: the row is counted, not saved with half a password.
        val r = CsvImport.read("name,url,username,password\na,https://a.example,me,pa,ss\nb,https://b.example,me,pw-2,\n", emptyList())
        assertEquals(listOf("pw-2"), r.items.map { it.password })
        assertEquals(1, r.skipped)
    }

    @Test
    fun koreanListsSavedByExcelAreRead() {
        val csv = "name,url,username,password\n가짜은행,https://bank.example,나,비번-1\n"
        for (bytes in listOf(
            csv.toByteArray(Charsets.UTF_8),
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + csv.toByteArray(Charsets.UTF_8),
            csv.toByteArray(java.nio.charset.Charset.forName("MS949")),
            csv.toByteArray(Charsets.UTF_16),
            byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + csv.toByteArray(Charsets.UTF_16LE),
        )) {
            val item = CsvImport.read(CsvImport.decode(bytes), emptyList()).items.single()
            assertEquals("가짜은행" to "비번-1", item.title to item.password)
        }
        assertFailsWith<CsvImport.NotAList> { CsvImport.decode(byteArrayOf(0x50, 0x4B, 3, 4, 0, 0, 0)) }
        assertFailsWith<CsvImport.NotAList> { CsvImport.decode(byteArrayOf(0x61, 0xFF.toByte(), 0xFF.toByte(), 0x2C)) }
    }

    /** Chrome first, then Bitwarden: the second list knows more about the same login. */
    @Test
    fun aRowThatKnowsMoreIsNotADuplicate() {
        val chrome = CsvImport.read("name,url,username,password,note\n가짜상점,https://shop.example/login,me,pw-1,\n", emptyList()).items
        val head = "folder,name,notes,login_uri,login_username,login_password,login_totp\n"
        fun again(row: String) = CsvImport.read(head + row, chrome)

        val withKey = again(",가짜상점,,https://shop.example,me,pw-1,JBSWY3DPEHPK3PXP\n")
        assertEquals(0, withKey.duplicates)
        assertTrue(withKey.items.single().totp.isNotEmpty())
        assertEquals("고객 번호 0000", again(",가짜상점,고객 번호 0000,https://shop.example,me,pw-1,\n").items.single().notes)
        assertEquals("https://other.example", again(",가짜상점,,https://other.example,me,pw-1,\n").items.single().url)

        val same = again("일,가짜상점,,https://shop.example,me,pw-1,\n")
        assertEquals(1, same.duplicates)
        assertTrue(same.items.isEmpty())
        // Even a skipped row names what it held and the vault does not get.
        assertEquals(listOf("folder"), same.leftOut)
        // The same list a second time adds nothing.
        assertEquals(1, CsvImport.read(head + ",가짜상점,,https://shop.example,me,pw-1,JBSWY3DPEHPK3PXP\n", withKey.items).duplicates)
    }
}
