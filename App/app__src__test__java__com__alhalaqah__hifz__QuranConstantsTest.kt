package com.alhalaqah.hifz

import com.alhalaqah.hifz.util.QuranConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranConstantsTest {
    @Test
    fun jalalahDetectionMatchesLegacyLogic() {
        assertTrue(QuranConstants.isJalalah("ٱللَّهِ"))
        assertTrue(QuranConstants.isJalalah("لِلَّهِ"))
        assertTrue(QuranConstants.isJalalah("وَاللَّهُ"))
        assertTrue(QuranConstants.isJalalah("اللَّهُمَّ"))
        assertFalse(QuranConstants.isJalalah("بِسْمِ"))
        assertFalse(QuranConstants.isJalalah(""))
        assertFalse(QuranConstants.isJalalah(null))
    }

    @Test
    fun arabicDigitsConversionWorks() {
        assertEquals("١", QuranConstants.toArabicDigits(1))
        assertEquals("٦٠٤", QuranConstants.toArabicDigits(604))
        assertEquals("١١٤", QuranConstants.toArabicDigits(114))
    }

    @Test
    fun surahAndJuzMetadataComplete() {
        assertEquals(115, QuranConstants.SURAH_NAMES.size) // index 0 empty + 114 surahs
        assertEquals(115, QuranConstants.SURAH_AYAH_COUNT.size)
        assertEquals(7, QuranConstants.surahAyahCount(1))
        assertEquals(286, QuranConstants.surahAyahCount(2))
        assertEquals(6, QuranConstants.surahAyahCount(114))
        assertEquals(30, QuranConstants.JUZ_NAMES.size)
        assertEquals(30, QuranConstants.JUZ_STARTS.size)
    }

    @Test
    fun dateFormattingWorks() {
        assertEquals("28-12-2026", QuranConstants.formatDate("2026-12-28", "DD-MM-YYYY"))
        assertEquals("2026-12-28", QuranConstants.formatDate("2026-12-28", "YYYY-MM-DD"))
    }
}
