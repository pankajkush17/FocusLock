package com.focuslock

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.AlarmClock
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager

data class InstalledApp(val packageName: String, val label: String, val icon: Drawable)

object AppCatalog {
    const val CHROME = "com.android.chrome"

    private val alwaysOpen = setOf(
        "com.android.systemui", "com.android.settings", "com.android.phone", "com.android.incallui",
        "com.android.deskclock", "com.google.android.deskclock", "com.google.android.dialer",
        "com.android.contacts", "com.google.android.contacts", "com.miui.securitycenter",
    )

    private val allowedAtFirst = setOf(
        CHROME, "com.google.android.apps.maps",
        "com.google.android.apps.authenticator2", "com.azure.authenticator",
    )

    /** Phone, home screen, clock and settings. These never appear in the list and are never blocked. */
    fun essentials(context: Context): Set<String> {
        val pm = context.packageManager
        val home = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            .map { it.activityInfo.packageName }
        val opened = listOf(Settings.ACTION_SETTINGS, AlarmClock.ACTION_SHOW_ALARMS)
            .mapNotNull { pm.resolveActivity(Intent(it), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }
        val dialer = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        return alwaysOpen + home + opened + listOfNotNull(dialer, context.packageName)
    }

    fun defaultAllowed(context: Context): Set<String> =
        allowedAtFirst + listOfNotNull(Telephony.Sms.getDefaultSmsPackage(context))

    /** Every app with a launcher icon that can be blocked, sorted by name. */
    fun blockable(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val essentials = essentials(context)
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName !in essentials }
            .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString(), pm.getApplicationIcon(it)) }
            .sortedBy { it.label.lowercase() }
    }

    fun label(context: Context, packageName: String): String = try {
        context.packageManager.run { getApplicationLabel(getApplicationInfo(packageName, 0)).toString() }
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }
}
