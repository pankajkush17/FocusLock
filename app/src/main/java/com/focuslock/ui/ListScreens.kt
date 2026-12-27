package com.focuslock.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import android.text.format.DateUtils
import com.focuslock.InstalledApp
import com.focuslock.Reason
import com.focuslock.Sites

@Composable
fun AppsScreen(
    apps: List<InstalledApp>?,
    allowed: Set<String>,
    editable: Boolean,
    onChange: (Set<String>) -> Unit,
    onBack: () -> Unit,
) = Page("Apps to block", onBack) {
    var search by remember { mutableStateOf("") }
    Note(if (editable) "Switched-on apps are blocked, and so is anything you install later. Calls always work." else "You can change this when the session ends.")
    OutlinedTextField(
        search, { search = it }, Modifier.fillMaxWidth().padding(top = 12.dp),
        label = { Text("Search apps") }, singleLine = true,
    )
    if (apps == null) {
        Note("Loading your apps", Modifier.padding(top = 24.dp))
        return@Page
    }
    if (editable) {
        val names = remember(apps) { apps.map { it.packageName }.toSet() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton({ onChange(allowed - names) }) { Text("Block all", fontSize = 16.sp) }
            TextButton({ onChange(allowed + names) }) { Text("Allow all", fontSize = 16.sp) }
        }
    }
    val shown = apps.filter { it.label.contains(search.trim(), ignoreCase = true) }
    if (shown.isEmpty()) Note("No app matches \"${search.trim()}\".", Modifier.padding(top = 24.dp))
    LazyColumn(Modifier.weight(1f)) {
        items(shown, key = { it.packageName }) { app ->
            val blocked = app.packageName !in allowed
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).toggleable(blocked, editable, Role.Switch) {
                    onChange(if (it) allowed - app.packageName else allowed + app.packageName)
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val icon = remember(app.packageName) { app.icon.toBitmap(96, 96).asImageBitmap() }
                Image(icon, contentDescription = null, modifier = Modifier.size(40.dp))
                Text(app.label, Modifier.weight(1f), fontSize = 17.sp)
                Switch(blocked, onCheckedChange = null, enabled = editable)
            }
        }
    }
}

@Composable
fun SitesScreen(
    blocking: Boolean,
    sites: Set<String>,
    onBlocking: (Boolean) -> Unit,
    onChange: (Set<String>) -> Unit,
    onBack: () -> Unit,
) = Page("Sites to block", onBack) {
    var address by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    val add = {
        val site = Sites.hostOf(address)
        invalid = site == null
        if (site != null) {
            onChange(sites + site)
            address = ""
        }
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(blocking, role = Role.Switch, onValueChange = onBlocking),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Block sites", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Switch(blocking, onCheckedChange = null)
    }
    Note("Works all the time while it's on, even without a focus session. Only Chrome is covered, not other browsers.")
    Row(
        Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            address, { address = it; invalid = false }, Modifier.weight(1f),
            label = { Text("Site address") }, singleLine = true, isError = invalid,
            supportingText = if (invalid) ({ Text("Enter a site like reddit.com") }) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add() }),
        )
        TextButton(add, Modifier.padding(top = 12.dp)) { Text("Add", fontSize = 16.sp) }
    }
    if (sites.isEmpty()) Note("Your list is empty. Add a site to block it.")
    LazyColumn(Modifier.weight(1f)) {
        items(sites.sorted(), key = { it }) { site ->
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(site, Modifier.weight(1f), fontSize = 17.sp)
                TextButton({ onChange(sites - site) }) { Text("Remove", fontSize = 16.sp) }
            }
        }
    }
}

@Composable
fun ReasonsScreen(reasons: List<Reason>, onBack: () -> Unit) = Page("Your reasons", onBack) {
    val context = LocalContext.current
    if (reasons.isEmpty()) {
        Note("When you open a blocked app, the reason you type is saved here, so you can see what pulls you away.")
    }
    LazyColumn(Modifier.weight(1f)) {
        items(reasons) { reason ->
            Column(Modifier.padding(vertical = 12.dp)) {
                Text(reason.text, fontSize = 17.sp, lineHeight = 24.sp)
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(reason.label, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    val time = DateUtils.formatDateTime(
                        context, reason.time,
                        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
                    )
                    Text(time, fontSize = 15.sp)
                }
            }
        }
    }
}
