package app.houdbaar.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.houdbaar.R
import app.houdbaar.data.BarcodeLookup
import app.houdbaar.data.Catalog
import app.houdbaar.data.CatalogEntry
import app.houdbaar.data.Item
import app.houdbaar.domain.Amounts
import app.houdbaar.domain.EmergencyGroup
import app.houdbaar.domain.VoiceParser
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/** Everything the user is filling in. */
private class ProductForm {
    var name by mutableStateOf("")
    var quantity by mutableIntStateOf(1)
    var content by mutableStateOf("")
    var location by mutableStateOf("")
    var expiry by mutableStateOf(LocalDate.now().plusDays(7))
    var expiryTouched by mutableStateOf(false)
    var imageUri by mutableStateOf<String?>(null)
    var emoji by mutableStateOf<String?>(null)
    var group by mutableStateOf<EmergencyGroup?>(null)
    var amountText by mutableStateOf("")
    var barcode by mutableStateOf<String?>(null)

    fun fill(i: Item) {
        name = i.name; quantity = i.quantity; content = i.content; location = i.location
        expiry = i.expiry; expiryTouched = true; imageUri = i.imageUri; emoji = i.emoji
        group = EmergencyGroup.fromKey(i.emergencyGroup)
        amountText = if (i.amountPerUnit > 0) Amounts.format(i.amountPerUnit) else ""
        barcode = i.barcode
    }

    fun fillFrom(entry: CatalogEntry) {
        name = entry.name()
        emoji = entry.emoji
        if (content.isBlank()) content = entry.content
        group = entry.group
        amountText = if (entry.amount > 0) Amounts.format(entry.amount) else ""
        if (!expiryTouched) expiry = LocalDate.now().plusDays(entry.shelfDays.toLong())
    }

