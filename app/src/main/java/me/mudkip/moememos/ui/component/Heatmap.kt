package me.mudkip.moememos.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import me.mudkip.moememos.data.model.DailyUsageStat
import me.mudkip.moememos.viewmodel.LocalMemos
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private const val HEATMAP_COLUMNS = 12

@Composable
fun Heatmap(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val memosViewModel = LocalMemos.current
    val dailyCounts = memosViewModel.statistics.dailyCounts
    val today = remember { LocalDate.now() }

    // Build 12 full weeks ending on the Sunday of the current week (Monday..Sunday rows)
    val columns = remember(dailyCounts, today) {
        val currentWeekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val firstMonday = currentWeekMonday.minusWeeks((HEATMAP_COLUMNS - 1).toLong())
        List(HEATMAP_COLUMNS) { colIndex ->
            val monday = firstMonday.plusWeeks(colIndex.toLong())
            List(7) { rowIndex ->
                val date = monday.plusDays(rowIndex.toLong())
                val count = if (date.isAfter(today)) 0 else (dailyCounts[date] ?: 0)
                DailyUsageStat(date = date, count = count)
            }
        }
    }

    // Collect distinct recent months displayed across the 12 columns (last 3 months)
    val monthLabels = remember(columns) {
        val locale = Locale.getDefault()
        val seen = LinkedHashSet<Int>()
        val labels = ArrayList<String>()
        for (col in columns) {
            val midDate = col[3].date
            if (seen.add(midDate.monthValue)) {
                labels.add(midDate.month.getDisplayName(TextStyle.SHORT, locale))
            }
        }
        labels.takeLast(3)
    }

    val cardShape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, cardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (rowIndex in 0 until 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (colIndex in 0 until HEATMAP_COLUMNS) {
                        HeatmapStat(
                            day = columns[colIndex][rowIndex],
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            monthLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}
