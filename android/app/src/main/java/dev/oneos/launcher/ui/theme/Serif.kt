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

enum class SerifTone {
    Dawn, Day, Dusk, Night;

    companion object {
        /** Fixed hours, not sunrise, so no location is needed (open decision 9). */
        fun at(hour: Int): SerifTone = when (hour) {
            in 5..7 -> Dawn
            in 8..16 -> Day
            in 17..19 -> Dusk
            else -> Night
        }
    }
}

// Both families are under the SIL Open Font License 1.1, which allows bundling (TH-6).
// The licence texts ship in assets/licenses.
private val InstrumentSerif = FontFamily(Font(R.font.instrument_serif_regular))
private val DmSans = FontFamily(
    Font(R.font.dm_sans, FontWeight.W400),
    Font(R.font.dm_sans, FontWeight.W500),
    Font(R.font.dm_sans, FontWeight.W600),
)

private fun colors(tone: SerifTone): OneColors = when (tone) {
    SerifTone.Dawn -> OneColors(
        ground = Color(0xFFE6ECF2), surface = Color(0xFFD8E0E9), line = Color(0xFFC3CDD9),
        ink = Color(0xFF16202B), muted = Color(0xFF536276),
        accent = Color(0xFFA63C0A), onAccent = Color(0xFFFFFFFF), attention = Color(0xFFA63C0A),
    )
    SerifTone.Day -> OneColors(
        ground = Color(0xFFEEF1EC), surface = Color(0xFFE1E6DE), line = Color(0xFFCCD3C9),
        ink = Color(0xFF17201B), muted = Color(0xFF586159),
        accent = Color(0xFF1F6B4A), onAccent = Color(0xFFFFFFFF), attention = Color(0xFF1F6B4A),
    )
    SerifTone.Dusk -> OneColors(
        ground = Color(0xFF261F33), surface = Color(0xFF332A43), line = Color(0xFF43395A),
        ink = Color(0xFFF5EEF4), muted = Color(0xFFB9ADC4),
        accent = Color(0xFFF4A77F), onAccent = Color(0xFF2A150B), attention = Color(0xFFF4A77F),
    )
    SerifTone.Night -> OneColors(
        ground = Color(0xFF0F1113), surface = Color(0xFF1B1E21), line = Color(0xFF2A2D31),
        ink = Color(0xFFF1EEE8), muted = Color(0xFFA09D96),
        accent = Color(0xFFE8C27A), onAccent = Color(0xFF1A1408), attention = Color(0xFFE8C27A),
    )
}

fun serif(tone: SerifTone) = OneTheme(
    name = ThemeName.Serif,
    colors = colors(tone),
    type = OneType(
        clock = TextStyle(
            fontFamily = InstrumentSerif, fontSize = 188.sp, lineHeight = 0.84.em, letterSpacing = (-0.027).em,
        ),
        title = TextStyle(fontFamily = InstrumentSerif, fontSize = 60.sp, lineHeight = 1.05.em),
        name = TextStyle(fontFamily = InstrumentSerif, fontSize = 46.sp, lineHeight = 1.05.em),
        headline = TextStyle(fontFamily = InstrumentSerif, fontSize = 34.sp, lineHeight = 1.14.em),
        item = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.W400, fontSize = 20.sp),
        body = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.W400, fontSize = 16.sp),
        label = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.W400, fontSize = 13.sp),
        button = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.W600, fontSize = 15.sp),
    ),
    shape = OneShape(
        control = RoundedCornerShape(percent = 50),
        container = RoundedCornerShape(22.dp),
        field = RoundedCornerShape(26.dp),
        // Radius 22 with the corner nearest the sender at 6.
        bubbleSent = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp),
        bubbleReceived = RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp),
        iconTile = RoundedCornerShape(10.dp),
        face = RoundedCornerShape(percent = 50),
        rule = 1.dp,
        screenPadding = 28.dp,
        containerStyle = ContainerStyle.Bare,
        attention = AttentionStyle.Dot,
        emphasis = Emphasis.LargeType,
        lift = 3.dp,
        icon = IconStyle(1.6f),
    ),
    variants = OneVariants(
        rest = RestLayout.Stacked,
        favourites = FavouritesLayout.StaggeredFaces,
        gestureHint = GestureHint.Line,
    ),
)
