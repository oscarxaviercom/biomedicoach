package com.coachbiomedico.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.coachbiomedico.app.domain.model.AppThemePalette

private fun lightSchemeFor(palette: AppThemePalette): ColorScheme = when (palette) {
    AppThemePalette.OCEAN_BLUE -> lightColorScheme(
        primary = Color(0xFF1565C0),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD6E4FF),
        onPrimaryContainer = Color(0xFF001B3E),
        secondary = Color(0xFF535F70),
        secondaryContainer = Color(0xFFD7E3F7),
        tertiary = Color(0xFF006783),
        background = Color(0xFFF8F9FC),
        surface = Color(0xFFF8F9FC),
        surfaceVariant = Color(0xFFE0E2EC)
    )
    AppThemePalette.INDIGO_SLATE -> lightColorScheme(
        primary = Color(0xFF3949AB),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDDE1FF),
        onPrimaryContainer = Color(0xFF00105C),
        secondary = Color(0xFF5A5D72),
        secondaryContainer = Color(0xFFDFE1F9),
        tertiary = Color(0xFF76546E),
        background = Color(0xFFFBF8FD),
        surface = Color(0xFFFBF8FD),
        surfaceVariant = Color(0xFFE3E1EC)
    )
    AppThemePalette.GRAPHITE -> lightColorScheme(
        primary = Color(0xFF37474F),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCFD8DC),
        onPrimaryContainer = Color(0xFF102027),
        secondary = Color(0xFF546E7A),
        secondaryContainer = Color(0xFFECEFF1),
        tertiary = Color(0xFF455A64),
        background = Color(0xFFFAFAFA),
        surface = Color(0xFFFAFAFA),
        surfaceVariant = Color(0xFFE4E6E8)
    )
    AppThemePalette.AMBER_TERRA -> lightColorScheme(
        primary = Color(0xFF9C4221),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDBCE),
        onPrimaryContainer = Color(0xFF380D00),
        secondary = Color(0xFF77574B),
        secondaryContainer = Color(0xFFFFDBCE),
        tertiary = Color(0xFF6A5E2F),
        background = Color(0xFFFFF8F6),
        surface = Color(0xFFFFF8F6),
        surfaceVariant = Color(0xFFF4DDD5)
    )
    AppThemePalette.TEAL_CLINIC -> lightColorScheme(
        primary = Color(0xFF006A60),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF74F8E5),
        onPrimaryContainer = Color(0xFF00201C),
        secondary = Color(0xFF4A635F),
        secondaryContainer = Color(0xFFCCE8E2),
        tertiary = Color(0xFF456179),
        background = Color(0xFFF6FAF8),
        surface = Color(0xFFF6FAF8),
        surfaceVariant = Color(0xFFDAE5E1)
    )
}

private fun darkSchemeFor(palette: AppThemePalette): ColorScheme = when (palette) {
    AppThemePalette.OCEAN_BLUE -> darkColorScheme(
        primary = Color(0xFFA9C7FF),
        onPrimary = Color(0xFF003063),
        primaryContainer = Color(0xFF00468C),
        onPrimaryContainer = Color(0xFFD6E4FF),
        secondary = Color(0xFFBBC7DB),
        secondaryContainer = Color(0xFF3B4858),
        tertiary = Color(0xFF7AD0F0),
        background = Color(0xFF111318),
        surface = Color(0xFF111318),
        surfaceVariant = Color(0xFF43474E)
    )
    AppThemePalette.INDIGO_SLATE -> darkColorScheme(
        primary = Color(0xFFB9C3FF),
        onPrimary = Color(0xFF142478),
        primaryContainer = Color(0xFF2B3C90),
        onPrimaryContainer = Color(0xFFDDE1FF),
        secondary = Color(0xFFC3C5DD),
        secondaryContainer = Color(0xFF434659),
        tertiary = Color(0xFFE5BAD8),
        background = Color(0xFF121318),
        surface = Color(0xFF121318),
        surfaceVariant = Color(0xFF45464F)
    )
    AppThemePalette.GRAPHITE -> darkColorScheme(
        primary = Color(0xFFB0BEC5),
        onPrimary = Color(0xFF1C272B),
        primaryContainer = Color(0xFF37474F),
        onPrimaryContainer = Color(0xFFCFD8DC),
        secondary = Color(0xFF90A4AE),
        secondaryContainer = Color(0xFF2E383D),
        tertiary = Color(0xFFB0BEC5),
        background = Color(0xFF121415),
        surface = Color(0xFF121415),
        surfaceVariant = Color(0xFF3B4043)
    )
    AppThemePalette.AMBER_TERRA -> darkColorScheme(
        primary = Color(0xFFFFB59A),
        onPrimary = Color(0xFF5B1B04),
        primaryContainer = Color(0xFF7D2D11),
        onPrimaryContainer = Color(0xFFFFDBCE),
        secondary = Color(0xFFE7BDB0),
        secondaryContainer = Color(0xFF5D4035),
        tertiary = Color(0xFFD6C68D),
        background = Color(0xFF181210),
        surface = Color(0xFF181210),
        surfaceVariant = Color(0xFF53433E)
    )
    AppThemePalette.TEAL_CLINIC -> darkColorScheme(
        primary = Color(0xFF53DBC9),
        onPrimary = Color(0xFF003731),
        primaryContainer = Color(0xFF005048),
        onPrimaryContainer = Color(0xFF74F8E5),
        secondary = Color(0xFFB1CCC6),
        secondaryContainer = Color(0xFF334B47),
        tertiary = Color(0xFFADC9E5),
        background = Color(0xFF0F1514),
        surface = Color(0xFF0F1514),
        surfaceVariant = Color(0xFF3F4946)
    )
}

@Composable
fun CoachBiomedicoTheme(
    palette: AppThemePalette = AppThemePalette.OCEAN_BLUE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkSchemeFor(palette) else lightSchemeFor(palette),
        content = content
    )
}
