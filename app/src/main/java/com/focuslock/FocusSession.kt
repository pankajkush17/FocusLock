package com.focuslock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

object FocusSession {
    const val UNLOCK_MINUTES = 5
    private const val MINUTE_MS = 60_000L

    fun start(context: Context, store: Store, minutes: Int) {
        store.clearAppUnlocks()
        store.endsAt = System.currentTimeMillis() + minutes * MINUTE_MS
        sync(context, store)
    }

    fun end(context: Context, store: Store) {
        store.endsAt = 0
        store.clearAppUnlocks()
        context.getSystemService(AlarmManager::class.java).cancel(endAlarm(context))
        QuietMode.restore(context, store)
    }

    fun unlock(store: Store, target: Target, label: String, reason: String) {
        val now = System.currentTimeMillis()
        store.addReason(Reason(now, label, reason))
        store.unlock(target, now + UNLOCK_MINUTES * MINUTE_MS)
    }

    /** Brings the alarm and Do Not Disturb in line with the saved session, for example after a restart. */
    fun sync(context: Context, store: Store) {
        val endsAt = store.endsAt
        if (endsAt > System.currentTimeMillis()) {
            QuietMode.begin(context, store)
            context.getSystemService(AlarmManager::class.java)
                .setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, endAlarm(context))
        } else if (endsAt != 0L || store.savedQuietMode != null) {
            end(context, store)
        }
    }

    private fun endAlarm(context: Context) = PendingIntent.getBroadcast(
        context, 0, Intent(context, SessionEndReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
    )
}

/** Ends the session on time even if the phone is asleep. */
class SessionEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = FocusSession.sync(context, Store(context))
}
