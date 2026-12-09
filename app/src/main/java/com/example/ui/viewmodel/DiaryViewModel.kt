package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.HttpLogEntity
import com.example.data.local.LessonEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.local.SubjectGradeEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.LenregPortalClient
import com.example.data.remote.PortalProbeResult
import com.example.data.remote.PortalSyncResult
import com.example.data.repository.DiaryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiaryUiState(
    val lessons: List<LessonEntity> = emptyList(),
    val grades: List<SubjectGradeEntity> = emptyList(),
    val profile: StudentProfileEntity? = null,
    val httpLogs: List<HttpLogEntity> = emptyList(),
    val lessonCount: Int = 0,
    val gradeCount: Int = 0,
    val selectedDayIndex: Int = 0,
    val selectedTerm: Int = 2,
    val useDynamicColor: Boolean = true,
    val darkThemeMode: Int = 0,
    val isAdminMode: Boolean = false,
    val adminPin: String = UserPreferences.DEFAULT_ADMIN_PIN,
    val portalBaseUrl: String = UserPreferences.DEFAULT_PORTAL_URL,
    val hasPortalSession: Boolean = false,
    val isSyncing: Boolean = false,
    val syncStatusMessage: String? = null,
    val lastProbeResult: PortalProbeResult? = null,
    val showPortalWebView: Boolean = false,
    val showAdminPinDialog: Boolean = false,
    val adminPinError: String? = null,
    val selectedHttpLog: HttpLogEntity? = null
) {
    val lessonsForSelectedDay: List<LessonEntity>
        get() = lessons.filter { it.dayOfWeekIndex == selectedDayIndex }

    val gradesForSelectedTerm: List<SubjectGradeEntity>
        get() = grades.filter { it.term == selectedTerm }

    val overallAverage: Double
        get() {
            val termGrades = gradesForSelectedTerm
            return if (termGrades.isEmpty()) 0.0 else termGrades.map { it.averageScore }.average()
        }

    val isUsingVerificationFixture: Boolean
        get() = profile?.isVerificationFixture == true ||
            lessons.any { it.isVerificationFixture } ||
            grades.any { it.isVerificationFixture }
}

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val prefs = UserPreferences(application)
    private val portalClient = LenregPortalClient(database.diaryDao())
    private val repository = DiaryRepository(database.diaryDao(), prefs, portalClient)

    private data class EphemeralState(
        val selectedDayIndex: Int = defaultTodayWeekdayIndex(),
        val isSyncing: Boolean = false,
        val syncStatusMessage: String? = null,
        val lastProbeResult: PortalProbeResult? = null,
        val showPortalWebView: Boolean = false,
        val showAdminPinDialog: Boolean = false,
        val adminPinError: String? = null,
        val selectedHttpLog: HttpLogEntity? = null
    )

    private val ephemeral = MutableStateFlow(EphemeralState())

    companion object {
        private fun defaultTodayWeekdayIndex(): Int {
            return when (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)) {
                java.util.Calendar.MONDAY -> 0
                java.util.Calendar.TUESDAY -> 1
                java.util.Calendar.WEDNESDAY -> 2
                java.util.Calendar.THURSDAY -> 3
                java.util.Calendar.FRIDAY -> 4
                java.util.Calendar.SATURDAY -> 5
                else -> 0
            }
        }
    }

    private val dataFlow = combine(
        combine(
            repository.allLessons,
            repository.allGrades,
            repository.profile
        ) { lessons, grades, profile -> Triple(lessons, grades, profile) },
        combine(
            repository.httpLogs,
            repository.lessonCount,
            repository.gradeCount
        ) { logs, lessonCount, gradeCount -> Triple(logs, lessonCount, gradeCount) }
    ) { (lessons, grades, profile), (logs, lessonCount, gradeCount) ->
        DataSnapshot(
            lessons = lessons,
            grades = grades,
            profile = profile,
            httpLogs = logs,
            lessonCount = lessonCount,
            gradeCount = gradeCount
        )
    }

    private val settingsFlow = combine(
        combine(
            repository.useDynamicColor,
            repository.darkThemeMode,
            repository.isAdminMode,
            repository.adminPin
        ) { dynamicColor, darkMode, isAdmin, pin ->
            QuadSettings(dynamicColor, darkMode, isAdmin, pin)
        },
        combine(
            repository.selectedTerm,
            repository.portalBaseUrl,
            repository.portalCookies
        ) { term, baseUrl, cookies ->
            Triple(term, baseUrl, cookies)
        }
    ) { quad, (term, baseUrl, cookies) ->
        SettingsSnapshot(
            useDynamicColor = quad.dynamicColor,
            darkThemeMode = quad.darkMode,
            isAdminMode = quad.isAdmin,
            adminPin = quad.pin,
            selectedTerm = term,
            portalBaseUrl = baseUrl,
            hasCookies = cookies.isNotBlank()
        )
    }

    private data class QuadSettings(
        val dynamicColor: Boolean,
        val darkMode: Int,
        val isAdmin: Boolean,
        val pin: String
    )

    val uiState: StateFlow<DiaryUiState> = combine(
        dataFlow,
        settingsFlow,
        ephemeral
    ) { data, settings, eph ->
        DiaryUiState(
            lessons = data.lessons,
            grades = data.grades,
            profile = data.profile,
            httpLogs = data.httpLogs,
            lessonCount = data.lessonCount,
            gradeCount = data.gradeCount,
            selectedDayIndex = eph.selectedDayIndex,
            selectedTerm = settings.selectedTerm,
            useDynamicColor = settings.useDynamicColor,
            darkThemeMode = settings.darkThemeMode,
            isAdminMode = settings.isAdminMode,
            adminPin = settings.adminPin,
            portalBaseUrl = settings.portalBaseUrl,
            hasPortalSession = settings.hasCookies || data.profile?.portalSessionActive == true,
            isSyncing = eph.isSyncing,
            syncStatusMessage = eph.syncStatusMessage,
            lastProbeResult = eph.lastProbeResult,
            showPortalWebView = eph.showPortalWebView,
            showAdminPinDialog = eph.showAdminPinDialog,
            adminPinError = eph.adminPinError,
            selectedHttpLog = eph.selectedHttpLog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DiaryUiState()
    )

    private data class DataSnapshot(
        val lessons: List<LessonEntity>,
        val grades: List<SubjectGradeEntity>,
        val profile: StudentProfileEntity?,
        val httpLogs: List<HttpLogEntity>,
        val lessonCount: Int,
        val gradeCount: Int
    )

    private data class SettingsSnapshot(
        val useDynamicColor: Boolean,
        val darkThemeMode: Int,
        val isAdminMode: Boolean,
        val adminPin: String,
        val selectedTerm: Int,
        val portalBaseUrl: String,
        val hasCookies: Boolean
    )

    fun selectDay(dayIndex: Int) {
        ephemeral.update { it.copy(selectedDayIndex = dayIndex.coerceIn(0, 5)) }
    }

    fun selectTerm(term: Int) {
        viewModelScope.launch { repository.setSelectedTerm(term.coerceIn(1, 4)) }
    }

    fun toggleHomework(lessonId: Int, currentDone: Boolean) {
        viewModelScope.launch { repository.toggleHomeworkDone(lessonId, !currentDone) }
    }

    fun openPortalLogin() {
        ephemeral.update { it.copy(showPortalWebView = true, syncStatusMessage = null) }
    }

    fun closePortalLogin() {
        ephemeral.update { it.copy(showPortalWebView = false) }
    }

    fun onWebViewSnapshotCaptured(url: String, html: String, cookies: String) {
        viewModelScope.launch {
            ephemeral.update { it.copy(isSyncing = true) }
            val result = repository.ingestWebViewDom(url, html, cookies)
            val msg = when (result) {
                is PortalSyncResult.Success ->
                    "Синхронизировано: ${result.lessonsCount} уроков, ${result.gradesCount} предметов"
                is PortalSyncResult.EmptyButConnected ->
                    "Сессия e-school.obr.lenreg.ru активна (${result.pageTitle}). Перейдите в раздел «Дневник» внутри портала для захвата."
                is PortalSyncResult.AuthRequired ->
                    "Завершите вход через Госуслуги (ЕСИА)"
                is PortalSyncResult.NetworkError ->
                    result.message
            }
            ephemeral.update { it.copy(isSyncing = false, syncStatusMessage = msg) }
        }
    }

    fun syncWithPortal() {
        viewModelScope.launch {
            ephemeral.update { it.copy(isSyncing = true, syncStatusMessage = "Подключение к e-school.obr.lenreg.ru...") }
            when (val res = repository.syncWithPortal()) {
                is PortalSyncResult.Success -> ephemeral.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusMessage = "Обновлено: ${res.lessonsCount} уроков, ${res.gradesCount} оценок"
                    )
                }
                is PortalSyncResult.EmptyButConnected -> ephemeral.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusMessage = "Соединение установлено (${res.pageTitle}), но данные дневника не обнаружены на текущей странице."
                    )
                }
                is PortalSyncResult.AuthRequired -> ephemeral.update {
                    it.copy(
                        isSyncing = false,
                        syncStatusMessage = res.message,
                        showPortalWebView = true
                    )
                }
                is PortalSyncResult.NetworkError -> ephemeral.update {
                    it.copy(isSyncing = false, syncStatusMessage = "Ошибка сети: ${res.message}")
                }
            }
        }
    }

    fun pingPortalNow() {
        viewModelScope.launch {
            ephemeral.update { it.copy(isSyncing = true, syncStatusMessage = "Проверка доступности e-school.obr.lenreg.ru...") }
            val probe = repository.pingPortal()
            val message = if (probe.error != null) {
                "Ошибка: ${probe.error}"
            } else {
                "HTTP ${probe.statusCode} • ${probe.durationMs} мс" +
                    if (probe.isEsiaRedirect) " (Переадресация ЕСИА)" else ""
            }
            ephemeral.update {
                it.copy(
                    isSyncing = false,
                    lastProbeResult = probe,
                    syncStatusMessage = message
                )
            }
        }
    }

    fun probeCustomEndpoint(path: String) {
        viewModelScope.launch {
            ephemeral.update { it.copy(isSyncing = true) }
            val probe = repository.probeEndpoint(path.trim())
            val msg = if (probe.error != null) {
                "Ошибка запроса: ${probe.error}"
            } else {
                "${probe.statusCode} • ${probe.title} (${probe.durationMs} мс)"
            }
            ephemeral.update {
                it.copy(
                    isSyncing = false,
                    lastProbeResult = probe,
                    syncStatusMessage = msg
                )
            }
        }
    }

    fun openAdminPinDialog() {
        ephemeral.update { it.copy(showAdminPinDialog = true, adminPinError = null) }
    }

    fun dismissAdminPinDialog() {
        ephemeral.update { it.copy(showAdminPinDialog = false, adminPinError = null) }
    }

    fun submitAdminPin(pin: String) {
        viewModelScope.launch {
            val ok = repository.enterAdminMode(pin.trim())
            if (ok) {
                ephemeral.update {
                    it.copy(
                        showAdminPinDialog = false,
                        adminPinError = null,
                        syncStatusMessage = "Режим администратора активирован"
                    )
                }
            } else {
                ephemeral.update {
                    it.copy(adminPinError = "Неверный PIN-код (по умолчанию: 2026)")
                }
            }
        }
    }

    fun exitAdminMode() {
        viewModelScope.launch {
            repository.exitAdminMode()
            ephemeral.update { it.copy(syncStatusMessage = "Выход из режима администратора") }
        }
    }

    fun loadVerificationFixture() {
        viewModelScope.launch {
            repository.loadAdminVerificationFixture()
            ephemeral.update {
                it.copy(syncStatusMessage = "Загружен проверочный набор данных (QA Fixture)")
            }
        }
    }

    fun clearVerificationFixtures() {
        viewModelScope.launch {
            repository.clearVerificationFixtures()
            ephemeral.update {
                it.copy(syncStatusMessage = "Проверочные данные удалены")
            }
        }
    }

    fun clearSessionAndCache() {
        viewModelScope.launch {
            repository.clearSessionAndCache()
            ephemeral.update {
                it.copy(syncStatusMessage = "Сессия и локальный кэш очищены")
            }
        }
    }

    fun clearHttpLogs() {
        viewModelScope.launch { repository.clearHttpLogs() }
    }

    fun selectHttpLog(log: HttpLogEntity?) {
        ephemeral.update { it.copy(selectedHttpLog = log) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setUseDynamicColor(enabled) }
    }

    fun setDarkThemeMode(mode: Int) {
        viewModelScope.launch { repository.setDarkThemeMode(mode) }
    }

    fun updatePortalBaseUrl(url: String) {
        viewModelScope.launch {
            if (url.isNotBlank()) repository.setPortalBaseUrl(url.trim())
        }
    }

    fun updateAdminPin(pin: String) {
        viewModelScope.launch {
            if (pin.length >= 4) repository.setAdminPin(pin.trim())
        }
    }

    fun dismissStatusMessage() {
        ephemeral.update { it.copy(syncStatusMessage = null) }
    }
}
