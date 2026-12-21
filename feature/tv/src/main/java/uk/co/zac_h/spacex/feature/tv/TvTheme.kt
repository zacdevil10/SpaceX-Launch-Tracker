package uk.co.zac_h.spacex.feature.tv

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

/**
 * The TV app's own theme, from Compose for TV. TV screens never use the phone's Material 3 theme or
 * components from :core:ui: the two libraries have separate MaterialThemes.
 */
@Composable
fun TvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFA8C7FA),
            onPrimary = Color(0xFF062E6F),
            background = Color(0xFF0B0F14),
            onBackground = Color(0xFFE2E2E9),
            surface = Color(0xFF0B0F14),
            onSurface = Color(0xFFE2E2E9),
            onSurfaceVariant = Color(0xFFC4C6D0),
        ),
        content = content,
    )
}
