package com.focuslock

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.util.Log
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.content.ContextCompat
import java.util.Date

class BlockerService : AccessibilityService() {
    private class Cover(val target: Target, val view: BlockScreen, val params: LayoutParams)

    private val handler = Handler(Looper.getMainLooper())
    private val settle = Runnable { update() }
    private val timer = Runnable { update() }
    private val onStoreChange = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onRulesChanged() }
    private val onQuietAccessChange = object : BroadcastReceiver() {
        // Access can be granted in the middle of a session, so pause notifications right away.
        override fun onReceive(context: Context, intent: Intent) = FocusSession.sync(this@BlockerService, store)
    }
    private val windowManager by lazy { getSystemService(WindowManager::class.java) }
    private val blockable = mutableMapOf<String, Boolean>()
    private lateinit var store: Store
    private lateinit var essentials: Set<String>
    private var cover: Cover? = null
    private var notifiedStatus: String? = null

    override fun onServiceConnected() {
        store = Store(this)
        essentials = AppCatalog.essentials(this)
        isRunning = true
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW),
        )
        // The permanent notification makes Android and Xiaomi less likely to kill the service.
        startForeground(NOTIFICATION_ID, createNotification(status()))
        store.prefs.registerOnSharedPreferenceChangeListener(onStoreChange)
        ContextCompat.registerReceiver(
            this, onQuietAccessChange,
            IntentFilter(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        Log.i(TAG, "service connected")
        FocusSession.sync(this, store)
        onRulesChanged()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!isRunning) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.packageName != AppCatalog.CHROME
        ) return
        if (store.endsAt == 0L && !store.blockSites) return
        update()
        // The window list can lag behind the event, so look again once it has settled.
        handler.removeCallbacks(settle)
        handler.postDelayed(settle, SETTLE_MS)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!isRunning) return
        hideCover()
        update()
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        Log.i(TAG, "service disconnected")
        stop()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stop()
        super.onDestroy()
    }

    private fun stop() {
        if (!isRunning) return
        isRunning = false
        handler.removeCallbacksAndMessages(null)
        store.prefs.unregisterOnSharedPreferenceChangeListener(onStoreChange)
        unregisterReceiver(onQuietAccessChange)
        hideCover()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun onRulesChanged() {
        val status = status()
        if (notifiedStatus != status) {
            notifiedStatus = status
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, createNotification(status))
        }
        update()
    }

    private fun update() {
        val now = System.currentTimeMillis()
        if (store.endsAt in 1..now) FocusSession.sync(this, store)
        val rules = store.rules
        handler.removeCallbacks(timer)
        if (!rules.isActive(now)) {
            hideCover()
            return
        }
        BlockPolicy.nextChange(rules, now)?.let { handler.postDelayed(timer, it - now) }

        var addressBarBottom = 0
        val visible = windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && !it.isInPictureInPictureMode }
            .map { window ->
                val root = window.root
                val packageName = root?.packageName?.toString()
                val addressBar = if (packageName == AppCatalog.CHROME) addressBar(root) else null
                addressBar?.let { addressBarBottom = Rect().apply(it::getBoundsInScreen).bottom }
                VisibleWindow(
                    packageName,
                    canBlock = packageName != null && canBlock(packageName),
                    host = Sites.hostOf(addressBar?.text?.toString()),
                )
            }
        val target = BlockPolicy.target(
            visible, rules, now,
            locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked,
            inCall = getSystemService(AudioManager::class.java).mode in CALL_MODES,
            current = cover?.target,
        )
        if (target != cover?.target) {
            hideCover()
            target?.let { showCover(it, addressBarBottom) }
        }
        cover?.let {
            it.view.setMinutesLeft(if (it.target is Target.App) Durations.minutesLeft(rules.endsAt, now) else null)
        }
    }

    /** Chrome's address bar, unless it is hidden or being typed in. */
    private fun addressBar(root: AccessibilityNodeInfo) =
        root.findAccessibilityNodeInfosByViewId("${AppCatalog.CHROME}:id/url_bar")
            .firstOrNull { it.isVisibleToUser && !it.isFocused }

    private fun canBlock(packageName: String) = blockable.getOrPut(packageName) {
        packageName !in essentials && packageManager.getLaunchIntentForPackage(packageName) != null
    }

    private fun showCover(target: Target, addressBarBottom: Int) {
        val label = when (target) {
            is Target.App -> AppCatalog.label(this, target.packageName)
            is Target.Site -> target.domain
        }
        val view = BlockScreen(
            this, label,
            leaveText = if (target is Target.App) R.string.back_to_focus else R.string.leave_site,
            onLeave = { leave(target) },
            onWantsKeyboard = { setFocusable(true) },
            onUnlock = { FocusSession.unlock(store, target, label, it) },
        )
        val params = LayoutParams(
            LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT,
            LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE,
        )
        params.softInputMode = LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        if (target is Target.Site) belowAddressBar(params, addressBarBottom)
        windowManager.addView(view, params)
        cover = Cover(target, view, params)
        Log.i(TAG, "covered ${target.key}")
    }

    /** Leaves Chrome's address bar and tabs usable, so there is always a way off a blocked site. */
    private fun belowAddressBar(params: LayoutParams, top: Int) {
        val metrics = windowManager.maximumWindowMetrics
        val navigation = metrics.windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom
        params.gravity = Gravity.TOP
        params.y = top
        params.height = metrics.bounds.height() - top - navigation
        params.fitInsetsTypes = 0
        params.flags = params.flags or LayoutParams.FLAG_NOT_TOUCH_MODAL or LayoutParams.FLAG_NOT_FOCUSABLE
    }

    private fun setFocusable(focusable: Boolean) {
        val cover = cover ?: return
        val flag = LayoutParams.FLAG_NOT_FOCUSABLE
        cover.params.flags = if (focusable) cover.params.flags and flag.inv() else cover.params.flags or flag
        windowManager.updateViewLayout(cover.view, cover.params)
    }

    private fun leave(target: Target) {
        if (target is Target.App) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        } else {
            // Give focus back to Chrome first, so that it receives the back action.
            setFocusable(false)
            handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK) }, FOCUS_DELAY_MS)
        }
    }

    private fun hideCover() {
        val cover = cover ?: return
        windowManager.removeView(cover.view)
        this.cover = null
        Log.i(TAG, "uncovered")
    }

    private fun status(): String {
        val endsAt = store.endsAt
        return when {
            endsAt > System.currentTimeMillis() ->
                getString(R.string.focusing_until, DateFormat.getTimeFormat(this).format(Date(endsAt)))
            store.blockSites -> getString(R.string.blocking_sites)
            else -> getString(R.string.ready)
        }
    }

    private fun createNotification(status: String): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tank)
            .setContentTitle(status)
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "FocusLock"
        private const val SETTLE_MS = 300L
        private const val FOCUS_DELAY_MS = 100L
        private const val CHANNEL_ID = "blocking"
        private const val NOTIFICATION_ID = 1
        private val CALL_MODES =
            setOf(AudioManager.MODE_RINGTONE, AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION)

        /** False after Android or Xiaomi kills the process, even if the permission is still on. */
        var isRunning = false
            private set
    }
}
