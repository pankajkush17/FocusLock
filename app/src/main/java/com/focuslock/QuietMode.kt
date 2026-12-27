package com.focuslock

import android.app.NotificationManager
import android.app.NotificationManager.Policy
import android.content.Context
import android.util.Log
import org.json.JSONObject

/** Hides notifications during a session using Do Not Disturb. Calls, alarms and media still sound. */
object QuietMode {
    fun isAllowed(context: Context) = manager(context).isNotificationPolicyAccessGranted

    fun begin(context: Context, store: Store) {
        val manager = manager(context)
        if (!manager.isNotificationPolicyAccessGranted || store.savedQuietMode != null) return
        val filter = manager.currentInterruptionFilter
        // Already on a stricter setting that the user chose, so leave it alone.
        if (filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
            filter == NotificationManager.INTERRUPTION_FILTER_ALARMS
        ) return
        val before = manager.notificationPolicy
        store.savedQuietMode = JSONObject()
            .put("filter", filter)
            .put("categories", before.priorityCategories)
            .put("calls", before.priorityCallSenders)
            .put("messages", before.priorityMessageSenders)
            .put("effects", before.suppressedVisualEffects)
            .put("conversations", before.priorityConversationSenders)
            .toString()
        manager.notificationPolicy = Policy(
            Policy.PRIORITY_CATEGORY_CALLS or Policy.PRIORITY_CATEGORY_ALARMS or Policy.PRIORITY_CATEGORY_MEDIA,
            Policy.PRIORITY_SENDERS_ANY,
            Policy.PRIORITY_SENDERS_ANY,
            Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST or Policy.SUPPRESSED_EFFECT_STATUS_BAR or
                Policy.SUPPRESSED_EFFECT_PEEK or Policy.SUPPRESSED_EFFECT_BADGE or
                Policy.SUPPRESSED_EFFECT_LIGHTS or Policy.SUPPRESSED_EFFECT_AMBIENT or
                Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT,
        )
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        Log.i("FocusLock", "notifications paused")
    }

    fun restore(context: Context, store: Store) {
        val saved = JSONObject(store.savedQuietMode ?: return)
        val manager = manager(context)
        if (manager.isNotificationPolicyAccessGranted) {
            manager.notificationPolicy = Policy(
                saved.getInt("categories"), saved.getInt("calls"), saved.getInt("messages"),
                saved.getInt("effects"), saved.getInt("conversations"),
            )
            manager.setInterruptionFilter(saved.getInt("filter"))
        }
        store.savedQuietMode = null
        Log.i("FocusLock", "notifications restored")
    }

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)
}
