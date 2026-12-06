package com.leiturabiblica.jw.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leiturabiblica.jw.data.bible.BiblePassage
import com.leiturabiblica.jw.data.bible.JwLanguages
import com.leiturabiblica.jw.data.db.PlanType
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import com.leiturabiblica.jw.data.db.ReadingPlanEntity
import com.leiturabiblica.jw.ui.MainUiState
import com.leiturabiblica.jw.ui.components.formatFullPt
import com.leiturabiblica.jw.ui.components.formatShortPt
import com.leiturabiblica.jw.ui.components.labelPt
import com.leiturabiblica.jw.ui.components.shortLetterPt
import java.time.temporal.ChronoUnit

@Composable
fun TodayScreen(
    state: MainUiState,
    onSelectPlan: (Long) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenInJwLibrary: (BiblePassage) -> Unit,
    onToggleComplete: (ReadingDayEntity) -> Unit,
    onEditNote: (ReadingDayEntity) -> Unit,
    onRecalculate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var planMenuExpanded by remember { mutableStateOf(false) }
    val currentLanguage = remember(state.prefs.wtLocale) {
        JwLanguages.resolve(state.prefs.wtLocale)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabeçalho com seletor de plano e idioma do JW Library
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    AssistChip(
                        onClick = { planMenuExpanded = true },
                        label = {
                            Text(
                                text = state.activePlan?.name ?: "Selecionar plano",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    )
                    DropdownMenu(
                        expanded = planMenuExpanded,
                        onDismissRequest = { planMenuExpanded = false }
                    ) {
                        state.plans.forEach { plan: ReadingPlanEntity ->
                            DropdownMenuItem(
                                text = { Text(plan.name) },
                                onClick = {
                                    onSelectPlan(plan.id)
                                    planMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                AssistChip(
                    onClick = onOpenLanguagePicker,
                    label = { Text(currentLanguage.wtLocale) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = "Idioma",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }

        // Resumo de sequência e ciclo atual
        item {
            StreakAndWeekCard(state = state)
        }

        // Alerta de leituras em atraso
        if (state.overdueCount > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.overdueCount} leitura(s) em atraso",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Redistribua automaticamente pelos dias restantes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        FilledTonalButton(onClick = onRecalculate) {
                            Icon(
                                Icons.Default.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Recalcular")
                        }
                    }
                }
            }
        }

        // Cartão principal: Leitura de Hoje
        item {
            Text(
                text = "Leitura de Hoje · ${state.today.formatFullPt()}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (state.todayReadings.isEmpty()) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Sem leitura agendada para hoje",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Consulte o separador Plano ou crie um novo plano de leitura.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.todayReadings, key = { it.id }) { day ->
                TodayHeroCard(
                    day = day,
                    activePlan = state.activePlan,
                    languageName = currentLanguage.displayName,
                    onOpenInJwLibrary = { onOpenInJwLibrary(day.toPassage()) },
                    onToggleComplete = { onToggleComplete(day) },
                    onEditNote = { onEditNote(day) }
                )
            }
        }

        // Lista do Ciclo Atual
        if (state.currentWeekReadings.isNotEmpty()) {
            item {
                val firstDay = state.currentWeekReadings.first()
                val weekTitle = firstDay.weekTitle
                val officialWeekStart = firstDay.weekStartDate
                val targetLabel = if (state.activePlan?.targetNextWeek == true) {
                    "Semana seguinte"
                } else {
                    "Semana corrente"
                }
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = "Ciclo Atual (${state.currentCycleStart.formatShortPt()} – ${state.currentCycleEnd.formatShortPt()})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!weekTitle.isNullOrBlank()) {
                        val officialRange = officialWeekStart?.let {
                            " · ${it.formatShortPt()}–${it.plusDays(6).formatShortPt()}"
                        } ?: ""
                        Text(
                            text = "Manual ($targetLabel$officialRange): $weekTitle",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(state.currentWeekReadings, key = { "week_${it.id}" }) { day ->
                WeekReadingRow(
                    day = day,
                    isToday = day.scheduledDate == state.today,
                    onToggleComplete = { onToggleComplete(day) },
                    onOpenInJwLibrary = { onOpenInJwLibrary(day.toPassage()) },
                    onEditNote = { onEditNote(day) }
                )
            }
        }
    }
}

@Composable
private fun StreakAndWeekCard(state: MainUiState) {
    val stats = state.progressStats
    val cycleDays = remember(state.cycleStartDay) {
        (0..6).map { offset -> state.cycleStartDay.plus(offset.toLong()) }
    }
    val todayIdx = ChronoUnit.DAYS.between(state.currentCycleStart, state.today).toInt()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${stats.currentStreak} dia(s) seguidos",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "${(stats.planPercent * 100).toInt()}% do plano",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { stats.planPercent },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            if (state.activePlan?.planType == PlanType.JW_WORKBOOK) {
                val targetText = if (state.activePlan.targetNextWeek) "Semana seguinte" else "Semana corrente"
                Text(
                    text = "Ciclo a partir de ${state.cycleStartDay.labelPt()} · $targetText",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                cycleDays.forEachIndexed { idx, dow ->
                    val done = stats.currentWeekCompleted.getOrElse(idx) { false }
                    val isToday = idx == todayIdx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        done -> MaterialTheme.colorScheme.tertiary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Lido",
                                    tint = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = dow.shortLetterPt(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isToday) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayHeroCard(
    day: ReadingDayEntity,
    activePlan: ReadingPlanEntity?,
    languageName: String,
    onOpenInJwLibrary: () -> Unit,
    onToggleComplete: () -> Unit,
    onEditNote: () -> Unit
) {
    val passage = day.toPassage()
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (day.isCompleted) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!day.weekTitle.isNullOrBlank()) {
                val weekMeta = buildString {
                    append(day.weekTitle)
                    day.weekStartDate?.let { ws ->
                        append(" · Reunião ${ws.formatShortPt()}–${ws.plusDays(6).formatShortPt()}")
                    }
                    if (activePlan?.planType == PlanType.JW_WORKBOOK && activePlan.targetNextWeek) {
                        append(" (Seguinte)")
                    }
                }
                Text(
                    text = weekMeta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = passage.formatPt(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${day.verseCount} versículos · Bíblia de Estudo ($languageName)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onOpenInJwLibrary,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Abrir no JW Library (Bíblia de Estudo)")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.weight(1f),
                    colors = if (day.isCompleted) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    }
                ) {
                    Icon(
                        if (day.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (day.isCompleted) "Lido" else "Marcar lido")
                }

                OutlinedButton(
                    onClick = onEditNote,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        if (day.note.isNotBlank()) Icons.Default.EditNote else Icons.AutoMirrored.Filled.NoteAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (day.note.isNotBlank()) "Ver nota" else "Anotar")
                }
            }

            if (day.note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditNote() }
                ) {
                    Text(
                        text = day.note,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekReadingRow(
    day: ReadingDayEntity,
    isToday: Boolean,
    onToggleComplete: () -> Unit,
    onOpenInJwLibrary: () -> Unit,
    onEditNote: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isToday) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = day.isCompleted,
                onCheckedChange = { onToggleComplete() }
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenInJwLibrary() }
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = day.toPassage().formatPt(),
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (day.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = "${day.scheduledDate.formatFullPt()} · ${day.verseCount} vers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEditNote) {
                Icon(
                    if (day.note.isNotBlank()) Icons.Default.EditNote else Icons.AutoMirrored.Filled.NoteAdd,
                    contentDescription = "Anotação",
                    tint = if (day.note.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            IconButton(onClick = onOpenInJwLibrary) {
                Icon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Abrir no JW Library",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
