package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LessonEntity
import com.example.ui.components.GradePill
import com.example.ui.components.StaggeredSwissEntrance
import com.example.ui.components.SwissCard
import com.example.ui.components.SwissHairlineDivider
import com.example.ui.components.SwissSectionHeader
import com.example.ui.theme.LocalSwissColors
import com.example.ui.viewmodel.DiaryUiState
import kotlinx.coroutines.launch

private val WEEK_DAYS = listOf(
    "ПН" to "Понедельник",
    "ВТ" to "Вторник",
    "СР" to "Среда",
    "ЧТ" to "Четверг",
    "ПТ" to "Пятница",
    "СБ" to "Суббота"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    state: DiaryUiState,
    onSelectDay: (Int) -> Unit,
    onToggleHomework: (Int, Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onOpenPortalLogin: () -> Unit,
    onOpenAdminPin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(
        initialPage = state.selectedDayIndex.coerceIn(0, WEEK_DAYS.lastIndex),
        pageCount = { WEEK_DAYS.size }
    )
    val dayChipListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(state.selectedDayIndex) {
        if (pagerState.currentPage != state.selectedDayIndex) {
            pagerState.animateScrollToPage(
                page = state.selectedDayIndex,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)
            )
        }
        dayChipListState.animateScrollToItem(state.selectedDayIndex)
    }

    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != state.selectedDayIndex) {
            onSelectDay(pagerState.settledPage)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SwissSectionHeader(
                    indexCode = "ГИС СОЛО • E-SCHOOL.OBR.LENREG.RU",
                    title = "Школьный дневник",
                    subtitle = state.profile?.let {
                        "${it.fullName} · ${it.className}"
                    } ?: "Подключите учётную запись Госуслуг или откройте режим проверки",
                    trailing = {
                        IconButton(
                            onClick = if (state.hasPortalSession) onSyncNow else onOpenPortalLogin,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("diary_sync_button")
                        ) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Обновить дневник с портала",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                )

                // Swipe-linked Swiss Day Selector Strip
                LazyRow(
                    state = dayChipListState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(WEEK_DAYS) { idx, (shortLabel, _) ->
                        val isSelected = idx == pagerState.currentPage
                        val countForDay = state.lessons.count { it.dayOfWeekIndex == idx }

                        val containerColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            animationSpec = tween(220),
                            label = "day_chip_bg"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            animationSpec = tween(220),
                            label = "day_chip_fg"
                        )
                        val chipScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.05f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 460f),
                            label = "day_chip_scale"
                        )
                        val densityFraction by animateFloatAsState(
                            targetValue = (countForDay / 6f).coerceIn(0f, 1f),
                            animationSpec = tween(450, easing = FastOutSlowInEasing),
                            label = "day_density"
                        )

                        Surface(
                            modifier = Modifier
                                .size(width = 62.dp, height = 72.dp)
                                .graphicsLayer {
                                    scaleX = chipScale
                                    scaleY = chipScale
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectDay(idx)
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(
                                            page = idx,
                                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
                                        )
                                    }
                                }
                                .testTag("day_chip_$idx"),
                            shape = RoundedCornerShape(14.dp),
                            color = containerColor,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else LocalSwissColors.current.hairline
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = contentColor
                                )
                                Text(
                                    text = if (countForDay > 0) "$countForDay ур." else "—",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.8f)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(contentColor.copy(alpha = 0.16f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(densityFraction)
                                            .fillMaxHeight()
                                            .background(contentColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Fluid iOS/X HorizontalPager + PullToRefreshBox
            PullToRefreshBox(
                isRefreshing = state.isSyncing,
                onRefresh = { if (state.hasPortalSession) onSyncNow() else onOpenPortalLogin() },
                modifier = Modifier.weight(1f)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1
                ) { activeDayIdx ->
                    val dayLessons = state.lessons.filter { it.dayOfWeekIndex == activeDayIdx }
                    val totalHomework = dayLessons.count { it.homework.isNotBlank() }
                    val completedHomework = dayLessons.count { it.homework.isNotBlank() && it.homeworkDone }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (dayLessons.isNotEmpty()) {
                            item {
                                DayOverviewCard(
                                    dayTitle = WEEK_DAYS[activeDayIdx].second,
                                    dateLabel = dayLessons.firstOrNull()?.dateIso ?: WEEK_DAYS[activeDayIdx].first,
                                    lessonCount = dayLessons.size,
                                    completedHomework = completedHomework,
                                    totalHomework = totalHomework,
                                    dayGrades = dayLessons.mapNotNull { it.gradeValue }
                                )
                            }
                        }

                        if (state.lessons.isEmpty()) {
                            item {
                                EmptyPortalHeroCard(
                                    onOpenPortalLogin = onOpenPortalLogin,
                                    onOpenAdminPin = onOpenAdminPin
                                )
                            }
                        } else if (dayLessons.isEmpty()) {
                            item {
                                SwissCard {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "На ${WEEK_DAYS[activeDayIdx].second.lowercase()} уроков нет",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Свайпните влево или вправо для переключения дня или потяните вниз для обновления с e-school.obr.lenreg.ru.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(dayLessons, key = { _, item -> item.id }) { index, lesson ->
                                StaggeredSwissEntrance(index = index) {
                                    LessonSwissRowCard(
                                        lesson = lesson,
                                        onToggleHomework = { onToggleHomework(lesson.id, lesson.homeworkDone) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayOverviewCard(
    dayTitle: String,
    dateLabel: String,
    lessonCount: Int,
    completedHomework: Int,
    totalHomework: Int,
    dayGrades: List<String>
) {
    val hwProgress by animateFloatAsState(
        targetValue = if (totalHomework > 0) completedHomework.toFloat() / totalHomework.toFloat() else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "hw_progress"
    )

    SwissCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "${dayTitle.uppercase()} · $dateLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$lessonCount уроков · Д/З $completedHomework из $totalHomework",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (dayGrades.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dayGrades.take(4).forEach { mark ->
                                GradePill(grade = mark)
                            }
                        }
                    }
                }

                if (totalHomework > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(LocalSwissColors.current.hairline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hwProgress)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(LocalSwissColors.current.grade5Text)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonSwissRowCard(
    lesson: LessonEntity,
    onToggleHomework: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    SwissCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("lesson_card_${lesson.id}"),
        onClick = { expanded = !expanded }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.width(58.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = String.format("%02d", lesson.lessonNumber),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lesson.timeRange.substringBefore("–").trim(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(54.dp)
                        .background(LocalSwissColors.current.hairline)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lesson.subject,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = lesson.teacher,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Room,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = lesson.room,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val badgeValue = lesson.gradeValue ?: lesson.attendanceNote
                if (!badgeValue.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    GradePill(grade = badgeValue, large = true)
                }

                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Подробнее",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Время: ${lesson.timeRange} · ${lesson.dateIso}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Преподаватель: ${lesson.teacher} (${lesson.room})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!lesson.gradeComment.isNullOrBlank()) {
                                Text(
                                    text = "Комментарий к оценке: ${lesson.gradeComment} (вес ${lesson.gradeWeight})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (lesson.homework.isNotBlank()) {
                SwissHairlineDivider()
                val hwTextColor by animateColorAsState(
                    targetValue = if (lesson.homeworkDone) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = tween(220),
                    label = "hw_text_color"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleHomework)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("homework_toggle_${lesson.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Crossfade(targetState = lesson.homeworkDone, label = "hw_check_icon") { done ->
                        Icon(
                            imageVector = if (done) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = if (done) "Выполнено" else "Отметить выполненным",
                            tint = if (done) {
                                LocalSwissColors.current.grade5Text
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (lesson.homeworkDone) "ВЫПОЛНЕНО" else "ДОМАШНЕЕ ЗАДАНИЕ",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lesson.homeworkDone) {
                                LocalSwissColors.current.grade5Text
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = lesson.homework,
                            style = MaterialTheme.typography.bodyMedium,
                            color = hwTextColor,
                            textDecoration = if (lesson.homeworkDone) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPortalHeroCard(
    onOpenPortalLogin: () -> Unit,
    onOpenAdminPin: () -> Unit
) {
    SwissCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_swiss_hero_art_1796816656008),
                contentDescription = "Геометрическая иллюстрация Swiss UI",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                contentScale = ContentScale.Crop
            )
            SwissHairlineDivider()
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ПОДКЛЮЧЕНИЕ К ГИС «СОЛО»",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Войдите в Электронную школу ЛО",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Авторизуйтесь через Госуслуги (ЕСИА) на портале e-school.obr.lenreg.ru для загрузки расписания, домашних заданий и оценок, либо откройте режим диагностики для проверки интерфейса.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onOpenPortalLogin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("hero_esia_login_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Войти через Госуслуги (ЕСИА)")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenAdminPin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("hero_admin_mode_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LocalSwissColors.current.adminAccent.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = LocalSwissColors.current.adminAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Режим диагностики (QA)")
                }
            }
        }
    }
}
