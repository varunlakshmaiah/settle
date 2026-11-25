package dev.oneos.launcher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.oneos.launcher.R
import dev.oneos.launcher.data.ThemeName

// JetBrains Mono is under the SIL Open Font License 1.1 (TH-6). Its licence text is in assets/licenses.
private val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.W200),
    Font(R.font.jetbrains_mono, FontWeight.W400),
    Font(R.font.jetbrains_mono, FontWeight.W500),
)

private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.3f) =
    TextStyle(fontFamily = JetBrainsMono, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

/** Pure black, monospace, square. Containers are outlined, not filled, so surface is the ground. */
val mono = OneTheme(
    name = ThemeName.Mono,
    colors = OneColors(
        ground = Color(0xFF000000), surface = Color(0xFF000000), line = Color(0xFF2B2B2B),
        ink = Color(0xFFF2F2F2), muted = Color(0xFF9A9A9A),
        accent = Color(0xFFF2F2F2), onAccent = Color(0xFF000000), attention = Color(0xFFFF5A36),
    ),
    type = OneType(
        clock = text(FontWeight.W200, 112, 1f).copy(letterSpacing = (-0.036).em),
        title = text(FontWeight.W200, 44, 1.1f),
        name = text(FontWeight.W200, 32, 1.15f),
        headline = text(FontWeight.W400, 18, 1.45f),
        item = text(FontWeight.W400, 20),
        body = text(FontWeight.W400, 16, 1.45f),
        label = text(FontWeight.W400, 12),
        button = text(FontWeight.W500, 14),
    ),
    shape = OneShape(
        control = RectangleShape,
        container = RectangleShape,
        field = RectangleShape,
        bubbleSent = RectangleShape,
        bubbleReceived = RectangleShape,
        iconTile = RectangleShape,
        face = RectangleShape,
        rule = 1.dp,
        screenPadding = 28.dp,
        containerStyle = ContainerStyle.Bordered,
        attention = AttentionStyle.Square,
        emphasis = Emphasis.Inverted,
        icon = IconStyle(1.5f, round = false),
    ),
    variants = OneVariants(
        rest = RestLayout.Panel,
        favourites = FavouritesLayout.NumberedList,
        gestureHint = GestureHint.Grid,
    ),
)
