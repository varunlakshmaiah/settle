package dev.oneos.launcher.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import dev.oneos.launcher.domain.Sim
import dev.oneos.launcher.domain.Sims
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

interface SimRepository {
    /** The SIMs in use and Android's defaults. No SIMs until the phone's SIM state may be read. */
    val sims: Flow<Sims>
}

/**
 * P-15. Reads each SIM's slot and name, and which one Android uses for calls and for texts. It
 * never reads a SIM's own phone number. Read again each time the launcher comes to the front,
 * which is when a SIM, a default or the permission can have changed.
 */
class AndroidSimRepository(private val context: Context, front: Front) : SimRepository {

    override val sims: Flow<Sims> = front.resumes.map { read() }.distinctUntilChanged().flowOn(Dispatchers.IO)

    private fun read(): Sims {
        val telephony = context.getSystemService(TelephonyManager::class.java)
        val slots = when {
            telephony == null -> 1
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> telephony.activeModemCount
            else -> @Suppress("DEPRECATION") telephony.phoneCount
        }
        val none = Sims(twoSlots = slots > 1)
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return none
        return try {
            val all = context.getSystemService(SubscriptionManager::class.java)?.activeSubscriptionInfoList.orEmpty()
                .map { Sim(it.subscriptionId, it.simSlotIndex, it.displayName?.toString().orEmpty()) }
                .sortedBy { it.slot }
            none.copy(
                all = all,
                callsOn = SubscriptionManager.getDefaultVoiceSubscriptionId(),
                textsOn = SubscriptionManager.getDefaultSmsSubscriptionId(),
            )
        } catch (e: SecurityException) {
            none
        } catch (e: UnsupportedOperationException) {
            none // a device with no telephony
        }
    }
}
