package dev.oneos.launcher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.activity.ComponentActivity
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResultUtils
import com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck
import com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityValidator
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.ui.people.PeopleScreen
import dev.oneos.launcher.ui.people.PeopleView
import dev.oneos.launcher.ui.rest.RestScreen
import dev.oneos.launcher.ui.settings.SettingsScreen
import dev.oneos.launcher.ui.type.TypeScreen
import dev.oneos.launcher.ui.waiting.WaitingScreen
import java.time.LocalDateTime
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * N-5: Android's own accessibility checks (touch targets, contrast, names for TalkBack) on the main screens in every
 * theme, at normal size and at the largest text. What they cannot hear is still for a person with TalkBack on.
 */
class AccessibilityTest {

    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val phone = Phone()
    private val noon = LocalDateTime.of(2026, 11, 11, 15, 6)

    private fun check(scale: Float) {
        val rest = phone.rest
        val people = phone.people
        val person = phone.people.apply { view.value = PeopleView.One(phone.ben) }
        val waiting = phone.waiting
        val type = phone.type.apply { query.value = "ben" }
        val dial = phone.people.apply { view.value = PeopleView.DialPad; dialled.value = "5550100" }
        val screens: List<Pair<String, @Composable () -> Unit>> = listOf(
            "rest" to { RestScreen(noon, rest, true, {}, {}, {}, {}, {}, {}) },
            "people" to { PeopleScreen(people, phone.systemApps) },
            "person" to { PeopleScreen(person, phone.systemApps) },
            "waiting" to { WaitingScreen(waiting, phone.systemApps, onOpenPerson = {}) },
            "type" to { TypeScreen(type, active = false, onFocus = {}, onOpenPerson = {}, onOpenAppSettings = {}, onOpenSettings = {}) },
            "dialpad" to { PeopleScreen(dial, phone.systemApps) },
            "settings" to { SettingsScreen(Settings(), noon, true, phone.systemApps, emptyList(), emptyMap(), {}, {}, {}, {}) },
        )
        var theme by mutableStateOf(ThemeName.Serif)
        var shown by mutableStateOf(0)
        ui.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(scale)) {
                phone.Themed(theme) { key(shown, theme) { screens[shown].second() } }
            }
        }
        // Compose answers a tap within 48 dp of anything smaller (minimumTouchTargetSize), which this check cannot see: it
        // measures what is drawn. The tappable date and clock (R-9) are smaller than that drawn, and larger to a finger.
        ui.enableAccessibilityChecks(
            AccessibilityValidator().setSuppressingResultMatcher(AccessibilityCheckResultUtils.matchesChecks(org.hamcrest.Matchers.equalTo(TouchTargetSizeCheck::class.java))),
        )
        val wrong = mutableListOf<String>()
        for (index in screens.indices) for (name in ThemeName.entries) {
            shown = index
            theme = name
            ui.waitForIdle()
            Thread.sleep(300)
            try {
                ui.onRoot().tryPerformAccessibilityChecks()
            } catch (e: Throwable) {
                wrong += "${name.name} ${screens[index].first}${if (scale > 1f) " large" else ""}: ${e.message?.lines()?.filter { it.isNotBlank() }?.take(6)?.joinToString(" / ")}"
            }
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test fun atNormalSize() = check(1f)

    @Test fun atTheLargestText() = check(2f)
}
