package com.alhalaqah.hifz.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhalaqah.hifz.data.model.DrawPoint
import com.alhalaqah.hifz.data.model.DrawingEntity
import com.alhalaqah.hifz.data.model.LessonBoundary
import com.alhalaqah.hifz.data.model.LessonEntity
import com.alhalaqah.hifz.data.model.PageLine
import com.alhalaqah.hifz.data.model.QuranWord
import com.alhalaqah.hifz.ui.theme.HifzColors
import com.alhalaqah.hifz.util.QcfFontLoader
import com.alhalaqah.hifz.util.QuranConstants
import kotlinx.serialization.json.Json

private val drawingJson = Json { ignoreUnknownKeys = true }

@Composable
fun MushafSheet(
    pageNum: Int,
    side: String,
    mushafId: String,
    lines: List<Pair<PageLine, List<QuranWord>>>,
    marks: Map<Int, String>,
    drawings: List<DrawingEntity>,
    activeLesson: LessonEntity?,
    lastCompletedLesson: LessonEntity?,
    lastBoundary: LessonBoundary?,
    showBracketsForOtherCategories: Boolean,
    fontScale: Float,
    pencilActive: Boolean,
    pencilErasing: Boolean,
    fontLoader: QcfFontLoader,
    onWordTap: (QuranWord, Int) -> Unit,
    onStrokeFinished: (String, Int, Boolean, List<DrawPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val isIndoPak = mushafId == "indopak"
    val (pageFont, isQcf) = remember(pageNum, isIndoPak) {
        fontLoader.getPageFont(pageNum, isIndoPak)
    }

    val detectedSurah = remember(lines) {
        lines.firstOrNull { it.first.type == "surah_name" }?.first?.start
            ?: lines.flatMap { it.second }.firstOrNull()?.surah
    }

    // Resolve lesson start/end verse keys for red `[` and `]` brackets
    val boundaryLesson = remember(activeLesson, lastCompletedLesson, showBracketsForOtherCategories) {
        fun shouldShow(l: LessonEntity?): Boolean {
            if (l == null) return false
            val isSabaq = l.categoryId == "sabaq" || l.categoryName == "سبق"
            return isSabaq || showBracketsForOtherCategories
        }
        when {
            shouldShow(activeLesson) -> activeLesson
            shouldShow(lastCompletedLesson) -> lastCompletedLesson
            else -> null
        }
    }

    val startVerseKey = remember(boundaryLesson) {
        boundaryLesson?.let { l ->
            val sn = QuranConstants.surahNumberByName(l.fromSurah)
            val ay = l.fromAyah ?: 0
            if (sn > 0 && ay > 0) "$sn:$ay" else null
        }
    }

    val endVerseKey = remember(boundaryLesson, lastBoundary, activeLesson, showBracketsForOtherCategories) {
        val candidate = if (lastBoundary != null && activeLesson != null &&
            (activeLesson.categoryId == "sabaq" || activeLesson.categoryName == "سبق" || showBracketsForOtherCategories)
        ) {
            val sn = QuranConstants.surahNumberByName(lastBoundary.surah)
            if (sn > 0 && lastBoundary.ayah > 0) "$sn:${lastBoundary.ayah}" else null
        } else null
        candidate ?: boundaryLesson?.let { l ->
            val sn = QuranConstants.surahNumberByName(l.toSurah)
            val ay = l.toAyah ?: 0
            if (sn > 0 && ay > 0) "$sn:$ay" else null
        }
    }

    val allPageWords = remember(lines) { lines.flatMap { it.second } }
    val startWordId = remember(allPageWords, startVerseKey) {
        startVerseKey?.let { key -> allPageWords.firstOrNull { it.verseKey == key }?.id }
    }
    val endWordId = remember(allPageWords, endVerseKey) {
        endVerseKey?.let { key -> allPageWords.lastOrNull { it.verseKey == key }?.id }
    }

    // Always force RTL inside the Mushaf sheet regardless of app UI language
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .shadow(14.dp, RoundedCornerShape(3.dp))
                .background(HifzColors.Paper, RoundedCornerShape(3.dp))
                .border(2.dp, HifzColors.PaperBorder, RoundedCornerShape(3.dp))
                .padding(3.dp)
                .border(1.dp, HifzColors.Gold500.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Ornamental corner gold marks
            CornerOrnament(Modifier.align(Alignment.TopStart), flipX = false, flipY = false)
            CornerOrnament(Modifier.align(Alignment.TopEnd), flipX = true, flipY = false)
            CornerOrnament(Modifier.align(Alignment.BottomStart), flipX = false, flipY = true)
            CornerOrnament(Modifier.align(Alignment.BottomEnd), flipX = true, flipY = true)

            Column(modifier = Modifier.fillMaxSize()) {
                // Sheet Header (Juz & Surah)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .drawBehind {
                            drawLine(
                                color = HifzColors.PaperDivider,
                                start = Offset(0f, size.height),
                                end = Offset(size.width, size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الجزء --",
                        color = Color(0xFF594017),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontLoader.uiArabicFallback
                    )
                    Text(
                        text = detectedSurah?.let { "سورة ${QuranConstants.SURAH_NAMES.getOrElse(it) { "" }}" } ?: "سورة --",
                        color = Color(0xFF594017),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontLoader.uiArabicFallback
                    )
                }

                // 15-Line Fixed Mushaf Grid
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    lines.forEachIndexed { idx, (lineMeta, words) ->
                        val showDivider = isIndoPak && idx < lines.lastIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .drawBehind {
                                    if (showDivider) {
                                        drawLine(
                                            color = Color(0x59463723),
                                            start = Offset(0f, size.height),
                                            end = Offset(size.width, size.height),
                                            strokeWidth = 0.8.dp.toPx()
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when (lineMeta.type) {
                                "surah_name" -> {
                                    val sn = lineMeta.start ?: 1
                                    SurahBanner(sn = sn, font = fontLoader.uiArabicFallback)
                                }
                                "basmallah" -> {
                                    Text(
                                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                        color = Color(0xFF172D21),
                                        fontSize = 18.sp,
                                        fontFamily = fontLoader.uiArabicFallback,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                "ayah" -> {
                                    val centered = lineMeta.isCentered || words.size <= 5
                                    MushafWordLine(centered = centered) {
                                        for (w in words) {
                                            val displayText = if (isIndoPak) {
                                                w.dkIndopak.ifBlank { w.indopak.ifBlank { w.uthmani } }
                                            } else if (isQcf) {
                                                // Quran Foundation QCF V1 uses page-font glyph codes
                                                // (API word field: code_v1), not Unicode Uthmani text.
                                                // Falling back to Uthmani inside a QCF line mixes two
                                                // incompatible encodings and can produce missing/cut glyphs.
                                                w.qpcV1
                                            } else {
                                                w.uthmani
                                            }
                                            if (displayText.isBlank()) continue

                                            val isJalalah = QuranConstants.isJalalah(w.uthmani.ifBlank { w.indopak })
                                            val markType = marks[w.id]
                                            val isStartBracket = w.id == startWordId
                                            val isEndBracket = w.id == endWordId

                                            WordCell(
                                                text = displayText,
                                                fontFamily = if (isQcf) pageFont else if (isIndoPak) fontLoader.indoPakFont else fontLoader.uiArabicFallback,
                                                fontSizeSp = (if (isIndoPak) 16f else 23f) * fontScale,
                                                lineHeightSp = (if (isIndoPak) 16f * 1.9f else 23f * 1.18f) * fontScale,
                                                isJalalah = isJalalah,
                                                markType = markType,
                                                isStartBracket = isStartBracket,
                                                isEndBracket = isEndBracket,
                                                onClick = { onWordTap(w, pageNum) },
                                                modifier = Modifier
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sheet Footer (Mushaf tag & Arabic-Indic page number)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .drawBehind {
                            drawLine(
                                color = HifzColors.PaperDivider,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = (QuranConstants.MUSHAFS[mushafId]?.shortName ?: mushafId).uppercase(),
                        color = Color(0xFF8C734B),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = QuranConstants.toArabicDigits(pageNum),
                        color = Color(0xFF3B2C14),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontLoader.uiArabicFallback
                    )
                }
            }

            // Free-hand Pencil & Eraser overlay Canvas
            PencilOverlay(
                drawings = drawings.filter { it.side == side && it.page == pageNum },
                active = pencilActive,
                erasing = pencilErasing,
                onStrokeEnd = { pts -> onStrokeFinished(side, pageNum, pencilErasing, pts) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun MushafWordLine(
    centered: Boolean,
    content: @Composable () -> Unit
) {
    // Measure each Arabic word at its natural glyph width. A normal Row gives
    // each later child only the remaining width, which can clip QCF glyphs.
    // This mirrors the web reader's inline word layout and space-between rule.
    Layout(
        content = content,
        modifier = Modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val naturalConstraints = Constraints(
            minWidth = 0,
            maxWidth = Constraints.Infinity,
            minHeight = 0,
            maxHeight = Constraints.Infinity
        )
        val placeables = measurables.map { it.measure(naturalConstraints) }
        val totalWidth = placeables.sumOf { it.width }
        val availableWidth = constraints.maxWidth
        val freeWidth = (availableWidth - totalWidth).coerceAtLeast(0)
        val gap = if (!centered && placeables.size > 1) {
            freeWidth / (placeables.size - 1)
        } else 0
        val contentWidth = if (centered) {
            totalWidth.coerceAtMost(availableWidth)
        } else {
            availableWidth
        }
        val contentHeight = constraints.maxHeight
        layout(contentWidth, contentHeight) {
            var x = if (centered) ((availableWidth - totalWidth) / 2).coerceAtLeast(0) else 0
            placeables.forEach { placeable ->
                val y = (contentHeight - placeable.height) / 2
                placeable.placeRelative(x, y)
                x += placeable.width + gap
            }
        }
    }
}

@Composable
private fun WordCell(
    text: String,
    fontFamily: FontFamily,
    fontSizeSp: Float,
    lineHeightSp: Float,
    isJalalah: Boolean,
    markType: String?,
    isStartBracket: Boolean,
    isEndBracket: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when (markType) {
        "ghalat" -> HifzColors.GhalatBg
        "tajweed" -> HifzColors.TajweedBg
        "highlight" -> HifzColors.HighlightBg
        else -> Color.Transparent
    }
    val barColor = when (markType) {
        "underline" -> HifzColors.UnderlineBlue
        "ghalat" -> HifzColors.GhalatRed
        "tajweed" -> HifzColors.TajweedYellow
        else -> null
    }
    val textColor = if (isJalalah) HifzColors.JalalahRed else HifzColors.Ink

    Box(
        modifier = modifier
            // Match the web reader: paint the mark background without clipping
            // the Arabic glyph's ascenders/descenders or font side bearings.
            .background(bgColor, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .drawBehind {
                if (barColor != null) {
                    drawRect(
                        color = barColor,
                        topLeft = Offset(0f, size.height - 3.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx())
                    )
                }
            }
            // No artificial top/bottom or word-to-word padding: preserve the font's
            // own glyph metrics and let the Mushaf line layout position each word.
            .padding(0.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isStartBracket) {
                Text(
                    text = "[",
                    color = HifzColors.BracketRed,
                    fontSize = (fontSizeSp * 0.78f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = text,
                color = textColor,
                fontFamily = fontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = lineHeightSp.sp,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                fontWeight = if (isJalalah) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false
            )
            if (isEndBracket) {
                Text(
                    text = "]",
                    color = HifzColors.BracketRed,
                    fontSize = (fontSizeSp * 0.78f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SurahBanner(sn: Int, font: FontFamily) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.9f)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFEFBF2), Color(0xFFF4E7C3), Color(0xFFFEFBF2))
                ),
                RoundedCornerShape(2.dp)
            )
            .border(1.2.dp, HifzColors.PaperBorder, RoundedCornerShape(2.dp))
            .padding(2.dp)
            .border(0.8.dp, HifzColors.Gold500, RoundedCornerShape(1.dp))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "ترتيبها ${QuranConstants.toArabicDigits(sn)}",
            color = Color(0xFF5C4118),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = font
        )
        Text("  ·  ", color = Color(0xFF8C734B), fontSize = 9.sp)
        Text(
            text = "سُورَةُ ${QuranConstants.SURAH_NAMES.getOrElse(sn) { "" }}",
            color = Color(0xFF16291E),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = font
        )
        Text("  ·  ", color = Color(0xFF8C734B), fontSize = 9.sp)
        Text(
            text = "${QuranConstants.toArabicDigits(QuranConstants.surahAyahCount(sn))} آية",
            color = Color(0xFF5C4118),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = font
        )
    }
}

@Composable
private fun CornerOrnament(modifier: Modifier, flipX: Boolean, flipY: Boolean) {
    Canvas(
        modifier = modifier
            .size(16.dp)
            .graphicsLayer {
                scaleX = if (flipX) -1f else 1f
                scaleY = if (flipY) -1f else 1f
            }
    ) {
        val path = Path().apply {
            moveTo(0f, size.height * 0.2f)
            lineTo(size.width * 0.8f, size.height * 0.2f)
            lineTo(size.width * 0.8f, size.height)
        }
        drawPath(path, color = Color(0xFF7A5E27), style = Stroke(width = 1.6.dp.toPx()))
        drawCircle(
            color = HifzColors.Gold500,
            radius = 2.5.dp.toPx(),
            center = Offset(size.width * 0.6f, size.height * 0.6f)
        )
    }
}

@Composable
private fun PencilOverlay(
    drawings: List<DrawingEntity>,
    active: Boolean,
    erasing: Boolean,
    onStrokeEnd: (List<DrawPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStroke = remember { mutableStateListOf<DrawPoint>() }

    val gestureModifier = if (active) {
        modifier.pointerInput(erasing) {
            detectDragGestures(
                onDragStart = { offset ->
                    activeStroke.clear()
                    activeStroke.add(DrawPoint(offset.x, offset.y))
                },
                onDrag = { change, _ ->
                    change.consume()
                    activeStroke.add(DrawPoint(change.position.x, change.position.y))
                },
                onDragEnd = {
                    val snapshot = activeStroke.toList()
                    activeStroke.clear()
                    if (snapshot.size > 1) onStrokeEnd(snapshot)
                },
                onDragCancel = {
                    activeStroke.clear()
                }
            )
        }
    } else modifier

    Canvas(modifier = gestureModifier) {
        for (d in drawings) {
            val pts = runCatching { drawingJson.decodeFromString<List<DrawPoint>>(d.pointsJson) }.getOrNull() ?: continue
            if (pts.size < 2) continue
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
            }
            drawPath(
                path = path,
                color = if (d.erase) Color.Transparent else HifzColors.PencilBlue.copy(alpha = 0.85f),
                style = Stroke(width = d.width, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = if (d.erase) BlendMode.Clear else BlendMode.SrcOver
            )
        }
        if (activeStroke.size > 1) {
            val path = Path().apply {
                moveTo(activeStroke.first().x, activeStroke.first().y)
                for (i in 1 until activeStroke.size) lineTo(activeStroke[i].x, activeStroke[i].y)
            }
            drawPath(
                path = path,
                color = if (erasing) Color.White.copy(alpha = 0.5f) else HifzColors.PencilBlue.copy(alpha = 0.85f),
                style = Stroke(width = if (erasing) 22f else 3f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = if (erasing) BlendMode.Clear else BlendMode.SrcOver
            )
        }
    }
}
