package app.houdbaar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.houdbaar.R
import app.houdbaar.domain.Amounts
import app.houdbaar.domain.EmergencyGroup
import java.time.LocalDate

/** Details of one product, with buttons to book it off as used or thrown away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemSheet(vm: AppViewModel, itemId: Long, onEdit: () -> Unit, onDismiss: () -> Unit) {
    val item by remember(itemId) { vm.itemFlow(itemId) }.collectAsState(initial = null)
    val settings by vm.settings.collectAsStateWithLifecycle()
    var loaded by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(1) }
    var confirmDelete by remember { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val res = LocalContext.current.resources

    // Close the sheet when the product disappears (e.g. the last piece was booked off).
    LaunchedEffect(item) {
        if (item != null) loaded = true else if (loaded) onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        val it = item ?: return@ModalBottomSheet
        val today = LocalDate.now()
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProductImage(it.imageUri, it.emoji, 72.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(it.name, style = MaterialTheme.typography.titleLarge)
                    val details = listOfNotNull(
                        it.content.ifBlank { null },
                        it.location.ifBlank { null },
                        if (it.quantity > 1) stringResource(R.string.pieces, it.quantity) else null,
                    ).joinToString(" · ")
                    if (details.isNotEmpty()) Text(details, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExpiryBadge(it, settings.leadDays, today)
                Spacer(Modifier.width(8.dp))
                Text("${longDate(it.expiry)} · ${relativeDays(res, it.daysLeft(today))}", style = MaterialTheme.typography.bodyMedium)
            }
            EmergencyGroup.fromKey(it.emergencyGroup)?.let { g ->
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.counts_for_emergency, g.emoji + " " + stringResource(g.labelRes())) +
                        if (it.amountPerUnit > 0) " (${Amounts.format(it.amountPerUnit * it.quantity)} ${g.unit.symbol})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            it.barcode?.let { code ->
                Text(stringResource(R.string.barcode_value, code), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.book_off), style = MaterialTheme.typography.titleSmall)
            if (it.quantity > 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.how_many), Modifier.weight(1f))
                    Stepper(count.coerceAtMost(it.quantity), { v -> count = v }, min = 1, max = it.quantity)
                }
            }
            Spacer(Modifier.height(8.dp))
            val n = count.coerceAtMost(it.quantity)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.consume(it, n, discarded = false); count = 1 }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.used_up))
                }
                FilledTonalButton(onClick = { vm.consume(it, n, discarded = true); count = 1 }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.thrown_away))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Edit, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.edit))
                }
                OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Delete, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.delete))
                }
            }
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text(stringResource(R.string.delete_item_title, it.name)) },
                text = { Text(stringResource(R.string.delete_item_text)) },
                confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(it) }) { Text(stringResource(R.string.delete)) } },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}
