package dev.oneos.launcher.ui

import android.widget.Toast
import dev.oneos.launcher.domain.Person
import androidx.compose.ui.res.stringResource
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.Sim
import dev.oneos.launcher.domain.Sims

/** P-15: the SIMs in use. Empty on a phone with one SIM, so nothing about SIMs is shown there. */
val LocalSims = staticCompositionLocalOf { Sims() }

/** "SIM 1". */
fun Sim.short(context: Context): String = context.getString(R.string.sim_short, slot + 1)

/** "SIM 1 (the name the phone gives it)". */
fun Sim.long(context: Context): String =
    if (name.isBlank()) short(context) else context.getString(R.string.sim_long, slot + 1, name)

/** [text], with the SIM added after it when there is one to name: "Call Asha · SIM 1". */
fun withSim(context: Context, text: String, sim: Sim?): String =
    if (sim == null) text else context.getString(R.string.with_sim, text, sim.short(context))

/**
 * The label of a control that calls [who]. On a phone with two SIMs in use it also says which SIM
 * the call goes out on, when Android has a default. When Android asks each time, it will ask.
 */
@Composable
fun callLabel(who: String, person: Person? = null): String {
    return withSim(LocalContext.current, stringResource(R.string.call_person, who), LocalSims.current.forCallsTo(person))
}

/** Says so when a call was not placed: no permission, or the SIM its button named could not be used. */
fun toldIfNot(context: Context, placed: Boolean) {
    if (!placed) Toast.makeText(context, R.string.call_not_placed, Toast.LENGTH_LONG).show()
}
