package dev.oneos.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/** Everything about how the launcher looks (TH-2). Screens read this and nothing else for appearance. */
@Immutable
data class OneTheme(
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
)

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
    val rule: Dp,
    val screenPadding: Dp,
    val containerStyle: ContainerStyle,
    val attention: AttentionStyle,
)

enum class ContainerStyle { Bare, Bordered, Filled }

/** How a theme marks something unanswered. A style, not only a colour, because Ink marks by inversion. */
enum class AttentionStyle { Dot, Ring, Square, Inverted }

/** The three components a theme may lay out its own way. M5 adds one entry per theme. */
@Immutable
data class OneVariants(
    val rest: RestLayout,
    val favourites: FavouritesLayout,
    val gestureHint: GestureHint,
)

enum class RestLayout { Stacked }
enum class FavouritesLayout { StaggeredFaces }
enum class GestureHint { Line }

val LocalOneTheme = staticCompositionLocalOf<OneTheme> { error("No OneTheme provided") }
