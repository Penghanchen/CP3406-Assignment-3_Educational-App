package au.edu.jcu.weatherfolio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import au.edu.jcu.weatherfolio.domain.Source
import au.edu.jcu.weatherfolio.domain.WeatherCard

internal val PanelShape = RoundedCornerShape(20.dp)

@Composable
internal fun FolioPage(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter) {
        val margin = if (maxWidth < 360.dp) 14.dp else 22.dp
        Column(
            Modifier.widthIn(max = 740.dp).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = margin, end = margin, top = 22.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
internal fun PageTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        if (subtitle != null) SupportingText(subtitle)
    }
}

@Composable
internal fun SupportingText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
}

@Composable
internal fun FolioPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = PanelShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
internal fun Rule() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

internal fun sourceLabel(source: Source): String = when (source) {
    Source.EXAMPLE -> "Illustrative data"
    Source.FORECAST -> "Open-Meteo forecast"
}

@Composable
internal fun WeatherPlot(card: WeatherCard) {
    val readings = card.readings
    if (readings.isEmpty()) return
    val low = readings.minOf { it.celsius }
    val high = readings.maxOf { it.celsius }
    val description = readings.joinToString(", ") { "${it.timeLabel}, ${it.celsius} degrees Celsius" }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
        .background(colors.surfaceVariant.copy(alpha = .64f)).padding(11.dp)
        .clearAndSetSemantics { contentDescription = "Local temperature readings. $description." },
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(Modifier.fillMaxWidth().height(66.dp)) {
            val inset = size.width / (2f * readings.size)
            val points = readings.mapIndexed { i, reading ->
                val level = if (high == low) .5f else (reading.celsius - low).toFloat() / (high - low)
                Offset(inset + i * (size.width / readings.size),
                    8.dp.toPx() + (1f - level) * (size.height - 16.dp.toPx()))
            }
            listOf(.12f, .5f, .88f).forEach { fraction ->
                drawLine(colors.outlineVariant, Offset(inset, size.height * fraction),
                    Offset(size.width - inset, size.height * fraction), 1.dp.toPx())
            }
            val curve = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            val area = Path().apply {
                addPath(curve); lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height); close()
            }
            drawPath(area, colors.primary.copy(alpha = .10f))
            drawPath(curve, colors.primary, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round,
                join = StrokeJoin.Round))
            points.forEach {
                drawCircle(colors.primary, 4.dp.toPx(), it)
                drawCircle(colors.surfaceContainerLowest, 1.8.dp.toPx(), it)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val useTwo = maxWidth.value / LocalDensity.current.fontScale < 215
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                readings.chunked(if (useTwo) 2 else readings.size).forEach { group ->
                    Row(Modifier.fillMaxWidth()) {
                        group.forEach { reading ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${reading.celsius}°C", style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center)
                                Text(reading.timeLabel, style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CardDataTitle(card: WeatherCard) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(card.city.label, style = MaterialTheme.typography.titleLarge)
        val detail = if (card.source == Source.FORECAST) "${card.date} · " else ""
        SupportingText("${sourceLabel(card.source)} · ${detail}Local time")
    }
}

@Composable
internal fun ChoiceRow(
    label: String, detail: String?, selected: Boolean, enabled: Boolean = true,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(13.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLowest) {
        Row(modifier.fillMaxWidth().heightIn(min = 51.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RadioButton(selected, onClick = null, enabled = enabled)
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                if (detail != null) SupportingText(detail)
            }
        }
    }
}
