package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HttpLogEntity
import com.example.ui.components.SwissCard
import com.example.ui.components.SwissHairlineDivider
import com.example.ui.components.SwissSectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSwissColors
import com.example.ui.viewmodel.DiaryUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    state: DiaryUiState,
    onPingPortal: () -> Unit,
    onProbeEndpoint: (String) -> Unit,
    onLoadVerificationFixture: () -> Unit,
    onClearVerificationFixtures: () -> Unit,
    onClearAllCache: () -> Unit,
    onClearLogs: () -> Unit,
    onSelectLog: (HttpLogEntity?) -> Unit,
    onUpdatePortalBaseUrl: (String) -> Unit,
    onUpdateAdminPin: (String) -> Unit,
    onExitAdminMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swiss = LocalSwissColors.current
    var endpointInput by remember { mutableStateOf("/authorize/login") }
    var baseUrlInput by remember(state.portalBaseUrl) { mutableStateOf(state.portalBaseUrl) }
    var newPinInput by remember { mutableStateOf("") }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SwissSectionHeader(
                    indexCode = "ADMIN CONSOLE • ДИАГНОСТИКА",
                    title = "Режим проверок",
                    subtitle = "Инспектор сети e-school.obr.lenreg.ru, Room БД и QA-сценарии",
                    trailing = {
                        TextButton(
                            onClick = onExitAdminMode,
                            modifier = Modifier.testTag("admin_screen_exit_button")
                        ) {
                            Text("Выйти", color = swiss.adminAccent)
                        }
                    }
                )
            }

            // 1. QA Verification Dataset Card
            item {
                SwissCard(
                    borderColor = swiss.adminAccent.copy(alpha = 0.4f),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = null,
                                tint = swiss.adminAccent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Сценарии проверки интерфейса (QA)",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Загрузите эталонный учебный набор (Гатчина, 9 «А», расписание Пн–Пт, оценки и графики) для проверки экранов «Дневник» и «Оценки» без активной учётной записи ЕСИА.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onLoadVerificationFixture,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_load_fixture_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = swiss.adminAccent)
                            ) {
                                Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Загрузить QA-данные")
                            }
                            OutlinedButton(
                                onClick = onClearVerificationFixtures,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_clear_fixture_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Сброс QA")
                            }
                        }
                    }
                }
            }

            // 2. Live Endpoint Probe & Health Check
            item {
                SwissCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NetworkPing,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Проверка доступности и эндпоинтов",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = endpointInput,
                            onValueChange = { endpointInput = it },
                            label = { Text("Путь или URL на портале") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = { onProbeEndpoint(endpointInput) },
                                    modifier = Modifier.testTag("admin_probe_send_button")
                                ) {
                                    Icon(Icons.Rounded.Send, contentDescription = "Выполнить запрос")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_endpoint_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("/", "/authorize/login", "/diary", "/schedule", "/marks", "/api/diary").forEach { path ->
                                AssistChip(
                                    onClick = {
                                        endpointInput = path
                                        onProbeEndpoint(path)
                                    },
                                    label = {
                                        Text(
                                            text = path,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onPingPortal,
                            enabled = !state.isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_ping_portal_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Выполнить живой HTTPS-пинг e-school.obr.lenreg.ru")
                        }
                    }
                }
            }

            // 3. Room DB & Config Card
            item {
                SwissCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Состояние локальной БД и конфигурации",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricBox("Уроки (Room)", "${state.lessonCount}", Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            MetricBox("Предметы", "${state.gradeCount}", Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            MetricBox("HTTP Логи", "${state.httpLogs.size}", Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        SwissHairlineDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = baseUrlInput,
                            onValueChange = { baseUrlInput = it },
                            label = { Text("Базовый URL портала") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onUpdatePortalBaseUrl(baseUrlInput) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Сохранить URL")
                            }
                            OutlinedButton(
                                onClick = onClearAllCache,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Очистить всю БД")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newPinInput,
                                onValueChange = { if (it.length <= 8) newPinInput = it },
                                label = { Text("Новый Admin PIN (мин. 4)") },
                                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    onUpdateAdminPin(newPinInput)
                                    newPinInput = ""
                                },
                                enabled = newPinInput.length >= 4,
                                modifier = Modifier.height(52.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("PIN")
                            }
                        }
                    }
                }
            }

            // 4. Live HTTP Network Inspector Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Http,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Журнал HTTP / DOM (${state.httpLogs.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (state.httpLogs.isNotEmpty()) {
                        IconButton(
                            onClick = onClearLogs,
                            modifier = Modifier.testTag("admin_clear_logs_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Очистить журнал")
                        }
                    }
                }
            }

            if (state.httpLogs.isEmpty()) {
                item {
                    SwissCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Сетевых событий пока нет",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Нажмите «Выполнить живой HTTPS-пинг», чтобы увидеть заголовки, редиректы и ответ e-school.obr.lenreg.ru.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.httpLogs, key = { it.id }) { log ->
                    HttpLogRowCard(
                        log = log,
                        onClick = { onSelectLog(log) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    val selectedLog = state.selectedHttpLog
    if (selectedLog != null) {
        AlertDialog(
            onDismissRequest = { onSelectLog(null) },
            title = {
                Text(
                    text = "${selectedLog.method} • HTTP ${selectedLog.statusCode}",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = selectedLog.url,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Время: ${selectedLog.durationMs} мс | Тип: ${selectedLog.contentType}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!selectedLog.errorMessage.isNullOrBlank()) {
                        Text(
                            text = "Ошибка: ${selectedLog.errorMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = swiss.grade2Text
                        )
                    }
                    if (selectedLog.headersSummary.isNotBlank()) {
                        SwissHairlineDivider()
                        Text(
                            text = "HEADERS:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedLog.headersSummary,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                    if (selectedLog.responsePreview.isNotBlank()) {
                        SwissHairlineDivider()
                        Text(
                            text = "RESPONSE PREVIEW:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedLog.responsePreview,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onSelectLog(null) }) {
                    Text("Закрыть")
                }
            }
        )
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LocalSwissColors.current.hairline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HttpLogRowCard(log: HttpLogEntity, onClick: () -> Unit) {
    val swiss = LocalSwissColors.current
    val statusColor = when {
        log.statusCode in 200..299 -> swiss.grade5Text
        log.statusCode in 300..399 -> swiss.grade4Text
        log.statusCode >= 400 || log.statusCode == 0 -> swiss.grade2Text
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val timeText = remember(log.timestampMs) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestampMs))
    }

    SwissCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("http_log_${log.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = statusColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = if (log.statusCode == 0) "ERR" else "${log.statusCode}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${log.method} ${log.url}",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$timeText · ${log.durationMs} мс · ${log.contentType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
