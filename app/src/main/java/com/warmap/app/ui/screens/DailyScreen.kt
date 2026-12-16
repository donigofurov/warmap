package com.warmap.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import com.warmap.app.ui.theme.LocalWarMapPalette
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyScreen(
    state: WarMapAppState,
    onBackToMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    val date = state.activeDate
    val paper = state.getPaperFor(date)
    val pk = state.keyForDate(date)
    val isToday = (date == state.today)

    val monthFull = date.month.getDisplayName(JavaTextStyle.FULL, Locale.ENGLISH)
    val monthShort = date.month.name.take(3)
    val dowFull = date.dayOfWeek.getDisplayName(JavaTextStyle.FULL, Locale.ENGLISH)

    val writtenSlots = paper.slots.filter { it.text.isNotBlank() }
    val doneSlots = writtenSlots.count { it.done }
    val completionRatio = if (writtenSlots.isNotEmpty()) doneSlots.toFloat() / writtenSlots.size else 0f
    val loggedHours = paper.slots.count { it.done } * 0.5f

    var selectedSlotIndices by remember(date) { mutableStateOf(setOf<Int>()) }

    // Hold & Drag Month Task Box -> Drop into Chosen 30-Min Increment Slot!
    var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
    val slotBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggingTaskText by remember { mutableStateOf<String?>(null) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
    var hoveredSlotIdx by remember { mutableStateOf<Int?>(null) }

    fun updateHoveredSlot(ptRoot: Offset) {
        hoveredSlotIdx = slotBounds.entries.firstOrNull { (_, rect) -> rect.contains(ptRoot) }?.key
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootTopLeft = coords.boundsInRoot().topLeft
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Top-Left Native Return Pill Only ("‹ December")
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pal.surface)
                        .border(1.dp, pal.border, CircleShape)
                        .clickable(onClick = onBackToMonth)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("‹ $monthFull", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.fg)
                }
            }

            // Spotify Mini-Player Rounded-Edge Swipeable Date Bar ("DEC 15 ★") + Left/Right Edge Pointers
            var dateSwipeDx by remember { mutableFloatStateOf(0f) }
            val barBg = pk?.dailyBarBg ?: Color(0xFF272730)
            val badgeBg = pk?.hex ?: Color(0xFF888892)
            val badgeFg = pk?.inkColor ?: Color.White

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(barBg)
                    .pointerInput(date) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dateSwipeDx += dragAmount
                            },
                            onDragEnd = {
                                if (dateSwipeDx < -65f) state.activeDate = date.plusDays(1)
                                else if (dateSwipeDx > 65f) state.activeDate = date.minusDays(1)
                                dateSwipeDx = 0f
                            },
                            onDragCancel = { dateSwipeDx = 0f }
                        )
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EdgeArrowButton(
                        symbol = "‹",
                        darkGlass = true,
                        onClick = { state.activeDate = date.minusDays(1) }
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeFg
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "$monthShort ${date.dayOfMonth}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    // Minimal white star ★ ONLY on Today!
                                    if (isToday) {
                                        Text(
                                            text = "★",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = "$dowFull · ${pk?.name ?: "Unassigned"}",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$doneSlots/${writtenSlots.size} ✓",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color.White
                            )
                        }
                    }

                    EdgeArrowButton(
                        symbol = "›",
                        darkGlass = true,
                        onClick = { state.activeDate = date.plusDays(1) }
                    )
                }

                // Thin bottom Spotify-style progress line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(completionRatio.coerceIn(0f, 1f))
                            .background(Color.White)
                    )
                }
            }

            // Charlie Morgan's 30-Minute Increment Daily Paper + Draggable Month Tasks Bridge
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(pal.paper)
                    .border(1.5.dp, pal.border, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val monthTasksToday = state.getMonthTasksFor(date)
                if (monthTasksToday.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(pal.accentGold.copy(alpha = 0.14f))
                            .border(1.dp, pal.accentGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Month Tasks · $monthShort ${date.dayOfMonth}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEAB308)
                            )
                            Text(
                                text = "Hold & drag into 30m ↓",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEAB308)
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            monthTasksToday.forEach { mt ->
                                val placedSlot = paper.slots.firstOrNull {
                                    it.text.trim().equals(mt.text.trim(), ignoreCase = true)
                                }
                                var chipRootOrigin by remember { mutableStateOf(Offset.Zero) }

                                Row(
                                    modifier = Modifier
                                        .onGloballyPositioned { coords ->
                                            chipRootOrigin = coords.boundsInRoot().topLeft
                                        }
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(pal.bg)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (placedSlot != null) pal.accentGold else pal.border,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .pointerInput(mt.text, date) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { localOffset ->
                                                    draggingTaskText = mt.text
                                                    val pt = chipRootOrigin + localOffset
                                                    dragFingerRoot = pt
                                                    updateHoveredSlot(pt)
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val pt = chipRootOrigin + change.position
                                                    dragFingerRoot = pt
                                                    updateHoveredSlot(pt)
                                                },
                                                onDragEnd = {
                                                    val targetIdx = hoveredSlotIdx
                                                    val txt = draggingTaskText
                                                    if (targetIdx != null && txt != null) {
                                                        state.updateSlotText(date, targetIdx, txt)
                                                    }
                                                    draggingTaskText = null
                                                    hoveredSlotIdx = null
                                                },
                                                onDragCancel = {
                                                    draggingTaskText = null
                                                    hoveredSlotIdx = null
                                                }
                                            )
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text("⠿", fontSize = 11.sp, color = pal.muted)
                                    Text(
                                        text = mt.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (mt.done) TextDecoration.LineThrough else TextDecoration.None,
                                        color = pal.fg.copy(alpha = if (mt.done) 0.55f else 1f)
                                    )
                                    if (placedSlot != null) {
                                        Text(
                                            text = placedSlot.time,
                                            fontSize = 10.sp,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "30-Min Increments · Tap time to roll",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.muted
                    )
                    Text(
                        text = "Hrs: ${"%.1f".format(loggedHours)}h",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = pal.fg
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal.bg)
                        .border(1.dp, pal.border, RoundedCornerShape(12.dp))
                ) {
                    itemsIndexed(paper.slots) { idx, slot ->
                        val isDropTarget = (hoveredSlotIdx == idx && draggingTaskText != null)
                        val isSelected = idx in selectedSlotIndices
                        val rowBg = when {
                            isDropTarget -> pal.accentGold.copy(alpha = 0.28f)
                            isSelected -> pal.accentSky.copy(alpha = 0.16f)
                            slot.isNow -> pal.accentGold.copy(alpha = 0.16f)
                            else -> Color.Transparent
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    slotBounds[idx] = coords.boundsInRoot()
                                }
                                .background(rowBg)
                                .border(
                                    width = if (isDropTarget) 2.dp else 0.5.dp,
                                    color = if (isDropTarget) pal.accentGold else pal.border.copy(alpha = 0.55f)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = slot.time,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isSelected -> pal.accentSky
                                    slot.isNow -> Color(0xFFCA8A04)
                                    else -> pal.muted
                                },
                                modifier = Modifier
                                    .width(44.dp)
                                    .clickable {
                                        if (slot.text.isNotBlank()) {
                                            selectedSlotIndices = if (isSelected) {
                                                selectedSlotIndices - idx
                                            } else {
                                                selectedSlotIndices + idx
                                            }
                                        }
                                    }
                            )

                            Checkbox(
                                checked = slot.done,
                                onCheckedChange = { state.toggleSlotDone(date, idx) },
                                modifier = Modifier.size(22.dp)
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                if (slot.text.isEmpty()) {
                                    Text("—", fontSize = 12.sp, color = pal.muted.copy(alpha = 0.55f))
                                }
                                BasicTextField(
                                    value = slot.text,
                                    onValueChange = { state.updateSlotText(date, idx, it) },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = pal.fg.copy(alpha = if (slot.done) 0.45f else 1f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (slot.done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    cursorBrush = SolidColor(pal.fg),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (selectedSlotIndices.isNotEmpty()) {
                    RollTasksBar(
                        count = selectedSlotIndices.size,
                        baseDate = date,
                        onRollTo = { target ->
                            state.rollDailySlots(date, selectedSlotIndices, target)
                            selectedSlotIndices = emptySet()
                        },
                        onCancel = { selectedSlotIndices = emptySet() }
                    )
                }
            }

            // Pinned End-of-Day Rating Card (Slider-Free, Dead-Centered Tap-%-to-Type!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(pal.surface)
                    .border(1.dp, pal.border, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("End-of-Day Rating", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = pal.fg)
                    Text("Tap % to type", fontSize = 12.sp, color = pal.muted)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CenteredPercentInputCard(
                        title = "FOCUS",
                        value = paper.focusPercent,
                        onValueChange = { state.updateRatings(date, focus = it) },
                        modifier = Modifier.weight(1f)
                    )
                    CenteredPercentInputCard(
                        title = "OUTPUT",
                        value = paper.outputPercent,
                        onValueChange = { state.updateRatings(date, output = it) },
                        modifier = Modifier.weight(1f)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(pal.accentGold.copy(alpha = 0.20f))
                            .border(1.5.dp, Color(0xFFEAB308), RoundedCornerShape(12.dp))
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "MEAN",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEAB308)
                        )
                        Text(
                            text = "${"%.1f".format(paper.meanPercent)}%",
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = pal.fg
                        )
                    }
                }
            }
        }

        // Floating Drag Ghost while Holding & Dragging a Month Task onto a 30-Min Slot
        val activeDragText = draggingTaskText
        if (activeDragText != null) {
            val localPos = dragFingerRoot - rootTopLeft
            val targetTime = hoveredSlotIdx?.let { paper.slots.getOrNull(it)?.time } ?: "Drop ↓"

            Row(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (localPos.x.roundToInt() - 90).coerceAtLeast(8),
                            y = (localPos.y.roundToInt() - 48).coerceAtLeast(8)
                        )
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF181822))
                    .border(2.dp, pal.accentGold, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.accentGold)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = targetTime,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111115)
                    )
                }
                Text(
                    text = activeDragText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 190.dp)
                )
            }
        }
    }
}

@Composable
private fun CenteredPercentInputCard(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    var textState by remember(value) { mutableStateOf(value.toString()) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(pal.bg)
            .border(1.5.dp, pal.border, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = pal.muted)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            val charWidthDp = (textState.length.coerceAtLeast(1) * 10).dp
            BasicTextField(
                value = textState,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(3)
                    textState = digits
                    val num = digits.toIntOrNull()?.coerceIn(0, 100) ?: 0
                    onValueChange(num)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(
                    color = pal.fg,
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(pal.accentGold),
                modifier = Modifier.width(charWidthDp)
            )
            Text(
                text = "%",
                fontSize = 16.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = pal.fg
            )
        }
    }
}
