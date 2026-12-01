package com.example.bilitext

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal data class AppColors(
    val canvas: Color,
    val panel: Color,
    val raised: Color,
    val ink: Color,
    val muted: Color,
    val dim: Color,
    val line: Color,
    val signal: Color,
    val soft: Color,
    val onSignal: Color,
    val warning: Color
)

internal enum class AppTheme(val id: String, val label: String, val dark: Boolean, val colors: AppColors) {
    GRAPHITE("graphite", "原色深黑", true, AppColors(
        Color(0xFF0D0F11), Color(0xFF15181B), Color(0xFF1B1F23), Color(0xFFF2EEE5),
        Color(0xFFB4B5B6), Color(0xFF999C9F), Color(0xFF41474D), Color(0xFFF4D35E),
        Color(0xFF352F1B), Color(0xFF17140A), Color(0xFFFFCC80)
    )),
    SKY("sky", "雾白天蓝", false, AppColors(
        Color(0xFFF5F7FA), Color(0xFFFFFFFF), Color(0xFFEBF1F7), Color(0xFF18232E),
        Color(0xFF536272), Color(0xFF5F6C79), Color(0xFFCBD3DD), Color(0xFF0866B5),
        Color(0xFFDFEEFC), Color(0xFFFFFFFF), Color(0xFF9A4600)
    )),
    BLOSSOM("blossom", "樱花浅粉", false, AppColors(
        Color(0xFFFCF6F8), Color(0xFFFFFFFF), Color(0xFFF5EAF0), Color(0xFF2D2028),
        Color(0xFF705563), Color(0xFF775E6A), Color(0xFFDDCCD4), Color(0xFFB52C60),
        Color(0xFFFBE1EB), Color(0xFFFFFFFF), Color(0xFF934600)
    )),
    MINT("mint", "清新薄荷", false, AppColors(
        Color(0xFFF3F8F5), Color(0xFFFFFFFF), Color(0xFFE7F0EB), Color(0xFF1C2C24),
        Color(0xFF50665A), Color(0xFF5C6C63), Color(0xFFC7D8CD), Color(0xFF176847),
        Color(0xFFDCEFE4), Color(0xFFFFFFFF), Color(0xFF964700)
    )),
    LAVENDER("lavender", "浅紫罗兰", false, AppColors(
        Color(0xFFF8F5FC), Color(0xFFFFFFFF), Color(0xFFF0EAF7), Color(0xFF2B2238),
        Color(0xFF62556F), Color(0xFF6C6078), Color(0xFFD5CADD), Color(0xFF6C3EA7),
        Color(0xFFEDE3F9), Color(0xFFFFFFFF), Color(0xFF934600)
    )),
    NIGHT("night", "深夜青", true, AppColors(
        Color(0xFF111618), Color(0xFF192124), Color(0xFF222D30), Color(0xFFEAF2F3),
        Color(0xFFADBDC0), Color(0xFF94A8AC), Color(0xFF42565C), Color(0xFF64D9D2),
        Color(0xFF183F3E), Color(0xFF082C2A), Color(0xFFFFCC80)
    ));

    companion object {
        fun fromId(id: String?): AppTheme = entries.firstOrNull { it.id == id } ?: GRAPHITE
    }
}

internal val LocalAppColors = staticCompositionLocalOf { AppTheme.GRAPHITE.colors }
internal val Ink: Color @Composable get() = LocalAppColors.current.ink
internal val Muted: Color @Composable get() = LocalAppColors.current.muted
internal val Dim: Color @Composable get() = LocalAppColors.current.dim
internal val Canvas: Color @Composable get() = LocalAppColors.current.canvas
internal val Panel: Color @Composable get() = LocalAppColors.current.panel
internal val PanelRaised: Color @Composable get() = LocalAppColors.current.raised
internal val Line: Color @Composable get() = LocalAppColors.current.line
internal val Signal: Color @Composable get() = LocalAppColors.current.signal
internal val SignalSoft: Color @Composable get() = LocalAppColors.current.soft
internal val OnSignal: Color @Composable get() = LocalAppColors.current.onSignal
internal val Warning: Color @Composable get() = LocalAppColors.current.warning

internal fun loadAppTheme(context: Context): AppTheme = AppTheme.fromId(
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("color_theme", null)
)

internal fun saveAppTheme(context: Context, theme: AppTheme) {
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putString("color_theme", theme.id).apply()
}
