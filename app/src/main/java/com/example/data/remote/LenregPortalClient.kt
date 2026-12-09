package com.example.data.remote

import com.example.data.local.DiaryDao
import com.example.data.local.HttpLogEntity
import com.example.data.local.LessonEntity
import com.example.data.local.StudentProfileEntity
import com.example.data.local.SubjectGradeEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

sealed interface PortalSyncResult {
    data class Success(
        val lessonsCount: Int,
        val gradesCount: Int,
        val sourceUrl: String,
        val profileDetected: Boolean
    ) : PortalSyncResult

    data class AuthRequired(val redirectUrl: String, val message: String) : PortalSyncResult
    data class EmptyButConnected(val pageTitle: String, val sourceUrl: String) : PortalSyncResult
    data class NetworkError(val message: String) : PortalSyncResult
}

data class PortalProbeResult(
    val url: String,
    val statusCode: Int,
    val finalUrl: String,
    val durationMs: Long,
    val title: String,
    val isEsiaRedirect: Boolean,
    val error: String? = null
)

class LenregPortalClient(private val diaryDao: DiaryDao) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun pingPortal(baseUrl: String, cookieHeader: String = ""): PortalProbeResult =
        withContext(Dispatchers.IO) {
            val normalizedBase = baseUrl.trimEnd('/')
            val started = System.currentTimeMillis()
            val requestBuilder = Request.Builder()
                .url("$normalizedBase/")
                .header("User-Agent", ANDROID_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8")
            if (cookieHeader.isNotBlank()) {
                requestBuilder.header("Cookie", cookieHeader)
            }

            try {
                client.newCall(requestBuilder.build()).execute().use { response ->
                    val duration = System.currentTimeMillis() - started
                    val finalUrl = response.request.url.toString()
                    val contentType = response.header("Content-Type") ?: "unknown"
                    val bodyString = response.body?.string().orEmpty()
                    val title = runCatching { Jsoup.parse(bodyString).title() }.getOrDefault("")
                    val headersSummary = response.headers.names().take(8).joinToString(" | ") { name ->
                        "$name: ${response.header(name)}"
                    }

                    diaryDao.insertHttpLog(
                        HttpLogEntity(
                            timestampMs = System.currentTimeMillis(),
                            method = "GET",
                            url = finalUrl,
                            statusCode = response.code,
                            durationMs = duration,
                            contentType = contentType,
                            headersSummary = headersSummary,
                            responsePreview = bodyString.take(2200)
                        )
                    )

                    PortalProbeResult(
                        url = "$normalizedBase/",
                        statusCode = response.code,
                        finalUrl = finalUrl,
                        durationMs = duration,
                        title = title.ifBlank { "HTTP ${response.code}" },
                        isEsiaRedirect = isAuthRedirect(finalUrl, bodyString)
                    )
                }
            } catch (e: Exception) {
                val duration = System.currentTimeMillis() - started
                diaryDao.insertHttpLog(
                    HttpLogEntity(
                        timestampMs = System.currentTimeMillis(),
                        method = "GET",
                        url = "$normalizedBase/",
                        statusCode = 0,
                        durationMs = duration,
                        contentType = "error",
                        headersSummary = "",
                        responsePreview = "",
                        errorMessage = e.message ?: e.javaClass.simpleName
                    )
                )
                PortalProbeResult(
                    url = "$normalizedBase/",
                    statusCode = 0,
                    finalUrl = "$normalizedBase/",
                    durationMs = duration,
                    title = "Ошибка соединения",
                    isEsiaRedirect = false,
                    error = e.message ?: "Не удалось подключиться к $normalizedBase"
                )
            }
        }

    suspend fun probeEndpoint(
        baseUrl: String,
        pathOrUrl: String,
        cookieHeader: String
    ): PortalProbeResult = withContext(Dispatchers.IO) {
        val targetUrl = if (pathOrUrl.startsWith("http")) {
            pathOrUrl
        } else {
            val cleanBase = baseUrl.trimEnd('/')
            val cleanPath = if (pathOrUrl.startsWith("/")) pathOrUrl else "/$pathOrUrl"
            "$cleanBase$cleanPath"
        }

        val started = System.currentTimeMillis()
        val requestBuilder = Request.Builder()
            .url(targetUrl)
            .header("User-Agent", ANDROID_USER_AGENT)
            .header("Accept", "application/json,text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
        if (cookieHeader.isNotBlank()) {
            requestBuilder.header("Cookie", cookieHeader)
        }

        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val duration = System.currentTimeMillis() - started
                val finalUrl = response.request.url.toString()
                val contentType = response.header("Content-Type") ?: "unknown"
                val body = response.body?.string().orEmpty()
                val title = if (contentType.contains("json", ignoreCase = true)) {
                    "JSON (${body.length} bytes)"
                } else {
                    runCatching { Jsoup.parse(body).title() }.getOrDefault("HTTP ${response.code}")
                }
                val headersSummary = response.headers.names().take(8).joinToString(" | ") { name ->
                    "$name: ${response.header(name)}"
                }

                diaryDao.insertHttpLog(
                    HttpLogEntity(
                        timestampMs = System.currentTimeMillis(),
                        method = "GET",
                        url = finalUrl,
                        statusCode = response.code,
                        durationMs = duration,
                        contentType = contentType,
                        headersSummary = headersSummary,
                        responsePreview = body.take(2200)
                    )
                )

                PortalProbeResult(
                    url = targetUrl,
                    statusCode = response.code,
                    finalUrl = finalUrl,
                    durationMs = duration,
                    title = title,
                    isEsiaRedirect = isAuthRedirect(finalUrl, body)
                )
            }
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - started
            diaryDao.insertHttpLog(
                HttpLogEntity(
                    timestampMs = System.currentTimeMillis(),
                    method = "GET",
                    url = targetUrl,
                    statusCode = 0,
                    durationMs = duration,
                    contentType = "error",
                    headersSummary = "",
                    responsePreview = "",
                    errorMessage = e.message ?: e.javaClass.simpleName
                )
            )
            PortalProbeResult(
                url = targetUrl,
                statusCode = 0,
                finalUrl = targetUrl,
                durationMs = duration,
                title = "Ошибка запроса",
                isEsiaRedirect = false,
                error = e.message ?: "Ошибка сети"
            )
        }
    }

    suspend fun syncFromPortal(baseUrl: String, cookieHeader: String): PortalSyncResult =
        withContext(Dispatchers.IO) {
            if (cookieHeader.isBlank()) {
                return@withContext PortalSyncResult.AuthRequired(
                    redirectUrl = "${baseUrl.trimEnd('/')}/authorize/login",
                    message = "Требуется вход через ЕСИА (Госуслуги) на e-school.obr.lenreg.ru"
                )
            }

            val cleanBase = baseUrl.trimEnd('/')
            val candidatePaths = listOf(
                "/api/diary",
                "/api/journal/diary",
                "/api/marks",
                "/api/progress",
                "/diary",
                "/schedule",
                "/marks",
                "/progress",
                "/diary/marks"
            )

            val parsedLessons = mutableListOf<LessonEntity>()
            val parsedGrades = mutableListOf<SubjectGradeEntity>()
            var lastTitle = ""
            var lastUrl = "$cleanBase/"
            var detectedProfile: StudentProfileEntity? = null

            for (path in candidatePaths) {
                val url = "$cleanBase$path"
                val started = System.currentTimeMillis()
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", ANDROID_USER_AGENT)
                        .header("Accept", "application/json,text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
                        .header("Cookie", cookieHeader)
                        .build()

                    client.newCall(req).execute().use { response ->
                        val duration = System.currentTimeMillis() - started
                        val finalUrl = response.request.url.toString()
                        val contentType = response.header("Content-Type") ?: ""
                        val body = response.body?.string().orEmpty()
                        lastUrl = finalUrl

                        val headersSummary = response.headers.names().take(8).joinToString(" | ") { name ->
                            "$name: ${response.header(name)}"
                        }

                        diaryDao.insertHttpLog(
                            HttpLogEntity(
                                timestampMs = System.currentTimeMillis(),
                                method = "GET",
                                url = finalUrl,
                                statusCode = response.code,
                                durationMs = duration,
                                contentType = contentType,
                                headersSummary = headersSummary,
                                responsePreview = body.take(2200)
                            )
                        )

                        if (isAuthRedirect(finalUrl, body)) {
                            return@withContext PortalSyncResult.AuthRequired(
                                redirectUrl = finalUrl,
                                message = "Сессия портала истекла или перенаправлена на ЕСИА."
                            )
                        }

                        if (response.isSuccessful && body.isNotBlank()) {
                            val extracted = parseContent(finalUrl, body, contentType)
                            parsedLessons.addAll(extracted.lessons)
                            parsedGrades.addAll(extracted.grades)
                            if (extracted.profile != null) {
                                detectedProfile = extracted.profile
                            }
                            if (extracted.pageTitle.isNotBlank()) {
                                lastTitle = extracted.pageTitle
                            }
                        }
                    }
                } catch (e: Exception) {
                    val duration = System.currentTimeMillis() - started
                    diaryDao.insertHttpLog(
                        HttpLogEntity(
                            timestampMs = System.currentTimeMillis(),
                            method = "GET",
                            url = url,
                            statusCode = 0,
                            durationMs = duration,
                            contentType = "error",
                            headersSummary = "",
                            responsePreview = "",
                            errorMessage = e.message
                        )
                    )
                    if (path == candidatePaths.first()) {
                        return@withContext PortalSyncResult.NetworkError(
                            e.message ?: "Нет подключения к e-school.obr.lenreg.ru"
                        )
                    }
                }
            }

            val dedupedLessons = deduplicateLessons(parsedLessons)
            val dedupedGrades = deduplicateGrades(
                if (parsedGrades.isEmpty() && dedupedLessons.isNotEmpty()) {
                    deriveGradesFromLessons(dedupedLessons)
                } else {
                    parsedGrades
                }
            )

            if (dedupedLessons.isNotEmpty()) {
                diaryDao.clearLessons()
                diaryDao.insertLessons(dedupedLessons)
            }
            if (dedupedGrades.isNotEmpty()) {
                diaryDao.clearSubjectGrades()
                diaryDao.insertSubjectGrades(dedupedGrades)
            }
            if (detectedProfile != null) {
                diaryDao.upsertProfile(detectedProfile!!)
            } else {
                diaryDao.upsertProfile(
                    StudentProfileEntity(
                        id = 1,
                        fullName = "Учащийся ГИС «СОЛО»",
                        schoolName = "Образовательное учреждение ЛО",
                        className = "Сессия активна",
                        lastSyncEpochMs = System.currentTimeMillis(),
                        portalSessionActive = true,
                        isVerificationFixture = false
                    )
                )
            }

            return@withContext if (dedupedLessons.isNotEmpty() || dedupedGrades.isNotEmpty()) {
                PortalSyncResult.Success(
                    lessonsCount = dedupedLessons.size,
                    gradesCount = dedupedGrades.size,
                    sourceUrl = lastUrl,
                    profileDetected = detectedProfile != null
                )
            } else {
                PortalSyncResult.EmptyButConnected(
                    pageTitle = lastTitle.ifBlank { "Портал e-school.obr.lenreg.ru" },
                    sourceUrl = lastUrl
                )
            }
        }

    suspend fun ingestWebViewDomSnapshot(
        url: String,
        payload: String
    ): PortalSyncResult = withContext(Dispatchers.IO) {
        val trimmed = payload.trim()
        val isJson = trimmed.startsWith("{") || trimmed.startsWith("[")
        diaryDao.insertHttpLog(
            HttpLogEntity(
                timestampMs = System.currentTimeMillis(),
                method = if (isJson) "XHR" else "DOM",
                url = url,
                statusCode = 200,
                durationMs = 0,
                contentType = if (isJson) "application/json (WebView)" else "text/html (WebView)",
                headersSummary = "Source: Authenticated WebView",
                responsePreview = trimmed.take(2200)
            )
        )

        if (isAuthRedirect(url, trimmed)) {
            return@withContext PortalSyncResult.AuthRequired(
                redirectUrl = url,
                message = "Страница авторизации ЕСИА"
            )
        }

        val extracted = parseContent(url, trimmed, if (isJson) "application/json" else "text/html")
        val dedupedLessons = deduplicateLessons(extracted.lessons)
        val dedupedGrades = deduplicateGrades(
            if (extracted.grades.isEmpty() && dedupedLessons.isNotEmpty()) {
                deriveGradesFromLessons(dedupedLessons)
            } else {
                extracted.grades
            }
        )

        if (dedupedLessons.isNotEmpty()) {
            diaryDao.clearLessons()
            diaryDao.insertLessons(dedupedLessons)
        }
        if (dedupedGrades.isNotEmpty()) {
            diaryDao.clearSubjectGrades()
            diaryDao.insertSubjectGrades(dedupedGrades)
        }
        val profile = extracted.profile ?: StudentProfileEntity(
            id = 1,
            fullName = "Учащийся ГИС «СОЛО»",
            schoolName = "e-school.obr.lenreg.ru",
            className = "Подключено через ЕСИА",
            lastSyncEpochMs = System.currentTimeMillis(),
            portalSessionActive = true,
            isVerificationFixture = false
        )
        diaryDao.upsertProfile(profile)

        if (dedupedLessons.isNotEmpty() || dedupedGrades.isNotEmpty()) {
            PortalSyncResult.Success(
                lessonsCount = dedupedLessons.size,
                gradesCount = dedupedGrades.size,
                sourceUrl = url,
                profileDetected = extracted.profile != null
            )
        } else {
            PortalSyncResult.EmptyButConnected(
                pageTitle = extracted.pageTitle.ifBlank { "e-school.obr.lenreg.ru" },
                sourceUrl = url
            )
        }
    }

    private data class ExtractedPortalData(
        val lessons: List<LessonEntity>,
        val grades: List<SubjectGradeEntity>,
        val profile: StudentProfileEntity?,
        val pageTitle: String
    )

    private fun parseContent(url: String, rawBody: String, contentType: String): ExtractedPortalData {
        val trimmed = rawBody.trim()
        if (contentType.contains("json", ignoreCase = true) ||
            trimmed.startsWith("{") ||
            trimmed.startsWith("[")
        ) {
            return parseJsonPayload(trimmed)
        }
        return parseHtmlDocument(url, trimmed)
    }

    private fun parseJsonPayload(jsonRaw: String): ExtractedPortalData {
        val lessons = mutableListOf<LessonEntity>()
        val grades = mutableListOf<SubjectGradeEntity>()
        var profile: StudentProfileEntity? = null

        runCatching {
            if (jsonRaw.startsWith("{")) {
                val root = JSONObject(jsonRaw)
                val studentName = root.optString("studentName")
                    .ifBlank { root.optString("fio") }
                    .ifBlank { root.optString("fullName") }
                val schoolName = root.optString("schoolName")
                    .ifBlank { root.optString("school") }
                val className = root.optString("className")
                    .ifBlank { root.optString("grade") }

                if (studentName.isNotBlank()) {
                    profile = StudentProfileEntity(
                        id = 1,
                        fullName = studentName,
                        schoolName = schoolName.ifBlank { "e-school.obr.lenreg.ru" },
                        className = className.ifBlank { "Ученик" },
                        lastSyncEpochMs = System.currentTimeMillis(),
                        portalSessionActive = true
                    )
                }

                val dataNode = root.optJSONObject("data") ?: root
                val daysArray = dataNode.optJSONArray("days")
                    ?: dataNode.optJSONArray("week")
                    ?: dataNode.optJSONArray("weekdays")
                if (daysArray != null) {
                    for (d in 0 until daysArray.length()) {
                        val dayObj = daysArray.optJSONObject(d) ?: continue
                        val dayLabel = dayObj.optString("date")
                            .ifBlank { dayObj.optString("dayName") }
                            .ifBlank { dayObj.optString("title") }
                        val resolvedDayIdx = resolveDayOfWeekIndex(
                            rawDay = dayLabel,
                            explicitIndex = if (dayObj.has("dayIndex")) dayObj.optInt("dayIndex") else d
                        )
                        val dayLessons = dayObj.optJSONArray("lessons")
                            ?: dayObj.optJSONArray("items")
                            ?: dayObj.optJSONArray("schedule")
                        if (dayLessons != null) {
                            parseLessonsJsonArray(dayLessons, lessons, defaultDayIndex = resolvedDayIdx, defaultDateLabel = dayLabel)
                        }
                    }
                }

                val lessonsArray = dataNode.optJSONArray("lessons")
                    ?: dataNode.optJSONArray("schedule")
                    ?: dataNode.optJSONArray("diary")
                if (lessonsArray != null) {
                    parseLessonsJsonArray(lessonsArray, lessons)
                }

                val marksArray = dataNode.optJSONArray("marks")
                    ?: dataNode.optJSONArray("subjects")
                    ?: dataNode.optJSONArray("grades")
                    ?: dataNode.optJSONArray("progress")
                if (marksArray != null) {
                    parseGradesJsonArray(marksArray, grades)
                }
            } else if (jsonRaw.startsWith("[")) {
                val arr = JSONArray(jsonRaw)
                parseLessonsJsonArray(arr, lessons)
                parseGradesJsonArray(arr, grades)
            }
        }

        return ExtractedPortalData(
            lessons = lessons,
            grades = grades,
            profile = profile,
            pageTitle = "JSON API"
        )
    }

    private fun parseLessonsJsonArray(
        arr: JSONArray,
        out: MutableList<LessonEntity>,
        defaultDayIndex: Int? = null,
        defaultDateLabel: String = ""
    ) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val subject = obj.optString("subject")
                .ifBlank { obj.optString("discipline") }
                .ifBlank { obj.optString("subjectName") }
                .ifBlank { obj.optString("name") }
                .trim()
            if (subject.isBlank()) continue
            // Skip grade-summary objects accidentally passed to lesson parser
            if (obj.has("average") || obj.has("gradesCsv") || obj.has("quarterMark")) continue

            val rawDate = obj.optString("date")
                .ifBlank { obj.optString("lessonDate") }
                .ifBlank { obj.optString("dayName") }
                .ifBlank { obj.optString("weekday") }
                .ifBlank { defaultDateLabel }

            val explicitIdx = when {
                obj.has("dayIndex") -> obj.optInt("dayIndex")
                obj.has("dayOfWeek") -> obj.optInt("dayOfWeek") - 1
                obj.has("weekdayIndex") -> obj.optInt("weekdayIndex")
                else -> defaultDayIndex
            }
            val dayIdx = resolveDayOfWeekIndex(rawDate, explicitIdx)
            val lessonNum = obj.optInt("lessonNumber", obj.optInt("number", i + 1)).coerceIn(1, 12)

            out.add(
                LessonEntity(
                    dateIso = rawDate.ifBlank { DAY_SHORT_LABELS[dayIdx] },
                    dayOfWeekIndex = dayIdx,
                    lessonNumber = lessonNum,
                    timeRange = obj.optString("time").ifBlank { "${7 + lessonNum}:30 – ${8 + lessonNum}:15" },
                    subject = subject,
                    teacher = obj.optString("teacher").ifBlank { "Преподаватель" },
                    room = obj.optString("room").ifBlank { "—" },
                    homework = obj.optString("homework").ifBlank { obj.optString("task") },
                    gradeValue = obj.optString("mark").takeIf { it.isNotBlank() && it != "null" },
                    gradeComment = obj.optString("comment").takeIf { it.isNotBlank() && it != "null" }
                )
            )
        }
    }

    private fun parseGradesJsonArray(arr: JSONArray, out: MutableList<SubjectGradeEntity>) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val subject = obj.optString("subject")
                .ifBlank { obj.optString("discipline") }
                .ifBlank { obj.optString("subjectName") }
                .ifBlank { obj.optString("name") }
                .trim()
            if (subject.isBlank()) continue

            val marksList = mutableListOf<Int>()
            val marksArr = obj.optJSONArray("marks") ?: obj.optJSONArray("grades")
            if (marksArr != null) {
                for (m in 0 until marksArr.length()) {
                    val v = marksArr.optInt(m, -1)
                    if (v in 2..5) marksList.add(v)
                }
            }
            val csv = if (marksList.isNotEmpty()) {
                marksList.joinToString(",")
            } else {
                obj.optString("gradesCsv")
            }

            val explicitAvg = parseDoubleSmart(
                obj.optString("average")
                    .ifBlank { obj.optString("avg") }
                    .ifBlank { obj.optString("mean") }
                    .ifBlank { obj.optString("averageScore") }
            )
            val avg = explicitAvg ?: if (marksList.isNotEmpty()) marksList.average() else 0.0

            val termNum = obj.optInt("term", obj.optInt("quarter", obj.optInt("period", 2))).coerceIn(1, 4)
            val finalMark = obj.optString("finalMark")
                .ifBlank { obj.optString("quarterMark") }
                .ifBlank { obj.optString("resultMark") }
                .takeIf { it.isNotBlank() && it != "null" }

            if (csv.isNotBlank() || avg > 0.0 || !finalMark.isNullOrBlank()) {
                out.add(
                    SubjectGradeEntity(
                        subject = subject,
                        term = termNum,
                        gradesCsv = csv,
                        averageScore = avg,
                        teacher = obj.optString("teacher").ifBlank { "Преподаватель" },
                        finalMark = finalMark
                    )
                )
            }
        }
    }

    private fun parseHtmlDocument(url: String, html: String): ExtractedPortalData {
        val doc = Jsoup.parse(html, url)
        val title = doc.title()
        // Clone and strip navigation chrome so menus/headers never parse as Monday lessons
        val cleanDoc = doc.clone()
        cleanDoc.select("nav, header, footer, aside, script, style, noscript, .navbar, .sidebar, .menu, .breadcrumbs").remove()

        val lessons = mutableListOf<LessonEntity>()
        val grades = mutableListOf<SubjectGradeEntity>()
        val visitedTables = HashSet<Element>()

        val userText = doc.select(".user-name, .student-name, .profile-name, [data-user-name]")
            .firstOrNull()?.text()?.trim().orEmpty()
        val schoolText = doc.select(".school-name, .org-name, [data-school-name]")
            .firstOrNull()?.text()?.trim().orEmpty()

        val profile = if (userText.isNotBlank()) {
            StudentProfileEntity(
                id = 1,
                fullName = userText,
                schoolName = schoolText.ifBlank { "e-school.obr.lenreg.ru" },
                className = "ГИС СОЛО",
                lastSyncEpochMs = System.currentTimeMillis(),
                portalSessionActive = true
            )
        } else null

        val activeTermFromPage = extractTermNumber(
            cleanDoc.select("h1, h2, .active-term, .period-title, .quarter-active").text()
        ) ?: 2

        // 1) Parse explicit day containers and mark inner tables as visited to prevent duplicates
        val dayContainers = cleanDoc.select(".diary-day, .day-block, .schedule-day, [data-day], [data-date]")
        for (dayEl in dayContainers) {
            val dayHeader = dayEl.attr("data-day")
                .ifBlank { dayEl.attr("data-date") }
                .ifBlank { dayEl.select("h2, h3, h4, h5, .day-title, .day-header, caption").firstOrNull()?.text().orEmpty() }
            val dayIdx = detectRussianDayOrDate(dayHeader) ?: continue
            dayEl.select("table").forEach { visitedTables.add(it) }
            parseDayContainerItems(dayEl, dayIdx, dayHeader, lessons)
        }

        // 2) Walk remaining tables in document order, tracking current day heading & supporting multi-column week grids
        var currentDayIdx: Int? = null
        var currentDayLabel = ""

        val walkElements = cleanDoc.body()?.select("h1, h2, h3, h4, h5, .day-title, .day-header, table") ?: emptyList()
        for (el in walkElements) {
            if (el.tagName() != "table") {
                detectRussianDayOrDate(el.text())?.let {
                    currentDayIdx = it
                    currentDayLabel = el.text().trim()
                }
                continue
            }

            if (visitedTables.contains(el)) continue
            visitedTables.add(el)

            val captionText = el.select("caption").text().trim()
            detectRussianDayOrDate(captionText)?.let {
                currentDayIdx = it
                currentDayLabel = captionText
            }

            val headerCells = el.select("thead th, tr:first-child th")
            val headerTexts = headerCells.map { it.text().trim().lowercase() }

            // Check if this is a marks/grades summary table
            val isMarksTable = headerTexts.any {
                it.contains("средн") || it.contains("оценк") || it.contains("четв") || it.contains("итог") || it.contains("балл")
            }
            if (isMarksTable) {
                parseMarksHtmlTable(el, headerTexts, activeTermFromPage, grades)
                continue
            }

            // Check if this is a multi-column week schedule (columns = Пн, Вт, Ср, Чт, Пт, Сб)
            val colDayMap = headerCells.mapIndexedNotNull { colIdx, th ->
                detectRussianDayOrDate(th.text())?.let { colIdx to it }
            }.toMap()
            if (colDayMap.size >= 2) {
                parseWeekGridTable(el, colDayMap, lessons)
                continue
            }

            // Otherwise parse single-day or sectioned week table
            var rowCounter = 1
            for (row in el.select("tr")) {
                val thText = row.select("th").text().trim()
                if (thText.isNotBlank()) {
                    detectRussianDayOrDate(thText)?.let {
                        currentDayIdx = it
                        currentDayLabel = thText
                        rowCounter = 1
                    }
                    if (row.select("td").isEmpty()) continue
                }

                val cells = row.select("td")
                if (cells.isEmpty()) continue

                if (cells.size == 1) {
                    detectRussianDayOrDate(cells[0].text())?.let {
                        currentDayIdx = it
                        currentDayLabel = cells[0].text().trim()
                        rowCounter = 1
                    }
                    continue
                }

                val col0 = cells[0].text().trim()
                val col1 = cells[1].text().trim()
                val col2 = cells.getOrNull(2)?.text()?.trim().orEmpty()
                val col3 = cells.getOrNull(3)?.text()?.trim().orEmpty()

                val inlineDay = detectRussianDayOrDate(col0)
                if (inlineDay != null && cells.size >= 3) {
                    currentDayIdx = inlineDay
                    currentDayLabel = col0
                    val subj = col1
                    if (looksLikeSubjectName(subj)) {
                        lessons.add(
                            LessonEntity(
                                dateIso = col0,
                                dayOfWeekIndex = inlineDay,
                                lessonNumber = rowCounter++,
                                timeRange = "${7 + rowCounter}:30 – ${8 + rowCounter}:15",
                                subject = subj,
                                teacher = "ГИС «СОЛО»",
                                room = "—",
                                homework = col2,
                                gradeValue = col3.takeIf { it in VALID_MARKS }
                            )
                        )
                    }
                    continue
                }

                val marksInCol1 = extractMarksList(col1)
                val avgCandidate = parseDoubleSmart(col2) ?: parseDoubleSmart(col3)
                if ((marksInCol1.size >= 2 || (marksInCol1.isNotEmpty() && avgCandidate != null)) &&
                    looksLikeSubjectName(col0)
                ) {
                    val avg = avgCandidate ?: marksInCol1.average()
                    val finalMark = listOf(col3, cells.getOrNull(4)?.text()?.trim().orEmpty())
                        .firstOrNull { it in VALID_GRADES }
                    grades.add(
                        SubjectGradeEntity(
                            subject = col0,
                            term = activeTermFromPage,
                            gradesCsv = marksInCol1.joinToString(","),
                            averageScore = avg,
                            teacher = if (avgCandidate == null && col2.isNotBlank()) col2 else "Преподаватель",
                            finalMark = finalMark
                        )
                    )
                    continue
                }

                val resolvedDay = currentDayIdx ?: detectRussianDayOrDate(cells.joinToString(" ") { it.text() })
                if (resolvedDay != null) {
                    val parsedNum = col0.trimEnd('.').toIntOrNull()
                    val subjectText = if (parsedNum != null && col1.isNotBlank()) col1 else col0
                    if (looksLikeSubjectName(subjectText) && (parsedNum != null || col2.isNotBlank() || col3 in VALID_MARKS)) {
                        val lessonNum = (parsedNum ?: rowCounter++).coerceIn(1, 12)
                        lessons.add(
                            LessonEntity(
                                dateIso = currentDayLabel.ifBlank { DAY_SHORT_LABELS[resolvedDay] },
                                dayOfWeekIndex = resolvedDay,
                                lessonNumber = lessonNum,
                                timeRange = "${7 + lessonNum}:30 – ${8 + lessonNum}:15",
                                subject = subjectText,
                                teacher = "ГИС «СОЛО»",
                                room = "—",
                                homework = if (parsedNum != null) col2 else col1,
                                gradeValue = (if (parsedNum != null) col3 else col2).takeIf { it in VALID_MARKS }
                            )
                        )
                    }
                }
            }
        }

        return ExtractedPortalData(
            lessons = lessons,
            grades = grades,
            profile = profile,
            pageTitle = title
        )
    }

    private fun parseDayContainerItems(
        dayEl: Element,
        dayIdx: Int,
        dayLabel: String,
        out: MutableList<LessonEntity>
    ) {
        val rows = dayEl.select("tr")
        var counter = 1
        if (rows.isNotEmpty()) {
            for (row in rows) {
                val cells = row.select("td")
                if (cells.size < 2) continue
                val col0 = cells[0].text().trim()
                val col1 = cells[1].text().trim()
                val col2 = cells.getOrNull(2)?.text()?.trim().orEmpty()
                val col3 = cells.getOrNull(3)?.text()?.trim().orEmpty()
                val parsedNum = col0.trimEnd('.').toIntOrNull()
                val subject = if (parsedNum != null && col1.isNotBlank()) col1 else col0
                if (!looksLikeSubjectName(subject)) continue

                val lessonNum = (parsedNum ?: counter++).coerceIn(1, 12)
                out.add(
                    LessonEntity(
                        dateIso = dayLabel.ifBlank { DAY_SHORT_LABELS[dayIdx] },
                        dayOfWeekIndex = dayIdx,
                        lessonNumber = lessonNum,
                        timeRange = "${7 + lessonNum}:30 – ${8 + lessonNum}:15",
                        subject = subject,
                        teacher = "ГИС «СОЛО»",
                        room = "—",
                        homework = if (parsedNum != null) col2 else col1,
                        gradeValue = (if (parsedNum != null) col3 else col2).takeIf { it in VALID_MARKS }
                    )
                )
            }
            return
        }

        // Div-based lesson items inside day container
        val cardItems = dayEl.select(".diary-lesson, .schedule-item, .lesson-item, [data-lesson]")
        for (item in cardItems) {
            val subject = item.select(".subject, .lesson-name, .discipline").text().trim()
                .ifBlank { item.text().trim().lineSequence().firstOrNull().orEmpty() }
            if (!looksLikeSubjectName(subject)) continue
            val hw = item.select(".homework, .task, .dz").text().trim()
            val mark = item.select(".mark, .grade, .ball").text().trim().takeIf { it in VALID_MARKS }
            val num = item.select(".num, .lesson-num").text().trim().trimEnd('.').toIntOrNull() ?: counter++
            out.add(
                LessonEntity(
                    dateIso = dayLabel.ifBlank { DAY_SHORT_LABELS[dayIdx] },
                    dayOfWeekIndex = dayIdx,
                    lessonNumber = num.coerceIn(1, 12),
                    timeRange = "${7 + num}:30 – ${8 + num}:15",
                    subject = subject,
                    teacher = "ГИС «СОЛО»",
                    room = "—",
                    homework = hw,
                    gradeValue = mark
                )
            )
        }
    }

    private fun parseWeekGridTable(
        table: Element,
        colDayMap: Map<Int, Int>,
        out: MutableList<LessonEntity>
    ) {
        var rowIndex = 1
        for (row in table.select("tbody tr, tr")) {
            val cells = row.select("td")
            if (cells.isEmpty()) continue
            val rowNum = cells[0].text().trim().trimEnd('.').toIntOrNull() ?: rowIndex++
            for ((colIdx, dayIdx) in colDayMap) {
                val cellText = cells.getOrNull(colIdx)?.text()?.trim().orEmpty()
                if (!looksLikeSubjectName(cellText)) continue
                out.add(
                    LessonEntity(
                        dateIso = DAY_SHORT_LABELS[dayIdx],
                        dayOfWeekIndex = dayIdx,
                        lessonNumber = rowNum.coerceIn(1, 12),
                        timeRange = "${7 + rowNum}:30 – ${8 + rowNum}:15",
                        subject = cellText,
                        teacher = "ГИС «СОЛО»",
                        room = "—",
                        homework = ""
                    )
                )
            }
        }
    }

    private fun parseMarksHtmlTable(
        table: Element,
        headerTexts: List<String>,
        defaultTerm: Int,
        out: MutableList<SubjectGradeEntity>
    ) {
        val subjIdx = headerTexts.indexOfFirst { it.contains("предмет") || it.contains("дисциплин") }.let { if (it >= 0) it else 0 }
        val marksIdx = headerTexts.indexOfFirst { it.contains("оценк") || it.contains("текущ") }.let { if (it >= 0) it else 1 }
        val avgIdx = headerTexts.indexOfFirst { it.contains("средн") || it.contains("ср.") || it.contains("балл") }
        val finalIdx = headerTexts.indexOfFirst { it.contains("четв") || it.contains("итог") || it.contains("триместр") }
        val teacherIdx = headerTexts.indexOfFirst { it.contains("учител") || it.contains("педагог") || it.contains("препод") }

        val termCols = headerTexts.mapIndexedNotNull { index, text ->
            val termNum = extractTermNumber(text)
            if (termNum != null) index to termNum else null
        }

        for (row in table.select("tbody tr, tr")) {
            val cells = row.select("td")
            if (cells.size <= subjIdx) continue
            val subject = cells[subjIdx].text().trim()
            if (!looksLikeSubjectName(subject)) continue

            val marks = cells.getOrNull(marksIdx)?.text()?.let { extractMarksList(it) }.orEmpty()
            val explicitAvg = if (avgIdx >= 0) parseDoubleSmart(cells.getOrNull(avgIdx)?.text().orEmpty()) else null
            val avg = explicitAvg ?: if (marks.isNotEmpty()) marks.average() else 0.0
            val teacher = if (teacherIdx >= 0) cells.getOrNull(teacherIdx)?.text()?.trim().orEmpty() else ""

            if (termCols.size >= 2) {
                for ((colIdx, termNum) in termCols) {
                    val qMark = cells.getOrNull(colIdx)?.text()?.trim()?.takeIf { it in VALID_GRADES }
                    if (qMark != null || termNum == defaultTerm) {
                        out.add(
                            SubjectGradeEntity(
                                subject = subject,
                                term = termNum,
                                gradesCsv = if (termNum == defaultTerm) marks.joinToString(",") else (qMark ?: ""),
                                averageScore = if (termNum == defaultTerm && avg > 0.0) avg else (qMark?.toDoubleOrNull() ?: 0.0),
                                teacher = teacher.ifBlank { "Преподаватель" },
                                finalMark = qMark
                            )
                        )
                    }
                }
            } else {
                val finalMark = if (finalIdx >= 0) {
                    cells.getOrNull(finalIdx)?.text()?.trim()?.takeIf { it in VALID_GRADES }
                } else null

                if (marks.isNotEmpty() || avg > 0.0 || finalMark != null) {
                    out.add(
                        SubjectGradeEntity(
                            subject = subject,
                            term = defaultTerm,
                            gradesCsv = marks.joinToString(","),
                            averageScore = avg,
                            teacher = teacher.ifBlank { "Преподаватель" },
                            finalMark = finalMark
                        )
                    )
                }
            }
        }
    }

    private fun deduplicateLessons(raw: List<LessonEntity>): List<LessonEntity> {
        val grouped = LinkedHashMap<String, LessonEntity>()
        for (lesson in raw) {
            val normSubject = lesson.subject.trim().replace(Regex("\\s+"), " ").lowercase()
            val key = "${lesson.dayOfWeekIndex}|${lesson.lessonNumber}|$normSubject"
            val existing = grouped[key]
            if (existing == null) {
                grouped[key] = lesson.copy(subject = lesson.subject.trim().replace(Regex("\\s+"), " "))
            } else {
                // Keep richer details (longer homework or non-null grade)
                val mergedHomework = if (lesson.homework.length > existing.homework.length) lesson.homework else existing.homework
                val mergedGrade = lesson.gradeValue ?: existing.gradeValue
                val mergedTeacher = if (existing.teacher == "ГИС «СОЛО»" && lesson.teacher != "ГИС «СОЛО»") lesson.teacher else existing.teacher
                grouped[key] = existing.copy(
                    homework = mergedHomework,
                    gradeValue = mergedGrade,
                    teacher = mergedTeacher
                )
            }
        }
        return grouped.values.sortedWith(compareBy({ it.dayOfWeekIndex }, { it.lessonNumber }))
    }

    private fun deduplicateGrades(raw: List<SubjectGradeEntity>): List<SubjectGradeEntity> {
        val grouped = LinkedHashMap<String, SubjectGradeEntity>()
        for (item in raw) {
            val normSubject = item.subject.trim().replace(Regex("\\s+"), " ").lowercase()
            val key = "${item.term}|$normSubject"
            val existing = grouped[key]
            if (existing == null) {
                grouped[key] = item.copy(subject = item.subject.trim().replace(Regex("\\s+"), " "))
            } else {
                grouped[key] = existing.copy(
                    gradesCsv = if (item.gradesCsv.length > existing.gradesCsv.length) item.gradesCsv else existing.gradesCsv,
                    averageScore = if (item.averageScore > 0.0) item.averageScore else existing.averageScore,
                    finalMark = item.finalMark ?: existing.finalMark
                )
            }
        }
        return grouped.values.sortedWith(compareBy({ it.term }, { it.subject }))
    }

    private fun deriveGradesFromLessons(lessons: List<LessonEntity>): List<SubjectGradeEntity> {
        return lessons.groupBy { it.subject }.mapNotNull { (subject, items) ->
            val marks = items.mapNotNull { it.gradeValue?.toIntOrNull() }.filter { it in 2..5 }
            if (marks.isEmpty()) return@mapNotNull null
            SubjectGradeEntity(
                subject = subject,
                term = 2,
                gradesCsv = marks.joinToString(","),
                averageScore = marks.average(),
                teacher = items.firstOrNull()?.teacher ?: "Преподаватель",
                finalMark = marks.average().roundToInt().toString()
            )
        }
    }

    private fun looksLikeSubjectName(text: String): Boolean {
        val t = text.trim()
        if (t.length !in 2..64) return false
        val lower = t.lowercase()
        val forbidden = listOf("предмет", "урок", "время", "оценка", "задание", "войти", "главная", "настройки", "меню")
        if (forbidden.any { lower == it || lower.startsWith("$it ") }) return false
        return t.any { it.isLetter() }
    }

    private fun resolveDayOfWeekIndex(rawDay: String, explicitIndex: Int?): Int {
        detectRussianDayOrDate(rawDay)?.let { return it }
        if (explicitIndex != null && explicitIndex in 0..5) return explicitIndex
        return 0
    }

    private fun detectRussianDayOrDate(raw: String): Int? {
        val text = raw.trim().lowercase()
        if (text.isBlank()) return null

        when {
            text.contains("понедельник") || Regex("""\bпн\b""").containsMatchIn(text) -> return 0
            text.contains("вторник") || Regex("""\bвт\b""").containsMatchIn(text) -> return 1
            text.contains("среда") || text.contains("среду") || Regex("""\bср\b""").containsMatchIn(text) -> return 2
            text.contains("четверг") || Regex("""\bчт\b""").containsMatchIn(text) -> return 3
            text.contains("пятниц") || Regex("""\bпт\b""").containsMatchIn(text) -> return 4
            text.contains("суббот") || Regex("""\bсб\b""").containsMatchIn(text) -> return 5
        }

        Regex("""(\d{4})-(\d{2})-(\d{2})""").find(text)?.let { match ->
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.parse(match.value)?.let { date ->
                val cal = Calendar.getInstance().apply { time = date }
                return calendarDayToMondayIndex(cal.get(Calendar.DAY_OF_WEEK))
            }
        }

        Regex("""(\d{1,2})\.(\d{1,2})(?:\.(\d{2,4}))?""").find(text)?.let { match ->
            val day = match.groupValues[1].toIntOrNull() ?: return null
            val month = match.groupValues[2].toIntOrNull() ?: return null
            if (day !in 1..31 || month !in 1..12) return null
            val yearRaw = match.groupValues[3]
            val year = when {
                yearRaw.length == 4 -> yearRaw.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
                yearRaw.length == 2 -> 2000 + (yearRaw.toIntOrNull() ?: 26)
                else -> Calendar.getInstance().get(Calendar.YEAR)
            }
            val cal = Calendar.getInstance().apply {
                set(year, (month - 1).coerceIn(0, 11), day.coerceIn(1, 31))
            }
            return calendarDayToMondayIndex(cal.get(Calendar.DAY_OF_WEEK))
        }

        return null
    }

    private fun calendarDayToMondayIndex(calDay: Int): Int? {
        return when (calDay) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> null
        }
    }

    private fun extractTermNumber(text: String): Int? {
        val lower = text.lowercase()
        return when {
            lower.contains("1 четв") || lower.contains("i четв") || lower.contains("1-я") -> 1
            lower.contains("2 четв") || lower.contains("ii четв") || lower.contains("2-я") -> 2
            lower.contains("3 четв") || lower.contains("iii четв") || lower.contains("3-я") -> 3
            lower.contains("4 четв") || lower.contains("iv четв") || lower.contains("4-я") -> 4
            else -> null
        }
    }

    private fun extractMarksList(text: String): List<Int> {
        return text.split(" ", ",", ";", "|", "/")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 2..5 }
    }

    private fun parseDoubleSmart(text: String): Double? {
        val normalized = text.trim().replace(',', '.')
        val value = normalized.toDoubleOrNull() ?: return null
        return if (value in 1.0..5.0) value else null
    }

    private fun isAuthRedirect(finalUrl: String, body: String): Boolean {
        val lowerUrl = finalUrl.lowercase()
        val lowerBody = body.lowercase()
        return lowerUrl.contains("esia.gosuslugi.ru") ||
            lowerUrl.contains("/authorize") ||
            lowerUrl.contains("login") ||
            (lowerBody.contains("госуслуг") && lowerBody.contains("войти") && lowerBody.contains("есиа"))
    }

    companion object {
        private const val ANDROID_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        private val VALID_MARKS = setOf("2", "3", "4", "5", "Н")
        private val VALID_GRADES = setOf("2", "3", "4", "5")
        private val DAY_SHORT_LABELS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
    }
}
