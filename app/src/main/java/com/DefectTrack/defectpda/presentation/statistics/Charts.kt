package com.DefectTrack.defectpda.presentation.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.DefectTrack.defectpda.domain.model.ColorSizeStatItem
import com.DefectTrack.defectpda.ui.theme.StatusError
import com.DefectTrack.defectpda.ui.theme.StatusOnline
import com.DefectTrack.defectpda.ui.theme.StatusWarning

private val PIE_COLORS = listOf(
    Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047),
    Color(0xFFFB8C00), Color(0xFF8E24AA)
)

@Composable
fun DefectPieChart(data: Map<String, Int>) {
    if (data.isEmpty()) return
    val total = data.values.sum().toFloat()
    val entries = data.entries.toList()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
            val diameter = minOf(size.width, size.height) * 0.9f
            val offset = androidx.compose.ui.geometry.Offset(
                (size.width - diameter) / 2f, (size.height - diameter) / 2f
            )
            var startAngle = -90f
            entries.forEachIndexed { i, (_, count) ->
                val sweep = count / total * 360f
                drawArc(
                    color = PIE_COLORS[i % PIE_COLORS.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = offset,
                    size = Size(diameter, diameter)
                )
                startAngle += sweep
            }
        }
        // Legend
        entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { i, (type, count) ->
                    val colorIdx = entries.indexOf(row[i])
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Canvas(Modifier.size(10.dp)) {
                            drawCircle(PIE_COLORS[colorIdx % PIE_COLORS.size])
                        }
                        Text("$type: $count", style = MaterialTheme.typography.bodySmall,
                            maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun ColorSizeBarChart(stats: List<ColorSizeStatItem>) {
    if (stats.isEmpty()) return
    val maxCount = stats.maxOf { it.defectCount }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        stats.forEach { item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${item.color} ${item.size}",
                    modifier = Modifier.width(72.dp),
                    style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(
                    progress = { item.defectCount / maxCount.toFloat() },
                    modifier = Modifier.weight(1f).height(10.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Text("${item.defectCount}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(28.dp))
            }
        }
    }
}

@Composable
fun DefectRateBar(rate: Float?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val progress = rate?.coerceIn(0f, 0.12f)?.div(0.12f) ?: 0f
        val color = when {
            rate == null   -> MaterialTheme.colorScheme.outline
            rate > 0.06f   -> StatusError
            rate > 0.03f   -> StatusWarning
            else           -> StatusOnline
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("不良率", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(40.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.weight(1f).height(12.dp),
                color = color
            )
            Text(rate?.let { "${(it * 100).toInt()}%" } ?: "—",
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier.width(32.dp))
        }
        Text("警戒: 3%   告警: 6%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
