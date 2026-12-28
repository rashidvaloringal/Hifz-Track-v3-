package com.alhalaqah.hifz.util

import android.content.Context
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.ui.text.font.FontFamily

/**
 * Loads authentic Mushaf page fonts natively:
 * - Indo-Pak Qudratullah: assets/fonts/DigitalKhattIndoPak.otf
 * - Madani 1405H (QCF V1): assets/fonts/qcf-v1/p{page}.ttf (converted from main branch woff2 by CI)
 */
class QcfFontLoader(private val context: Context) {
    private val cache = LruCache<Int, FontFamily>(40)

    val indoPakFont: FontFamily by lazy {
        try {
            val tf = Typeface.createFromAsset(context.assets, "fonts/DigitalKhattIndoPak.otf")
            FontFamily(tf)
        } catch (_: Exception) {
            FontFamily.Serif
        }
    }

    val uiArabicFallback: FontFamily by lazy {
        try {
            val resId = context.resources.getIdentifier("amiri_regular", "font", context.packageName)
            if (resId != 0) FontFamily(androidx.compose.ui.text.font.Font(resId)) else FontFamily.Serif
        } catch (_: Exception) {
            FontFamily.Serif
        }
    }

    fun countBundledQcfFonts(): Int {
        return try {
            context.assets.list("fonts/qcf-v1")?.count { it.endsWith(".ttf") || it.endsWith(".woff2") } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun getPageFont(pageNum: Int, isIndoPak: Boolean): Pair<FontFamily, Boolean> {
        if (isIndoPak) return indoPakFont to false
        cache.get(pageNum)?.let { return it to true }
        return try {
            val tf = Typeface.createFromAsset(context.assets, "fonts/qcf-v1/p$pageNum.ttf")
            val family = FontFamily(tf)
            cache.put(pageNum, family)
            family to true
        } catch (_: Exception) {
            // QCF page font not yet bundled for this page; fall back to Amiri/Serif
            // without silently altering the layout structure.
            uiArabicFallback to false
        }
    }
}
