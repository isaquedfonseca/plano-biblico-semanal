package com.leiturabiblica.jw.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.leiturabiblica.jw.data.bible.BibleData
import com.leiturabiblica.jw.data.bible.JwLanguages
import com.leiturabiblica.jw.data.db.PlanType
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import com.leiturabiblica.jw.data.prefs.WorkbookTargetWeek
import com.leiturabiblica.jw.domain.PlanGenerator
import com.leiturabiblica.jw.domain.WorkbookJsonImporter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val ptLocale: Locale = Locale.Builder().setLanguage("pt").setRegion("PT").build()
private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", ptLocale)
private val fullDateFormatter = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", ptLocale)

fun LocalDate.formatShortPt(): String = format(shortDateFormatter)
fun LocalDate.formatFullPt(): String = format(fullDateFormatter).replaceFirstChar { it.uppercase() }

fun DayOfWeek.labelPt(): String = when (this) {
    DayOfWeek.MONDAY -> "Segunda-feira"
    DayOfWeek.TUESDAY -> "Terça-feira"
    DayOfWeek.WEDNESDAY -> "Quarta-feira"
    DayOfWeek.THURSDAY -> "Quinta-feira"
    DayOfWeek.FRIDAY -> "Sexta-feira"
    DayOfWeek.SATURDAY -> "Sábado"
    DayOfWeek.SUNDAY -> "Domingo"
}

fun DayOfWeek.shortLetterPt(): String = when (this) {
    DayOfWeek.MONDAY -> "S"
    DayOfWeek.TUESDAY -> "T"
    DayOfWeek.WEDNESDAY -> "Q"
    DayOfWeek.THURSDAY -> "Q"
    DayOfWeek.FRIDAY -> "S"
    DayOfWeek.SATURDAY -> "S"
    DayOfWeek.SUNDAY -> "D"
}

