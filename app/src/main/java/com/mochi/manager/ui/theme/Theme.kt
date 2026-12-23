package com.mochi.manager.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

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

/** Named themes. MOCHI follows Light/Dark and Color from Settings; the rest are fixed palettes. */
enum class AppTheme(val label: String, val fixedDark: Boolean?) {
    MOCHI("Default Theme", null),
    MIST("Mist Theme", false),
    NIGHT_SKY("Night Sky Theme", true),
    DUSK("Dusk Theme", true),
    EARTH("Earth Theme", false),
    PLUM("Plum Theme", false),
    OLIVE("Olive Theme", true),
    SAGE("Sage Theme", false),
    POP("Pop Theme", false),
    MONO("Mono Theme", false),
}

fun AppTheme.isDark(mode: ThemeMode, system: Boolean): Boolean =
    fixedDark ?: when (mode) {
        ThemeMode.SYSTEM -> system
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

class ThemeSpec(val palette: MochiPalette, val scheme: ColorScheme)

private fun pal(
    dark: Boolean,
    headerStart: Color, headerEnd: Color, onHeader: Color,
    card: Color, ring: Color, track: Color, accent: Color,
    folder: Color, folderTab: Color, folderIcon: Color,
    tiles: List<Color>,
) = MochiPalette(
    headerStart = headerStart, headerEnd = headerEnd, onHeader = onHeader,
    card = card, ring = ring, ringTrack = track, accent = accent,
    folder = folder, folderTab = folderTab, folderIcon = folderIcon,
    badgeRed = if (dark) Color(0xFFE5566A) else Color(0xFFFF6B7D),
    tiles = tiles,
)

private fun spec(
    dark: Boolean, palette: MochiPalette,
    bg: Color, surface: Color, text: Color, outline: Color, variant: Color, onPrimary: Color,
): ThemeSpec {
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.ring, onPrimary = onPrimary, background = bg, surface = surface,
            onBackground = text, onSurface = text, outline = outline, outlineVariant = variant,
        )
    } else {
        lightColorScheme(
            primary = palette.ring, onPrimary = onPrimary, background = bg, surface = surface,
            onBackground = text, onSurface = text, outline = outline, outlineVariant = variant,
        )
    }
    return ThemeSpec(palette, scheme)
}

