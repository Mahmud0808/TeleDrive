package com.drdisagree.teledrive.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `legacy java codes map to their languages`() {
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("iw"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("in"))
    }

    @Test
    fun `hebrew is right to left`() {
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("he"))
        assertTrue(AppLanguage.fromCode("iw").rightToLeft)
    }

    @Test
    fun `unknown and stored names still resolve`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("xx"))
        assertEquals(AppLanguage.PERSIAN, AppLanguage.fromCode("PERSIAN"))
    }
}
