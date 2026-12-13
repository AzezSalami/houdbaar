package app.houdbaar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.houdbaar.R
import app.houdbaar.data.Item
import app.houdbaar.domain.Amounts
import app.houdbaar.domain.EmergencyCalculator
import app.houdbaar.domain.EmergencyGroup
import app.houdbaar.domain.GroupStatus
import app.houdbaar.domain.StockContribution
import java.time.LocalDate

/**
 * The emergency stock is part of your normal stock: every product that is assigned to a group
 * and not past its date counts towards the target for the chosen number of people and days.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyScreen(vm: AppViewModel, onOpen: (Item) -> Unit, onAddToGroup: (EmergencyGroup) -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var openGroup by remember { mutableStateOf<EmergencyGroup?>(null) }
    val today = LocalDate.now()

    val valid = items.filter { it.emergencyGroup != null && !it.expiry.isBefore(today) }
    val statuses = EmergencyCalculator.compute(
        valid.map { StockContribution(it.emergencyGroup, it.quantity, it.amountPerUnit) },
        settings.people, settings.emergencyDays,
    )
    val ok = statuses.count { it.atTarget }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.emergency_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.emergency_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.groups_ok, ok, statuses.size), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.groups_ok_for, settings.people, settings.emergencyDays),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    statuses.forEach { s ->
                        Box(
                            Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                                .background(if (s.atTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.people), Modifier.weight(1f))
                    Stepper(settings.people, { v -> vm.updateSettings { it.copy(people = v) } }, min = 1, max = 20)
                }
                Text(stringResource(R.string.days), Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 8, 14).forEach { d ->
                        FilterChip(
                            selected = settings.emergencyDays == d,
                            onClick = { vm.updateSettings { it.copy(emergencyDays = d) } },
                            label = { Text(stringResource(R.string.n_days, d)) },
                        )
                    }
                }
                Text(stringResource(R.string.days_advice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        statuses.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { s -> GroupCard(s, Modifier.weight(1f)) { openGroup = s.group } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Text(stringResource(R.string.emergency_footnote), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    openGroup?.let { g ->
        val groupItems = items.filter { it.emergencyGroup == g.name }
        val status = statuses.first { it.group == g }
        ModalBottomSheet(onDismissRequest = { openGroup = null }) {
            Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
                Text("${g.emoji} ${stringResource(g.labelRes())}", style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.have_of_need, Amounts.format(status.have), Amounts.format(status.need), g.unit.symbol),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                if (groupItems.isEmpty()) {
                    Text(stringResource(R.string.nothing_in_group), style = MaterialTheme.typography.bodyMedium)
                }
                groupItems.forEach { item -> ItemRow(item, settings.leadDays) { openGroup = null; onOpen(item) } }
                Spacer(Modifier.height(12.dp))
                Button(onClick = { openGroup = null; onAddToGroup(g) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.add_to_group))
                }
            }
        }
    }
}

@Composable
private fun GroupCard(s: GroupStatus, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Box {
            if (s.atTarget) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary) }
            }
            Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s.group.emoji, fontSize = 40.sp)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(s.group.labelRes()), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, minLines = 2)
                Text(
                    if (s.atTarget) stringResource(R.string.at_target)
                    else stringResource(R.string.have_of_need, Amounts.format(s.have), Amounts.format(s.need), s.group.unit.symbol),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (s.atTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (s.atTarget) FontWeight.Bold else FontWeight.Normal,
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { s.fraction }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
