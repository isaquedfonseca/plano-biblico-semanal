package com.leiturabiblica.jw.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.leiturabiblica.jw.data.bible.BiblePassage
import com.leiturabiblica.jw.data.db.PlanType
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import com.leiturabiblica.jw.data.db.ReadingPlanEntity
import com.leiturabiblica.jw.ui.MainUiState
import com.leiturabiblica.jw.ui.components.formatFullPt
import com.leiturabiblica.jw.ui.components.formatShortPt
import com.leiturabiblica.jw.ui.components.labelPt
import java.time.LocalDate

private enum class PlanFilter(val labelPt: String) {
    ALL("Todos"),
    PENDING("Pendentes"),
    DONE("Concluídos"),
    NOTES("Com notas")
}

@Composable
fun PlanScreen(
    state: MainUiState,
    onSelectPlan: (Long) -> Unit,
    onNewPlanClick: () -> Unit,
    onSyncNewWeeksClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onAddManualWeekClick: () -> Unit,
    onRenamePlan: (Long, String) -> Unit,
    onDeletePlan: (Long) -> Unit,
    onRecalculate: () -> Unit,
    onToggleComplete: (ReadingDayEntity) -> Unit,
    onOpenInJwLibrary: (BiblePassage) -> Unit,
    onEditNote: (ReadingDayEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(PlanFilter.ALL) }
    var renameTarget by remember { mutableStateOf<ReadingPlanEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ReadingPlanEntity?>(null) }

    val filteredDays = remember(state.activePlanDays, filter) {
        when (filter) {
            PlanFilter.ALL -> state.activePlanDays
            PlanFilter.PENDING -> state.activePlanDays.filter { !it.isCompleted }
            PlanFilter.DONE -> state.activePlanDays.filter { it.isCompleted }
            PlanFilter.NOTES -> state.activePlanDays.filter { it.note.isNotBlank() }
        }
    }

    val grouped = remember(filteredDays, state.activePlan?.type) {
        if (state.activePlan?.planType == PlanType.JW_WORKBOOK) {
            filteredDays.groupBy { day ->
                val title = day.weekTitle ?: "Semana"
                val officialRange = day.weekStartDate?.let { ws ->
                    "${ws.formatShortPt()}–${ws.plusDays(6).formatShortPt()} · "
                } ?: ""
                "$officialRange$title"
            }
        } else {
            filteredDays.groupBy {
                val d = it.scheduledDate
                "${d.month.name.lowercase().replaceFirstChar { c -> c.uppercase() }} ${d.year}"
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.activePlan?.id, filter) {
        if (filter == PlanFilter.ALL && grouped.isNotEmpty()) {
            val idx = grouped.values.indexOfFirst { days ->
                days.any { !it.scheduledDate.isBefore(state.today) }
            }
            if (idx > 0) {
                listState.scrollToItem(idx)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Seletor de planos (suporte a vários planos em simultâneo)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Os Meus Planos",
                        style = MaterialTheme.typography.titleLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.plans, key = { it.id }) { plan ->
                            FilterChip(
                                selected = plan.id == state.activePlan?.id,
                                onClick = { onSelectPlan(plan.id) },
                                label = { Text(plan.name) }
                            )
                        }
                    }
                }
            }

            // Ações do plano ativo
            state.activePlan?.let { plan ->
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(plan.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${plan.planType.labelPt} · ${plan.startDate.formatShortPt()} – ${plan.endDate.formatShortPt()}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (plan.planType == PlanType.JW_WORKBOOK) {
                                        val targetLabel = if (plan.targetNextWeek) "Semana seguinte" else "Semana corrente"
                                        Text(
                                            text = "Ciclo: início à ${plan.cycleStartDay.labelPt()} · $targetLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = { renameTarget = plan }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Renomear plano")
                                    }
                                    if (state.plans.size > 1) {
                                        IconButton(onClick = { deleteTarget = plan }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Eliminar plano",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }

                            if (plan.planType == PlanType.JW_WORKBOOK) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onSyncNewWeeksClick,
                                        enabled = !state.isSyncingWeeks,
                                        modifier = Modifier.weight(1.3f)
                                    ) {
                                        if (state.isSyncingWeeks) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (state.isSyncingWeeks) "A buscar..." else "Buscar novas semanas"
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onAddManualWeekClick,
                                        modifier = Modifier.weight(0.9f)
                                    ) {
                                        Icon(
                                            Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("+ Semana")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onImportJsonClick,
                                    enabled = !state.isSyncingWeeks,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Default.UploadFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Importar semanas (JSON / URL)")
                                }
                            }

                            if (state.overdueCount > 0) {
                                OutlinedButton(
                                    onClick = onRecalculate,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Default.AutoFixHigh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Recalcular leituras em atraso (${state.overdueCount})")
                                }
                            }
                        }
                    }
                }
            }

            // Filtros
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlanFilter.entries) { itemFilter ->
                        FilterChip(
                            selected = filter == itemFilter,
                            onClick = { filter = itemFilter },
                            label = { Text(itemFilter.labelPt) }
                        )
                    }
                }
            }

            if (grouped.isEmpty()) {
                item {
                    Text(
                        text = "Nenhuma leitura corresponde a este filtro.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                grouped.forEach { (groupHeader, days) ->
                    item(key = "hdr_$groupHeader") {
                        val doneInGroup = days.count { it.isCompleted }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = groupHeader,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$doneInGroup/${days.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(days, key = { "plan_day_${it.id}" }) { day ->
                        PlanDayRow(
                            day = day,
                            today = state.today,
                            onToggleComplete = { onToggleComplete(day) },
                            onOpenInJwLibrary = { onOpenInJwLibrary(day.toPassage()) },
                            onEditNote = { onEditNote(day) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onNewPlanClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Novo Plano")
        }
    }

    renameTarget?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Renomear Plano") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenamePlan(target.id, text)
                    renameTarget = null
                }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancelar") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Eliminar Plano?") },
            text = { Text("Tem a certeza de que pretende eliminar \"${target.name}\" e todas as suas anotações?") },
            confirmButton = {
                Button(onClick = {
                    onDeletePlan(target.id)
                    deleteTarget = null
                }) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PlanDayRow(
    day: ReadingDayEntity,
    today: LocalDate,
    onToggleComplete: () -> Unit,
    onOpenInJwLibrary: () -> Unit,
    onEditNote: () -> Unit
) {
    val isOverdue = !day.isCompleted && day.scheduledDate.isBefore(today)
    val isToday = day.scheduledDate == today

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            isOverdue -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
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
                    text = buildString {
                        append(day.scheduledDate.formatFullPt())
                        append(" · ${day.verseCount} vers.")
                        if (isOverdue) append(" · Em atraso")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isOverdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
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
