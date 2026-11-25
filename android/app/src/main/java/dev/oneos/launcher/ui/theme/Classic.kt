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

// Space Grotesk and Inter are under the SIL Open Font License 1.1 (TH-6). Licence texts are in assets/licenses.
private val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk, FontWeight.W500),
    Font(R.font.space_grotesk, FontWeight.W600),
)
private val Inter = FontFamily(
    Font(R.font.inter, FontWeight.W400),
    Font(R.font.inter, FontWeight.W500),
    Font(R.font.inter, FontWeight.W600),
)

/** Near-black with bordered cards and a lime accent. */
val classic = OneTheme(
    name = ThemeName.Classic,
    colors = OneColors(
        ground = Color(0xFF0E0F11), surface = Color(0xFF17191C), line = Color(0xFF2A2E33),
        ink = Color(0xFFECEDEE), muted = Color(0xFFA1A6AD),
        accent = Color(0xFFB8F25A), onAccent = Color(0xFF0E0F11), attention = Color(0xFFB8F25A),
    ),
    type = OneType(
        clock = TextStyle(
            fontFamily = SpaceGrotesk, fontWeight = FontWeight.W500, fontSize = 96.sp, lineHeight = 1.em,
            letterSpacing = (-0.031).em,
        ),
        title = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.W600, fontSize = 32.sp, lineHeight = 1.1.em),
        name = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.W500, fontSize = 28.sp, lineHeight = 1.15.em),
        headline = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.W500, fontSize = 20.sp, lineHeight = 1.3.em),
        item = TextStyle(fontFamily = Inter, fontWeight = FontWeight.W400, fontSize = 18.sp),
        body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.W400, fontSize = 16.sp),
        label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.W400, fontSize = 13.sp),
        button = TextStyle(fontFamily = Inter, fontWeight = FontWeight.W600, fontSize = 15.sp),
    ),
    shape = OneShape(
        control = RoundedCornerShape(12.dp),
        container = RoundedCornerShape(16.dp),
        field = RoundedCornerShape(12.dp),
        bubbleSent = RoundedCornerShape(16.dp),
        bubbleReceived = RoundedCornerShape(16.dp),
        iconTile = RoundedCornerShape(10.dp),
        face = RoundedCornerShape(percent = 50),
        rule = 1.dp,
        screenPadding = 24.dp,
        containerStyle = ContainerStyle.Bordered,
        attention = AttentionStyle.Ring,
        emphasis = Emphasis.LargeType,
        lift = 4.dp,
        icon = IconStyle(1.8f),
    ),
    variants = OneVariants(
        rest = RestLayout.CentredCard,
        favourites = FavouritesLayout.FaceGrid,
        gestureHint = GestureHint.Compass,
    ),
)
