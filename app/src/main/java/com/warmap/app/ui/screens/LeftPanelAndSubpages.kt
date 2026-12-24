package com.warmap.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.app.model.AccountSubpage
import com.warmap.app.model.StatsHorizon
import com.warmap.app.model.StatsPoint
import com.warmap.app.model.SwatchPalette
import com.warmap.app.model.WarMapAppState
import com.warmap.app.ui.components.BentoCard
import com.warmap.app.ui.components.GlassPillButton
import com.warmap.app.ui.components.KeyEditorForm
import com.warmap.app.ui.components.PriorityKeyChip
import com.warmap.app.ui.components.RomanHelmetLogo
import com.warmap.app.ui.theme.AppearanceMode
import com.warmap.app.ui.theme.LocalWarMapPalette
import com.warmap.app.ui.theme.SolarWindow
import java.time.LocalDate
import java.util.Locale

@Composable
fun WarMapLeftDrawerContent(
    state: WarMapAppState,
    onOpenSubpage: (AccountSubpage) -> Unit,
    onReplayIntro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    val todayKey = state.keyForDate(state.today)
    val doy = state.today.dayOfYear
    val yearDays = if (state.today.isLeapYear) 366 else 365
    val qLabel = "${state.today.year} · Q${((state.today.monthValue - 1) / 3) + 1}"
    val live7dMean = state.buildStatsSeries(StatsHorizon.WEEKLY).map { it.mean }.average().toFloat()

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(pal.glassBg)
            .border(1.dp, pal.glassBorder)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Brand Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RomanHelmetLogo(size = 38.dp)
                    Text("War Map", color = pal.fg, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif)
                }
                Text(
                    qLabel,
                    color = pal.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pal.paper)
                        .border(1.dp, pal.bentoBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Operator Identity Card
            BentoCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(pal.romanClay, pal.romanClayDeep))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(state.monogram(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OPERATOR · TAP TO EDIT", color = pal.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            BasicTextField(
                                value = state.userName,
                                onValueChange = { if (it.length <= 24) state.userName = it },
                                singleLine = true,
                                textStyle = TextStyle(color = pal.fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif),
                                cursorBrush = SolidColor(pal.fg),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(pal.bentoBorder))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(todayKey?.hex ?: pal.muted))
                            Text("Today · ${todayKey?.name ?: "Unassigned"}", color = pal.fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Day $doy/$yearDays", color = pal.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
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
                                .fillMaxWidth((doy.toFloat() / yearDays).coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(pal.romanClay, pal.accentGold)))
                        )
                    }
                }
            }

            // Navigation Bento Cards
            DrawerMenuRow(
                title = "Statistics",
                subtitle = "Mean, Focus & Output chart",
                badge = String.format(Locale.US, "%.1f%%", live7dMean),
                iconBg = Brush.verticalGradient(listOf(pal.samYellowBg, pal.samYellowEnd)),
                iconLabel = "↗",
                iconFg = pal.samYellowInk,
                onClick = { onOpenSubpage(AccountSubpage.STATISTICS) }
            )
            DrawerMenuRow(
                title = "Settings",
                subtitle = "Theme, priority keys & sync",
                badge = null,
                iconBg = Brush.verticalGradient(listOf(pal.surface, pal.surface)),
                iconLabel = "⚙",
                iconFg = pal.fg,
                onClick = { onOpenSubpage(AccountSubpage.SETTINGS) }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Swipe left to close", color = pal.muted, fontSize = 11.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Replay Intro",
                    color = pal.fg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pal.surface)
                        .border(1.dp, pal.bentoBorder, CircleShape)
                        .clickable(onClick = onReplayIntro)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Text("v3", color = pal.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun DrawerMenuRow(
    title: String,
    subtitle: String,
    badge: String?,
    iconBg: Brush,
    iconLabel: String,
    iconFg: Color,
    onClick: () -> Unit
) {
    val pal = LocalWarMapPalette.current
    BentoCard(
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(iconLabel, color = iconFg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(title, color = pal.fg, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                    Text(subtitle, color = pal.muted, fontSize = 11.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (badge != null) {
                    Text(
                        badge,
                        color = pal.samYellowInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(pal.samYellowBg, pal.samYellowEnd)))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text("›", color = pal.muted, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StatisticsSubpageScreen(
    state: WarMapAppState,
    onBack: () -> Unit,
    onJumpToDate: (LocalDate) -> Unit,
    onJumpToMonth: (Int) -> Unit
) {
    val pal = LocalWarMapPalette.current
    val series = state.buildStatsSeries(state.statsHorizon)
    var selectedIdx by remember(state.statsHorizon, series.size) { mutableIntStateOf((series.size - 1).coerceAtLeast(0)) }
    val curPoint = series.getOrNull(selectedIdx) ?: series.lastOrNull()

    val avgMean = series.map { it.mean }.average().toFloat()
    val avgFocus = series.map { it.focus }.average().toFloat()
    val avgOutput = series.map { it.output }.average().toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassPillButton(text = "Back", leading = "‹", onClick = onBack)
            Text("Statistics", color = pal.fg, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
            Spacer(modifier = Modifier.size(56.dp))
        }

        // 3-Horizon Liquid Glass Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(pal.glassBg)
                .border(1.dp, pal.glassBorder, CircleShape)
                .padding(4.dp)
        ) {
            StatsHorizon.entries.forEach { h ->
                val active = state.statsHorizon == h
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (active) pal.ctaBg else Color.Transparent)
                        .clickable { state.statsHorizon = h }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        h.label,
                        color = if (active) pal.ctaFg else pal.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 3 Average Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(pal.samYellowBg, pal.samYellowEnd)))
                    .border(1.dp, pal.samYellowBorder, RoundedCornerShape(18.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("MEAN AVG", color = pal.samYellowInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(String.format(Locale.US, "%.1f%%", avgMean), color = pal.samYellowInk, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
            }
            StatAvgCard("FOCUS AVG", avgFocus, pal.accentSky, Modifier.weight(1f))
            StatAvgCard("OUTPUT AVG", avgOutput, pal.accentGreen, Modifier.weight(1f))
        }

        // Interactive Chart Card
        BentoCard(cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (curPoint != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${curPoint.label} · ${String.format(Locale.US, "%.1f%%", curPoint.mean)}",
                            color = pal.fg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("F ${curPoint.focus.toInt()}% · O ${curPoint.output.toInt()}%", color = pal.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
                StatsLineChart(series = series, selectedIdx = selectedIdx, modifier = Modifier.fillMaxWidth().height(110.dp))
            }
        }

        // Breakdown List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(series) { idx, pt ->
                BentoCard(
                    cornerRadius = 14.dp,
                    borderColor = if (idx == selectedIdx) pal.strongBorder else pal.bentoBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedIdx = idx
                            pt.targetDate?.let(onJumpToDate) ?: pt.targetMonth?.let(onJumpToMonth)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(pt.label, color = pal.fg, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("F ${pt.focus.toInt()}%", color = pal.accentSky, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text("O ${pt.output.toInt()}%", color = pal.accentGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                String.format(Locale.US, "%.1f%%", pt.mean),
                                color = pal.samYellowInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pal.accentGold)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatAvgCard(label: String, value: Float, color: Color, modifier: Modifier = Modifier) {
    val pal = LocalWarMapPalette.current
    BentoCard(cornerRadius = 18.dp, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(String.format(Locale.US, "%.1f%%", value), color = pal.fg, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun StatsLineChart(series: List<StatsPoint>, selectedIdx: Int, modifier: Modifier = Modifier) {
    val pal = LocalWarMapPalette.current
    Canvas(modifier = modifier) {
        if (series.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val minY = 50f
        val maxY = 100f
        fun ptOffset(i: Int, v: Float): Offset {
            val x = (i.toFloat() / (series.size - 1)) * w
            val y = h - ((v - minY) / (maxY - minY)).coerceIn(0f, 1f) * h
            return Offset(x, y)
        }

        val paths = listOf(
            pal.accentGold to series.mapIndexed { i, p -> ptOffset(i, p.mean) },
            pal.accentSky to series.mapIndexed { i, p -> ptOffset(i, p.focus) },
            pal.accentGreen to series.mapIndexed { i, p -> ptOffset(i, p.output) }
        )
        paths.forEach { (color, pts) ->
            val path = Path().apply {
                pts.forEachIndexed { idx, off ->
                    if (idx == 0) moveTo(off.x, off.y) else lineTo(off.x, off.y)
                }
            }
            drawPath(path, color = color, style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        series.getOrNull(selectedIdx)?.let { sel ->
            val off = ptOffset(selectedIdx, sel.mean)
            drawCircle(color = pal.accentGold, radius = 6f, center = off)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSubpageScreen(
    state: WarMapAppState,
    solarWindow: SolarWindow,
    onBack: () -> Unit,
    onConnectMockSheet: (String) -> Unit,
    onDisconnectSheet: () -> Unit,
    onTriggerManualSync: () -> Unit
) {
    val pal = LocalWarMapPalette.current
    var editingKeys by remember { mutableStateOf(false) }
    var showKeyForm by remember { mutableStateOf(false) }
    var editingKeyId by remember { mutableStateOf<String?>(null) }
    var draftName by remember { mutableStateOf("") }
    var draftColor by remember { mutableStateOf(SwatchPalette.first()) }
    var sheetUrlInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassPillButton(text = "Back", leading = "‹", onClick = onBack)
                Text("Settings", color = pal.fg, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
                Spacer(modifier = Modifier.size(56.dp))
            }

            // Appearance Card
            BentoCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("◐ Appearance", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pal.bg)
                                .border(1.dp, pal.bentoBorder, CircleShape)
                                .padding(2.dp)
                        ) {
                            AppearanceMode.entries.forEach { mode ->
                                val active = state.appearanceMode == mode
                                Text(
                                    mode.label,
                                    color = if (active) pal.ctaFg else pal.muted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) pal.ctaBg else Color.Transparent)
                                        .clickable { state.appearanceMode = mode }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        "Auto: Sunrise ${solarWindow.formatSunrise()} → Sunset ${solarWindow.formatSunset()}",
                        color = pal.muted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Priority Keys Card (Reuses PriorityKeyChip & KeyEditorForm)
            BentoCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Priority Keys", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${state.priorityKeys.size}", color = pal.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        Text(
                            if (editingKeys) "Done" else "Edit",
                            color = pal.fg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pal.surface)
                                .border(1.dp, pal.bentoBorder, CircleShape)
                                .clickable {
                                    editingKeys = !editingKeys
                                    if (!editingKeys) showKeyForm = false
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.priorityKeys.forEach { key ->
                            PriorityKeyChip(
                                key = key,
                                filled = true,
                                onClick = {
                                    if (editingKeys) {
                                        editingKeyId = key.id
                                        draftName = key.name
                                        draftColor = key.hex
                                        showKeyForm = true
                                    }
                                },
                                onDelete = if (editingKeys) {
                                    { state.deletePriorityKey(key.id) }
                                } else null
                            )
                        }
                        if (editingKeys) {
                            Text(
                                "+ Add",
                                color = pal.fg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(1.dp, pal.bentoBorder, CircleShape)
                                    .clickable {
                                        editingKeyId = null
                                        draftName = ""
                                        draftColor = SwatchPalette.first()
                                        showKeyForm = true
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (showKeyForm) {
                        KeyEditorForm(
                            name = draftName,
                            onNameChange = { draftName = it },
                            draftColor = draftColor,
                            onColorChange = { draftColor = it },
                            submitLabel = if (editingKeyId != null) "Save" else "Add Task",
                            onSubmit = {
                                state.addOrUpdatePriorityKey(editingKeyId, draftName, draftColor)
                                showKeyForm = false
                            },
                            onCancel = { showKeyForm = false },
                            darkSurface = false
                        )
                    }
                }
            }

            // Google Sheets 2-Way Sync Card
            BentoCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Google Sheets Sync", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (state.connectedSheetTitle != null) "2-Way Live" else "Not connected",
                            color = if (state.connectedSheetTitle != null) pal.accentGreen else pal.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    val sheet = state.connectedSheetTitle
                    if (sheet == null) {
                        Text(
                            "Connect War Map 2026 →",
                            color = pal.ctaFg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(pal.ctaBg)
                                .clickable { onConnectMockSheet("War Map ${state.today.year}") }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.bg)
                                    .border(1.dp, pal.bentoBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                if (sheetUrlInput.isEmpty()) Text("Or paste Google Sheet link...", color = pal.muted, fontSize = 11.sp)
                                BasicTextField(
                                    value = sheetUrlInput,
                                    onValueChange = { sheetUrlInput = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = pal.fg, fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                                    cursorBrush = SolidColor(pal.fg),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                "Link",
                                color = pal.fg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.surface)
                                    .clickable {
                                        if (sheetUrlInput.isNotBlank()) {
                                            onConnectMockSheet("Linked War Map")
                                            sheetUrlInput = ""
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(sheet, color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                Text(state.lastSyncStatus, color = pal.muted, fontSize = 11.sp)
                            }
                            Text(
                                "Sync ↻",
                                color = pal.ctaFg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pal.ctaBg)
                                    .clickable(onClick = onTriggerManualSync)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            "Disconnect sheet",
                            color = pal.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = onDisconnectSheet)
                        )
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
            Text("War Map Android (Kotlin)", color = pal.muted, fontSize = 11.sp)
            Text("v3.0", color = pal.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
    }
}
