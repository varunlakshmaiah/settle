package dev.oneos.launcher.ui

import dev.oneos.launcher.domain.daysText
import dev.oneos.launcher.domain.durationText
import dev.oneos.launcher.domain.Days
import dev.oneos.launcher.domain.Length
import android.content.res.Resources
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.SpokenWords

/** Lengths and days in the language Android gives Settle (N-10). */
fun Resources.spokenWords() = SpokenWords(
    hour = getString(R.string.word_hour),
    minute = getString(R.string.word_minute),
    second = getString(R.string.word_second),
    everyDay = getString(R.string.word_every_day),
    weekdays = getString(R.string.word_weekdays),
    weekends = getString(R.string.word_weekends),
    locale = configuration.locales[0],
)

/** What goes into a message, in words. */
fun Resources.said(arg: Any): Any = when (arg) {
    is Length -> durationText(arg.seconds, spokenWords())
    is Days -> daysText(arg.days, spokenWords())
    else -> arg
}
