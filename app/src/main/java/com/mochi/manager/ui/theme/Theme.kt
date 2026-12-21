package com.mochi.manager.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Extra Mochi colors that Material's color scheme has no slot for. */
@Immutable
data class MochiPalette(
    val headerStart: Color,
    val headerEnd: Color,
    val onHeader: Color,
    val card: Color,
    val ring: Color,
    val ringTrack: Color,
    val accent: Color,
    val folder: Color,
    val folderTab: Color,
    val folderIcon: Color,
    val badgeRed: Color,
    val tiles: List<Color>,
)

private val LightPalette = MochiPalette(
    headerStart = Color(0xFFA997EE),
    headerEnd = Color(0xFF8E7BE6),
    onHeader = Color.White,
    card = Color.White,
    ring = Color(0xFF8E7BE6),
    ringTrack = Color(0xFFE6DFFA),
    accent = Color(0xFF8E7BE6),
    folder = Color(0xFFF4A9C6),
    folderTab = Color(0xFFE98DB3),
    folderIcon = Color.White,
    badgeRed = Color(0xFFFF6B7D),
    tiles = listOf(
        Color(0xFFF59BBB), // blush pink
        Color(0xFFB39DF0), // lavender
        Color(0xFF7FCBA8), // mint
        Color(0xFF8DB8F2), // sky
        Color(0xFFEFAE8D), // muted peach
        Color(0xFF7ACFC9), // aqua
        Color(0xFF9CA5E0), // periwinkle
    ),
)

private val DarkPalette = MochiPalette(
    headerStart = Color(0xFF4E4392),
    headerEnd = Color(0xFF3A3078),
    onHeader = Color(0xFFF3EEFF),
    card = Color(0xFF2A2538),
    ring = Color(0xFFB7A6F5),
    ringTrack = Color(0xFF3F3856),
    accent = Color(0xFFB7A6F5),
    folder = Color(0xFFC77A9E),
    folderTab = Color(0xFFAE6488),
    folderIcon = Color(0xFFFFEAF3),
    badgeRed = Color(0xFFE5566A),
    tiles = listOf(
        Color(0xFFC9698F),
        Color(0xFF8B74D6),
        Color(0xFF58A585),
        Color(0xFF5E8FD0),
        Color(0xFFC78768),
        Color(0xFF4FA9A3),
        Color(0xFF7480C4),
    ),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF8E7BE6),
    background = Color(0xFFFFF8F0),
    surface = Color.White,
    onBackground = Color(0xFF3A3150),
    onSurface = Color(0xFF3A3150),
    outline = Color(0xFFB9B0CF),
    outlineVariant = Color(0xFFE9E2F5),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFB7A6F5),
    background = Color(0xFF16131F),
    surface = Color(0xFF211D2E),
    onBackground = Color(0xFFEDE8FA),
    onSurface = Color(0xFFEDE8FA),
    outline = Color(0xFF7D7595),
    outlineVariant = Color(0xFF3A3450),
)

enum class ThemeMode(val label: String) { SYSTEM("Follow system"), LIGHT("Light"), DARK("Dark") }

/** Pastel accent for the header, ring and buttons. */
enum class Accent(
    val label: String,
    val swatch: Color,
    val headerStart: Color,
    val headerEnd: Color,
    val ring: Color,
    val track: Color,
    val darkStart: Color,
    val darkEnd: Color,
    val darkRing: Color,
    val darkTrack: Color,
) {
    LAVENDER("Lavender", Color(0xFF8E7BE6), Color(0xFFA997EE), Color(0xFF8E7BE6), Color(0xFF8E7BE6), Color(0xFFE6DFFA),
        Color(0xFF4E4392), Color(0xFF3A3078), Color(0xFFB7A6F5), Color(0xFF3F3856)),
    PINK("Pink", Color(0xFFE8799F), Color(0xFFF29BB9), Color(0xFFE8799F), Color(0xFFE8799F), Color(0xFFFADDE8),
        Color(0xFF93476A), Color(0xFF7A3558), Color(0xFFF0A0BF), Color(0xFF5A3347)),
    MINT("Mint", Color(0xFF5DB88F), Color(0xFF7FCBA8), Color(0xFF5DB88F), Color(0xFF5DB88F), Color(0xFFD8F0E4),
        Color(0xFF3E7A5F), Color(0xFF2D6049), Color(0xFF8FDDB9), Color(0xFF2F4F40)),
    PEACH("Peach", Color(0xFFE8956D), Color(0xFFF2B08F), Color(0xFFE8956D), Color(0xFFE8956D), Color(0xFFFBE3D6),
        Color(0xFF9A5A3E), Color(0xFF7F472D), Color(0xFFF5B895), Color(0xFF5A3D2E)),
}

val LocalMochi = staticCompositionLocalOf { LightPalette }

@Composable
fun MochiManagerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: Accent = Accent.LAVENDER,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) {
        DarkPalette.copy(
            headerStart = accent.darkStart, headerEnd = accent.darkEnd,
            ring = accent.darkRing, ringTrack = accent.darkTrack, accent = accent.darkRing,
        )
    } else {
        LightPalette.copy(
            headerStart = accent.headerStart, headerEnd = accent.headerEnd,
            ring = accent.ring, ringTrack = accent.track, accent = accent.ring,
        )
    }
    val scheme = (if (darkTheme) DarkScheme else LightScheme).copy(primary = palette.ring)
    CompositionLocalProvider(LocalMochi provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            content = content,
        )
    }
}
