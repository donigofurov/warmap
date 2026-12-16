package com.warmap.app.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.app.model.WarMapAppState
import com.warmap.app.ui.theme.LocalWarMapPalette
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 3-State Month Sheet:
 * 0 = Hidden by default (full-height Google-Sheets-like calendar showing 3-4 tasks per cell!)
 * 1 = Half Peek (on single tap of a date)
 * 2 = Full Screen (on double-tap of a date, dragging top handle upward, or tapping ⤢)
 */
@Composable
fun MonthScreen(
    state: WarMapAppState,
    onBackToDashboard: () -> Unit,
    initialSheetState: Int = 0,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    var sheetState by remember { mutableIntStateOf(initialSheetState) }
    var sheetTab by remember { mutableStateOf("tasks") } // "tasks" | "obj"
    var newTaskText by remember { mutableStateOf("") }
    var selectedTaskIndices by remember { mutableStateOf(setOf<Int>()) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    val activeYm = YearMonth.from(state.activeDate)
    val monthFullName = activeYm.month.getDisplayName(JavaTextStyle.FULL, Locale.ENGLISH)
    val monthShort = activeYm.month.name.take(3)
    val mappedDaysCount = (1..activeYm.lengthOfMonth()).count { d ->
        state.dayPriorities.containsKey(activeYm.atDay(d))
    }

    fun stepMonth(delta: Int) {
        val nextYm = activeYm.plusMonths(delta.toLong())
        val targetDay = if (nextYm.monthValue == state.today.monthValue && nextYm.year == state.today.year) {
            state.today.dayOfMonth
        } else {
            1
        }
        state.activeDate = nextYm.atDay(targetDay.coerceAtMost(nextYm.lengthOfMonth()))
        selectedTaskIndices = emptySet()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxH = maxHeight
        val density = LocalDensity.current
        val maxHPx = with(density) { maxH.toPx() }
        val peekTopDp = maxH * 0.45f

        val targetTopDp = when (sheetState) {
            2 -> 0.dp
            1 -> peekTopDp
            else -> maxH + 24.dp
        }
        val animatedTopDp by animateDpAsState(
            targetValue = targetTopDp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "monthSheetTop"
        )
        val calScale by animateFloatAsState(
            targetValue = if (sheetState == 2) 0.95f else 1f,
            label = "monthCalScale"
        )
        val scrimAlpha by animateFloatAsState(
            targetValue = if (sheetState == 2) 0.55f else 0f,
            label = "monthScrim"
        )

        // Calendar Layer (Stretches 100% full height when drawer is hidden!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scale(calScale),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: ‹ Dashboard + Main Objectives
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
                        .clickable(onClick = onBackToDashboard)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("‹ Dashboard", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.fg)
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pal.surface)
                        .border(1.dp, pal.border, CircleShape)
                        .clickable {
                            sheetTab = "obj"
                            if (sheetState == 0) sheetState = 1
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Main Objectives", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.fg)
                }
            }

            // Spotify-Style Rounded-Edge Swipeable Month Box + Left/Right Edge Pointers
            var monthSwipeDx by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(pal.surface)
                    .border(1.dp, pal.border, RoundedCornerShape(18.dp))
                    .pointerInput(activeYm) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                monthSwipeDx += dragAmount
                            },
                            onDragEnd = {
                                if (monthSwipeDx < -70f) stepMonth(1)
                                else if (monthSwipeDx > 70f) stepMonth(-1)
                                monthSwipeDx = 0f
                            },
                            onDragCancel = { monthSwipeDx = 0f }
                        )
                    }
                    .padding(horizontal = 8.dp, vertical = 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EdgeArrowButton(symbol = "‹", onClick = { stepMonth(-1) })

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = monthFullName,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = pal.fg
                            )
                            Text(
                                text = "${activeYm.year} · $mappedDaysCount priority days mapped",
                                fontSize = 12.sp,
                                color = pal.muted
                            )
                        }
                        Text(
                            text = monthShort,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = pal.muted
                        )
                    }

                    EdgeArrowButton(symbol = "›", onClick = { stepMonth(1) })
                }
            }

            // Weekday Header (MON .. SUN)
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { dow ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(dow, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = pal.muted)
                    }
                }
            }

            // Tall Full-Height Squircle Calendar Grid (Shows 3-4 task lines inside each tile + Sam's Yellow Today!)
            val firstOffset = activeYm.atDay(1).dayOfWeek.value - 1
            val totalCells = firstOffset + activeYm.lengthOfMonth()
            val numRows = (totalCells + 6) / 7

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (r in 0 until numRows) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (c in 0 until 7) {
                            val idx = r * 7 + c
                            val d = idx - firstOffset + 1
                            if (d !in 1..activeYm.lengthOfMonth()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(13.dp))
                                        .border(1.dp, pal.border.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                                )
                            } else {
                                val date = activeYm.atDay(d)
                                val pk = state.keyForDate(date)
                                val isYellowToday = (date == state.today)
                                val isSelected = (date == state.activeDate && sheetState > 0)
                                val tasks = state.getMonthTasksFor(date).take(4)

                                val tileBg = if (isYellowToday) pal.samYellowBg else pal.surface
                                val tileInk = if (isYellowToday) pal.samYellowInk else pal.fg
                                val tileBorder = when {
                                    isSelected -> pal.strongBorder
                                    isYellowToday -> pal.samYellowBorder
                                    pk != null -> pk.hex
                                    else -> pal.border
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(tileBg)
                                        .border(
                                            width = if (isSelected || isYellowToday || pk != null) 2.dp else 1.dp,
                                            color = tileBorder,
                                            shape = RoundedCornerShape(13.dp)
                                        )
                                        .pointerInput(date) {
                                            detectTapGestures(
                                                onTap = {
                                                    state.activeDate = date
                                                    selectedTaskIndices = emptySet()
                                                    sheetTab = "tasks"
                                                    if (sheetState == 0) sheetState = 1
                                                },
                                                onDoubleTap = {
                                                    state.activeDate = date
                                                    selectedTaskIndices = emptySet()
                                                    sheetTab = "tasks"
                                                    sheetState = 2
                                                }
                                            )
                                        }
                                        .padding(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = d.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = tileInk
                                        )
                                        if (pk != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(pk.hex)
                                                    .border(0.5.dp, Color.Black.copy(alpha = 0.3f), CircleShape)
                                            )
                                        }
                                    }

                                    tasks.forEach { t ->
                                        Text(
                                            text = t.text,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (t.done) FontWeight.Normal else FontWeight.SemiBold,
                                            textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None,
                                            color = tileInk.copy(alpha = if (t.done) 0.50f else 0.95f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dim Scrim when Sheet is Full Screen
        if (scrimAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable { sheetState = 1 }
            )
        }

        // 3-State Draggable Bottom Sheet (Hidden = 0 | Peek = 1 | Full Screen = 2)
        if (sheetState > 0 || animatedTopDp < maxH) {
            val baseTopPx = with(density) { animatedTopDp.toPx() }
            val currentTopPx = (baseTopPx + dragOffsetPx).coerceAtLeast(0f)
            val sheetHeightDp = with(density) { (maxHPx - currentTopPx).coerceAtLeast(120f).toDp() }
            val dayTasks = state.getMonthTasksFor(state.activeDate)
            val doneCount = dayTasks.count { it.done }

            Column(
                modifier = Modifier
                    .offset { IntOffset(0, currentTopPx.roundToInt()) }
                    .fillMaxWidth()
                    .height(sheetHeightDp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(pal.surface)
                    .border(1.5.dp, pal.border, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Drag Handle + Header Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(sheetState) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetPx += dragAmount
                                },
                                onDragEnd = {
                                    when {
                                        dragOffsetPx < -60f -> sheetState = 2
                                        dragOffsetPx > 75f -> sheetState = if (sheetState == 2) 1 else 0
                                    }
                                    dragOffsetPx = 0f
                                },
                                onDragCancel = { dragOffsetPx = 0f }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(pal.muted.copy(alpha = 0.55f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val dLbl = "${state.activeDate.month.name.take(3)} ${state.activeDate.dayOfMonth} Tasks"
                            SheetTabPill(text = dLbl, active = sheetTab == "tasks") { sheetTab = "tasks" }
                            SheetTabPill(text = "Objectives", active = sheetTab == "obj") { sheetTab = "obj" }
                        }

                        // [⤢ Fullscreen left of x/x] [x/x] [✕ Hide]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SmallSquareButton(
                                text = if (sheetState == 2) "⤡" else "⤢",
                                onClick = { sheetState = if (sheetState == 2) 1 else 2 }
                            )
                            Text(
                                text = "$doneCount/${dayTasks.size}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = pal.muted
                            )
                            SmallSquareButton(text = "✕", onClick = { sheetState = 0 })
                        }
                    }
                }

                if (sheetTab == "tasks") {
                    // Add Month Task Input Bar ON TOP (never hidden behind keyboard!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(pal.bg)
                                .border(1.dp, pal.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            if (newTaskText.isEmpty()) {
                                Text("+ Add Month task...", fontSize = 12.sp, color = pal.muted)
                            }
                            BasicTextField(
                                value = newTaskText,
                                onValueChange = { newTaskText = it },
                                singleLine = true,
                                textStyle = TextStyle(color = pal.fg, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(pal.fg),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pal.ctaBg)
                                .clickable {
                                    if (newTaskText.isNotBlank()) {
                                        state.addMonthTask(state.activeDate, newTaskText)
                                        newTaskText = ""
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.ctaFg)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (dayTasks.isEmpty()) {
                            item {
                                Text(
                                    text = "No monthly tasks for this day — add one above.",
                                    fontSize = 12.sp,
                                    color = pal.muted,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }
                        itemsIndexed(dayTasks) { idx, item ->
                            val isSel = idx in selectedTaskIndices
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) pal.accentSky.copy(alpha = 0.16f) else pal.bg)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSel) pal.accentSky else pal.border,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        selectedTaskIndices = if (isSel) selectedTaskIndices - idx else selectedTaskIndices + idx
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.done,
                                    onCheckedChange = { state.toggleMonthTask(state.activeDate, idx) }
                                )
                                Text(
                                    text = item.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (item.done) FontWeight.Normal else FontWeight.SemiBold,
                                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                    color = pal.fg.copy(alpha = if (item.done) 0.45f else 1f),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Contextual Select-Task-to-Roll Bar
                    if (selectedTaskIndices.isNotEmpty()) {
                        RollTasksBar(
                            count = selectedTaskIndices.size,
                            baseDate = state.activeDate,
                            onRollTo = { target ->
                                state.rollMonthTasks(state.activeDate, selectedTaskIndices, target)
                                selectedTaskIndices = emptySet()
                            },
                            onCancel = { selectedTaskIndices = emptySet() }
                        )
                    }
                } else {
                    val objs = state.monthObjectives[activeYm.monthValue]
                        ?: listOf("• Set monthly Main Objectives & Notes")
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        objs.forEach { line ->
                            Text(line, fontSize = 13.sp, color = pal.fg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EdgeArrowButton(
    symbol: String,
    darkGlass: Boolean = false,
    onClick: () -> Unit
) {
    val pal = LocalWarMapPalette.current
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (darkGlass) Color.White.copy(alpha = 0.14f) else pal.bg)
            .border(1.dp, if (darkGlass) Color.Transparent else pal.border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (darkGlass) Color.White else pal.fg
        )
    }
}

@Composable
private fun SheetTabPill(text: String, active: Boolean, onClick: () -> Unit) {
    val pal = LocalWarMapPalette.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) pal.ctaBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            color = if (active) pal.ctaFg else pal.muted
        )
    }
}

@Composable
private fun SmallSquareButton(text: String, onClick: () -> Unit) {
    val pal = LocalWarMapPalette.current
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(pal.bg)
            .border(1.dp, pal.border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.fg)
    }
}

@Composable
internal fun RollTasksBar(
    count: Int,
    baseDate: LocalDate,
    onRollTo: (LocalDate) -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF181822))
            .border(1.dp, Color(0xFF353545), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$count selected — Roll to:",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF38BDF8)
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF2A2A38))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("✕", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..3).forEach { plus ->
                val target = baseDate.plusDays(plus.toLong())
                val lbl = if (plus == 1) {
                    "→ Tomorrow (${target.month.name.take(3)} ${target.dayOfMonth})"
                } else {
                    "${target.month.name.take(3)} ${target.dayOfMonth}"
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (plus == 1) Color.White else Color(0xFF2A2A38))
                        .clickable { onRollTo(target) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = lbl,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (plus == 1) Color(0xFF111115) else Color.White
                    )
                }
            }
        }
    }
}
