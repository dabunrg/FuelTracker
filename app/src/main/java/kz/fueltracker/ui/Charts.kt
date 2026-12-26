package kz.fueltracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kz.fueltracker.R
import kz.fueltracker.domain.MonthExpense

/** [day] көлденең орынды береді: сирек жазылған күндердің арасы алшақ тұрады. */
data class ChartPoint(val day: Long, val value: Double)

/** Сызық графигі. Кемінде екі түрлі күн керек, соны шақырушы тексереді. */
@Composable
fun LineChart(points: List<ChartPoint>, color: Color = MaterialTheme.colorScheme.primary) {
    val min = points.minOf { it.value }
    val max = points.maxOf { it.value }
    val range = stringResource(R.string.chart_range, formatNumber(min), formatNumber(max))
    val grid = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    val dotCenter = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallText(range)
        Canvas(Modifier.fillMaxWidth().height(160.dp).semantics { contentDescription = range }) {
            val inset = 8.dp.toPx()
            val chartHeight = size.height - inset * 2
            val firstDay = points.first().day
            val days = (points.last().day - firstDay).coerceAtLeast(1)
            // Барлық мән бірдей болса, сызық ортада тұрады
            val span = max - min
            val offsets = points.map { point ->
                val x = inset + (point.day - firstDay).toFloat() / days * (size.width - inset * 2)
                val level = if (span == 0.0) 0.5f else ((point.value - min) / span).toFloat()
                Offset(x, inset + chartHeight * (1f - level))
            }
            for (step in 0..2) {
                val y = inset + chartHeight * step / 2
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            val line = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                offsets.drop(1).forEach { lineTo(it.x, it.y) }
            }
            val area = Path().apply {
                moveTo(offsets.first().x, size.height)
                offsets.forEach { lineTo(it.x, it.y) }
                lineTo(offsets.last().x, size.height)
                close()
            }
            drawPath(area, color.copy(alpha = 0.12f))
            drawPath(line, color, style = Stroke(width = 3.dp.toPx()))
            if (offsets.size <= 15) {
                offsets.forEach {
                    drawCircle(color, radius = 5.dp.toPx(), center = it)
                    drawCircle(dotCenter, radius = 2.5.dp.toPx(), center = it)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SmallText(formatShortDate(points.first().day))
            SmallText(formatShortDate(points.last().day))
        }
    }
}

/** Айлық шығын: төменде жанармай, үстінде сервис. */
@Composable
fun ExpenseChart(months: List<MonthExpense>) {
    val fuelColor = MaterialTheme.colorScheme.primary
    val serviceColor = MaterialTheme.colorScheme.tertiary
    val max = months.maxOf { it.total }.coerceAtLeast(1.0)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            months.forEach { month ->
                val description = "${formatMonth(month.month)}: ${formatNumber(month.total, 0)} ₸"
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SmallText(if (month.total > 0) compactMoney(month.total) else "")
                    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                        val barWidth = minOf(size.width * 0.7f, 36.dp.toPx())
                        val left = (size.width - barWidth) / 2
                        val corner = CornerRadius(6.dp.toPx())
                        val fuelHeight = (month.fuel / max).toFloat() * size.height
                        val totalHeight = (month.total / max).toFloat() * size.height
                        if (month.service > 0) {
                            drawRoundRect(
                                serviceColor,
                                Offset(left, size.height - totalHeight),
                                Size(barWidth, totalHeight - fuelHeight),
                                corner,
                            )
                        }
                        if (month.fuel > 0) {
                            drawRoundRect(
                                fuelColor, Offset(left, size.height - fuelHeight), Size(barWidth, fuelHeight), corner,
                            )
                        }
                    }
                    SmallText(formatMonth(month.month))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendItem(fuelColor, stringResource(R.string.expenses_fuel))
            LegendItem(serviceColor, stringResource(R.string.expenses_service))
        }
    }
}

/** 27 400 -> «27к»: алты баған телефон экранына сыюы үшін. */
private fun compactMoney(value: Double): String =
    if (value >= 1000) "${formatNumber(value / 1000, 0)}к" else formatNumber(value, 0)

@Composable
private fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        SmallText(text)
    }
}

@Composable
fun SmallText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}