    fun fillFrom(l: BarcodeLookup) {
        barcode = l.barcode
        name = l.name
        content = l.content
        emoji = l.emoji
        imageUri = l.imageUri
        group = EmergencyGroup.fromKey(l.emergencyGroup)
        amountText = if (l.amountPerUnit > 0) Amounts.format(l.amountPerUnit) else ""
        l.location?.takeIf { it.isNotBlank() }?.let { location = it }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(vm: AppViewModel, editId: Long?, presetGroup: String?, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val form = remember(editId) { ProductForm() }
    var original by remember { mutableStateOf<Item?>(null) }
    var busy by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf<String?>(null) }
    var sentence by remember { mutableStateOf("") }
    var showSentence by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var nameFocused by remember { mutableStateOf(false) }

    LaunchedEffect(editId) {
        if (editId != null) vm.item(editId)?.let { original = it; form.fill(it) }
        else {
            EmergencyGroup.fromKey(presetGroup)?.let { form.group = it }
            if (form.location.isBlank()) form.location = settings.locations.firstOrNull().orEmpty()
        }
    }

    fun understand(text: String) {
        val parsed = VoiceParser.parse(text)
        heard = text
        if (parsed.name.isNotBlank()) {
            val entry = Catalog.exact(parsed.name)
            if (entry != null) form.fillFrom(entry) else {
                form.name = parsed.name
                form.emoji = null
            }
        }
        parsed.quantity?.let { form.quantity = it }
        parsed.expiry?.let { form.expiry = it; form.expiryTouched = true }
    }

    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { understand(it) }
    }
    fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            .putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.voice_prompt))
        try {
            voice.launch(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.voice_unavailable, Toast.LENGTH_LONG).show()
            showSentence = true
        }
    }

    fun startScan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
            .build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { code ->
                val raw = code.rawValue ?: return@addOnSuccessListener
                scope.launch {
                    busy = true
                    val result = vm.lookupBarcode(raw)
                    busy = false
                    if (result != null) {
                        form.fillFrom(result)
                        heard = null
                    } else {
                        form.barcode = raw
                        Toast.makeText(context, R.string.barcode_not_found, Toast.LENGTH_LONG).show()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(context, R.string.scan_failed, Toast.LENGTH_LONG).show()
            }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { vm.importPhoto(uri)?.let { form.imageUri = it } }
    }

    fun save() {
        val name = form.name.trim()
        if (name.isEmpty()) {
            Toast.makeText(context, R.string.name_required, Toast.LENGTH_SHORT).show()
            return
        }
        val amount = form.amountText.replace(',', '.').toDoubleOrNull() ?: Amounts.parse(form.content) ?: 0.0
        val item = Item(
            id = original?.id ?: 0,
            pantryId = original?.pantryId ?: 0,
            name = name,
            barcode = form.barcode,
            content = form.content.trim(),
            quantity = form.quantity,
            location = form.location,
            expiryEpochDay = form.expiry.toEpochDay(),
            imageUri = form.imageUri,
            emoji = form.emoji ?: Catalog.guessEmoji(name),
            emergencyGroup = form.group?.name,
            amountPerUnit = if (form.group != null) amount else 0.0,
            notified = original?.notified ?: false,
            addedAt = original?.addedAt ?: System.currentTimeMillis(),
        )
        vm.save(item, original)
        if (original == null) Toast.makeText(context, context.getString(R.string.added, name), Toast.LENGTH_SHORT).show()
        onDone()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(if (editId == null) R.string.add_title else R.string.edit_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        if (editId == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeButton(Icons.Outlined.QrCodeScanner, stringResource(R.string.scan), Modifier.weight(1f)) { startScan() }
                ModeButton(Icons.Outlined.Mic, stringResource(R.string.speak), Modifier.weight(1f)) { startVoice() }
                ModeButton(Icons.Outlined.Keyboard, stringResource(R.string.sentence), Modifier.weight(1f)) { showSentence = !showSentence }
            }
            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.looking_up))
                }
            }
            if (showSentence) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.sentence_help), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.voice_example), style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = sentence, onValueChange = { sentence = it },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { if (sentence.isNotBlank()) understand(sentence) }),
                        )
                        FilledTonalButton(onClick = { understand(sentence) }, enabled = sentence.isNotBlank()) {
                            Text(stringResource(R.string.understand))
                        }
                    }
                }
            }
            heard?.let { text ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(stringResource(R.string.you_said, text), style = MaterialTheme.typography.bodySmall)
                        Text(
                            stringResource(R.string.understood, form.quantity, form.name.ifBlank { "?" }, shortDate(form.expiry)),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(stringResource(R.string.check_and_save), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Picture + name
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                if (form.imageUri == null && form.name.isBlank()) {
                    Icon(Icons.Outlined.AddAPhoto, stringResource(R.string.choose_photo), Modifier.size(56.dp))
                } else {
                    ProductImage(form.imageUri, form.emoji ?: Catalog.guessEmoji(form.name), 56.dp)
                }
            }
            if (form.imageUri != null) {
                IconButton(onClick = { form.imageUri = null }) { Icon(Icons.Outlined.Close, stringResource(R.string.remove_photo)) }
            } else Spacer(Modifier.width(12.dp))
            OutlinedTextField(
                value = form.name,
                onValueChange = { form.name = it; form.emoji = null },
                label = { Text(stringResource(R.string.product)) },
                placeholder = { Text(stringResource(R.string.product_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                trailingIcon = {
                    IconButton(onClick = { startVoice() }) { Icon(Icons.Outlined.Mic, stringResource(R.string.speak)) }
                },
                modifier = Modifier.weight(1f).onFocusChanged { nameFocused = it.isFocused },
            )
        }
        val suggestions = if (nameFocused) Catalog.search(form.name).filter { it.name() != form.name } else emptyList()
        if (suggestions.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { s ->
                    SuggestionChip(onClick = { form.fillFrom(s) }, label = { Text("${s.emoji} ${s.name()}") })
                }
            }
        }

        // Expiry date
        SectionLabel(stringResource(R.string.expiry_date))
        OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.CalendarMonth, null)
            Spacer(Modifier.width(8.dp))
            Text(longDate(form.expiry))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val today = LocalDate.now()
            listOf(
                R.string.plus_3_days to today.plusDays(3),
                R.string.plus_1_week to today.plusWeeks(1),
                R.string.plus_1_month to today.plusMonths(1),
                R.string.plus_6_months to today.plusMonths(6),
                R.string.plus_1_year to today.plusYears(1),
                R.string.plus_2_years to today.plusYears(2),
            ).forEach { (label, date) ->
                FilterChip(
                    selected = form.expiry == date,
                    onClick = { form.expiry = date; form.expiryTouched = true },
                    label = { Text(stringResource(label)) },
                )
            }
        }

        // Quantity + content
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.quantity), Modifier.weight(1f))
            Stepper(form.quantity, { form.quantity = it })
        }
        OutlinedTextField(
            value = form.content,
            onValueChange = { form.content = it },
            label = { Text(stringResource(R.string.content)) },
            placeholder = { Text("500 g") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        // Location
        SectionLabel(stringResource(R.string.location))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (settings.locations + listOfNotNull(form.location.ifBlank { null })).distinct().forEach { loc ->
                FilterChip(
                    selected = form.location == loc,
                    onClick = { form.location = if (form.location == loc) "" else loc },
                    label = { Text(loc) },
                )
            }
        }

        // Emergency stock
        SectionLabel(stringResource(R.string.emergency_group))
        Text(stringResource(R.string.emergency_group_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = form.group == null, onClick = { form.group = null }, label = { Text(stringResource(R.string.none)) })
            EmergencyGroup.entries.forEach { g ->
                FilterChip(
                    selected = form.group == g,
                    onClick = { form.group = g },
                    label = { Text("${g.emoji} ${stringResource(g.labelRes())}") },
                )
            }
        }
        form.group?.let { g ->
            val auto = Amounts.parse(form.content)
            OutlinedTextField(
                value = form.amountText,
                onValueChange = { form.amountText = it },
                label = { Text(stringResource(R.string.amount_per_piece, g.unit.symbol)) },
                placeholder = { Text(auto?.let { Amounts.format(it) } ?: "0") },
                supportingText = { Text(stringResource(R.string.amount_help)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(4.dp))
        Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(if (editId == null) R.string.add_to_stock else R.string.save))
        }
        if (editId != null) {
            TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = form.expiry.toEpochDay() * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        form.expiry = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        form.expiryTouched = true
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun ModeButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = modifier.height(64.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null)
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
