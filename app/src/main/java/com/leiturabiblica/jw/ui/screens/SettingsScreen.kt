package com.leiturabiblica.jw.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.leiturabiblica.jw.data.bible.BiblePassage
import com.leiturabiblica.jw.data.bible.BibleVerseRef
import com.leiturabiblica.jw.data.bible.JwLanguages
import com.leiturabiblica.jw.data.prefs.ThemeMode
import com.leiturabiblica.jw.data.prefs.WorkbookTargetWeek
import com.leiturabiblica.jw.domain.JwLibraryLauncher
import com.leiturabiblica.jw.notifications.NotificationHelper
import com.leiturabiblica.jw.ui.MainUiState
import com.leiturabiblica.jw.ui.components.labelPt
import java.time.DayOfWeek

@Composable
fun SettingsScreen(
    state: MainUiState,
    onOpenLanguagePicker: () -> Unit,
    onOpenCycleStartDayPicker: () -> Unit,
    onWorkbookTargetWeekSelect: (WorkbookTargetWeek) -> Unit,
    onSyncNewWeeksClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onTestJwLibrary: (BiblePassage) -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onReminderTimeSelected: (Int, Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onAutoRecalculateToggle: (Boolean) -> Unit,
    onThemeModeSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = state.prefs
    val currentLanguage = remember(prefs.wtLocale) { JwLanguages.resolve(prefs.wtLocale) }
    val currentCycleDay = remember(state.cycleStartDay, prefs.cycleStartDayOfWeek) {
        DayOfWeek.of(prefs.cycleStartDayOfWeek)
    }
    val currentTargetWeek = remember(state.activePlan, prefs.workbookTargetWeek) {
        if (state.activePlan != null) {
            if (state.activePlan.targetNextWeek) WorkbookTargetWeek.NEXT_WEEK else WorkbookTargetWeek.CURRENT_WEEK
        } else {
            prefs.workbookTargetWeek
        }
    }
    val samplePassage = remember {
        BiblePassage(
            start = BibleVerseRef(1, 1, 1),
            end = BibleVerseRef(1, 1, 31)
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onReminderToggle(true)
        }
    }

    val testNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSendTestNotification()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Definições", style = MaterialTheme.typography.headlineMedium)
        }

        // Secção Ciclo do Manual de Atividades
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ciclo do Manual de Atividades",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ListItem(
                        headlineContent = { Text("Dia de início do ciclo") },
                        supportingContent = { Text(currentCycleDay.labelPt()) },
                        leadingContent = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                        modifier = Modifier.clickable { onOpenCycleStartDayPicker() }
                    )
                    HorizontalDivider()
                    Text(
                        text = "Semana do Manual a ler no ciclo",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        WorkbookTargetWeek.entries.forEachIndexed { index, target ->
                            SegmentedButton(
                                selected = currentTargetWeek == target,
                                onClick = { onWorkbookTargetWeekSelect(target) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index,
                                    WorkbookTargetWeek.entries.size
                                )
                            ) {
                                Text(target.labelPt)
                            }
                        }
                    }
                    Text(
                        text = if (currentTargetWeek == WorkbookTargetWeek.NEXT_WEEK) {
                            "Ex.: começando à quarta-feira, prepara já a leitura da semana seguinte."
                        } else {
                            "Ex.: começando no dia escolhido, segue a semana corrente do Manual."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onSyncNewWeeksClick,
                        enabled = !state.isSyncingWeeks,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isSyncingWeeks) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (state.isSyncingWeeks) {
                                "A procurar novas semanas em wol.jw.org..."
                            } else {
                                "Buscar novas semanas em wol.jw.org"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = onImportJsonClick,
                        enabled = !state.isSyncingWeeks,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Importar semanas (JSON / URL)")
                    }
                }
            }
        }

        // Secção JW Library & Bíblia de Estudo
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "JW Library & Bíblia de Estudo",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ListItem(
                        headlineContent = { Text("Idioma selecionado") },
                        supportingContent = { Text("${currentLanguage.displayName} (wtlocale=${currentLanguage.wtLocale})") },
                        leadingContent = { Icon(Icons.Default.Language, contentDescription = null) },
                        modifier = Modifier.clickable { onOpenLanguagePicker() }
                    )
                    HorizontalDivider()
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Ligação gerada (pub=nwtsty):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = JwLibraryLauncher.buildStudyBibleWebUrl(prefs.wtLocale, samplePassage),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { onTestJwLibrary(samplePassage) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Testar abertura (Génesis 1) no JW Library")
                        }
                    }
                }
            }
        }

        // Secção Notificações
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Lembrete Diário",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ListItem(
                        headlineContent = { Text("Ativar notificação diária") },
                        supportingContent = { Text("Lembrar leitura do dia à hora escolhida") },
                        leadingContent = { Icon(Icons.Default.Notifications, contentDescription = null) },
                        trailingContent = {
                            Switch(
                                checked = prefs.reminderEnabled,
                                onCheckedChange = { enable ->
                                    if (enable &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onReminderToggle(enable)
                                    }
                                }
                            )
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Hora do lembrete") },
                        supportingContent = { Text("%02d:%02d".format(prefs.reminderHour, prefs.reminderMinute)) },
                        leadingContent = { Icon(Icons.Default.Schedule, contentDescription = null) },
                        modifier = Modifier.clickable {
                            TimePickerDialog(
                                context,
                                { _, hour, minute -> onReminderTimeSelected(hour, minute) },
                                prefs.reminderHour,
                                prefs.reminderMinute,
                                true
                            ).show()
                        }
                    )
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                testNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Text("Enviar notificação de teste")
                    }
                }
            }
        }

        // Secção Plano e Recálculo
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Ajuste de Leituras",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ListItem(
                        headlineContent = { Text("Recálculo automático") },
                        supportingContent = {
                            Text("Redistribuir automaticamente leituras em atraso ao abrir a app")
                        },
                        trailingContent = {
                            Switch(
                                checked = prefs.autoRecalculate,
                                onCheckedChange = onAutoRecalculateToggle
                            )
                        }
                    )
                }
            }
        }

        // Secção Aparência
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tema da Aplicação",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeModeSelect(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)
                            ) {
                                Text(mode.labelPt)
                            }
                        }
                    }
                }
            }
        }

        // Secção Sobre & Privacidade (conformidade Play Store)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Sobre & Privacidade",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Plano Bíblico Semanal · v1.0.0",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Aplicação independente de gestão pessoal de leitura bíblica. Não é afiliada, patrocinada nem oficial da Watch Tower Bible and Tract Society.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Privacidade: todas as suas leituras, progresso e anotações são guardados exclusivamente no seu dispositivo. A ligação à Internet é usada apenas quando solicita a atualização de novas semanas ou abre uma passagem externa.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
