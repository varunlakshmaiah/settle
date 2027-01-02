package dev.oneos.launcher

import dev.oneos.launcher.ui.personMenu
import dev.oneos.launcher.ui.HoldMenuCard
import dev.oneos.launcher.domain.Sims
import dev.oneos.launcher.domain.Sim
import dev.oneos.launcher.domain.SmsStatus
import dev.oneos.launcher.domain.Sms
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.ui.people.PeopleScreen
import dev.oneos.launcher.ui.people.PeopleView
import dev.oneos.launcher.ui.rest.RestScreen
import dev.oneos.launcher.ui.settings.SettingsScreen
import dev.oneos.launcher.ui.type.TypeScreen
import dev.oneos.launcher.ui.waiting.WaitingScreen
import java.io.File
import java.time.LocalDateTime
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * N-12: the main screens in ten themes, at normal and at the largest text, against stored pictures.
 * They hold for the emulator in CLAUDE.md. `./device-tests.sh emulator-5554 record` stores them anew,
 * after a change that is meant, and once a year, since old dates then show their year.
 */
class ScreensTest {

    @get:Rule val ui = createComposeRule()
    private val phone = Phone()
    private val noon = LocalDateTime.of(2026, 11, 11, 15, 6)
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val record = InstrumentationRegistry.getArguments().getString("record") == "true"

    private fun check(scale: Float) {
        val rest = phone.rest
        val people = phone.people
        val person = phone.people.apply { view.value = PeopleView.One(phone.ben) }
        val waiting = phone.waiting
        val type = phone.type.apply { query.value = "ben" }
        val dial = phone.people.apply { view.value = PeopleView.DialPad; dialled.value = "5550100" }
        phone.texts.value += Sms("AX-HDFCBK", 1_794_300_009_000L, "Your code is 482913", SmsStatus.Received, unread = true, row = "content://sms/3")
        val services = phone.people.apply { this.services.value = true }
        val menu = personMenu(
            InstrumentationRegistry.getInstrumentation().targetContext, phone.ben, onCall = {}, onText = {}, onEdit = {},
            onCallOn = { _, _ -> }, sims = Sims(listOf(Sim(1, 0, "Home"), Sim(2, 1, "Work")), callsOn = 1, textsOn = 1),
        )
        val screens: List<Pair<String, @Composable () -> Unit>> = listOf(
            "rest" to { RestScreen(noon, rest, true, {}, {}, {}, {}, {}, {}) },
            "people" to { PeopleScreen(people, phone.systemApps) },
            "person" to { PeopleScreen(person, phone.systemApps) },
            "waiting" to { WaitingScreen(waiting, phone.systemApps, onOpenPerson = {}) },
            "type" to { TypeScreen(type, active = false, onFocus = {}, onOpenPerson = {}, onOpenAppSettings = {}, onOpenSettings = {}) },
            "dialpad" to { PeopleScreen(dial, phone.systemApps) },
            "services" to { PeopleScreen(services, phone.systemApps) },
            "menu" to { HoldMenuCard(menu) {} },
            "settings" to { SettingsScreen(Settings(), noon, true, phone.systemApps, emptyList(), emptyMap(), {}, {}, {}, {}) },
        )
        var theme by mutableStateOf(ThemeName.Serif)
        var shown by mutableStateOf(0)
        ui.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(400.dp, 860.dp)) then DeviceConfigurationOverride.FontScale(scale)) {
                phone.Themed(theme) { key(shown, theme) { screens[shown].second() } }
            }
        }
        val wrong = mutableListOf<String>()
        for (index in screens.indices) for (name in ThemeName.entries) {
            shown = index
            theme = name
            ui.waitForIdle()
            val file = "${name.name}-${screens[index].first}${if (scale > 1f) "-large" else ""}.png"
            // What each screen reads arrives a moment after it is shown, and on a busy machine a longer one.
            var fault: String? = null
            for (look in 1..if (record) 1 else 12) {
                Thread.sleep(if (record) 700 else 120L * look)
                ui.waitForIdle()
                // PixelCopy waits only a second; on a busy emulator a capture can miss it, so try again.
                val picture = try { ui.onRoot().captureToImage().asAndroidBitmap() } catch (e: AssertionError) {
                    if (e.message?.contains("PixelCopy") != true) throw e
                    fault = "$file could not be captured"; continue
                }
                fault = compare(file, picture)
                if (fault == null) break
            }
            fault?.let { wrong += it }
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    /** What is wrong with [picture], or null. A quarter of the size shows any fault of layout and little else. */
    private fun compare(file: String, picture: Bitmap): String? {
        val small = Bitmap.createScaledBitmap(picture.copy(Bitmap.Config.ARGB_8888, false), picture.width / 4, picture.height / 4, true)
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "screens").apply { mkdirs() }
        File(folder, file).outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (record) return null
        val stored = try {
            instrumentation.context.assets.open("screens/$file").use(BitmapFactory::decodeStream)
        } catch (e: java.io.IOException) {
            return "$file is not stored"
        }
        if (stored.width != small.width || stored.height != small.height) return "$file is another size"
        var different = 0
        for (y in 0 until small.height) for (x in 0 until small.width) {
            val a = stored.getPixel(x, y)
            val b = small.getPixel(x, y)
            if (abs(Color.red(a) - Color.red(b)) + abs(Color.green(a) - Color.green(b)) + abs(Color.blue(a) - Color.blue(b)) > 90) different++
        }
        val share = different * 1000 / (small.width * small.height)
        return if (share > 3) "$file differs in $share of 1000 places" else null
    }

    @Test fun atNormalSize() = check(1f)

    @Test fun atTheLargestText() = check(2f)
}
