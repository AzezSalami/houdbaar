package app.houdbaar.ui

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.houdbaar.R
import app.houdbaar.data.Item
import app.houdbaar.domain.EmergencyGroup
import app.houdbaar.ui.theme.LocalBadgeColors
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---- Text helpers -----------------------------------------------------------------------

/** "today", "tomorrow", "in 3 days", "2 days ago". */
fun relativeDays(res: Resources, days: Long): String = when {
    days == 0L -> res.getString(R.string.today)
    days == 1L -> res.getString(R.string.tomorrow)
    days > 1 -> res.getQuantityString(R.plurals.in_days, days.toInt(), days.toInt())
    days == -1L -> res.getString(R.string.yesterday)
    else -> res.getQuantityString(R.plurals.days_ago, (-days).toInt(), (-days).toInt())
}

fun shortDate(date: LocalDate, today: LocalDate = LocalDate.now()): String {
    val pattern = if (date.year == today.year) "d MMM" else "d MMM yyyy"
    return date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault())).replace(".", "")
}

fun longDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault()))

@StringRes
fun EmergencyGroup.labelRes(): Int = when (this) {
    EmergencyGroup.WATER -> R.string.group_water
    EmergencyGroup.GRAINS -> R.string.group_grains
    EmergencyGroup.VEG_LEGUMES -> R.string.group_veg
    EmergencyGroup.FRUIT_NUTS -> R.string.group_fruit
    EmergencyGroup.DAIRY -> R.string.group_dairy
    EmergencyGroup.PROTEIN -> R.string.group_protein
    EmergencyGroup.FATS -> R.string.group_fats
}

// ---- Components -------------------------------------------------------------------------

/** Small pill showing how long a product keeps; orange when it's soon, red when it's past the date. */
@Composable
fun ExpiryBadge(item: Item, leadDays: Int, today: LocalDate = LocalDate.now()) {
    val colors = LocalBadgeColors.current
    val days = item.daysLeft(today)
    val res = LocalContext.current.resources
    val (bg, fg, text) = when {
        days < 0 -> Triple(colors.expiredBg, colors.expiredFg, stringResource(R.string.expired))
        days <= maxOf(leadDays, 2).toLong() -> Triple(
            colors.soonBg, colors.soonFg,
            when (days) {
                0L -> res.getString(R.string.today)
                1L -> res.getString(R.string.tomorrow)
                else -> res.getQuantityString(R.plurals.days_short, days.toInt(), days.toInt())
            },
        )
        else -> Triple(colors.laterBg, colors.laterFg, shortDate(item.expiry, today))
    }
    Text(
        text = text,
        color = fg,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** The product's photo, or its emoji if there is no photo. */
@Composable
fun ProductImage(imageUri: String?, emoji: String, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (!imageUri.isNullOrBlank()) {
            AsyncImage(
                model = imageUri,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size).clip(RoundedCornerShape(8.dp)),
            )
        } else {
            Text(emoji, fontSize = (size.value * 0.62f).sp)
        }
    }
}

/** A product as a row: used in the calendar and emergency-stock lists. */
@Composable
fun ItemRow(item: Item, leadDays: Int, onClick: () -> Unit) {
    val pieces = stringResource(R.string.pieces, item.quantity)
    val details = listOfNotNull(
        item.content.ifBlank { null },
        item.location.ifBlank { null },
        if (item.quantity > 1) pieces else null,
    ).joinToString(" · ")
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.padding(vertical = 4.dp),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductImage(item.imageUri, item.emoji, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (details.isNotEmpty()) {
                    Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                ExpiryBadge(item, leadDays)
                Text(shortDate(item.expiry), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, min: Int = 1, max: Int = 999) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalIconButton(onClick = { onChange((value - 1).coerceAtLeast(min)) }, enabled = value > min) {
            Icon(Icons.Default.Remove, stringResource(R.string.less))
        }
        Text("$value", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(36.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilledTonalIconButton(onClick = { onChange((value + 1).coerceAtMost(max)) }, enabled = value < max) {
            Icon(Icons.Default.Add, stringResource(R.string.more))
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}
