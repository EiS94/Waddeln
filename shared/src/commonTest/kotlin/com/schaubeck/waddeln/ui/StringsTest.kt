package com.schaubeck.waddeln.ui

import com.schaubeck.waddeln.resources.*
import kotlin.test.Test
import kotlin.test.assertEquals

class StringsTest {
    @Test
    fun `texts and arrays are read from the file of the resources plugin`() {
        val strings = Strings.parse(
            """
            version:0
            string-array|schub_calls|U2NodWI=,RsO8bmY=
            string|action_accept|QW5uZWhtZW4=
            string|action_ask_partner|JTEkcyBmcmFnZW4=
            something|else
            """.trimIndent(),
        )
        assertEquals(listOf("Schub", "Fünf"), strings.array(Res.array.schub_calls))
        assertEquals("Annehmen", strings.get(Res.string.action_accept))
        assertEquals("Gerdi fragen", strings.get(Res.string.action_ask_partner, "Gerdi"))
    }
}
