package dev.oneos.launcher.ui.theme

import androidx.compose.ui.unit.dp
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
    /** Plain text actions such as "Not this" and the links at the top of Type. Muted unless a theme marks them with colour. */
    val action: Color = muted,
    /** Numerals that are filled in, which is the clock. The same as `ink` unless a theme prints its figures in another ink. */
    val figure: Color = ink,
    /** Flat fills with their own text colour, for themes built from blocks of colour. Empty in the others. */
    val slabs: List<Slab> = emptyList(),
) {
    /**
     * A small caption that is not itself an action, such as "Enter opens". It takes the accent,
     * except in a theme that already spends the accent on text actions, where it stays muted so
     * colour keeps meaning "tap here".
     */
    val caption: Color get() = if (action == accent) muted else accent
}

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
    /**
     * TH-9: how far a button or a card stands off the ground, drawn as a soft shadow. Zero in a theme
     * that has no shadows (a terminal, paper), where a heavier outline in ink says "press me" instead.
     */
    val lift: Dp = 0.dp,
    /** TH-13: how this theme draws its icons. */
    val icon: IconStyle = IconStyle(),
)

/** [weight] is the line's thickness on the 24 unit grid, and [round] whether its ends and corners are. */
@Immutable
data class IconStyle(val weight: Float = 2f, val round: Boolean = true)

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

enum class RestLayout { Stacked, CentredCard, Panel, Page, Slabs, Coupon, Plain, Schematic }
enum class FavouritesLayout { StaggeredFaces, FaceGrid, NumberedList, Tiles, SlabTiles, Stubs, Avatars, Ports }
enum class GestureHint { Line, Compass, Grid, RuledLine, Tiles, Stubs, Coordinates }

val LocalOneTheme = staticCompositionLocalOf<OneTheme> { error("No OneTheme provided") }

/**
 * The theme for a name. Only Serif changes with the time of day, unless a tone is locked (TH-4). [phone] is the wallpaper's
 * colours for TH-14 ([phoneColours]).
 */
fun themeFor(name: ThemeName, toneLock: ToneLock, now: LocalDateTime, phone: OneColors? = null): OneTheme = when (name) {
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
    ThemeName.Ticket -> ticket
    ThemeName.Plain -> plain
    ThemeName.Garden -> garden
    ThemeName.Clear -> clear
    ThemeName.Bloom -> bloom
    ThemeName.Colours -> colours(phone)
    ThemeName.Schematic -> schematic
    ThemeName.Slate -> slate
    ThemeName.Signal -> signal
}
