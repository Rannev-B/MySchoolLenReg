package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SwissCard
import com.example.ui.components.SwissHairlineDivider
import com.example.ui.components.SwissSectionHeader
import com.example.ui.theme.LocalSwissColors
import com.example.ui.viewmodel.DiaryUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PortalScreen(
    state: DiaryUiState,
    onOpenPortalLogin: () -> Unit,
    onSyncNow: () -> Unit,
    onPingPortal: () -> Unit,
    onClearCache: () -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectDarkThemeMode: (Int) -> Unit,
    onOpenAdminMode: () -> Unit,
    onExitAdminMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swiss = LocalSwissColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SwissSectionHeader(
                    indexCode = "ПОДКЛЮЧЕНИЕ И ПРОФИЛЬ",
                    title = "Портал ЛО",
                    subtitle = state.portalBaseUrl
                )
            }

            // Connection Status Card
            item {
                SwissCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (state.hasPortalSession) {
                                    Icons.Rounded.CloudDone
                                } else {
                                    Icons.Rounded.CloudOff
                                },
                                contentDescription = null,
                                tint = if (state.hasPortalSession) {
                                    swiss.grade5Text
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.hasPortalSession) {
                                        "Сессия ЕСИА активна"
                                    } else {
                                        "Авторизация не выполнена"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.profile?.let {
                                        "${it.fullName} • ${it.schoolName}"
                                    } ?: "ГИС «СОЛО» Ленинградской области",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (state.profile != null && state.profile.lastSyncEpochMs > 0L) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val formatted = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                                .format(Date(state.profile.lastSyncEpochMs))
                            Text(
                                text = "Последнее обновление: $formatted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (state.lastProbeResult != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val probe = state.lastProbeResult
                            Text(
                                text = "Последний пинг: HTTP ${probe.statusCode} · ${probe.durationMs} мс · ${probe.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = onOpenPortalLogin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("portal_esia_login_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (state.hasPortalSession) {
                                    "Открыть портал / сменить аккаунт"
                                } else {
                                    "Войти через Госуслуги (ЕСИА)"
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSyncNow,
                                enabled = !state.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("portal_sync_now_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Синхр.")
                            }

                            OutlinedButton(
                                onClick = onPingPortal,
                                enabled = !state.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("portal_ping_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Проверить связь")
                            }
                        }
                    }
                }
            }

            // Swiss UI + Material You Theme Settings
            item {
                SwissCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Оформление Swiss UI + Material You",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleDynamicColor(!state.useDynamicColor) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Динамические цвета Material You",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = if (state.useDynamicColor) {
                                            "Палитра обоев системы"
                                        } else {
                                            "Классическая швейцарская палитра (Кобальт и Кармин)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.useDynamicColor,
                                    onCheckedChange = onToggleDynamicColor,
                                    modifier = Modifier.testTag("dynamic_color_switch")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            SwissHairlineDivider()
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Text(
                            text = "ТЕМА ИНТЕРФЕЙСА",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                0 to "Системная",
                                1 to "Светлая",
                                2 to "Тёмная"
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = state.darkThemeMode == mode,
                                    onClick = { onSelectDarkThemeMode(mode) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("theme_chip_$mode")
                                )
                            }
                        }
                    }
                }
            }

            // Admin Mode Entry Card
            item {
                SwissCard(
                    borderColor = swiss.adminAccent.copy(alpha = 0.45f),
                    containerColor = if (state.isAdminMode) swiss.adminContainer else MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = swiss.adminAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Режим администратора (для проверок)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (state.isAdminMode) swiss.adminAccent else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (state.isAdminMode) {
                                        "Активен • Откройте вкладку «Проверка» для инспектора HTTP, эндпоинтов и QA-сценариев."
                                    } else {
                                        "Доступ к сетевому инспектору e-school.obr.lenreg.ru, проверке парсера и тестовым наборам."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        if (state.isAdminMode) {
                            OutlinedButton(
                                onClick = onExitAdminMode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("portal_exit_admin_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, swiss.adminAccent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = swiss.adminAccent)
                            ) {
                                Text("Выйти из режима администратора")
                            }
                        } else {
                            Button(
                                onClick = onOpenAdminMode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("portal_enter_admin_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = swiss.adminAccent)
                            ) {
                                Text("Войти в админ-мод")
                            }
                        }
                    }
                }
            }

            // Cache Reset
            item {
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("portal_clear_cache_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Сбросить локальный кэш и сессию")
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
