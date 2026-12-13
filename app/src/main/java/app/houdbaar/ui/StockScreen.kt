package app.houdbaar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.houdbaar.R
import app.houdbaar.data.Item
import java.time.LocalDate

@Composable
fun StockScreen(vm: AppViewModel, onOpen: (Item) -> Unit, onAdd: () -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf<String?>(null) }
    var filterMenu by remember { mutableStateOf(false) }
    val today = LocalDate.now()

    val shown = items
        .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        .filter { location == null || it.location == location }
        .filter { settings.showEmergency || it.emergencyGroup == null }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_stock)) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
            Box {
                BadgedBox(badge = { if (location != null) Badge() }) {
                    FilledTonalIconButton(onClick = { filterMenu = true }) {
                        Icon(Icons.Outlined.Tune, stringResource(R.string.filter))
                    }
                }
                DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.all_places)) },
                        trailingIcon = { if (location == null) Icon(Icons.Default.Check, null) },
                        onClick = { location = null; filterMenu = false },
                    )
                    HorizontalDivider()
                    (settings.locations + items.map { it.location }).filter { it.isNotBlank() }.distinct().forEach { loc ->
                        DropdownMenuItem(
                            text = { Text(loc) },
                            trailingIcon = { if (location == loc) Icon(Icons.Default.Check, null) },
                            onClick = { location = loc; filterMenu = false },
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            Text(stringResource(R.string.show_emergency), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.padding(4.dp))
            Switch(checked = settings.showEmergency, onCheckedChange = { v -> vm.updateSettings { it.copy(showEmergency = v) } })
        }

        if (shown.isEmpty()) {
            EmptyStock(hasItems = items.isNotEmpty(), onAdd = onAdd)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 108.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(shown, key = { it.id }) { item ->
                    ItemCard(item, settings.leadDays, today) { onOpen(item) }
                }
            }
        }
    }
}

@Composable
private fun ItemCard(item: Item, leadDays: Int, today: LocalDate, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExpiryBadge(item, leadDays, today)
                Spacer(Modifier.weight(1f))
                if (item.quantity > 1) Text("${item.quantity}×", style = MaterialTheme.typography.labelMedium)
            }
            ProductImage(
                item.imageUri, item.emoji, 76.dp,
                Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp),
            )
            Text(item.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EmptyStock(hasItems: Boolean, onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🥫", fontSize = 56.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(if (hasItems) R.string.nothing_matches else R.string.empty_stock_title),
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        if (!hasItems) {
            Text(
                stringResource(R.string.empty_stock_text),
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAdd) { Text(stringResource(R.string.add_first_product)) }
        }
    }
}
