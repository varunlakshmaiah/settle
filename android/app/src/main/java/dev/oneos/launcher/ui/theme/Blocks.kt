package dev.oneos.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.oneos.launcher.R
import dev.oneos.launcher.data.ThemeName

// Bricolage Grotesque is under the SIL Open Font License 1.1 (TH-6). Its licence text is in assets/licenses.
private val Bricolage = FontFamily(
    Font(R.font.bricolage_grotesque, FontWeight.W400),
    Font(R.font.bricolage_grotesque, FontWeight.W600),
    Font(R.font.bricolage_grotesque, FontWeight.W700),
)

private fun text(weight: FontWeight, size: Int, lineHeight: Float = 1.3f) =
    TextStyle(fontFamily = Bricolage, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.em)

private val Sun = Slab(Color(0xFFFFD23F), Color(0xFF1F1700))
private val Coral = Slab(Color(0xFFFF7A66), Color(0xFF2B0A05))
private val Mint = Slab(Color(0xFF86E3B5), Color(0xFF06281A))
private val Lilac = Slab(Color(0xFFB9A7FF), Color(0xFF1A1040))

/** Deep navy with large rounded slabs of flat colour. A slab's colour means nothing by itself. */
val blocks = OneTheme(
    name = ThemeName.Blocks,
    colors = OneColors(
        ground = Color(0xFF12162B), surface = Color(0xFF1E2445), line = Color(0xFF2B3260),
        ink = Color(0xFFFFFFFF), muted = Color(0xFFB4B9D6),
        accent = Sun.fill, onAccent = Sun.text, attention = Sun.fill,
        slabs = listOf(Coral, Lilac, Mint, Sun),
    ),
    type = OneType(
        clock = text(FontWeight.W700, 116, 0.95f).copy(letterSpacing = (-0.034).em),
        title = text(FontWeight.W700, 52, 1f),
        name = text(FontWeight.W700, 40, 1.05f),
        headline = text(FontWeight.W700, 32, 1.08f),
        item = text(FontWeight.W600, 20),
        body = text(FontWeight.W400, 17, 1.4f),
        label = text(FontWeight.W600, 14),
        button = text(FontWeight.W600, 16),
    ),
    shape = OneShape(
        control = RoundedCornerShape(percent = 50),
        container = RoundedCornerShape(36.dp),
        field = RoundedCornerShape(30.dp),
        bubbleSent = RoundedCornerShape(24.dp),
        bubbleReceived = RoundedCornerShape(24.dp),
        iconTile = RoundedCornerShape(12.dp),
        face = RoundedCornerShape(36.dp),
        // No lines in this theme. Sections are separated by space.
        rule = 0.dp,
        screenPadding = 16.dp,
        containerStyle = ContainerStyle.Filled,
        attention = AttentionStyle.Dot,
        emphasis = Emphasis.AccentFill,
        lift = 6.dp,
        icon = IconStyle(2.5f),
    ),
    variants = OneVariants(
        rest = RestLayout.Slabs,
        favourites = FavouritesLayout.SlabTiles,
        gestureHint = GestureHint.Tiles,
    ),
)
