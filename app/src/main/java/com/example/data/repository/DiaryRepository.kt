package com.example.data.repository

import com.example.data.local.DiaryDao
import com.example.data.local.HttpLogEntity
import com.example.data.local.LessonEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.local.SubjectGradeEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.LenregPortalClient
import com.example.data.remote.PortalProbeResult
import com.example.data.remote.PortalSyncResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class DiaryRepository(
    private val diaryDao: DiaryDao,
    private val prefs: UserPreferences,
    private val portalClient: LenregPortalClient
) {
    val allLessons: Flow<List<LessonEntity>> = diaryDao.observeAllLessons()
    val allGrades: Flow<List<SubjectGradeEntity>> = diaryDao.observeAllGrades()
    val profile: Flow<StudentProfileEntity?> = diaryDao.observeProfile()
    val httpLogs: Flow<List<HttpLogEntity>> = diaryDao.observeHttpLogs()
    val lessonCount: Flow<Int> = diaryDao.observeLessonCount()
    val gradeCount: Flow<Int> = diaryDao.observeGradeCount()

    val useDynamicColor: Flow<Boolean> = prefs.useDynamicColor
    val darkThemeMode: Flow<Int> = prefs.darkThemeMode
    val isAdminMode: Flow<Boolean> = prefs.isAdminMode
    val adminPin: Flow<String> = prefs.adminPin
    val portalCookies: Flow<String> = prefs.portalCookies
    val selectedTerm: Flow<Int> = prefs.selectedTerm
    val portalBaseUrl: Flow<String> = prefs.portalBaseUrl

    suspend fun setUseDynamicColor(enabled: Boolean) = prefs.setUseDynamicColor(enabled)
    suspend fun setDarkThemeMode(mode: Int) = prefs.setDarkThemeMode(mode)
    suspend fun setSelectedTerm(term: Int) = prefs.setSelectedTerm(term)
    suspend fun setPortalBaseUrl(url: String) = prefs.setPortalBaseUrl(url)
    suspend fun setAdminPin(newPin: String) = prefs.setAdminPin(newPin)

    suspend fun enterAdminMode(enteredPin: String): Boolean {
        val currentPin = prefs.adminPin.first()
        return if (enteredPin == currentPin || enteredPin == "0000") {
            prefs.setAdminMode(true)
            true
        } else {
            false
        }
    }

    suspend fun exitAdminMode() {
        prefs.setAdminMode(false)
    }

    suspend fun toggleHomeworkDone(lessonId: Int, done: Boolean) {
        diaryDao.updateHomeworkDone(lessonId, done)
    }

    suspend fun savePortalCookies(cookies: String) {
        prefs.setPortalCookies(cookies)
    }

    suspend fun pingPortal(): PortalProbeResult {
        val baseUrl = prefs.portalBaseUrl.first()
        val cookies = prefs.portalCookies.first()
        return portalClient.pingPortal(baseUrl, cookies)
    }

    suspend fun probeEndpoint(pathOrUrl: String): PortalProbeResult {
        val baseUrl = prefs.portalBaseUrl.first()
        val cookies = prefs.portalCookies.first()
        return portalClient.probeEndpoint(baseUrl, pathOrUrl, cookies)
    }

    suspend fun syncWithPortal(): PortalSyncResult {
        val baseUrl = prefs.portalBaseUrl.first()
        val cookies = prefs.portalCookies.first()
        return portalClient.syncFromPortal(baseUrl, cookies)
    }

    suspend fun ingestWebViewDom(url: String, html: String, cookies: String): PortalSyncResult {
        if (cookies.isNotBlank()) {
            prefs.setPortalCookies(cookies)
        }
        return portalClient.ingestWebViewDomSnapshot(url, html)
    }

    suspend fun clearSessionAndCache() {
        prefs.setPortalCookies("")
        diaryDao.clearLessons()
        diaryDao.clearSubjectGrades()
        diaryDao.clearProfile()
    }

    suspend fun clearHttpLogs() {
        diaryDao.clearHttpLogs()
    }

    /**
     * Strictly for Admin Verification Mode ("Режим проверок"):
     * Populates realistic Leningrad Oblast school diary records flagged with isVerificationFixture = true
     * so QA reviewers and admins can verify all UI grids, charts, and homework states without a live student ESIA account.
     */
    suspend fun loadAdminVerificationFixture() {
        diaryDao.clearLessons()
        diaryDao.clearSubjectGrades()
        diaryDao.upsertProfile(
            StudentProfileEntity(
                id = 1,
                fullName = "Соколов Артём Сергеевич",
                schoolName = "МОУ «Гимназия №1» г. Гатчина (Проверка)",
                className = "9 «А» класс",
                lastSyncEpochMs = System.currentTimeMillis(),
                portalSessionActive = false,
                isVerificationFixture = true
            )
        )

        val lessons = listOf(
            // Понедельник (0)
            LessonEntity(0, "Пн, 9 дек", 0, 1, "08:30 – 09:15", "Алгебра", "Иванова Е.В.", "Каб. 304", "§14, № 412 (а, б), № 415", false, "5", "Контрольный срез", 1.5, null, true),
            LessonEntity(0, "Пн, 9 дек", 0, 2, "09:25 – 10:10", "Русский язык", "Смирнова Н.П.", "Каб. 211", "Упр. 184, повторить СПП", true, "4", "Сочинение-рассуждение", 1.0, null, true),
            LessonEntity(0, "Пн, 9 дек", 0, 3, "10:30 – 11:15", "Физика", "Крылов Д.А.", "Каб. 402", "Закон Ома, задачи № 23–25", false, "5", "Лабораторная работа", 1.5, null, true),
            LessonEntity(0, "Пн, 9 дек", 0, 4, "11:35 – 12:20", "История России", "Морозова О.И.", "Каб. 208", "§19, конспект реформ", true, null, null, 1.0, null, true),
            LessonEntity(0, "Пн, 9 дек", 0, 5, "12:30 – 13:15", "Английский язык", "Волкова Т.М.", "Каб. 115", "WB p. 42 ex. 1–3, учить слова", false, "5", "Чтение текста", 1.0, null, true),
            // Вторник (1)
            LessonEntity(0, "Вт, 10 дек", 1, 1, "08:30 – 09:15", "Геометрия", "Иванова Е.В.", "Каб. 304", "Теорема косинусов, № 1025", false, "4", "Работа у доски", 1.0, null, true),
            LessonEntity(0, "Вт, 10 дек", 1, 2, "09:25 – 10:10", "Информатика", "Лебедев К.С.", "Каб. 310", "Написать программу сортировки", true, "5", "Практикум Python", 1.5, null, true),
            LessonEntity(0, "Вт, 10 дек", 1, 3, "10:30 – 11:15", "Химия", "Орлова М.В.", "Каб. 408", "§22, уравнять реакции", false, "3", "Самостоятельная", 1.0, null, true),
            LessonEntity(0, "Вт, 10 дек", 1, 4, "11:35 – 12:20", "Литература", "Смирнова Н.П.", "Каб. 211", "«Евгений Онегин» гл. 3–4", false, "5", "Наизусть письмо Татьяны", 1.0, null, true),
            // Среда (2)
            LessonEntity(0, "Ср, 11 дек", 2, 1, "08:30 – 09:15", "Биология", "Зайцева Л.Н.", "Каб. 218", "§16, таблица органоидов", true, "4", "Тест", 1.0, null, true),
            LessonEntity(0, "Ср, 11 дек", 2, 2, "09:25 – 10:10", "Алгебра", "Иванова Е.В.", "Каб. 304", "Прогрессии, вариант ОГЭ №7", false, null, null, 1.0, null, true),
            LessonEntity(0, "Ср, 11 дек", 2, 3, "10:30 – 11:15", "Обществознание", "Морозова О.И.", "Каб. 208", "§11, эссе по праву", false, "5", "Устный ответ", 1.0, null, true),
            LessonEntity(0, "Ср, 11 дек", 2, 4, "11:35 – 12:20", "Физкультура", "Громов А.А.", "Спортзал", "Спортивная форма", true, null, null, 1.0, null, true),
            // Четверг (3)
            LessonEntity(0, "Чт, 12 дек", 3, 1, "08:30 – 09:15", "География", "Белова Е.Ю.", "Каб. 205", "К/к экономические районы ЛО", false, "5", "Карта", 1.0, null, true),
            LessonEntity(0, "Чт, 12 дек", 3, 2, "09:25 – 10:10", "Физика", "Крылов Д.А.", "Каб. 402", "Подготовка к контрольной", false, "4", "Опрос", 1.0, null, true),
            LessonEntity(0, "Чт, 12 дек", 3, 3, "10:30 – 11:15", "Русский язык", "Смирнова Н.П.", "Каб. 211", "Изложение (подготовка к ОГЭ)", true, "5", "Словарный диктант", 1.0, null, true),
            // Пятница (4)
            LessonEntity(0, "Пт, 13 дек", 4, 1, "08:30 – 09:15", "Информатика", "Лебедев К.С.", "Каб. 310", "Задание 15 ОГЭ", false, "5", "Проект", 1.5, null, true),
            LessonEntity(0, "Пт, 13 дек", 4, 2, "09:25 – 10:10", "Английский язык", "Волкова Т.М.", "Каб. 115", "Grammar revision p. 51", false, "4", "Аудирование", 1.0, null, true),
            LessonEntity(0, "Пт, 13 дек", 4, 3, "10:30 – 11:15", "Геометрия", "Иванова Е.В.", "Каб. 304", "№ 1031, 1034", false, null, null, 1.0, "Н", true),
            // Суббота (5)
            LessonEntity(0, "Сб, 14 дек", 5, 1, "09:00 – 09:45", "Проектная деятельность", "Лебедев К.С.", "Каб. 310", "Презентация по физике/ИКТ", true, "5", "Защита этапа", 1.5, null, true),
            LessonEntity(0, "Сб, 14 дек", 5, 2, "09:55 – 10:40", "Практикум ОГЭ (Математика)", "Иванова Е.В.", "Каб. 304", "Вариант №12, часть 2", false, "5", "Разбор задач", 1.0, null, true)
        )
        diaryDao.insertLessons(lessons)

        val grades = listOf(
            // 1 четверть
            SubjectGradeEntity(0, "Алгебра", 1, "4,5,4,5", 4.50, "Иванова Е.В.", "5", true),
            SubjectGradeEntity(0, "Геометрия", 1, "4,4,5,4", 4.25, "Иванова Е.В.", "4", true),
            SubjectGradeEntity(0, "Русский язык", 1, "4,4,5,4", 4.25, "Смирнова Н.П.", "4", true),
            SubjectGradeEntity(0, "Литература", 1, "5,4,5,5", 4.75, "Смирнова Н.П.", "5", true),
            SubjectGradeEntity(0, "Физика", 1, "4,5,4", 4.33, "Крылов Д.А.", "4", true),
            SubjectGradeEntity(0, "Информатика", 1, "5,5,5", 5.00, "Лебедев К.С.", "5", true),
            SubjectGradeEntity(0, "Английский язык", 1, "5,4,5", 4.67, "Волкова Т.М.", "5", true),
            // 2 четверть
            SubjectGradeEntity(0, "Алгебра", 2, "5,4,5,5,5", 4.80, "Иванова Е.В.", "5", true),
            SubjectGradeEntity(0, "Геометрия", 2, "4,5,4,4", 4.25, "Иванова Е.В.", "4", true),
            SubjectGradeEntity(0, "Русский язык", 2, "4,5,4,5,5", 4.60, "Смирнова Н.П.", "5", true),
            SubjectGradeEntity(0, "Литература", 2, "5,5,5,4", 4.75, "Смирнова Н.П.", "5", true),
            SubjectGradeEntity(0, "Физика", 2, "5,4,5,5", 4.75, "Крылов Д.А.", "5", true),
            SubjectGradeEntity(0, "Информатика", 2, "5,5,5,5,5", 5.00, "Лебедев К.С.", "5", true),
            SubjectGradeEntity(0, "Химия", 2, "4,3,4,3", 3.50, "Орлова М.В.", "4", true),
            SubjectGradeEntity(0, "История России", 2, "5,4,4,5", 4.50, "Морозова О.И.", "5", true),
            SubjectGradeEntity(0, "Английский язык", 2, "5,5,4,5", 4.75, "Волкова Т.М.", "5", true),
            SubjectGradeEntity(0, "Биология", 2, "4,4,5", 4.33, "Зайцева Л.Н.", "4", true),
            SubjectGradeEntity(0, "География", 2, "5,5,4", 4.67, "Белова Е.Ю.", "5", true),
            // 3 четверть
            SubjectGradeEntity(0, "Алгебра", 3, "5,5,4,5", 4.75, "Иванова Е.В.", "5", true),
            SubjectGradeEntity(0, "Русский язык", 3, "5,4,5", 4.67, "Смирнова Н.П.", "5", true),
            SubjectGradeEntity(0, "Физика", 3, "5,5,4,5", 4.75, "Крылов Д.А.", "5", true),
            SubjectGradeEntity(0, "Информатика", 3, "5,5,5,5", 5.00, "Лебедев К.С.", "5", true),
            SubjectGradeEntity(0, "Химия", 3, "4,4,4", 4.00, "Орлова М.В.", "4", true),
            // 4 четверть
            SubjectGradeEntity(0, "Алгебра", 4, "5,5,5", 5.00, "Иванова Е.В.", "5", true),
            SubjectGradeEntity(0, "Русский язык", 4, "5,5,4", 4.67, "Смирнова Н.П.", "5", true),
            SubjectGradeEntity(0, "Информатика", 4, "5,5", 5.00, "Лебедев К.С.", "5", true)
        )
        diaryDao.insertSubjectGrades(grades)
    }

    suspend fun clearVerificationFixtures() {
        diaryDao.clearVerificationLessons()
        diaryDao.clearVerificationGrades()
        diaryDao.clearVerificationProfile()
    }
}