private val NamedSpecs: Map<AppTheme, ThemeSpec> = mapOf(
    AppTheme.MIST to spec(
        false,
        pal(
            false, Color(0xFF949AB1), Color(0xFF7C7E9D), Color.White, Color.White,
            Color(0xFF7C7E9D), Color(0xFFE2D4E0), Color(0xFF4C5372),
            Color(0xFF949AB1), Color(0xFF7C7E9D), Color.White,
            listOf(Color(0xFF949AB1), Color(0xFF7C7E9D), Color(0xFFB79FC2), Color(0xFF4C5372), Color(0xFFA9A3C7), Color(0xFF8C93B8), Color(0xFFC4B1CE)),
        ),
        Color(0xFFFFFDF6), Color.White, Color(0xFF4C5372), Color(0xFF949AB1), Color(0xFFE2D4E0), Color.White,
    ),
    AppTheme.NIGHT_SKY to spec(
        true,
        pal(
            true, Color(0xFF254A7A), Color(0xFF142B52), Color(0xFFF8F6EE), Color(0xFF142B52),
            Color(0xFFD4B06A), Color(0xFF1E3A66), Color(0xFFF0D79A),
            Color(0xFFD4B06A), Color(0xFFB8923F), Color(0xFF0A1026),
            listOf(Color(0xFFD4B06A), Color(0xFFE6C27A), Color(0xFF5D7EA8), Color(0xFF4A6FA5), Color(0xFF8FA8CC), Color(0xFFB8923F), Color(0xFF6C8CB8)),
        ),
        Color(0xFF0A1026), Color(0xFF142B52), Color(0xFFF8F6EE), Color(0xFF5D7EA8), Color(0xFF1E3A66), Color(0xFF0A1026),
    ),
    AppTheme.DUSK to spec(
        true,
        pal(
            true, Color(0xFF424769), Color(0xFF2D3250), Color.White, Color(0xFF2D3250),
            Color(0xFFF9B17A), Color(0xFF424769), Color(0xFFF9B17A),
            Color(0xFFF9B17A), Color(0xFFE89A60), Color(0xFF2D3250),
            listOf(Color(0xFFF9B17A), Color(0xFF676F9D), Color(0xFF8A90C0), Color(0xFFE89A60), Color(0xFF5A6190), Color(0xFFA3A8D6), Color(0xFFFFC49B)),
        ),
        Color(0xFF161E33), Color(0xFF2D3250), Color.White, Color(0xFF8087B8), Color(0xFF424769), Color(0xFF2D3250),
    ),
    AppTheme.EARTH to spec(
        false,
        pal(
            false, Color(0xFFB88B6F), Color(0xFF8B6F4F), Color.White, Color(0xFFFBF7F0),
            Color(0xFF8B6F4F), Color(0xFFEADBC8), Color(0xFF8B6F4F),
            Color(0xFFB88B6F), Color(0xFF8B6F4F), Color.White,
            listOf(Color(0xFFB88B6F), Color(0xFFA8B5A0), Color(0xFFCFBFA9), Color(0xFF8B6F4F), Color(0xFFC9A88C), Color(0xFF94A58A), Color(0xFFD9A98F)),
        ),
        Color(0xFFF6EFE4), Color(0xFFFBF7F0), Color(0xFF5A4636), Color(0xFFB09A86), Color(0xFFE6DACB), Color.White,
    ),
    AppTheme.PLUM to spec(
        false,
        pal(
            false, Color(0xFF7A5483), Color(0xFF4B2E52), Color.White, Color.White,
            Color(0xFF4B2E52), Color(0xFFE7DCE6), Color(0xFF4B2E52),
            Color(0xFFA78CAB), Color(0xFF8A6E90), Color.White,
            listOf(Color(0xFF4B2E52), Color(0xFFA78CAB), Color(0xFFE8A98A), Color(0xFF7A5483), Color(0xFFC9B1CE), Color(0xFFF0B89A), Color(0xFF8D6A95)),
        ),
        Color(0xFFFAF6F6), Color.White, Color(0xFF2E1B33), Color(0xFFA78CAB), Color(0xFFE7DCE6), Color.White,
    ),
    AppTheme.OLIVE to spec(
        true,
        pal(
            true, Color(0xFF4A5A4C), Color(0xFF2F3A30), Color(0xFFE8F0E4), Color(0xFF313932),
            Color(0xFFA6D3A0), Color(0xFF3F4A40), Color(0xFFA6D3A0),
            Color(0xFF6F9473), Color(0xFF5C7F60), Color(0xFFE8F0E4),
            listOf(Color(0xFF6F9473), Color(0xFF8DB59A), Color(0xFF5C7F60), Color(0xFFB5C99A), Color(0xFF7BA89B), Color(0xFF9CC49A), Color(0xFF4F7A6A)),
        ),
        Color(0xFF232925), Color(0xFF313932), Color(0xFFE6ECE3), Color(0xFF7F8E80), Color(0xFF3D463E), Color(0xFF1E2A20),
    ),
    AppTheme.SAGE to spec(
        false,
        pal(
            false, Color(0xFF7F9582), Color(0xFF6B7F6E), Color.White, Color(0xFFF9F6F1),
            Color(0xFF6B7F6E), Color(0xFFD9E1D9), Color(0xFF6B7F6E),
            Color(0xFFA7B8A7), Color(0xFF6B7F6E), Color.White,
            listOf(Color(0xFF6B7F6E), Color(0xFFA7B8A7), Color(0xFFB9A99A), Color(0xFF8FA692), Color(0xFFB5C4B5), Color(0xFF7C9A92), Color(0xFFC9BDAF)),
        ),
        Color(0xFFF4EFE8), Color(0xFFF9F6F1), Color(0xFF1F2A22), Color(0xFF9AA89B), Color(0xFFE0E5DD), Color.White,
    ),
    AppTheme.POP to spec(
        false,
        pal(
            false, Color(0xFFFFE59A), Color(0xFFFFB5C1), Color(0xFF111111), Color.White,
            Color(0xFF2B2B2B), Color(0xFFFFE59A), Color(0xFF2B2B2B),
            Color(0xFFF5CF5F), Color(0xFFE6BC45), Color(0xFF111111),
            listOf(Color(0xFFF5CF5F), Color(0xFFF59BB0), Color(0xFF8FCDB5), Color(0xFF86BDF0), Color(0xFFF2B46E), Color(0xFF9AA0E0), Color(0xFF7FCFC8)),
        ),
        Color(0xFFF7F3EF), Color.White, Color(0xFF111111), Color(0xFF8A8580), Color(0xFFE8E1D8), Color.White,
    ),
    AppTheme.MONO to spec(
        false,
        pal(
            false, Color(0xFF777777), Color(0xFF333333), Color(0xFFF6F4EE), Color(0xFFFAF8F3),
            Color(0xFF333333), Color(0xFFE6E1D7), Color(0xFF333333),
            Color(0xFF8C867B), Color(0xFF6F6A60), Color(0xFFF6F4EE),
            listOf(Color(0xFF333333), Color(0xFF777777), Color(0xFFA39D91), Color(0xFF555555), Color(0xFF8C867B), Color(0xFF9A9A9A), Color(0xFF6B655B)),
        ),
        Color(0xFFF6F4EE), Color(0xFFFAF8F3), Color(0xFF111111), Color(0xFF777777), Color(0xFFE6E1D7), Color(0xFFF6F4EE),
    ),
)

