package dev.oneos.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.data.ToneLock
import java.time.LocalDateTime

/** Everything about how the launcher looks (TH-2). Screens read this and nothing else for appearance. */
@Immutable
data class OneTheme(
    val name: ThemeName,
    val colors: OneColors,
    val type: OneType,
    val shape: OneShape,
    val variants: OneVariants,
) {
    companion object {
        val current: OneTheme
            @Composable @ReadOnlyComposable get() = LocalOneTheme.current
    }
}

/** Colour roles, as defined in docs/DESIGN.md. */
@Immutable
data class OneColors(
    val ground: Color,
    val surface: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val attention: Color,
    /** Flat fills with their own text colour, for themes built from blocks of colour. Empty in the others. */
    val slabs: List<Slab> = emptyList(),
)

@Immutable
data class Slab(val fill: Color, val text: Color)

@Immutable
data class OneType(
    val clock: TextStyle,
    val title: TextStyle,
    val name: TextStyle,
    val headline: TextStyle,
    val item: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
)

@Immutable
data class OneShape(
    val control: Shape,
    val container: Shape,
    val field: Shape,
    val bubbleSent: Shape,
    val bubbleReceived: Shape,
    val iconTile: Shape,
    val face: Shape,
    val rule: Dp,
    val screenPadding: Dp,
    val containerStyle: ContainerStyle,
    val attention: AttentionStyle,
    val emphasis: Emphasis,
)

/** How the one thing that matters most on a screen stands out, such as the top result in Type. */
enum class Emphasis { LargeType, Inverted, AccentFill }

enum class ContainerStyle { Bare, Bordered, Filled }

/** How a theme marks something unanswered. A style, not only a colour, because Ink marks by inversion. */
enum class AttentionStyle { Dot, Ring, Square, Inverted }

/** The three components a theme may lay out its own way, one entry per theme. */
@Immutable
data class OneVariants(
    val rest: RestLayout,
    val favourites: FavouritesLayout,
    val gestureHint: GestureHint,
)

enum class RestLayout { Stacked, CentredCard, Panel, Page, Slabs }
enum class FavouritesLayout { StaggeredFaces, FaceGrid, NumberedList, Tiles, SlabTiles }
enum class GestureHint { Line, Compass, Grid, RuledLine, Tiles }

val LocalOneTheme = staticCompositionLocalOf<OneTheme> { error("No OneTheme provided") }

/** The theme for a name. Only Serif changes with the time of day, unless a tone is locked (TH-4). */
fun themeFor(name: ThemeName, toneLock: ToneLock, now: LocalDateTime): OneTheme = when (name) {
    ThemeName.Serif -> serif(
        when (toneLock) {
            ToneLock.FollowTime -> SerifTone.at(now.hour)
            ToneLock.Dawn -> SerifTone.Dawn
            ToneLock.Day -> SerifTone.Day
            ToneLock.Dusk -> SerifTone.Dusk
            ToneLock.Night -> SerifTone.Night
        },
    )
    ThemeName.Classic -> classic
    ThemeName.Mono -> mono
    ThemeName.Ink -> ink
    ThemeName.Blocks -> blocks
}
