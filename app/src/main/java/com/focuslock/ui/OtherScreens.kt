package com.focuslock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.ReasonRules

@Composable
fun EndEarlyScreen(onEnd: (String) -> Unit, onBack: () -> Unit) = Page("Why are you stopping early?", onBack) {
    var reason by remember { mutableStateOf("") }
    OutlinedTextField(
        reason, { if (!ReasonRules.looksPasted(reason, it)) reason = it }, Modifier.fillMaxWidth(),
        label = { Text("Your reason") }, minLines = 3,
        supportingText = { Text("${ReasonRules.wordCount(reason)} of ${ReasonRules.MIN_WORDS} words") },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MainButton("Keep focusing", onClick = onBack)
        OutlinedButton(
            { onEnd(reason.trim()) }, Modifier.fillMaxWidth().heightIn(min = 60.dp),
            enabled = ReasonRules.isEnough(reason), shape = RoundedCornerShape(14.dp),
        ) { Text("End session", fontSize = 18.sp) }
    }
}

data class SetupState(val hasPermission: Boolean, val running: Boolean, val canPauseNotifications: Boolean) {
    val canStart get() = running && canPauseNotifications
}

@Composable
fun SetupScreen(
    state: SetupState,
    onAccessibility: () -> Unit,
    onNotifications: () -> Unit,
    onAutostart: () -> Unit,
    onBattery: () -> Unit,
    onBack: () -> Unit,
) = Page("Setup", onBack) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Step(
            "See which app is open",
            when {
                state.running -> "On."
                state.hasPermission -> "Your phone stopped FocusLock. Turn it off and on again in Accessibility settings."
                else -> "Turn on FocusLock in Accessibility settings, under Downloaded apps."
            },
            done = state.running, action = "Open Accessibility settings", onClick = onAccessibility,
        )
        Step(
            "Pause notifications",
            if (state.canPauseNotifications) "On. Calls, alarms and media still make sound."
            else "Allow FocusLock to use Do Not Disturb.",
            done = state.canPauseNotifications, action = "Open Do Not Disturb access", onClick = onNotifications,
        )
        Step(
            "Start again after a restart",
            "Turn on FocusLock in the Autostart list. FocusLock can't check this one for you.",
            action = "Open Autostart list", onClick = onAutostart,
        )
        Step(
            "Keep running in the background",
            "Set Battery saver to No restrictions. FocusLock can't check this one for you.",
            action = "Open battery settings", onClick = onBattery,
        )
        Step(
            "Survive \"clear all\"",
            "Open recent apps, long-press the FocusLock card and tap the lock.",
        )
    }
}

@Composable
private fun Step(title: String, detail: String, done: Boolean = false, action: String? = null, onClick: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Text(
            title, fontSize = 18.sp, fontWeight = FontWeight.Medium,
            color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        Note(detail, Modifier.padding(top = 2.dp))
        if (action != null && !done) {
            OutlinedButton(onClick, Modifier.padding(top = 10.dp).heightIn(min = 48.dp), shape = RoundedCornerShape(14.dp)) {
                Text(action, fontSize = 16.sp)
            }
        }
    }
}
