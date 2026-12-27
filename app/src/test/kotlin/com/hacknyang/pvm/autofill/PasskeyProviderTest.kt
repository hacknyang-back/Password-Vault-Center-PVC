package com.hacknyang.pvm.autofill

import androidx.credentials.PublicKeyCredential
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals

class PasskeyProviderTest {
    /**
     * Android leaves a service out of the passkey list, without a word to anyone, when the type it
     * declares is not the exact name of the type asked for. Seen on a Galaxy S24+ (2026-12-27).
     */
    @Test
    fun theDeclaredTypeIsTheOneBrowsersAskFor() {
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/xml/passkey_provider.xml"))
        val found = xml.getElementsByTagName("capability")
        val names = (0 until found.length).map { found.item(it).attributes.getNamedItem("name").nodeValue }
        assertEquals(listOf(PublicKeyCredential.TYPE_PUBLIC_KEY_CREDENTIAL), names)
    }
}
