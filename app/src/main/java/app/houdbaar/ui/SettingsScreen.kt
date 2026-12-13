package app.houdbaar.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.houdbaar.BuildConfig
import app.houdbaar.R
import app.houdbaar.reminders.Notifications
import kotlinx.coroutines.launch
import java.time.LocalDate

private val leadChoices = listOf(0, 1, 2, 3, 5, 7, 14, 30, 60, 90)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val res = context.resources
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val items by vm.items.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    var leadMenu by remember { mutableStateOf(false) }
    var timeDialog by remember { mutableStateOf(false) }
    var newLocation by remember { mutableStateOf("") }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = vm.exportTo(uri)
            Toast.makeText(context, if (ok) R.string.export_done else R.string.export_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = vm.importFrom(uri)
            Toast.makeText(
                context,
                if (n != null) res.getQuantityString(R.plurals.import_done, n, n) else res.getString(R.string.import_failed),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun leadLabel(d: Int) = when (d) {
        0 -> res.getString(R.string.lead_same_day)
        else -> res.getQuantityString(R.plurals.lead_days_before, d, d)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.tab_settings), style = MaterialTheme.typography.headlineSmall)

        SettingsCard(stringResource(R.string.notifications)) {
            Text(stringResource(R.string.notifications_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.remind_me), Modifier.weight(1f))
                Box {
                    OutlinedButton(onClick = { leadMenu = true }) { Text(leadLabel(settings.leadDays)) }
                    DropdownMenu(expanded = leadMenu, onDismissRequest = { leadMenu = false }) {
                        leadChoices.forEach { d ->
                            DropdownMenuItem(text = { Text(leadLabel(d)) }, onClick = {
                                vm.updateSettings { it.copy(leadDays = d) }
                                leadMenu = false
                            })
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.at_time), Modifier.weight(1f))
                OutlinedButton(onClick = { timeDialog = true }) {
                    Text(String.format("%02d:%02d", settings.notifyHour, settings.notifyMinute))
                }
            }
            TextButton(onClick = {
                val today = LocalDate.now()
                val sample = items.filter { it.daysLeft(today) in 0..settings.leadDays.toLong() }.ifEmpty { items.take(1) }
                if (!Notifications.canNotify(context)) {
                    Toast.makeText(context, R.string.notifications_off, Toast.LENGTH_LONG).show()
                } else if (sample.isEmpty()) {
                    Toast.makeText(context, R.string.nothing_to_notify, Toast.LENGTH_SHORT).show()
                } else Notifications.showExpiring(context, sample, today)
            }) { Text(stringResource(R.string.test_notification)) }
        }

        SettingsCard(stringResource(R.string.locations)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                settings.locations.forEach { loc ->
                    InputChip(
                        selected = false,
                        onClick = { vm.updateSettings { s -> s.copy(locations = s.locations - loc) } },
                        label = { Text(loc) },
                        trailingIcon = { Icon(Icons.Outlined.Close, stringResource(R.string.delete), Modifier.size(16.dp)) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newLocation, onValueChange = { newLocation = it },
                    label = { Text(stringResource(R.string.new_location)) },
                    singleLine = true, modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = {
                        val l = newLocation.trim()
                        vm.updateSettings { s -> s.copy(locations = (s.locations + l).distinct()) }
                        newLocation = ""
                    },
                    enabled = newLocation.isNotBlank(),
                ) { Text(stringResource(R.string.add)) }
            }
        }

        SettingsCard(stringResource(R.string.history)) {
            val since = System.currentTimeMillis() - 30L * 24 * 3600 * 1000
            val recent = history.filter { it.atMillis >= since }
            val used = recent.filter { it.action == "used" }.sumOf { it.quantity }
            val thrown = recent.filter { it.action == "discarded" }.sumOf { it.quantity }
            Text(stringResource(R.string.history_summary, used, thrown))
            recent.take(8).forEach { h ->
                Text(
                    "${h.emoji} ${h.quantity}× ${h.name} · " +
                        stringResource(if (h.action == "used") R.string.used_up else R.string.thrown_away),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SettingsCard(stringResource(R.string.data)) {
            Text(stringResource(R.string.data_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { exporter.launch("houdbaar-${LocalDate.now()}.json") }) { Text(stringResource(R.string.export)) }
                OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text(stringResource(R.string.import_backup)) }
            }
        }

        SettingsCard(stringResource(R.string.about)) {
            Text(stringResource(R.string.about_text, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall)
        }
    }

    if (timeDialog) {
        val state = rememberTimePickerState(settings.notifyHour, settings.notifyMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { timeDialog = false },
            title = { Text(stringResource(R.string.at_time)) },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateSettings { it.copy(notifyHour = state.hour, notifyMinute = state.minute) }
                    timeDialog = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { timeDialog = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
