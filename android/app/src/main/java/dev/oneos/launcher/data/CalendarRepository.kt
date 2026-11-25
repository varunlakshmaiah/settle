package dev.oneos.launcher.data

import dev.oneos.launcher.domain.Meetings
import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import dev.oneos.launcher.domain.CalendarEvent
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

interface CalendarRepository {
    /** Events from the start of today to the end of the seventh day, by start time. Empty until the calendar may be read. */
    val upcoming: Flow<List<CalendarEvent>>
}

/** Read only (5.9). Event titles and times are handed on in memory and never logged or stored (rule 3). */
class AndroidCalendarRepository(private val context: Context, front: Front) : CalendarRepository {

    // Read again each time the launcher comes to the front, so "today" is right after midnight
    // and a new grant is noticed, and whenever a calendar changes while it is there.
    @OptIn(ExperimentalCoroutinesApi::class)
    override val upcoming: Flow<List<CalendarEvent>> = front.share(front.resumes.flatMapLatest {
        val granted = context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        if (!granted) flowOf(emptyList()) else callbackFlow {
            val observer = object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) { trySend(Unit) }
            }
            context.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
            send(Unit)
            awaitClose { context.contentResolver.unregisterContentObserver(observer) }
        }.conflate().map {
            front.awaitVisible()
            // A calendar store that refuses the query must not take the home screen down (N-6).
            try { query() } catch (e: RuntimeException) { emptyList() }
        }
    }.flowOn(Dispatchers.IO))

    private fun query(): List<CalendarEvent> {
        val zone = ZoneId.systemDefault()
        // A day's margin on the early side, because all-day events start at midnight UTC, not local.
        val from = LocalDate.now(zone).minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = LocalDate.now(zone).plusDays(8).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = Instances.CONTENT_URI.buildUpon().let {
            ContentUris.appendId(it, from)
            ContentUris.appendId(it, to)
            it.build()
        }
        val events = mutableListOf<CalendarEvent>()
        context.contentResolver.query(
            uri,
            arrayOf(
                Instances.EVENT_ID, Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY,
                Instances.EVENT_LOCATION, Instances.DESCRIPTION,
            ),
            "${Instances.VISIBLE} = 1 AND (${Instances.STATUS} IS NULL OR ${Instances.STATUS} != ${Instances.STATUS_CANCELED})" +
                " AND (${Instances.SELF_ATTENDEE_STATUS} IS NULL OR ${Instances.SELF_ATTENDEE_STATUS} != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED})",
            null, "${Instances.BEGIN} ASC",
        )?.use { c ->
            while (c.moveToNext()) {
                val place = c.getString(5).orEmpty()
                events += CalendarEvent(
                    c.getLong(0), c.getString(1).orEmpty(), c.getLong(2), c.getLong(3), c.getInt(4) != 0,
                    // Only the link is kept of the notes.
                    link = Meetings.link(place, c.getString(6)),
                    place = place.takeUnless { "://" in it }.orEmpty(),
                )
            }
        }
        return events
    }
}
