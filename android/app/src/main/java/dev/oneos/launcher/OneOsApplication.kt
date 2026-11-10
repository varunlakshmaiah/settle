package dev.oneos.launcher

import android.app.Application
import dev.oneos.launcher.data.AndroidAppsRepository
import dev.oneos.launcher.data.AndroidCallLogRepository
import dev.oneos.launcher.data.AndroidContactsRepository
import dev.oneos.launcher.data.AndroidSmsRepository
import dev.oneos.launcher.data.AppsRepository
import dev.oneos.launcher.data.CallLogRepository
import dev.oneos.launcher.data.ContactsRepository
import dev.oneos.launcher.data.SmsRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** Holds the one instance of each repository. */
class OneOsApplication : Application() {

    /** Ticks each time the launcher comes to the front, so repositories notice a permission change. */
    val resumes = MutableStateFlow(0)

    val apps: AppsRepository by lazy { AndroidAppsRepository(this) }
    val contacts: ContactsRepository by lazy { AndroidContactsRepository(this, resumes) }
    val callLog: CallLogRepository by lazy { AndroidCallLogRepository(this, resumes) }
    val sms: SmsRepository by lazy { AndroidSmsRepository(this, resumes) }
}
