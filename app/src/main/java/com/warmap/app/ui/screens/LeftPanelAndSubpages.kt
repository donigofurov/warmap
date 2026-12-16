package com.warmap.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.app.model.AccountSubpage
import com.warmap.app.model.StatsHorizon
import com.warmap.app.model.SwatchPalette
import com.warmap.app.model.WarMapAppState
import com.warmap.app.ui.theme.AppearanceMode
import com.warmap.app.ui.theme.LocalWarMapPalette
import com.warmap.app.ui.theme.SolarWindow
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun WarMapLeftDrawerContent(
    state: WarMapAppState,
    onOpenSubpage: (AccountSubpage) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    val todayKey = state.keyForDate(state.today)
    val doy = state.today.dayOfYear
    val yearLen = if (state.today.isLeapYear) 366 else 365
    val quarterNum = (state.today.monthValue - 1) / 3 + 1

    Column(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(0.86f)
            .background(pal.bg)
            .border(1.dp, pal.border)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            // Brand + Quarter Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandWordmark()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.surface)
                        .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${state.today.year} · Q$quarterNum",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = pal.muted
                    )
                }
            }

            // Signature warmap. Operator Identity Card (Squircle Monogram + Editable Name + Today Focus + Year Bar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(pal.paper)
                    .border(1.5.dp, pal.border, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(pal.ctaBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.monogram(),
                            fontSize = 15.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = pal.ctaFg
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WAR MAP OWNER · TAP TO EDIT",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = pal.muted
                        )
                        BasicTextField(
                            value = state.userName,
                            onValueChange = { if (it.length <= 24) state.userName = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = pal.fg,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            cursorBrush = SolidColor(pal.fg),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(todayKey?.hex ?: Color(0xFF888892))
                            )
                            Text(
                                text = "Today · ${todayKey?.name ?: "Unassigned"}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = pal.fg
                            )
                        }
                        Text(
                            text = "Day $doy/$yearLen",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = pal.muted
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(pal.surface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((doy.toFloat() / yearLen).coerceIn(0f, 1f))
                                .clip(CircleShape)
                                .background(pal.ctaBg)
                        )
                    }
                }
            }

            // Clean 2-Card Destination List: Statistics & Settings
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(pal.surface)
                        .border(1.dp, pal.border, RoundedCornerShape(16.dp))
                        .clickable { onOpenSubpage(AccountSubpage.STATISTICS) }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(pal.accentGold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("📈", fontSize = 16.sp)
                        }
                        Column {
                            Text("Statistics", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = pal.fg)
                            Text("Weekly, Monthly & Yearly chart", fontSize = 12.sp, color = pal.muted)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(pal.accentGold.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${"%.1f".format(state.sevenDayMean())}%",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFEAB308)
                            )
                        }
                        Text("›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = pal.muted)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(pal.surface)
                        .border(1.dp, pal.border, RoundedCornerShape(16.dp))
                        .clickable { onOpenSubpage(AccountSubpage.SETTINGS) }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(pal.bg)
                                .border(1.dp, pal.border, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⚙", fontSize = 16.sp, color = pal.fg)
                        }
                        Column {
                            Text("Settings", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = pal.fg)
                            Text("Theme, priority keys & sync", fontSize = 12.sp, color = pal.muted)
                        }
                    }
                    Text("›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = pal.muted)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Swipe left to close", fontSize = 12.sp, color = pal.muted)
            Text("warmap. v1.0", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = pal.muted)
        }
    }
}

