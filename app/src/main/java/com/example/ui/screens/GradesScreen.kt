package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SubjectGradeEntity
import com.example.ui.components.AnimatedGpaArcGauge
import com.example.ui.components.GradePill
import com.example.ui.components.QuarterMarkBadge
import com.example.ui.components.StaggeredSwissEntrance
import com.example.ui.components.SwissCard
import com.example.ui.components.SwissHairlineDivider
import com.example.ui.components.SwissSectionHeader
import com.example.ui.theme.LocalSwissColors
import com.example.ui.viewmodel.DiaryUiState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradesScreen(
    state: DiaryUiState,
    onSelectTerm: (Int) -> Unit,
    onSyncNow: () -> Unit,
    onOpenPortalLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedSubject by remember { mutableStateOf<SubjectGradeEntity?>(null) }
    val pagerState = rememberPagerState(
        initialPage = (state.selectedTerm - 1).coerceIn(0, 3),
        pageCount = { 4 }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(state.selectedTerm) {
        val target = (state.selectedTerm - 1).coerceIn(0, 3)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(
                page = target,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)
            )
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        val settledTerm = pagerState.settledPage + 1
        if (settledTerm != state.selectedTerm) {
            onSelectTerm(settledTerm)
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
                    indexCode = "ТАБЕЛЬ УСПЕВАЕМОСТИ",
                    title = "Оценки и средний балл",
                    subtitle = "Средний балл, четвертные и аналитика по предметам",
                    trailing = {
                        IconButton(
                            onClick = if (state.hasPortalSession) onSyncNow else onOpenPortalLogin,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("grades_sync_button")
                        ) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Загрузить оценки и средний балл с портала",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                )

                // Swipe-linked 4-Quarter Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..4).forEach { term ->
                        val selected = (term - 1) == pagerState.currentPage
                        val termGradesList = state.grades.filter { it.term == term }
                        val termAvg = if (termGradesList.isNotEmpty()) {
                            termGradesList.map { it.averageScore }.average()
                        } else null

                        val bgColor by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            animationSpec = tween(220),
                            label = "term_bg"
                        )
                        val fgColor by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            animationSpec = tween(220),
                            label = "term_fg"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1.03f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "term_scale"
                        )

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectTerm(term)
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(
                                            page = term - 1,
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)
                                        )
                                    }
                                }
                                .testTag("term_tab_$term"),
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else LocalSwissColors.current.hairline
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$term ЧЕТВ.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = fgColor
                                )
                                Text(
                                    text = termAvg?.let { String.format(Locale.US, "%.2f", it) } ?: "—",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fgColor.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isSyncing,
                onRefresh = { if (state.hasPortalSession) onSyncNow() else onOpenPortalLogin() },
                modifier = Modifier.weight(1f)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1
                ) { pageIndex ->
                    val activeTerm = pageIndex + 1
                    val termGrades = state.grades.filter { it.term == activeTerm }
                    val allMarks = termGrades.flatMap {
                        it.gradesCsv.split(",").mapNotNull { s -> s.trim().toIntOrNull() }
                    }
                    val termAverage = if (termGrades.isEmpty()) 0.0 else termGrades.map { it.averageScore }.average()
                    val fives = allMarks.count { it == 5 }
                    val fours = allMarks.count { it == 4 }
                    val threes = allMarks.count { it == 3 }
                    val twos = allMarks.count { it <= 2 }
                    val totalMarks = allMarks.size.coerceAtLeast(1)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (termGrades.isEmpty()) {
                            item {
                                SwissCard {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Assessment,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "Нет оценок за $activeTerm четверть",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Войдите через Госуслуги на портале e-school.obr.lenreg.ru и откройте страницу оценок или загрузите QA-данные в режиме диагностики.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(
                                            onClick = onOpenPortalLogin,
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Подключить e-school.obr.lenreg.ru")
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                SwissCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                                        ) {
                                            AnimatedGpaArcGauge(gpa = termAverage)

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "$activeTerm ЧЕТВЕРТЬ · СР. БАЛЛ",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "${termGrades.size} предм. · ${allMarks.size} оценок",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                DistributionBarRow("5", fives, totalMarks, LocalSwissColors.current.grade5Text)
                                                DistributionBarRow("4", fours, totalMarks, LocalSwissColors.current.grade4Text)
                                                DistributionBarRow("3", threes, totalMarks, LocalSwissColors.current.grade3Text)
                                                if (twos > 0) {
                                                    DistributionBarRow("2", twos, totalMarks, LocalSwissColors.current.grade2Text)
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))
                                        SwissHairlineDivider()
                                        Spacer(modifier = Modifier.height(12.dp))

                                        Text(
                                            text = "ПРОФИЛЬ СРЕДНИХ БАЛЛОВ ПО ПРЕДМЕТАМ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))

                                        SubjectAverageCanvasChart(
                                            scores = termGrades.map { it.averageScore },
                                            lineColor = MaterialTheme.colorScheme.primary,
                                            gridColor = LocalSwissColors.current.hairline,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(82.dp)
                                        )
                                    }
                                }
                            }

                            itemsIndexed(termGrades, key = { _, item -> item.id }) { index, subject ->
                                StaggeredSwissEntrance(index = index) {
                                    SubjectGradeCard(
                                        subject = subject,
                                        onClick = { inspectedSubject = subject }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeSubject = inspectedSubject
    if (activeSubject != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedSubject = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            SubjectDetailSheetContent(subject = activeSubject)
        }
    }
}

@Composable
private fun DistributionBarRow(
    label: String,
    count: Int,
    total: Int,
    color: Color
) {
    val fraction by animateFloatAsState(
        targetValue = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "dist_bar_$label"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(LocalSwissColors.current.hairline)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(22.dp)
        )
    }
}

@Composable
private fun SubjectAverageCanvasChart(
    scores: List<Double>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    val revealProgress by animateFloatAsState(
        targetValue = if (scores.isEmpty()) 0f else 1f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "chart_reveal"
    )

    Canvas(modifier = modifier) {
        if (scores.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val padY = 10.dp.toPx()
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        listOf(0f, 0.5f, 1f).forEach { ratio ->
            val y = padY + ratio * usableH
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val stepX = if (scores.size > 1) w / (scores.size - 1) else w
        val points = scores.mapIndexed { index, score ->
            val normalized = (((score - 2.0) / 3.0) * revealProgress).coerceIn(0.0, 1.0).toFloat()
            val x = if (scores.size == 1) w / 2f else index * stepX
            val y = padY + (1f - normalized) * usableH
            Offset(x, y)
        }

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { i, pt ->
            if (i == 0) {
                linePath.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, h - padY)
                fillPath.lineTo(pt.x, pt.y)
            } else {
                linePath.lineTo(pt.x, pt.y)
                fillPath.lineTo(pt.x, pt.y)
            }
        }
        if (points.isNotEmpty()) {
            fillPath.lineTo(points.last().x, h - padY)
            fillPath.close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.24f),
                    lineColor.copy(alpha = 0.0f)
                )
            )
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = pt
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectGradeCard(
    subject: SubjectGradeEntity,
    onClick: () -> Unit
) {
    val marks = subject.gradesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    val avgColor = when {
        subject.averageScore >= 4.5 -> LocalSwissColors.current.grade5Text
        subject.averageScore >= 3.5 -> LocalSwissColors.current.grade4Text
        subject.averageScore >= 2.5 -> LocalSwissColors.current.grade3Text
        else -> LocalSwissColors.current.grade2Text
    }
    val progress by animateFloatAsState(
        targetValue = ((subject.averageScore - 2.0) / 3.0).coerceIn(0.0, 1.0).toFloat(),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "subject_avg_bar"
    )

    SwissCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_card_${subject.id}"),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subject.subject,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subject.teacher,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (subject.averageScore > 0.0) {
                            String.format(Locale.US, "%.2f", subject.averageScore)
                        } else "—",
                        style = MaterialTheme.typography.headlineMedium,
                        color = avgColor,
                        fontWeight = FontWeight.Bold
                    )
                    if (!subject.finalMark.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        QuarterMarkBadge(
                            label = "ЧЕТВ.",
                            mark = subject.finalMark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(LocalSwissColors.current.hairline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(avgColor)
                )
            }

            if (marks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    marks.forEach { mark ->
                        GradePill(grade = mark)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectDetailSheetContent(subject: SubjectGradeEntity) {
    val nums = subject.gradesCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
    val count = nums.size
    val sum = nums.sum()

    fun neededFivesForTarget(targetAvg: Double): Int {
        if (count == 0) return 0
        if (subject.averageScore >= targetAvg) return 0
        val needed = ceil((targetAvg * count - sum) / (5.0 - targetAvg)).toInt()
        return needed.coerceAtLeast(0)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "${subject.term} ЧЕТВЕРТЬ · ДЕТАЛИ ПРЕДМЕТА",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = subject.subject,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subject.teacher,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, LocalSwissColors.current.hairline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "СРЕДНИЙ БАЛЛ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f", subject.averageScore),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, LocalSwissColors.current.hairline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ЗА ЧЕТВЕРТЬ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = subject.finalMark ?: "—",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (nums.isNotEmpty()) {
            Text(
                text = "ТЕКУЩИЕ ОЦЕНКИ (${nums.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                nums.forEach { n -> GradePill(grade = n.toString(), large = true) }
            }

            val toFive = neededFivesForTarget(4.50)
            val toFour = neededFivesForTarget(3.50)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, LocalSwissColors.current.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ПРОГНОЗ УЛУЧШЕНИЯ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            subject.averageScore >= 4.50 -> "Текущий балл соответствует «5»."
                            toFive > 0 -> "До «5» (≥ 4.50) нужно получить подряд пятёрок: $toFive."
                            else -> "До «4» (≥ 3.50) нужно пятёрок: $toFour."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
