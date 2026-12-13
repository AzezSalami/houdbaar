package app.houdbaar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.houdbaar.R
import app.houdbaar.data.Item
import app.houdbaar.ui.theme.LocalBadgeColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private fun YearMonth.index() = year * 12 + monthValue - 1
private fun monthOf(index: Int): YearMonth = YearMonth.of(index / 12, index % 12 + 1)

@Composable
fun CalendarScreen(vm: AppViewModel, onOpen: (Item) -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var monthIndex by rememberSaveable { mutableIntStateOf(YearMonth.from(today).index()) }
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val month = monthOf(monthIndex)

    val byDate: Map<LocalDate, List<Item>> = items.groupBy { it.expiry }
    val monthsWithItems = byDate.keys.map { YearMonth.from(it).index() }.toSortedSet()
    val previous = monthsWithItems.lastOrNull { it < monthIndex }
    val next = monthsWithItems.firstOrNull { it > monthIndex }

    val daysInMonth = byDate.keys.filter { YearMonth.from(it) == month }.sorted()
    val listedDays = selectedDay?.let { d -> daysInMonth.filter { it.toEpochDay() == d } } ?: daysInMonth
    val locale = Locale.getDefault()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { monthIndex--; selectedDay = null }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_month))
                }
                Text(
                    month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).replaceFirstChar { it.titlecase(locale) },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                IconButton(onClick = { monthIndex++; selectedDay = null }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_month))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                AssistChip(
                    onClick = { previous?.let { monthIndex = it; selectedDay = null } },
                    enabled = previous != null,
                    label = { Text("« " + stringResource(R.string.previous_products)) },
                )
                AssistChip(
                    onClick = { next?.let { monthIndex = it; selectedDay = null } },
                    enabled = next != null,
                    label = { Text(stringResource(R.string.next_products) + " »") },
                )
            }
        }
        item { MonthGrid(month, today, byDate, selectedDay) { d -> selectedDay = if (selectedDay == d) null else d } }

        if (listedDays.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.nothing_this_month),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp).fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        listedDays.forEach { date ->
            item(key = "h$date") { SectionLabel(longDate(date)) }
            items(byDate[date].orEmpty(), key = { it.id }) { item -> ItemRow(item, settings.leadDays) { onOpen(item) } }
        }
        if (selectedDay != null) {
            item {
                TextButton(onClick = { selectedDay = null }) { Text(stringResource(R.string.show_whole_month)) }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    byDate: Map<LocalDate, List<Item>>,
    selectedDay: Long?,
    onDay: (Long) -> Unit,
) {
    val locale = Locale.getDefault()
    val badges = LocalBadgeColors.current
    Column(Modifier.padding(vertical = 8.dp)) {
        Row {
            DayOfWeek.values().forEach { d ->
                Text(
                    d.getDisplayName(TextStyle.SHORT, locale).replace(".", "").take(2).replaceFirstChar { it.titlecase(locale) },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val leading = month.atDay(1).dayOfWeek.value - 1 // Monday first
        val cells = leading + month.lengthOfMonth()
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row {
                for (c in 0 until 7) {
                    val dayNumber = r * 7 + c - leading + 1
                    Box(Modifier.weight(1f).aspectRatio(0.85f).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (dayNumber in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayNumber)
                            val dayItems = byDate[date].orEmpty()
                            val isToday = date == today
                            val selected = selectedDay == date.toEpochDay()
                            val border = when {
                                dayItems.isEmpty() -> null
                                date.isBefore(today) -> badges.expiredFg
                                date.toEpochDay() - today.toEpochDay() <= 7 -> badges.soonFg
                                else -> MaterialTheme.colorScheme.outline
                            }
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(if (selected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier)
                                    .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(10.dp)) else Modifier)
                                    .then(if (dayItems.isNotEmpty()) Modifier.clickable { onDay(date.toEpochDay()) } else Modifier),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    Modifier.size(26.dp).clip(CircleShape)
                                        .then(if (isToday) Modifier.background(MaterialTheme.colorScheme.primary) else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "$dayNumber",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isToday || dayItems.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                dayItems.firstOrNull()?.let { first ->
                                    ProductImage(first.imageUri, first.emoji, 16.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
