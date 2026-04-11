package com.idderatask.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.idderatask.domain.AppSettings
import com.idderatask.domain.DailySummary

@Composable
fun WeeklyChart(
    summary: List<DailySummary>,
    settings: AppSettings,
) {
    val maxValue = (summary.maxOfOrNull { it.totalVolume } ?: settings.dailyGoal).coerceAtLeast(1.0)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.primaryContainer
    Canvas(modifier = Modifier.fillMaxWidth().height(220.dp)) {
        val spacing = 20.dp.toPx()
        val availableWidth = size.width - spacing * (summary.size + 1)
        val barWidth = availableWidth / summary.size
        summary.forEachIndexed { index, item ->
            val left = spacing + index * (barWidth + spacing)
            val barHeight = ((item.totalVolume / maxValue).toFloat()) * (size.height - 40.dp.toPx())
            drawRoundRect(
                color = secondary,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height - 28.dp.toPx()),
                cornerRadius = CornerRadius(20f, 20f),
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(primary, primary.copy(alpha = 0.65f))),
                topLeft = Offset(left, size.height - barHeight - 28.dp.toPx()),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(20f, 20f),
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        summary.forEach { item ->
            Text(
                text = item.date.dayOfWeek.name.take(3),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
