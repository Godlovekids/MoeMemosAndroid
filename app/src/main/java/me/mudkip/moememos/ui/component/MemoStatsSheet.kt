package me.mudkip.moememos.ui.component

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import me.mudkip.moememos.R
import me.mudkip.moememos.ui.theme.chartBlueBottom
import me.mudkip.moememos.ui.theme.chartBlueTop
import me.mudkip.moememos.ui.theme.chartCoralBottom
import me.mudkip.moememos.ui.theme.chartCoralTop
import me.mudkip.moememos.ui.theme.chartGreenBottom
import me.mudkip.moememos.ui.theme.chartGreenTop
import me.mudkip.moememos.ui.theme.heatmapEmptyDark
import me.mudkip.moememos.ui.theme.heatmapEmptyLight
import me.mudkip.moememos.ui.theme.heatmapLevel1Dark
import me.mudkip.moememos.ui.theme.heatmapLevel1Light
import me.mudkip.moememos.ui.theme.heatmapLevel2Dark
import me.mudkip.moememos.ui.theme.heatmapLevel2Light
import me.mudkip.moememos.ui.theme.heatmapLevel3Dark
import me.mudkip.moememos.ui.theme.heatmapLevel3Light
import me.mudkip.moememos.ui.theme.heatmapLevel4Dark
import me.mudkip.moememos.ui.theme.heatmapLevel4Light
import me.mudkip.moememos.util.DayStat
import me.mudkip.moememos.util.MemoStatisticsSummary
import me.mudkip.moememos.util.MonthStat
import me.mudkip.moememos.util.YearStat
import me.mudkip.moememos.util.formatCompactCount
import me.mudkip.moememos.util.niceChartMax
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class StatsTab {
    MONTH,
    YEAR,
}

private val YearMonthTitleFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
private val FullDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

@Composable
internal fun heatmapCellColor(count: Int, darkTheme: Boolean = isSystemInDarkTheme()): Color {
    return if (darkTheme) {
        when (count) {
            0 -> heatmapEmptyDark
            1 -> heatmapLevel1Dark
            2 -> heatmapLevel2Dark
            in 3..4 -> heatmapLevel3Dark
            else -> heatmapLevel4Dark
        }
    } else {
        when (count) {
            0 -> heatmapEmptyLight
            1 -> heatmapLevel1Light
            2 -> heatmapLevel2Light
            in 3..4 -> heatmapLevel3Light
            else -> heatmapLevel4Light
        }
    }
}

private val ConsumeStatsVerticalOverscroll = object : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = Offset(0f, available.y)

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity = Velocity(0f, available.y)
}

