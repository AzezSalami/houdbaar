package app.houdbaar.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.houdbaar.R
import app.houdbaar.data.Pantry

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab("stock", R.string.tab_stock, Icons.Outlined.Inventory2),
    Tab("calendar", R.string.tab_calendar, Icons.Outlined.CalendarMonth),
    Tab("add", R.string.tab_add, Icons.Outlined.AddCircleOutline),
    Tab("emergency", R.string.tab_emergency, Icons.Outlined.Shield),
    Tab("settings", R.string.tab_settings, Icons.Outlined.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoudbaarRoot(vm: AppViewModel = viewModel()) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "stock"
    var openItemId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun goTab(r: String) = nav.navigate(r) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painterResource(R.drawable.ic_logo), null,
                            Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                    }
                },
                actions = { PantrySwitcher(vm) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    val selected = route.substringBefore('?').substringBefore('/') == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { goTab(tab.route) },
                        icon = { Icon(tab.icon, null) },
                        label = { Text(stringResource(tab.label), maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "stock", modifier = Modifier.padding(padding)) {
            composable("stock") {
                StockScreen(vm, onOpen = { openItemId = it.id }, onAdd = { goTab("add") })
            }
            composable("calendar") { CalendarScreen(vm, onOpen = { openItemId = it.id }) }
            composable(
                "add?group={group}",
                arguments = listOf(navArgument("group") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { entry ->
                AddEditScreen(vm, editId = null, presetGroup = entry.arguments?.getString("group"), onDone = { goTab("stock") })
            }
            composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                AddEditScreen(vm, editId = entry.arguments?.getLong("id"), presetGroup = null, onDone = { nav.popBackStack() })
            }
            composable("emergency") {
                EmergencyScreen(vm, onOpen = { openItemId = it.id }, onAddToGroup = { g -> nav.navigate("add?group=${g.name}") })
            }
            composable("settings") { SettingsScreen(vm) }
        }
    }

    openItemId?.let { id ->
        ItemSheet(
            vm = vm,
            itemId = id,
            onEdit = { openItemId = null; nav.navigate("edit/$id") },
            onDismiss = { openItemId = null },
        )
    }
}

/** The chip at the top right that shows which stock is open, and lets you switch or manage stocks. */
@Composable
private fun PantrySwitcher(vm: AppViewModel) {
    val pantries by vm.pantries.collectAsStateWithLifecycle()
    val current by vm.currentPantry.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    var manage by remember { mutableStateOf(false) }

    AssistChip(
        onClick = { menu = true },
        label = { Text(current?.name ?: "…") },
        trailingIcon = { Icon(Icons.Default.ExpandMore, null, Modifier.size(18.dp)) },
        modifier = Modifier.padding(end = 8.dp),
    )
    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
        pantries.forEach { p ->
            DropdownMenuItem(
                text = { Text(p.name) },
                trailingIcon = { if (p.id == current?.id) Icon(Icons.Default.Check, null) },
                onClick = { vm.selectPantry(p.id); menu = false },
            )
        }
        HorizontalDivider()
        DropdownMenuItem(text = { Text(stringResource(R.string.manage_stocks)) }, onClick = { menu = false; manage = true })
    }
    if (manage) ManagePantriesDialog(vm, pantries, onDismiss = { manage = false })
}

@Composable
private fun ManagePantriesDialog(vm: AppViewModel, pantries: List<Pantry>, onDismiss: () -> Unit) {
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Pantry?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Pantry?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.your_stocks)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.stocks_explainer), style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.fillMaxWidth()) {
                    items(pantries, key = { it.id }) { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, Modifier.weight(1f))
                            IconButton(onClick = { renaming = p; renameText = p.name }) {
                                Icon(Icons.Outlined.Edit, stringResource(R.string.rename))
                            }
                            IconButton(onClick = { deleting = p }, enabled = pantries.size > 1) {
                                Icon(Icons.Outlined.Delete, stringResource(R.string.delete))
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.new_stock_name)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = { vm.addPantry(newName); newName = "" },
                    enabled = newName.isNotBlank(),
                ) { Text(stringResource(R.string.add_stock)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } },
    )

    renaming?.let { p ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(stringResource(R.string.rename)) },
            text = { OutlinedTextField(renameText, { renameText = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { vm.renamePantry(p, renameText); renaming = null }, enabled = renameText.isNotBlank()) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_stock_title, p.name)) },
            text = { Text(stringResource(R.string.delete_stock_text)) },
            confirmButton = { TextButton(onClick = { vm.deletePantry(p); deleting = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