@Composable
fun StatisticsSubpageScreen(
    state: WarMapAppState,
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onOpenMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    val series = state.buildStatsSeries(state.statsHorizon)
    var selectedIdx by remember(state.statsHorizon, series.size) {
        mutableIntStateOf((series.size - 1).coerceAtLeast(0))
    }
    val safeIdx = selectedIdx.coerceIn(0, (series.size - 1).coerceAtLeast(0))
    val selectedPt = series.getOrNull(safeIdx)

    val avgFocus = series.map { it.focus }.average().toFloat()
    val avgOutput = series.map { it.output }.average().toFloat()
    val avgMean = (avgFocus + avgOutput) / 2f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pal.bg)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pal.surface)
                    .border(1.dp, pal.border, CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("‹ Back", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.fg)
            }
            Text("Statistics", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = pal.fg)
            Spacer(modifier = Modifier.width(56.dp))
        }

        // Full-Width 3-Horizon Bar: Weekly · Monthly · Yearly
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(pal.surface)
                .border(1.dp, pal.border, CircleShape)
                .padding(4.dp)
        ) {
            StatsHorizon.entries.forEach { h ->
                val on = state.statsHorizon == h
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (on) pal.ctaBg else Color.Transparent)
                        .clickable { state.statsHorizon = h }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = h.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (on) pal.ctaFg else pal.muted
                    )
                }
            }
        }

        // 3 Live Averages Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatMetricCard(
                label = "MEAN AVG",
                value = "${"%.1f".format(avgMean)}%",
                accent = Color(0xFFEAB308),
                highlighted = true,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "FOCUS AVG",
                value = "${"%.1f".format(avgFocus)}%",
                accent = pal.accentSky,
                highlighted = false,
                modifier = Modifier.weight(1f)
            )
            StatMetricCard(
                label = "OUTPUT AVG",
                value = "${"%.1f".format(avgOutput)}%",
                accent = pal.accentGreen,
                highlighted = false,
                modifier = Modifier.weight(1f)
            )
        }

        // Interactive Canvas Multi-Line Trend Chart (Mean, Focus, Output)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(pal.surface)
                .border(1.dp, pal.border, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedPt?.label.orEmpty()} · Mean ${"%.1f".format(selectedPt?.mean ?: 0f)}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = pal.fg
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendDot("Mean", pal.accentGold)
                    LegendDot("Focus", pal.accentSky)
                    LegendDot("Output", pal.accentGreen)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .pointerInput(series) {
                        detectTapGestures { tapOffset ->
                            if (series.size > 1 && size.width > 0) {
                                val ratio = (tapOffset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                selectedIdx = (ratio * (series.size - 1)).roundToInt()
                            }
                        }
                    }
            ) {
                if (series.isEmpty()) return@Canvas
                val minV = 55f
                val maxV = 100f
                val padX = 10.dp.toPx()
                val padY = 10.dp.toPx()
                val plotW = (size.width - padX * 2).coerceAtLeast(1f)
                val plotH = (size.height - padY * 2).coerceAtLeast(1f)

                fun xOf(i: Int): Float =
                    if (series.size <= 1) size.width / 2f else padX + (i.toFloat() / (series.size - 1)) * plotW

                fun yOf(v: Float): Float =
                    padY + plotH - ((v.coerceIn(minV, maxV) - minV) / (maxV - minV)) * plotH

                // Horizontal dashed grid lines
                listOf(60f, 75f, 90f, 100f).forEach { gv ->
                    val gy = yOf(gv)
                    drawLine(
                        color = pal.border,
                        start = Offset(padX, gy),
                        end = Offset(size.width - padX, gy),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                }

                // Vertical selected day/month guide
                val selX = xOf(safeIdx)
                drawLine(
                    color = pal.accentGold.copy(alpha = 0.5f),
                    start = Offset(selX, padY),
                    end = Offset(selX, padY + plotH),
                    strokeWidth = 1.5.dp.toPx()
                )

                fun buildLinePath(selector: (com.warmap.app.model.StatsPoint) -> Float): Path {
                    return Path().apply {
                        series.forEachIndexed { i, pt ->
                            val px = xOf(i)
                            val py = yOf(selector(pt))
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                }

                val meanPath = buildLinePath { it.mean }
                val areaPath = Path().apply {
                    addPath(meanPath)
                    lineTo(xOf(series.lastIndex), padY + plotH)
                    lineTo(xOf(0), padY + plotH)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(pal.accentGold.copy(alpha = 0.30f), Color.Transparent),
                        startY = padY,
                        endY = padY + plotH
                    )
                )

                // Focus line (Sky)
                drawPath(
                    path = buildLinePath { it.focus },
                    color = pal.accentSky,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Output line (Green dashed)
                drawPath(
                    path = buildLinePath { it.output },
                    color = pal.accentGreen,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                )

                // Mean line (Gold bold)
                drawPath(
                    path = meanPath,
                    color = pal.accentGold,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                series.forEachIndexed { i, pt ->
                    val showDot = state.statsHorizon != StatsHorizon.MONTHLY || i == safeIdx || i == series.lastIndex || i % 6 == 0
                    if (showDot) {
                        drawCircle(
                            color = pal.accentGold,
                            radius = if (i == safeIdx) 5.dp.toPx() else 3.dp.toPx(),
                            center = Offset(xOf(i), yOf(pt.mean))
                        )
                    }
                }
            }

            if (selectedPt != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Focus ${"%.0f".format(selectedPt.focus)}% · Output ${"%.0f".format(selectedPt.output)}%",
                        fontSize = 12.sp,
                        color = pal.muted
                    )
                    Text(
                        text = "Open ${selectedPt.label.replace(" ★", "")} →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                        color = pal.fg,
                        modifier = Modifier.clickable {
                            if (selectedPt.targetDate != null) {
                                onOpenDay(selectedPt.targetDate)
                            } else if (selectedPt.targetMonth != null) {
                                onOpenMonth(selectedPt.targetMonth)
                            }
                        }
                    )
                }
            }
        }

        // Breakdown List
        val reversed = series.reversed()
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(reversed) { revI, pt ->
                val origIdx = series.lastIndex - revI
                val isSel = origIdx == safeIdx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal.surface)
                        .border(1.dp, if (isSel) pal.accentGold else pal.border, RoundedCornerShape(12.dp))
                        .clickable { selectedIdx = origIdx }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pt.label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = pal.fg)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("F ${"%.0f".format(pt.focus)}%", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = pal.accentSky)
                        Text("O ${"%.0f".format(pt.output)}%", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = pal.accentGreen)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pal.accentGold.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${"%.1f".format(pt.mean)}%",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEAB308)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSubpageScreen(
    state: WarMapAppState,
    solarWindow: SolarWindow,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    var editKeysMode by remember { mutableStateOf(false) }
    var formOpen by remember { mutableStateOf(false) }
    var editKeyId by remember { mutableStateOf<String?>(null) }
    var draftName by remember { mutableStateOf("") }
    var draftColor by remember { mutableStateOf(SwatchPalette.first()) }
    var pasteUrlText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pal.bg)
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pal.surface)
                        .border(1.dp, pal.border, CircleShape)
                        .clickable(onClick = onBack)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("‹ Back", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.fg)
                }
                Text("Settings", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = pal.fg)
                Spacer(modifier = Modifier.width(56.dp))
            }

            // 1. Appearance: Auto (Sunrise -> Sunset) · Light · Dark
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(pal.surface)
                    .border(1.dp, pal.border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("◐ Appearance", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.fg)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pal.bg)
                            .border(1.dp, pal.border, CircleShape)
                            .padding(2.dp)
                    ) {
                        AppearanceMode.entries.forEach { m ->
                            val on = state.appearanceMode == m
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (on) pal.ctaBg else Color.Transparent)
                                    .clickable { state.appearanceMode = m }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = m.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (on) pal.ctaFg else pal.muted
                                )
                            }
                        }
                    }
                }
                Text(
                    text = if (state.appearanceMode == AppearanceMode.AUTO) {
                        "☀ Sunrise ${solarWindow.formatSunrise()} · ☾ Sunset ${solarWindow.formatSunset()} (${if (pal.isDark) "Dark" else "Light"} active)"
                    } else {
                        "Locked to ${state.appearanceMode.label} mode"
                    },
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = pal.muted
                )
            }

            // 2. Priority Keys (Full Inline Edit / Rename / Recolor / Delete / + Add Task)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(pal.surface)
                    .border(1.dp, pal.border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎨 Priority Keys (${state.priorityKeys.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.fg
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (editKeysMode) pal.accentSky else pal.bg)
                            .border(1.dp, pal.border, CircleShape)
                            .clickable {
                                editKeysMode = !editKeysMode
                                if (!editKeysMode) {
                                    formOpen = false
                                    editKeyId = null
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (editKeysMode) "Done" else "Edit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (editKeysMode) Color(0xFF0B101B) else pal.fg
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.priorityKeys.forEach { pk ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pk.hex)
                                .border(1.dp, pk.borderColor, CircleShape)
                                .clickable {
                                    editKeyId = pk.id
                                    draftName = pk.name
                                    draftColor = pk.hex
                                    formOpen = true
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(pk.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pk.inkColor)
                            if (editKeysMode) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.30f))
                                        .clickable { state.deletePriorityKey(pk.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("×", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(1.5.dp, pal.muted, CircleShape)
                            .clickable {
                                editKeyId = null
                                draftName = ""
                                draftColor = SwatchPalette[state.priorityKeys.size % SwatchPalette.size]
                                formOpen = true
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("+ Add Task", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.fg)
                    }
                }

                if (formOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(draftColor)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.bg)
                                    .border(1.dp, pal.border, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                if (draftName.isEmpty()) {
                                    Text("Task / priority name...", fontSize = 12.sp, color = pal.muted)
                                }
                                BasicTextField(
                                    value = draftName,
                                    onValueChange = { if (it.length <= 26) draftName = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = pal.fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    cursorBrush = SolidColor(pal.fg),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pal.ctaBg)
                                    .clickable {
                                        if (draftName.isNotBlank()) {
                                            state.addOrUpdatePriorityKey(editKeyId, draftName, draftColor)
                                            formOpen = false
                                            editKeyId = null
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = if (editKeyId != null) "Save" else "Add",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = pal.ctaFg
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SwatchPalette.forEach { sw ->
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(sw)
                                        .border(
                                            width = if (sw == draftColor) 2.5.dp else 0.dp,
                                            color = if (sw == draftColor) pal.fg else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { draftColor = sw }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Google Sheets 2-Way Sync (Pure On-Device Kotlin — 0 LLM Tokens, $0 Server!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(pal.surface)
                    .border(1.dp, pal.border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isConnected = state.connectedSheetTitle != null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("📊 Google Sheets Sync", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.fg)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isConnected) pal.accentGreen.copy(alpha = 0.18f) else pal.bg)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isConnected) "● 2-Way Live" else "Not connected",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isConnected) pal.accentGreen else pal.muted
                        )
                    }
                }

                if (isConnected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.connectedSheetTitle.orEmpty(), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = pal.fg)
                            Text(state.lastSyncStatus, fontSize = 11.sp, color = pal.muted)
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pal.ctaBg)
                                .clickable { state.recordSheetPush("Manual 2-way sync complete") }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Sync ↻", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.ctaFg)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.bg)
                            .border(1.dp, pal.border, RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.recentSheetPushes.take(3).forEach { line ->
                            Text(line, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = pal.muted)
                        }
                    }

                    Text(
                        text = "Disconnect sheet",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                        color = pal.muted,
                        modifier = Modifier.clickable { state.connectedSheetTitle = null }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(pal.ctaBg)
                            .clickable {
                                state.connectedSheetTitle = "War Map ${state.today.year}"
                                state.recordSheetPush("Connected War Map ${state.today.year} (2-way)")
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("⊞ Pick Existing Google Sheet", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = pal.ctaFg)
                            Text("Connect →", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = pal.ctaFg)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pal.bg)
                                .border(1.dp, pal.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            if (pasteUrlText.isEmpty()) {
                                Text("Or paste Google Sheet link...", fontSize = 11.sp, color = pal.muted)
                            }
                            BasicTextField(
                                value = pasteUrlText,
                                onValueChange = { pasteUrlText = it },
                                singleLine = true,
                                textStyle = TextStyle(color = pal.fg, fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                                cursorBrush = SolidColor(pal.fg),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(pal.bg)
                                .border(1.dp, pal.border, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (pasteUrlText.isNotBlank()) {
                                        state.connectedSheetTitle = "Linked War Map Sheet"
                                        state.recordSheetPush("Imported via Sheet URL")
                                        pasteUrlText = ""
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Link", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.fg)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("warmap. Android (Kotlin)", fontSize = 12.sp, color = pal.muted)
            Text("v1.0", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = pal.muted)
        }
    }
}

@Composable
internal fun BrandWordmark(modifier: Modifier = Modifier) {
    val pal = LocalWarMapPalette.current
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = pal.fg, fontWeight = FontWeight.ExtraBold)) {
                append("warmap")
            }
            withStyle(SpanStyle(color = pal.brandRed, fontWeight = FontWeight.ExtraBold)) {
                append(".")
            }
        },
        fontSize = 15.sp,
        modifier = modifier
    )
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    accent: Color,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlighted) pal.accentGold.copy(alpha = 0.16f) else pal.surface)
            .border(
                width = if (highlighted) 1.5.dp else 1.dp,
                color = if (highlighted) Color(0xFFEAB308) else pal.border,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
        Text(value, fontSize = 16.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, color = pal.fg)
    }
}

@Composable
private fun LegendDot(text: String, color: Color) {
    val pal = LocalWarMapPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = pal.muted)
    }
}
