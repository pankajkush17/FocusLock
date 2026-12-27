package com.focuslock.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.Durations

data class HomeState(
    val minutes: Int,
    val active: Boolean,
    val endTime: String,
    val blockedApps: Int?,
    val blockSites: Boolean,
    val siteCount: Int,
    val problem: String?,
)

@Composable
fun HomeScreen(
    state: HomeState,
    onMinutes: (Int) -> Unit,
    onStart: () -> Unit,
    onBlockSites: (Boolean) -> Unit,
    onEndEarly: () -> Unit,
    onOpen: (Screen) -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
        state.problem?.let {
            Text(
                it, color = MaterialTheme.colorScheme.error, fontSize = 16.sp, lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().clickable { onOpen(Screen.Setup) }.padding(bottom = 20.dp),
            )
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.padding(bottom = 24.dp)) {
                Text(if (state.active) "Time left" else "Focus for", fontSize = 20.sp)
                Text(
                    Durations.format(state.minutes).replace(" h ", " h\n"),
                    fontSize = 52.sp, lineHeight = 56.sp, fontWeight = FontWeight.Light,
                )
                Note("until ${state.endTime}", Modifier.padding(top = 4.dp))
                if (!state.active) {
                    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StepButton("−5", "5 minutes less") { onMinutes(state.minutes - Durations.STEP) }
                        StepButton("+5", "5 minutes more") { onMinutes(state.minutes + Durations.STEP) }
                    }
                }
                }
                Column {
                val apps = state.blockedApps?.let { if (it == 1) "1 app" else "$it apps" } ?: "Apps"
                Link("$apps blocked", if (state.active) "See apps" else "Choose apps") { onOpen(Screen.Apps) }
                Link("Times you gave in", "Read your reasons") { onOpen(Screen.Reasons) }
                }
            }
            Tank(state.minutes, adjustable = !state.active, onMinutes)
        }
        Spacer(Modifier.heightIn(min = 24.dp))
        if (state.active) {
            OutlinedButton(
                onEndEarly, Modifier.fillMaxWidth().heightIn(min = 60.dp), shape = RoundedCornerShape(14.dp),
            ) { Text("End session early", fontSize = 18.sp) }
        } else {
            MainButton("Start focus", onClick = onStart)
        }
        SiteBlocking(state, onBlockSites) { onOpen(Screen.Sites) }
    }
}

/** Time as a level you pour in by dragging. It drains on the same scale during a session. */
@Composable
private fun Tank(minutes: Int, adjustable: Boolean, onMinutes: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val change by rememberUpdatedState(onMinutes)
    val level by animateFloatAsState(minutes.toFloat() / Durations.MAX, label = "level")
    val input = if (!adjustable) Modifier else Modifier
        .pointerInput(Unit) { detectTapGestures { change(Durations.fromLevel(1 - it.y / size.height)) } }
        .pointerInput(Unit) {
            detectVerticalDragGestures { event, _ ->
                event.consume()
                change(Durations.fromLevel(1 - event.position.y / size.height))
            }
        }
    BoxWithConstraints(
        Modifier.width(112.dp).fillMaxHeight().clip(RoundedCornerShape(24.dp)).background(colors.surfaceVariant)
            .then(input)
            .semantics {
                contentDescription = if (adjustable) "Focus time" else "Time left"
                stateDescription = Durations.format(minutes)
                progressBarRangeInfo = ProgressBarRangeInfo(minutes.toFloat(), 0f..Durations.MAX.toFloat())
                if (adjustable) setProgress { change(Durations.clamp(it.toInt())); true }
            },
    ) {
        val height = maxHeight
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(level).background(colors.primary))
        for (hour in 1..3) {
            val mark = hour * 60f / Durations.MAX
            Text(
                "$hour h", fontSize = 15.sp, lineHeight = 20.sp,
                color = if (level > mark + 0.02f) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.align(Alignment.TopEnd).offset(y = height * (1 - mark) - 10.dp).padding(end = 14.dp),
            )
        }
    }
}

/** Set apart from the session controls, because it doesn't depend on them. */
@Composable
private fun SiteBlocking(state: HomeState, onChange: (Boolean) -> Unit, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val sites = if (state.siteCount == 1) "1 site" else "${state.siteCount} sites"
        Column(Modifier.weight(1f)) { Link("Block sites", "Choose sites ($sites)", onOpen) }
        Switch(
            state.blockSites, onChange,
            Modifier.semantics { contentDescription = "Block sites" },
        )
    }
}

@Composable
private fun StepButton(text: String, description: String, onClick: () -> Unit) = OutlinedButton(
    onClick, shape = RoundedCornerShape(14.dp),
    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = description },
) { Text(text, fontSize = 17.sp) }

@Composable
private fun Link(title: String, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 9.dp)) {
        Text(title, fontSize = 17.sp)
        Text(action, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
    }
}
