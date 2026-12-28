package com.alhalaqah.hifz.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Exact color tokens preserved from the existing Hifz Track `www/app.css`.
 */
object HifzColors {
    val Emerald900 = Color(0xFF04211A)
    val Emerald800 = Color(0xFF063327)
    val Emerald700 = Color(0xFF004D3A)
    val Emerald600 = Color(0xFF006B54)
    val Emerald500 = Color(0xFF0A8F6F)

    val Gold600 = Color(0xFFB8860B)
    val Gold500 = Color(0xFFC5A059)
    val Gold400 = Color(0xFFDFBA73)
    val Gold300 = Color(0xFFECD49C)

    val Paper = Color(0xFFFDFBF5)
    val PaperBorder = Color(0xFF2D2417)
    val PaperDivider = Color(0xFFDFD4B7)
    val Ink = Color(0xFF14120E)

    val AppBg = Color(0xFF0A0F0D)
    val Surface1 = Color(0xFF111814)
    val Surface2 = Color(0xFF1A231E)
    val Surface3 = Color(0xFF232E28)
    val Border1 = Color(0xFF2C3831)
    val Border2 = Color(0xFF3A4740)

    val Text1 = Color(0xFFE8E4DC)
    val Text2 = Color(0xFFA8A89E)
    val Text3 = Color(0xFF6B7570)

    val JalalahRed = Color(0xFFC81E1E)
    val GhalatRed = Color(0xFFD42222)
    val GhalatBg = Color(0x24D42222)
    val TajweedYellow = Color(0xFFF4C430)
    val TajweedBg = Color(0x59F4C430)
    val HighlightBg = Color(0x80F4C430)
    val UnderlineBlue = Color(0xFF2563EB)
    val PencilBlue = Color(0xFF2563EB)
    val BracketRed = Color(0xFFDC2626)

    val Success = Color(0xFF16A34A)
    val Danger = Color(0xFFDC2626)
    val DangerSoftBg = Color(0x26DC2626)
    val DangerSoftText = Color(0xFFFF8A8A)
}

private val AlHalaqahColorScheme = darkColorScheme(
    primary = HifzColors.Emerald600,
    onPrimary = Color.White,
    secondary = HifzColors.Gold500,
    onSecondary = HifzColors.Emerald900,
    background = HifzColors.AppBg,
    onBackground = HifzColors.Text1,
    surface = HifzColors.Surface1,
    onSurface = HifzColors.Text1,
    surfaceVariant = HifzColors.Surface2,
    onSurfaceVariant = HifzColors.Text2,
    outline = HifzColors.Border2,
    error = HifzColors.Danger,
    onError = Color.White
)

@Composable
fun AlHalaqahTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AlHalaqahColorScheme,
        content = content
    )
}
