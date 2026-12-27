package com.focuslock

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.focuslock.ui.AppsScreen
import com.focuslock.ui.EndEarlyScreen
import com.focuslock.ui.FocusLockTheme
import com.focuslock.ui.HomeScreen
import com.focuslock.ui.HomeState
import com.focuslock.ui.ReasonsScreen
import com.focuslock.ui.Screen
import com.focuslock.ui.SetupScreen
import com.focuslock.ui.SetupState
import com.focuslock.ui.SitesScreen
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private data class Snapshot(
        val now: Long, val endsAt: Long, val minutes: Int,
        val allowed: Set<String>, val blockSites: Boolean, val sites: Set<String>, val setup: SetupState,
    )

    private val store by lazy { Store(this) }
    private var snapshot by mutableStateOf<Snapshot?>(null)
    private var apps by mutableStateOf<List<InstalledApp>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
        refresh()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                FocusSession.sync(this@MainActivity, store)
                launch { apps = withContext(Dispatchers.IO) { AppCatalog.blockable(this@MainActivity) } }
                while (true) {
                    refresh()
                    delay(1000)
                }
            }
        }
        setContent { FocusLockTheme { snapshot?.let { Content(it) } } }
    }

    private fun refresh() {
        snapshot = Snapshot(
            System.currentTimeMillis(), store.endsAt, store.minutes,
            store.allowedApps, store.blockSites, store.blockedSites,
            SetupState(hasPermission(), BlockerService.isRunning, QuietMode.isAllowed(this)),
        )
    }

    @Composable
    private fun Content(now: Snapshot) {
        var screen by rememberSaveable { mutableStateOf(Screen.Home) }
        val home = { screen = Screen.Home }
        val active = now.endsAt > now.now
        val onBlockSites = { on: Boolean ->
            change { store.blockSites = on }
            if (on && !now.setup.running) screen = Screen.Setup
        }
        BackHandler(screen != Screen.Home, home)
        when (screen) {
            Screen.Home -> HomeScreen(
                homeState(now, active),
                onMinutes = { change { store.minutes = Durations.clamp(it) } },
                onStart = {
                    if (now.setup.canStart) change { FocusSession.start(this, store, now.minutes) } else screen = Screen.Setup
                },
                onBlockSites = onBlockSites,
                onEndEarly = { screen = Screen.EndEarly },
                onOpen = { screen = it },
            )
            Screen.Apps -> AppsScreen(apps, now.allowed, !active, { change { store.allowedApps = it } }, home)
            Screen.Sites -> SitesScreen(
                now.blockSites, now.sites, onBlockSites, { change { store.blockedSites = it } }, home,
            )
            Screen.Reasons -> ReasonsScreen(store.reasons, home)
            Screen.EndEarly -> EndEarlyScreen(
                onEnd = { reason ->
                    change {
                        store.addReason(Reason(System.currentTimeMillis(), "Ended early", reason))
                        FocusSession.end(this, store)
                    }
                    home()
                },
                onBack = home,
            )
            Screen.Setup -> SetupScreen(
                now.setup,
                onAccessibility = { open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                onNotifications = { open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) },
                onAutostart = { open(AUTOSTART_LIST) },
                onBattery = { open(appSettings()) },
                onBack = home,
            )
        }
    }

    private fun homeState(now: Snapshot, active: Boolean): HomeState {
        val minutes = if (active) Durations.minutesLeft(now.endsAt, now.now) else now.minutes
        val end = if (active) now.endsAt else now.now + minutes * 60_000L
        return HomeState(
            minutes, active,
            endTime = DateFormat.getTimeFormat(this).format(Date(end)),
            blockedApps = apps?.count { it.packageName !in now.allowed },
            blockSites = now.blockSites,
            siteCount = now.sites.size,
            problem = when {
                !now.setup.running -> "FocusLock can't block anything yet. Finish setup"
                !now.setup.canPauseNotifications -> if (active) "Notifications aren't paused. Finish setup" else "Allow Do Not Disturb to pause notifications. Finish setup"
                else -> null
            },
        )
    }

    private fun change(action: () -> Unit) {
        action()
        refresh()
    }

    private fun open(intent: Intent) = try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        startActivity(appSettings())
    }

    private fun appSettings() =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))

    private fun hasPermission(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val service = ComponentName(this, BlockerService::class.java)
        return enabled.orEmpty().split(':').any { ComponentName.unflattenFromString(it) == service }
    }

    private companion object {
        /** Xiaomi's own Autostart screen; other phones fall back to the app's settings page. */
        val AUTOSTART_LIST: Intent = Intent().setClassName(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        )
    }
}