/** Colors for a theme; also used to draw the small previews on the Theme page. */
fun resolveSpec(theme: AppTheme, dark: Boolean, accent: Accent): ThemeSpec {
    NamedSpecs[theme]?.let { return it }
    val palette = if (dark) {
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
    val scheme = (if (dark) DarkScheme else LightScheme).copy(primary = palette.ring)
    return ThemeSpec(palette, scheme)
}

/** A theme made from five colors (ARGB ints). Used for custom themes and edited built-in ones. */
@Immutable
data class ThemeDef(
    val id: String,
    val name: String,
    val header: Int,
    val bg: Int,
    val card: Int,
    val accent: Int,
    val text: Int,
)

fun ThemeDef.isDark(): Boolean = Color(bg).luminance() < 0.5f

private fun onColor(c: Color): Color = if (c.luminance() > 0.5f) Color(0xFF111111) else Color.White

/** Builds every color the app needs from the five main ones. */
fun ThemeDef.toSpec(): ThemeSpec {
    val dark = isDark()
    val hs = Color(header)
    val b = Color(bg)
    val cd = Color(card)
    val ac = Color(accent)
    val tx = Color(text)
    val he = lerp(hs, Color.Black, 0.18f)
    val palette = pal(
        dark, hs, he, onColor(lerp(hs, he, 0.5f)), cd,
        ac, lerp(b, ac, 0.25f), ac,
        ac, lerp(ac, Color.Black, 0.2f), onColor(ac),
        listOf(
            ac, hs, lerp(ac, hs, 0.5f), lerp(ac, tx, 0.25f),
            lerp(hs, tx, 0.25f), lerp(ac, b, 0.35f), lerp(hs, b, 0.35f),
        ),
    )
    return spec(dark, palette, b, cd, tx, lerp(tx, b, 0.5f), lerp(b, tx, 0.12f), onColor(ac))
}

fun ThemeSpec.toDef(id: String, name: String) = ThemeDef(
    id, name,
    palette.headerStart.toArgb(), scheme.background.toArgb(), palette.card.toArgb(),
    palette.accent.toArgb(), scheme.onBackground.toArgb(),
)

val LocalMochi = staticCompositionLocalOf { LightPalette }

@Composable
fun MochiManagerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: Accent = Accent.LAVENDER,
    theme: AppTheme = AppTheme.MOCHI,
    custom: ThemeDef? = null,
    content: @Composable () -> Unit,
) {
    val spec = custom?.toSpec() ?: resolveSpec(theme, darkTheme, accent)
    CompositionLocalProvider(LocalMochi provides spec.palette) {
        MaterialTheme(
            colorScheme = spec.scheme,
            content = content,
        )
    }
}
