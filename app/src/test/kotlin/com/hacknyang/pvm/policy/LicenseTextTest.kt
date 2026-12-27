package com.hacknyang.pvm.policy

import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LicenseTextTest {
    /** The file that ships, so a change to it that the screen could not show fails here. */
    private val shipped = LicenseText.parse(File("src/main/assets/THIRD-PARTY.txt").readText())

    @Test
    fun everyLicenceHasANameAndWords() {
        assertEquals(
            listOf("Kotpass", "Bouncy Castle", "Tabler Icons", "LibYuv", "Apache Commons Lang (NOTICE)", "Apache License 2.0"),
            shipped.licenses.map { it.first },
        )
        assertTrue(shipped.licenses.all { it.second.isNotBlank() && "====" !in it.second })
    }

    @Test
    fun theListKeepsEveryPartAndHasNoColumns() {
        for (part in listOf("Kotpass 0.13.0", "Bouncy Castle", "Tabler Icons", "Okio", "ZXing", "CameraX", "LibYuv")) assertTrue(part in shipped.list, part)
        assertTrue("  " !in shipped.list)
    }

    @Test
    fun aFileWithoutSectionsIsOnlyAList() {
        val plain = LicenseText.parse("하나\n둘\n")
        assertEquals("하나\n둘", plain.list)
        assertTrue(plain.licenses.isEmpty())
    }
}
