package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MedoLiquidGlassScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = Color(0xFF04101C),
    primaryContainer = Color(0xFF15344E),
    onPrimaryContainer = TextPrimary,
    secondary = AuroraViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF28204B),
    onSecondaryContainer = TextPrimary,
    tertiary = AuroraSkyBlue,
    onTertiary = Color(0xFF04101C),
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianCharcoal,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassRimSubtle,
    outlineVariant = GlassFillMedium,
    error = DangerCoral,
    onError = Color(0xFF1E0808)
)

@Composable
fun MedoAiTheme(
    isRtl: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MedoLiquidGlassScheme,
        typography = buildMedoTypography(isRtl),
        content = content
    )
}
