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
    AppThemePalette.BURGUNDY -> lightColorScheme(
        primary = Color(0xFFAD1457),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFD9E2),
        onPrimaryContainer = Color(0xFF3E001D),
        secondary = Color(0xFF74565F),
        secondaryContainer = Color(0xFFFFD9E2),
        tertiary = Color(0xFF7C5635),
        background = Color(0xFFFFF8F8),
        surface = Color(0xFFFFF8F8),
        surfaceVariant = Color(0xFFF2DDE1)
    )
    AppThemePalette.VIOLET -> lightColorScheme(
        primary = Color(0xFF6A1B9A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF3DAFF),
        onPrimaryContainer = Color(0xFF280045),
        secondary = Color(0xFF665A6F),
        secondaryContainer = Color(0xFFEDDCF6),
        tertiary = Color(0xFF805158),
        background = Color(0xFFFCF7FF),
        surface = Color(0xFFFCF7FF),
        surfaceVariant = Color(0xFFE9DFEC)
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
    AppThemePalette.BURGUNDY -> darkColorScheme(
        primary = Color(0xFFFFB1C8),
        onPrimary = Color(0xFF650033),
        primaryContainer = Color(0xFF8C0046),
        onPrimaryContainer = Color(0xFFFFD9E2),
        secondary = Color(0xFFE3BDC6),
        secondaryContainer = Color(0xFF5B3F47),
        tertiary = Color(0xFFEFBD94),
        background = Color(0xFF191114),
        surface = Color(0xFF191114),
        surfaceVariant = Color(0xFF514347)
    )
    AppThemePalette.VIOLET -> darkColorScheme(
        primary = Color(0xFFE2B5FF),
        onPrimary = Color(0xFF43006D),
        primaryContainer = Color(0xFF5B008A),
        onPrimaryContainer = Color(0xFFF3DAFF),
        secondary = Color(0xFFD0C1DA),
        secondaryContainer = Color(0xFF4E4256),
        tertiary = Color(0xFFF3B7BF),
        background = Color(0xFF161218),
        surface = Color(0xFF161218),
        surfaceVariant = Color(0xFF4A444F)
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