@Composable
fun MemoStatsSheet(
    statistics: MemoStatisticsSummary,
    onDismiss: () -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    var activeTab by rememberSaveable { mutableStateOf(StatsTab.MONTH) }
    var selectedDay by remember { mutableStateOf<DayStat?>(null) }
    val monthListState = rememberLazyListState()
    val yearListState = rememberLazyListState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = LocalView.current
        val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                )
                window.setBackgroundDrawableResource(android.R.color.transparent)
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                window.setDimAmount(0f)
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    @Suppress("DEPRECATION")
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                val controller = WindowInsetsControllerCompat(window, dialogView)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }

        val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top bar with close icon and centered Month / Year segmented control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionIconButton(
                        label = stringResource(R.string.close),
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        StatsSegmentedSwitch(
                            activeTab = activeTab,
                            onTabSelected = { activeTab = it },
                        )
                    }

                    Spacer(modifier = Modifier.size(48.dp))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                        .nestedScroll(ConsumeStatsVerticalOverscroll),
                ) {
                    when (activeTab) {
                        StatsTab.MONTH -> {
                            MonthStatsContent(
                                monthlyStats = statistics.monthlyStats,
                                listState = monthListState,
                                bottomSafePadding = navBottomPadding,
                                selectedDay = selectedDay,
                                onSelectDay = { day ->
                                    selectedDay = if (selectedDay?.date == day.date) null else day
                                },
                            )
                        }
                        StatsTab.YEAR -> {
                            YearStatsContent(
                                yearlyStats = statistics.yearlyStats,
                                listState = yearListState,
                                bottomSafePadding = navBottomPadding,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsSegmentedSwitch(
    activeTab: StatsTab,
    onTabSelected: (StatsTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .width(210.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatsTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val label = stringResource(
                if (tab == StatsTab.MONTH) R.string.stats_month else R.string.stats_year
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.surfaceContainerLowest
                        else Color.Transparent
                    )
                    .clickable { onTabSelected(tab) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MonthStatsContent(
    monthlyStats: List<MonthStat>,
    listState: LazyListState,
    bottomSafePadding: Dp,
    selectedDay: DayStat?,
    onSelectDay: (DayStat) -> Unit,
) {
    val weekHeaders = remember {
        DayOfWeek.entries.map { day ->
            day.getDisplayName(TextStyle.NARROW, Locale.getDefault())
        }
    }
    val today = remember { LocalDate.now() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Fixed weekday header (Mon..Sun)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            weekHeaders.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Selected day tooltip pill
        if (selectedDay != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.stats_day_detail,
                        FullDateFormatter.format(selectedDay.date),
                        selectedDay.memoCount,
                        formatCompactCount(selectedDay.wordCount),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        if (monthlyStats.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.stats_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            return
        }

        LazyColumn(
            state = listState,
            overscrollEffect = null,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 24.dp + bottomSafePadding,
            ),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            items(monthlyStats, key = { it.yearMonth.toString() }) { monthStat ->
                MonthCalendarSection(
                    monthStat = monthStat,
                    today = today,
                    selectedDate = selectedDay?.date,
                    onSelectDay = onSelectDay,
                )
            }
        }
    }
}

@Composable
private fun MonthCalendarSection(
    monthStat: MonthStat,
    today: LocalDate,
    selectedDate: LocalDate?,
    onSelectDay: (DayStat) -> Unit,
) {
    val firstDayOffset = monthStat.yearMonth.atDay(1).dayOfWeek.value - 1 // Monday = 0 .. Sunday = 6
    val daysInMonth = monthStat.yearMonth.lengthOfMonth()
    val totalSlots = firstDayOffset + daysInMonth
    val rows = (totalSlots + 6) / 7
    val darkTheme = isSystemInDarkTheme()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = YearMonthTitleFormatter.format(monthStat.yearMonth),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(
                R.string.stats_month_summary,
                monthStat.memoCount,
                formatCompactCount(monthStat.wordCount),
                monthStat.activeDays,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (col in 0 until 7) {
                        val slot = row * 7 + col
                        val dayOfMonth = slot - firstDayOffset + 1
                        if (dayOfMonth in 1..daysInMonth) {
                            val date = monthStat.yearMonth.atDay(dayOfMonth)
                            val dayStat = monthStat.days[dayOfMonth]
                            val count = dayStat?.memoCount ?: 0
                            val isToday = date == today
                            val isSelected = date == selectedDate
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = dayStat != null) {
                                        if (dayStat != null) onSelectDay(dayStat)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(heatmapCellColor(count, darkTheme))
                                        .then(
                                            when {
                                                isSelected -> Modifier.border(
                                                    1.5.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(6.dp),
                                                )
                                                isToday -> Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                                    RoundedCornerShape(6.dp),
                                                )
                                                else -> Modifier
                                            }
                                        ),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearStatsContent(
    yearlyStats: List<YearStat>,
    listState: LazyListState,
    bottomSafePadding: Dp,
) {
    if (yearlyStats.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.stats_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
            )
        }
        return
    }

    LazyColumn(
        state = listState,
        overscrollEffect = null,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 24.dp + bottomSafePadding,
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        items(yearlyStats, key = { it.year }) { yearStat ->
            YearSection(yearStat = yearStat)
        }
    }
}

@Composable
private fun YearSection(yearStat: YearStat) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = yearStat.year.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        YearlyBarChartCard(
            headlineNumber = yearStat.totalMemos.toString(),
            unitLabel = stringResource(R.string.stats_year_memos_unit),
            values = yearStat.monthlyMemos,
            barTopColor = chartGreenTop,
            barBottomColor = chartGreenBottom,
        )

        YearlyBarChartCard(
            headlineNumber = formatCompactCount(yearStat.totalWords),
            unitLabel = stringResource(R.string.stats_year_words_unit),
            values = yearStat.monthlyWords,
            barTopColor = chartBlueTop,
            barBottomColor = chartBlueBottom,
        )

        YearlyBarChartCard(
            headlineNumber = yearStat.totalActiveDays.toString(),
            unitLabel = stringResource(R.string.stats_year_days_unit),
            values = yearStat.monthlyActiveDays,
            barTopColor = chartCoralTop,
            barBottomColor = chartCoralBottom,
        )
    }
}

@Composable
private fun YearlyBarChartCard(
    headlineNumber: String,
    unitLabel: String,
    values: List<Int>,
    barTopColor: Color,
    barBottomColor: Color,
) {
    val maxVal = remember(values) { niceChartMax(values.maxOrNull() ?: 0) }
    val midVal = maxVal / 2
    val axisLineColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = MemoCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = memoCardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = headlineNumber,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            ) {
                // 12-month rounded gradient bars + dashed vertical axis on right
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val slotCount = 12
                        val chartWidth = size.width - 10.dp.toPx()
                        val slotWidth = chartWidth / slotCount
                        val barWidth = (slotWidth * 0.68f).coerceAtLeast(4.dp.toPx())
                        val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        val chartHeight = size.height

                        for (i in 0 until slotCount) {
                            val v = values.getOrElse(i) { 0 }
                            if (v <= 0) continue
                            val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                            val barHeight = (chartHeight * ratio).coerceAtLeast(4.dp.toPx())
                            val left = i * slotWidth + (slotWidth - barWidth) / 2f
                            val top = chartHeight - barHeight
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(barTopColor, barBottomColor),
                                    startY = top,
                                    endY = chartHeight,
                                ),
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = cornerRadius,
                            )
                        }

                        // Dashed vertical Y-axis line on the right edge
                        val axisX = size.width - 2.dp.toPx()
                        drawLine(
                            color = axisLineColor,
                            start = Offset(axisX, 0f),
                            end = Offset(axisX, chartHeight),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Month labels 1..12
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 10.dp),
                    ) {
                        for (month in 1..12) {
                            Text(
                                text = month.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Y-axis tick labels (max / mid / 0)
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .padding(bottom = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = formatCompactCount(maxVal),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        text = formatCompactCount(midVal),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}
