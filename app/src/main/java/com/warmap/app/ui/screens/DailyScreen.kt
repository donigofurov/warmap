package com.warmap.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.app.model.WarMapAppState
import com.warmap.app.ui.components.BentoCard
import com.warmap.app.ui.components.RollToDateTray
import com.warmap.app.ui.components.SwipeableDateBar
import com.warmap.app.ui.theme.LocalWarMapPalette
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DailyScreen(state: WarMapAppState) {
    val pal = LocalWarMapPalette.current
    val date = state.activeDate
    val paper = state.getPaperFor(date)
    val key = state.keyForDate(date)
    val monthTasks = state.getMonthTasksFor(date)

    var selectedSlots by remember(date) { mutableStateOf<Set<Int>>(emptySet()) }
    var draggingTaskText by remember { mutableStateOf<String?>(null) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
    var hoveredSlotIdx by remember { mutableIntStateOf(-1) }
    var quickAddOpen by remember(date) { mutableStateOf(false) }
    var quickAddText by remember(date) { mutableStateOf("") }

    val slotBounds = remember { mutableStateMapOf<Int, Rect>() }

    val monShort = date.month.getDisplayName(JavaTextStyle.SHORT, Locale.US).uppercase()
    val dowFull = date.dayOfWeek.getDisplayName(JavaTextStyle.FULL, Locale.US)
    val isToday = date == state.today
    val written = paper.slots.filter { it.text.isNotBlank() }
    val doneCount = written.count { it.done }
    val progress = if (written.isNotEmpty()) doneCount.toFloat() / written.size else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Swipeable Spotify-Style Date Header
            SwipeableDateBar(
                onStep = { delta ->
                    state.activeDate = state.activeDate.plusDays(delta.toLong())
                    selectedSlots = emptySet()
                },
                bgColor = key?.dailyBarBg ?: Color(0xFF2B241A),
                borderColor = Color.White.copy(alpha = 0.22f),
                progressFraction = progress
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(key?.hex ?: pal.romanClay),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            color = key?.inkColor ?: Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$monShort ${date.dayOfMonth}",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Serif
                            )
                            if (isToday) {
                                Text("★", color = pal.accentGold, fontSize = 12.sp)
                            }
                        }
                        Text(
                            text = "$dowFull · ${key?.name ?: "Unassigned"}",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "$doneCount/${written.size} ✓",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            // Maximized-Height 30-Minute Schedule Bento Card
            BentoCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Compact Single-Row + Task & Draggable Chips Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(pal.bg)
                            .border(1.dp, pal.bentoBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (quickAddOpen) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, pal.fg, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                if (quickAddText.isEmpty()) {
                                    Text("Task for $monShort ${date.dayOfMonth}...", color = pal.muted, fontSize = 11.sp)
                                }
                                BasicTextField(
                                    value = quickAddText,
                                    onValueChange = { quickAddText = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = pal.fg, fontSize = 11.sp),
                                    cursorBrush = SolidColor(pal.fg),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                "Add",
                                color = pal.ctaFg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.ctaBg)
                                    .clickable {
                                        if (quickAddText.isNotBlank()) state.addMonthTask(date, quickAddText)
                                        quickAddText = ""
                                        quickAddOpen = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                            Text(
                                "✕",
                                color = pal.muted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { quickAddOpen = false; quickAddText = "" }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        } else {
                            Text(
                                "+ Task",
                                color = pal.fg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.paper)
                                    .border(1.dp, pal.bentoBorder, RoundedCornerShape(8.dp))
                                    .clickable { quickAddOpen = true }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            if (monthTasks.isEmpty()) {
                                Text(
                                    "Add a task to drag into 30m",
                                    color = pal.muted,
                                    fontSize = 11.sp
                                )
                            } else {
                                Text(
                                    "DRAG →",
                                    color = pal.muted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                LazyRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    itemsIndexed(monthTasks) { _, mt ->
                                        val placed = paper.slots.firstOrNull {
                                            it.text.trim().equals(mt.text.trim(), ignoreCase = true)
                                        }
                                        var chipOrigin by remember { mutableStateOf(Offset.Zero) }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(pal.paper)
                                                .border(
                                                    1.dp,
                                                    if (placed != null) pal.fg else pal.bentoBorder,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .onGloballyPositioned { chipOrigin = it.boundsInRoot().topLeft }
                                                .pointerInput(mt.text) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = { off ->
                                                            draggingTaskText = mt.text
                                                            dragFingerRoot = chipOrigin + off
                                                        },
                                                        onDrag = { change, amount ->
                                                            change.consume()
                                                            dragFingerRoot += amount
                                                            hoveredSlotIdx = slotBounds.entries
                                                                .firstOrNull { it.value.contains(dragFingerRoot) }
                                                                ?.key ?: -1
                                                        },
                                                        onDragEnd = {
                                                            if (hoveredSlotIdx >= 0) {
                                                                state.updateSlotText(date, hoveredSlotIdx, mt.text)
                                                                state.recordSheetPush("Scheduled '${mt.text}' on ${paper.slots[hoveredSlotIdx].time}")
                                                            }
                                                            draggingTaskText = null
                                                            hoveredSlotIdx = -1
                                                        },
                                                        onDragCancel = {
                                                            draggingTaskText = null
                                                            hoveredSlotIdx = -1
                                                        }
                                                    )
                                                }
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text("⠿", color = pal.muted, fontSize = 10.sp)
                                            Text(
                                                text = mt.text,
                                                color = pal.fg,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (mt.done) TextDecoration.LineThrough else null,
                                                modifier = Modifier.alpha(if (mt.done) 0.55f else 1f)
                                            )
                                            if (placed != null) {
                                                Text(
                                                    placed.time,
                                                    color = pal.fg,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(pal.surface)
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 30-Minute Slots List + Roll Tray Overlay
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(pal.bg)
                            .border(1.dp, pal.bentoBorder, RoundedCornerShape(14.dp))
                    ) {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(paper.slots) { idx, slot ->
                                val isSel = idx in selectedSlots
                                val isDropHover = idx == hoveredSlotIdx
                                val rowBg = when {
                                    isDropHover -> pal.accentGold.copy(alpha = 0.25f)
                                    isSel -> pal.accentSky.copy(alpha = 0.16f)
                                    slot.isNow -> pal.accentGold.copy(alpha = 0.14f)
                                    else -> Color.Transparent
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .onGloballyPositioned { slotBounds[idx] = it.boundsInRoot() }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = slot.time,
                                        color = when {
                                            isSel -> pal.accentSky
                                            slot.isNow -> pal.romanGold
                                            else -> pal.muted
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier
                                            .width(42.dp)
                                            .clickable {
                                                selectedSlots = if (isSel) selectedSlots - idx else selectedSlots + idx
                                            }
                                    )
                                    Checkbox(
                                        checked = slot.done,
                                        onCheckedChange = { state.toggleSlotDone(date, idx) },
                                        colors = CheckboxDefaults.colors(checkedColor = pal.ctaBg, checkmarkColor = pal.ctaFg),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (slot.text.isEmpty()) Text("—", color = pal.muted.copy(alpha = 0.5f), fontSize = 12.sp)
                                        BasicTextField(
                                            value = slot.text,
                                            onValueChange = { state.updateSlotText(date, idx, it) },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = pal.fg.copy(alpha = if (slot.done) 0.45f else 1f),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                textDecoration = if (slot.done) TextDecoration.LineThrough else null
                                            ),
                                            cursorBrush = SolidColor(pal.fg),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        RollToDateTray(
                            visible = selectedSlots.isNotEmpty(),
                            selectedCount = selectedSlots.size,
                            baseDate = date,
                            onRollTo = { target ->
                                state.rollDailySlots(date, selectedSlots, target)
                                selectedSlots = emptySet()
                            },
                            onClear = { selectedSlots = emptySet() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(8.dp)
                        )
                    }
                }
            }

            // Slim Single-Row End-of-Day Rating Strip (FOCUS | OUTPUT | MEAN)
            BentoCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactRateField(
                        label = "FOCUS",
                        value = paper.focusPercent,
                        onValueChange = { state.updateRatings(date, focus = it) },
                        modifier = Modifier.weight(1f)
                    )
                    CompactRateField(
                        label = "OUTPUT",
                        value = paper.outputPercent,
                        onValueChange = { state.updateRatings(date, output = it) },
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.verticalGradient(listOf(pal.samYellowBg, pal.samYellowEnd)))
                            .border(1.dp, pal.samYellowBorder, RoundedCornerShape(11.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MEAN", color = pal.samYellowInk, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = String.format(Locale.US, "%.1f%%", paper.meanPercent),
                            color = pal.samYellowInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Floating Drag Ghost Chip
        val ghost = draggingTaskText
        if (ghost != null) {
            Text(
                text = "⠿ $ghost",
                color = Color(0xFF141416),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .offset { IntOffset(dragFingerRoot.x.roundToInt() - 60, dragFingerRoot.y.roundToInt() - 90) }
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.accentGold)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun CompactRateField(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(pal.bg)
            .border(1.dp, pal.bentoBorder, RoundedCornerShape(11.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = pal.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = value.toString(),
                onValueChange = { raw ->
                    val num = raw.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 100) ?: 0
                    onValueChange(num)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(
                    color = pal.fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(pal.fg),
                modifier = Modifier.width(26.dp)
            )
            Text("%", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
        }
    }
}
