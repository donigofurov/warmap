package com.warmap.shared.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.shared.model.WarMapAppState
import com.warmap.shared.ui.components.BentoCard
import com.warmap.shared.ui.components.GlassPillButton
import com.warmap.shared.ui.components.RollToDateTray
import com.warmap.shared.ui.components.SwipeableDateBar
import com.warmap.shared.ui.theme.LocalWarMapPalette
import com.warmap.shared.util.daysInMonthCompat
import com.warmap.shared.util.dowIsoNumber
import com.warmap.shared.util.monthFullName
import com.warmap.shared.util.monthShortUpper
import com.warmap.shared.util.plusMonthsCompat
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.LocalDate

private val DaysOfWeekLabels = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
private val RomanNumerals = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII")

@Composable
fun MonthScreen(
    state: WarMapAppState,
    onBackToDashboard: () -> Unit
) {
    val pal = LocalWarMapPalette.current
    var sheetState by remember { mutableIntStateOf(0) }
    var bottomTab by remember { mutableStateOf("tasks") }
    var selectedTaskIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var newTaskText by remember { mutableStateOf("") }
    var newObjText by remember { mutableStateOf("") }

    val year = state.activeDate.year
    val month = state.activeDate.monthNumber
    val daysCount = daysInMonthCompat(year, month)
    val monthName = monthFullName(month)
    val monthShort = monthShortUpper(month)
    val mappedCount = (1..daysCount).count { state.dayPriorities.containsKey(LocalDate(year, month, it)) }

    val dayTasks = state.getMonthTasksFor(state.activeDate)
    val monthObjs = state.getMonthObjectivesFor(month)

    val pagerState = rememberPagerState(
        initialPage = (month - 1).coerceIn(0, 11),
        pageCount = { 12 }
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val targetMonth = page + 1
                if (state.activeDate.monthNumber != targetMonth) {
                    val y = state.activeYear
                    state.activeDate = if (y == state.today.year && targetMonth == state.today.monthNumber) {
                        state.today
                    } else {
                        LocalDate(y, targetMonth, 1)
                    }
                    selectedTaskIndices = emptySet()
                }
            }
    }

    LaunchedEffect(month) {
        val target = (month - 1).coerceIn(0, 11)
        if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(target)
        }
    }

    fun stepMonth(delta: Int) {
        val next = state.activeDate.plusMonthsCompat(delta)
        state.activeDate = if (next.year == state.today.year && next.monthNumber == state.today.monthNumber) {
            state.today
        } else {
            LocalDate(next.year, next.monthNumber, 1)
        }
        selectedTaskIndices = emptySet()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val maxH = maxHeight

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassPillButton(text = "War Map", leading = "‹", onClick = onBackToDashboard)
                GlassPillButton(text = "Objectives", onClick = {
                    bottomTab = "obj"
                    if (sheetState == 0) sheetState = 1
                })
            }

            SwipeableDateBar(onStep = ::stepMonth, bgColor = pal.paper, borderColor = pal.bentoBorder, contentKey = year * 100 + month) {
                Text(text = "$monthName $year", color = pal.fg, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif)
                Text(text = "$mappedCount mapped", color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                DaysOfWeekLabels.forEach { d ->
                    Text(d, color = pal.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }

            VerticalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                pageSpacing = 10.dp
            ) { page ->
                val pageMonth = page + 1
                val pageDaysCount = daysInMonthCompat(year, pageMonth)
                val pageOffset = LocalDate(year, pageMonth, 1).dowIsoNumber() - 1
                val pageRows = (pageOffset + pageDaysCount + 6) / 7
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until pageRows) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0 until 7) {
                                val dayNum = r * 7 + c - pageOffset + 1
                                if (dayNum in 1..pageDaysCount) {
                                    val date = LocalDate(year, pageMonth, dayNum)
                                    val key = state.keyForDate(date)
                                    val previews = state.getMonthTasksFor(date).take(5)
                                    val isToday = date == state.today
                                    val isSel = date == state.activeDate && sheetState > 0
                                    val isDim = state.spotlightKeyId != null && key?.id != state.spotlightKeyId
                                    val shape = RoundedCornerShape(11.dp)

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .alpha(if (isDim) 0.24f else 1f)
                                            .clip(shape)
                                            .then(
                                                when {
                                                    isToday -> Modifier
                                                        .background(Brush.verticalGradient(listOf(pal.samYellowBg, pal.samYellowEnd)))
                                                        .border(1.5.dp, pal.samYellowBorder, shape)
                                                    previews.isNotEmpty() -> Modifier
                                                        .background(pal.paper)
                                                        .border(1.dp, if (isSel) pal.strongBorder else pal.bentoBorder, shape)
                                                    else -> Modifier
                                                        .background(pal.paper.copy(alpha = 0.55f))
                                                        .border(1.dp, if (isSel) pal.strongBorder else pal.fg.copy(alpha = 0.08f), shape)
                                                }
                                            )
                                            .pointerInput(date) {
                                                detectTapGestures(
                                                    onTap = {
                                                        state.activeDate = date; selectedTaskIndices = emptySet(); bottomTab = "tasks"
                                                        if (sheetState == 0) sheetState = 1
                                                    },
                                                    onDoubleTap = {
                                                        state.activeDate = date; selectedTaskIndices = emptySet(); bottomTab = "tasks"; sheetState = 2
                                                    }
                                                )
                                            }
                                            .padding(4.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(dayNum.toString(), color = if (isToday) pal.samYellowInk else pal.fg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                if (key != null) Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(key.hex))
                                            }
                                            previews.forEach { t ->
                                                Text(
                                                    text = t.text,
                                                    color = if (isToday) pal.samYellowInk else pal.fg,
                                                    fontSize = 9.sp,
                                                    lineHeight = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textDecoration = if (t.done) TextDecoration.LineThrough else null,
                                                    modifier = Modifier.alpha(if (t.done) 0.5f else 0.95f)
                                                )
                                            }
                                        }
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

        AnimatedVisibility(visible = sheetState > 0, enter = fadeIn(tween(220)), exit = fadeOut(tween(180))) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (sheetState == 2) 0.56f else 0.42f))
                    .clickable { sheetState = if (sheetState == 2) 1 else 0 }
            )
        }

        val targetTop = when (sheetState) { 2 -> 0.dp; 1 -> maxH * 0.48f; else -> maxH + 24.dp }
        val sheetTop by animateDpAsState(targetValue = targetTop, animationSpec = tween(280), label = "sheetTop")
        var dragDelta by remember { mutableFloatStateOf(0f) }

        if (sheetState > 0 || sheetTop < maxH) {
            Column(
                modifier = Modifier
                    .offset { IntOffset(0, sheetTop.roundToPx()) }
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(pal.paper.copy(alpha = 0.97f))
                    .border(1.dp, pal.glassBorder, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().pointerInput(sheetState) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                sheetState = when { dragDelta < -50f -> 2; dragDelta > 70f -> if (sheetState == 2) 1 else 0; else -> sheetState }
                                dragDelta = 0f
                            },
                            onVerticalDrag = { _, d -> dragDelta += d }
                        )
                    }
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.width(38.dp).height(4.dp).clip(CircleShape).background(pal.muted.copy(alpha = 0.5f)))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SheetTabPill("$monthShort ${state.activeDate.dayOfMonth} Tasks", bottomTab == "tasks") { bottomTab = "tasks" }
                            SheetTabPill("Objectives", bottomTab == "obj") { bottomTab = "obj" }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            val doneTxt = if (bottomTab == "obj") "${monthObjs.count { it.done }}/${monthObjs.size}" else "${dayTasks.count { it.done }}/${dayTasks.size}"
                            Text(doneTxt, color = pal.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            SheetIconBtn(if (sheetState == 2) "⤡" else "⤢") { sheetState = if (sheetState == 2) 1 else 2 }
                            SheetIconBtn("✕") { sheetState = 0; selectedTaskIndices = emptySet() }
                        }
                    }
                }

                if (bottomTab == "tasks") {
                    SheetAddBar(newTaskText, { newTaskText = it }, "+ Add Month task...") {
                        if (newTaskText.isNotBlank()) { state.addMonthTask(state.activeDate, newTaskText); newTaskText = "" }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (dayTasks.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No monthly tasks for this day — add one above.", color = pal.muted, fontSize = 12.sp)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                itemsIndexed(dayTasks) { idx, item ->
                                    val isSel = idx in selectedTaskIndices
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSel) pal.accentSky.copy(alpha = 0.16f) else pal.bg)
                                            .border(1.dp, if (isSel) pal.accentSky else pal.bentoBorder, RoundedCornerShape(12.dp))
                                            .clickable { selectedTaskIndices = if (isSel) selectedTaskIndices - idx else selectedTaskIndices + idx }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Checkbox(checked = item.done, onCheckedChange = { state.toggleMonthTask(state.activeDate, idx) }, colors = CheckboxDefaults.colors(checkedColor = pal.ctaBg, checkmarkColor = pal.ctaFg), modifier = Modifier.size(20.dp))
                                        Text(item.text, color = pal.fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textDecoration = if (item.done) TextDecoration.LineThrough else null, modifier = Modifier.weight(1f).alpha(if (item.done) 0.45f else 1f))
                                        Text("×", color = pal.muted, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { state.deleteMonthTask(state.activeDate, idx) }.padding(horizontal = 4.dp))
                                    }
                                }
                            }
                        }
                        RollToDateTray(
                            visible = selectedTaskIndices.isNotEmpty(),
                            selectedCount = selectedTaskIndices.size,
                            baseDate = state.activeDate,
                            onRollTo = { target -> state.rollMonthTasks(state.activeDate, selectedTaskIndices, target); selectedTaskIndices = emptySet() },
                            onClear = { selectedTaskIndices = emptySet() },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                } else {
                    BentoCard(cornerRadius = 14.dp, bgColor = pal.romanGold.copy(alpha = 0.16f), borderColor = pal.romanGold.copy(alpha = 0.55f)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(pal.romanClay))
                                Text("$monthShort CAMPAIGN OBJECTIVES", color = pal.fg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif)
                            }
                            Text(
                                "${monthObjs.count { it.done }}/${monthObjs.size}",
                                color = Color(0xFF1F1914), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace,
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(pal.accentGold).padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    SheetAddBar(newObjText, { newObjText = it }, "+ Add monthly objective...") {
                        if (newObjText.isNotBlank()) { state.addMonthObjective(month, newObjText); newObjText = "" }
                    }
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        itemsIndexed(monthObjs) { idx, obj ->
                            val key = state.priorityKeys.firstOrNull { it.id == obj.keyId } ?: state.priorityKeys.first()
                            val rn = RomanNumerals.getOrElse(idx) { "${idx + 1}" }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (obj.done) 0.62f else 1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(pal.bg)
                                    .border(1.dp, key.hex.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                    .clickable { state.toggleMonthObjective(month, idx) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(key.hex), contentAlignment = Alignment.Center) {
                                    Text(if (obj.done) "✓" else rn, color = Color(0xFF141416), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif)
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(obj.text, color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, textDecoration = if (obj.done) TextDecoration.LineThrough else null)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(key.name, color = Color(0xFF141416), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(key.hex).padding(horizontal = 6.dp, vertical = 1.dp))
                                        Text(if (obj.done) "CONQUERED" else "ACTIVE FRONT", color = if (obj.done) pal.accentGreen else pal.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    }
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
private fun SheetTabPill(label: String, active: Boolean, onClick: () -> Unit) {
    val pal = LocalWarMapPalette.current
    Text(label, color = if (active) pal.ctaFg else pal.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(CircleShape).background(if (active) pal.ctaBg else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp))
}

@Composable
private fun SheetIconBtn(symbol: String, onClick: () -> Unit) {
    val pal = LocalWarMapPalette.current
    Box(modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(pal.bg).border(1.dp, pal.bentoBorder, RoundedCornerShape(8.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(symbol, color = pal.fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SheetAddBar(value: String, onValueChange: (String) -> Unit, placeholder: String, onAdd: () -> Unit) {
    val pal = LocalWarMapPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(pal.bg).border(1.dp, pal.bentoBorder, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 7.dp)) {
            if (value.isEmpty()) Text(placeholder, color = pal.muted, fontSize = 12.sp)
            BasicTextField(value = value, onValueChange = onValueChange, singleLine = true, textStyle = TextStyle(color = pal.fg, fontSize = 12.sp), cursorBrush = SolidColor(pal.fg), modifier = Modifier.fillMaxWidth())
        }
        Text("Add", color = pal.ctaFg, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(pal.ctaBg).clickable(onClick = onAdd).padding(horizontal = 12.dp, vertical = 7.dp))
    }
}
