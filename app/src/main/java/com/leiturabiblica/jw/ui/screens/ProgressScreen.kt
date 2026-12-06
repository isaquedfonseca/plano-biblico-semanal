package com.leiturabiblica.jw.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.leiturabiblica.jw.data.bible.BibleBook
import com.leiturabiblica.jw.data.bible.BiblePassage
import com.leiturabiblica.jw.data.bible.BibleVerseRef
import com.leiturabiblica.jw.data.bible.Testament
import com.leiturabiblica.jw.data.db.ReadingDayEntity
import com.leiturabiblica.jw.domain.BookProgress
import com.leiturabiblica.jw.ui.MainUiState
import com.leiturabiblica.jw.ui.components.formatShortPt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    state: MainUiState,
    onOpenInJwLibrary: (BiblePassage) -> Unit,
    onEditNote: (ReadingDayEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Estatísticas, 1 = Anotações
    var testamentFilter by remember { mutableStateOf<Testament?>(null) }
    var selectedBookForChapters by remember { mutableStateOf<BibleBook?>(null) }
    var noteQuery by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("Estatísticas")
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("Anotações (${state.notesDays.size})")
            }
        }

        if (selectedTab == 0) {
            val stats = state.progressStats
            val filteredBooks = remember(stats.bookProgressList, testamentFilter) {
                if (testamentFilter == null) stats.bookProgressList
                else stats.bookProgressList.filter { it.book.testament == testamentFilter }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Progresso geral do plano + sequências
                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { stats.planPercent },
                                    modifier = Modifier.size(84.dp),
                                    strokeWidth = 8.dp
                                )
                                Text(
                                    text = "${(stats.planPercent * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = state.activePlan?.name ?: "Plano Ativo",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${stats.completedDays}/${stats.totalDays} dias · ${stats.completedVerses}/${stats.totalVerses} versículos",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Sequência atual: ${stats.currentStreak}d · Recorde: ${stats.longestStreak}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Progresso por Testamento
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Cobertura Global da Bíblia", style = MaterialTheme.typography.titleMedium)

                            TestamentBar(
                                title = "Escrituras Hebraico-Aramaicas (AT)",
                                chaptersRead = stats.oldTestamentChaptersRead,
                                totalChapters = stats.oldTestamentTotalChapters,
                                percent = stats.oldTestamentPercent
                            )
                            TestamentBar(
                                title = "Escrituras Gregas Cristãs (NT)",
                                chaptersRead = stats.newTestamentChaptersRead,
                                totalChapters = stats.newTestamentTotalChapters,
                                percent = stats.newTestamentPercent
                            )
                        }
                    }
                }

                // Filtro por Testamento para os 66 livros
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Livros da Bíblia (toque para abrir)", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = testamentFilter == null,
                                onClick = { testamentFilter = null },
                                label = { Text("Todos (66)") }
                            )
                            FilterChip(
                                selected = testamentFilter == Testament.OLD,
                                onClick = { testamentFilter = Testament.OLD },
                                label = { Text("AT (39)") }
                            )
                            FilterChip(
                                selected = testamentFilter == Testament.NEW,
                                onClick = { testamentFilter = Testament.NEW },
                                label = { Text("NT (27)") }
                            )
                        }
                    }
                }

                items(filteredBooks, key = { it.book.number }) { itemBook ->
                    BookProgressRow(
                        bookProgress = itemBook,
                        onClick = { selectedBookForChapters = itemBook.book }
                    )
                }
            }
        } else {
            val filteredNotes = remember(state.notesDays, noteQuery) {
                val q = noteQuery.trim().lowercase()
                if (q.isEmpty()) state.notesDays
                else state.notesDays.filter {
                    it.note.lowercase().contains(q) ||
                        it.toPassage().formatPt().lowercase().contains(q)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = noteQuery,
                        onValueChange = { noteQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text("Pesquisar nas anotações...") }
                    )
                }

                if (filteredNotes.isEmpty()) {
                    item {
                        Text(
                            text = "Ainda não tem anotações guardadas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(filteredNotes, key = { "note_${it.id}" }) { day ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditNote(day) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = day.toPassage().formatPt(),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = day.scheduledDate.formatShortPt(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onEditNote(day) }) {
                                            Icon(Icons.Default.EditNote, contentDescription = "Editar")
                                        }
                                        IconButton(onClick = { onOpenInJwLibrary(day.toPassage()) }) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Abrir no JW Library",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                Text(day.note, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedBookForChapters?.let { book ->
        AlertDialog(
            onDismissRequest = { selectedBookForChapters = null },
            title = { Text("${book.namePt} (${book.chapterCount} cap.)") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Toque num capítulo para abrir diretamente na Bíblia de Estudo do JW Library:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (ch in 1..book.chapterCount) {
                            AssistChip(
                                onClick = {
                                    val maxV = book.versesInChapter(ch)
                                    onOpenInJwLibrary(
                                        BiblePassage(
                                            start = BibleVerseRef(book.number, ch, 1),
                                            end = BibleVerseRef(book.number, ch, maxV)
                                        )
                                    )
                                },
                                label = { Text("$ch") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedBookForChapters = null }) {
                    Text("Fechar")
                }
            }
        )
    }
}

@Composable
private fun TestamentBar(
    title: String,
    chaptersRead: Int,
    totalChapters: Int,
    percent: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$chaptersRead/$totalChapters cap. (${(percent * 100).toInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LinearProgressIndicator(
            progress = { percent },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun BookProgressRow(
    bookProgress: BookProgress,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${bookProgress.book.number}. ${bookProgress.book.namePt}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${bookProgress.completedChapters}/${bookProgress.book.chapterCount} cap. (${(bookProgress.percent * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (bookProgress.percent >= 1f) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            LinearProgressIndicator(
                progress = { bookProgress.percent },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}