@Composable
fun NoteEditorDialog(
    day: ReadingDayEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(day.id) { mutableStateOf(day.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Anotação", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${day.toPassage().formatPt()} · ${day.scheduledDate.formatShortPt()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp),
                placeholder = { Text("Escreva pontos espirituais, aplicações ou notas de meditação...") },
                maxLines = 8
            )
        },
        confirmButton = {
            Button(onClick = { onSave(text) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Row {
                if (day.note.isNotBlank()) {
                    TextButton(onClick = { onSave("") }) {
                        Text("Apagar", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}

@Composable
fun LanguagePickerDialog(
    currentWtLocale: String,
    onDismiss: () -> Unit,
    onSelectLocale: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var customCode by remember { mutableStateOf("") }

    val filtered = remember(search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) JwLanguages.PRESETS
        else JwLanguages.PRESETS.filter {
            it.displayName.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                it.wtLocale.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Idioma da Bíblia de Estudo") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Pesquisar idioma ou código...") }
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    items(filtered) { lang ->
                        val selected = lang.wtLocale.equals(currentWtLocale, ignoreCase = true)
                        ListItem(
                            headlineContent = { Text(lang.displayName) },
                            supportingContent = { Text("${lang.nativeName} · wtlocale=${lang.wtLocale}") },
                            trailingContent = {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Selecionado",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            modifier = Modifier.clickable {
                                onSelectLocale(lang.wtLocale)
                            }
                        )
                        HorizontalDivider()
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Outro código wtlocale (opcional):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customCode,
                        onValueChange = { customCode = it.uppercase().take(8) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("Ex.: TPO, E, S") }
                    )
                    OutlinedButton(
                        onClick = {
                            if (customCode.isNotBlank()) {
                                onSelectLocale(customCode.trim())
                            }
                        },
                        enabled = customCode.isNotBlank()
                    ) {
                        Text("Usar")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

@Composable
fun CycleStartDayPickerDialog(
    currentDay: DayOfWeek,
    onDismiss: () -> Unit,
    onSelectDay: (DayOfWeek) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dia de início do ciclo") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDay(day) }
                            .heightIn(min = 44.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = day == currentDay,
                            onClick = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (day == DayOfWeek.WEDNESDAY) "${day.labelPt()} (Padrão)" else day.labelPt(),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CreatePlanDialog(
    defaultCycleStartDay: DayOfWeek,
    defaultTargetWeek: WorkbookTargetWeek,
    onDismiss: () -> Unit,
    onCreateWorkbook: (
        name: String,
        activeDaysMask: Int,
        startFromTodayCycle: Boolean,
        cycleStartDay: DayOfWeek,
        targetNextWeek: Boolean
    ) -> Unit,
    onCreateRange: (
        name: String,
        type: PlanType,
        startBook: Int,
        endBook: Int,
        startDate: LocalDate,
        durationDays: Int,
        activeDaysMask: Int
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(PlanType.JW_WORKBOOK) }
    var name by remember { mutableStateOf("Leitura Semanal (Manual)") }
    var activeDaysMask by remember { mutableIntStateOf(PlanGenerator.ALL_DAYS_MASK) }
    var startFromTodayCycle by remember { mutableStateOf(true) }
    var cycleStartDay by remember { mutableStateOf(defaultCycleStartDay) }
    var cycleDayExpanded by remember { mutableStateOf(false) }
    var targetWeek by remember { mutableStateOf(defaultTargetWeek) }
    var durationDaysText by remember { mutableStateOf("365") }
    var startBook by remember { mutableIntStateOf(1) }
    var endBook by remember { mutableIntStateOf(66) }
    var startBookExpanded by remember { mutableStateOf(false) }
    var endBookExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Plano de Leitura") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do plano") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tipo de plano", style = MaterialTheme.typography.titleMedium)
                PlanType.entries.forEach { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedType = type
                                when (type) {
                                    PlanType.JW_WORKBOOK -> name = "Leitura Semanal (Manual)"
                                    PlanType.FULL_BIBLE -> {
                                        name = "Bíblia Inteira em 1 Ano"
                                        startBook = 1
                                        endBook = 66
                                        durationDaysText = "365"
                                    }
                                    PlanType.NEW_TESTAMENT -> {
                                        name = "Escrituras Gregas (NT)"
                                        startBook = 40
                                        endBook = 66
                                        durationDaysText = "90"
                                    }
                                    PlanType.CUSTOM -> {
                                        name = "Plano Personalizado"
                                        startBook = 19
                                        endBook = 20
                                        durationDaysText = "60"
                                    }
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedType == type,
                            onClick = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(type.labelPt, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                if (selectedType == PlanType.JW_WORKBOOK) {
                    ExposedDropdownMenuBox(
                        expanded = cycleDayExpanded,
                        onExpandedChange = { cycleDayExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = cycleStartDay.labelPt(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Dia de início do ciclo") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(cycleDayExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = cycleDayExpanded,
                            onDismissRequest = { cycleDayExpanded = false }
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                DropdownMenuItem(
                                    text = { Text(day.labelPt()) },
                                    onClick = {
                                        cycleStartDay = day
                                        cycleDayExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text("Semana do Manual a ler no ciclo", style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        WorkbookTargetWeek.entries.forEachIndexed { idx, opt ->
                            SegmentedButton(
                                selected = targetWeek == opt,
                                onClick = { targetWeek = opt },
                                shape = SegmentedButtonDefaults.itemShape(idx, WorkbookTargetWeek.entries.size)
                            ) {
                                Text(opt.labelPt)
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { startFromTodayCycle = !startFromTodayCycle }
                    ) {
                        Checkbox(
                            checked = startFromTodayCycle,
                            onCheckedChange = { startFromTodayCycle = it }
                        )
                        Text(
                            "Começar a partir do ciclo atual",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Prazo total (dias)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedType == PlanType.CUSTOM) {
                        ExposedDropdownMenuBox(
                            expanded = startBookExpanded,
                            onExpandedChange = { startBookExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = BibleData.getBook(startBook).namePt,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Livro inicial") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(startBookExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = startBookExpanded,
                                onDismissRequest = { startBookExpanded = false }
                            ) {
                                BibleData.BOOKS.forEach { book ->
                                    DropdownMenuItem(
                                        text = { Text("${book.number}. ${book.namePt}") },
                                        onClick = {
                                            startBook = book.number
                                            if (endBook < startBook) endBook = startBook
                                            startBookExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = endBookExpanded,
                            onExpandedChange = { endBookExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = BibleData.getBook(endBook).namePt,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Livro final") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(endBookExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = endBookExpanded,
                                onDismissRequest = { endBookExpanded = false }
                            ) {
                                BibleData.BOOKS.filter { it.number >= startBook }.forEach { book ->
                                    DropdownMenuItem(
                                        text = { Text("${book.number}. ${book.namePt}") },
                                        onClick = {
                                            endBook = book.number
                                            endBookExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Text("Dias de leitura na semana", style = MaterialTheme.typography.titleMedium)
                WeekdayMaskSelector(
                    mask = activeDaysMask,
                    onMaskChange = { activeDaysMask = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeMask = if (activeDaysMask == 0) PlanGenerator.ALL_DAYS_MASK else activeDaysMask
                    if (selectedType == PlanType.JW_WORKBOOK) {
                        onCreateWorkbook(
                            name,
                            safeMask,
                            startFromTodayCycle,
                            cycleStartDay,
                            targetWeek == WorkbookTargetWeek.NEXT_WEEK
                        )
                    } else {
                        val duration = durationDaysText.toIntOrNull()?.coerceIn(1, 3650) ?: 365
                        val (bStart, bEnd) = when (selectedType) {
                            PlanType.FULL_BIBLE -> 1 to 66
                            PlanType.NEW_TESTAMENT -> 40 to 66
                            else -> startBook to endBook
                        }
                        onCreateRange(name, selectedType, bStart, bEnd, LocalDate.now(), duration, safeMask)
                    }
                }
            ) {
                Text("Criar Plano")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeekdayMaskSelector(
    mask: Int,
    onMaskChange: (Int) -> Unit
) {
    val labels = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val bit = 1 shl idx
            val selected = (mask and bit) != 0
            FilterChip(
                selected = selected,
                onClick = {
                    val next = if (selected) mask and bit.inv() else mask or bit
                    if (next != 0) onMaskChange(next)
                },
                label = { Text(label) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkbookWeekDialog(
    defaultWeekStart: LocalDate,
    onDismiss: () -> Unit,
    onFetchWeekOnline: (weekMonday: LocalDate) -> Unit,
    onAddWeek: (weekStart: LocalDate, bookNumber: Int, startChapter: Int, endChapter: Int, label: String?) -> Unit
) {
    var selectedBookNumber by remember { mutableIntStateOf(40) }
    var startChapterText by remember { mutableStateOf("1") }
    var endChapterText by remember { mutableStateOf("2") }
    var labelText by remember { mutableStateOf("") }
    var weekOffset by remember { mutableIntStateOf(0) }
    var bookExpanded by remember { mutableStateOf(false) }

    val selectedBook = BibleData.getBook(selectedBookNumber)
    val chosenMonday = defaultWeekStart
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .plusWeeks(weekOffset.toLong())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar Semana ao Manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Semana oficial (Seg–Dom): ${chosenMonday.formatShortPt()} – ${chosenMonday.plusDays(6).formatShortPt()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { weekOffset-- }, modifier = Modifier.weight(1f)) {
                        Text("-1 semana")
                    }
                    OutlinedButton(onClick = { weekOffset++ }, modifier = Modifier.weight(1f)) {
                        Text("+1 semana")
                    }
                }

                OutlinedButton(
                    onClick = { onFetchWeekOnline(chosenMonday) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Buscar esta semana em wol.jw.org")
                }

                ExposedDropdownMenuBox(
                    expanded = bookExpanded,
                    onExpandedChange = { bookExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${selectedBook.number}. ${selectedBook.namePt}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Livro bíblico (manual)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bookExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = bookExpanded,
                        onDismissRequest = { bookExpanded = false }
                    ) {
                        BibleData.BOOKS.forEach { book ->
                            DropdownMenuItem(
                                text = { Text("${book.number}. ${book.namePt} (${book.chapterCount} cap.)") },
                                onClick = {
                                    selectedBookNumber = book.number
                                    startChapterText = "1"
                                    endChapterText = book.chapterCount.coerceAtMost(3).toString()
                                    bookExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startChapterText,
                        onValueChange = { startChapterText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Cap. inicial") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = endChapterText,
                        onValueChange = { endChapterText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Cap. final") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text("Etiqueta opcional (ex.: Celebração)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sCh = (startChapterText.toIntOrNull() ?: 1).coerceIn(1, selectedBook.chapterCount)
                    val eCh = (endChapterText.toIntOrNull() ?: sCh).coerceIn(sCh, selectedBook.chapterCount)
                    onAddWeek(chosenMonday, selectedBookNumber, sCh, eCh, labelText.takeIf { it.isNotBlank() })
                }
            ) {
                Text("Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun ImportWeeksJsonDialog(
    onDismiss: () -> Unit,
    onImportJsonUrl: (String) -> Unit,
    onImportJsonText: (String) -> Unit
) {
    var urlText by remember { mutableStateOf("") }
    var jsonText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Importar Semanas (JSON)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1. A partir de um URL JSON (ex.: GitHub Raw):",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = { Text("URL HTTPS do ficheiro JSON") },
                    placeholder = { Text("https://.../semanas.json") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onImportJsonUrl(urlText) },
                    enabled = urlText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Importar do URL")
                }

                HorizontalDivider()

                Text(
                    text = "2. Ou cole o conteúdo JSON abaixo:",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    label = { Text("Conteúdo JSON") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp),
                    maxLines = 8
                )
                TextButton(
                    onClick = { jsonText = WorkbookJsonImporter.SAMPLE_JSON_TEMPLATE }
                ) {
                    Text("Preencher com exemplo 2028")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onImportJsonText(jsonText) },
                enabled = jsonText.isNotBlank()
            ) {
                Text("Importar JSON")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}
