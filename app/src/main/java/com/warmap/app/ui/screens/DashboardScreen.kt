package com.warmap.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.app.model.SwatchPalette
import com.warmap.app.model.WarMapAppState
import com.warmap.app.ui.theme.LocalWarMapPalette
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: WarMapAppState,
    onOpenMonth: (Int) -> Unit,
    onDoubleTapDateToDaily: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    var selectedDates by remember { mutableStateOf(setOf<LocalDate>()) }
    var dragAnchorDate by remember { mutableStateOf<LocalDate?>(null) }
    var dragRangeDates by remember { mutableStateOf(setOf<LocalDate>()) }

    var editingKeysMode by remember { mutableStateOf(false) }
    var creatingKeyOpen by remember { mutableStateOf(false) }
    var editingKeyId by remember { mutableStateOf<String?>(null) }
    var draftKeyName by remember { mutableStateOf("") }
    var draftKeyColor by remember { mutableStateOf(SwatchPalette.first()) }

    val cellBounds = remember { mutableStateMapOf<LocalDate, Rect>() }
    var rootOffset by remember { mutableStateOf(Offset.Zero) }

    val allSelected = selectedDates + dragRangeDates
    val quarterMonths = listOf(
        state.activeQuarter * 3 + 1,
        state.activeQuarter * 3 + 2,
        state.activeQuarter * 3 + 3
    )

    fun dateAtRootOffset(pt: Offset): LocalDate? {
        return cellBounds.entries.firstOrNull { (_, rect) -> rect.contains(pt) }?.key
    }

    fun clearSelection() {
        selectedDates = emptySet()
        dragRangeDates = emptySet()
        creatingKeyOpen = false
        editingKeysMode = false
        editingKeyId = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOffset = coords.boundsInRoot().topLeft
            }
            .pointerInput(state.activeQuarter) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { startOffset ->
                        val rootPt = rootOffset + startOffset
                        val hit = dateAtRootOffset(rootPt)
                        dragAnchorDate = hit
                        if (hit != null) {
                            dragRangeDates = setOf(hit)
                        }
                    },
                    onDrag = { change, _ ->
                        val anchor = dragAnchorDate ?: return@detectDragGesturesAfterLongPress
                        val rootPt = rootOffset + change.position
                        val cur = dateAtRootOffset(rootPt) ?: return@detectDragGesturesAfterLongPress
                        change.consume()
                        val lo = minOf(anchor, cur)
                        val hi = maxOf(anchor, cur)
                        val range = mutableSetOf<LocalDate>()
                        var cursor = lo
                        while (!cursor.isAfter(hi)) {
                            range.add(cursor)
                            cursor = cursor.plusDays(1)
                        }
                        dragRangeDates = range
                    },
                    onDragEnd = {
                        selectedDates = selectedDates + dragRangeDates
                        dragRangeDates = emptySet()
                        dragAnchorDate = null
                    },
                    onDragCancel = {
                        dragRangeDates = emptySet()
                        dragAnchorDate = null
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Q1..Q4 Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Dashboard",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pal.fg
                    )
                    Text(
                        text = "Hold & swipe to color · Double-tap day → Daily",
                        fontSize = 12.sp,
                        color = pal.muted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0..3).forEach { q ->
                        val isCur = state.activeQuarter == q
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isCur) pal.ctaBg else pal.surface)
                                .border(1.dp, if (isCur) pal.ctaBg else pal.border, CircleShape)
                                .clickable {
                                    cellBounds.clear()
                                    state.activeQuarter = q
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Q${q + 1}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCur) pal.ctaFg else pal.fg
                            )
                        }
                    }
                }
            }

            // 3 Month Cards in Current Quarter (Pure Priority Colors Only — NO Yellow Today Override!)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                quarterMonths.forEach { monthNum ->
                    val ym = YearMonth.of(state.today.year, monthNum)
                    val firstDowMon0 = ym.atDay(1).dayOfWeek.value - 1 // Mon=0..Sun=6
                    val mShort = ym.month.name.take(3)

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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$mShort ${ym.year}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = pal.fg
                            )
                            Text(
                                text = "Open $mShort →",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline,
                                color = pal.muted,
                                modifier = Modifier.clickable { onOpenMonth(monthNum) }
                            )
                        }

                        // Monday - Sunday Header
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEach { dLbl ->
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = dLbl,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = pal.muted
                                    )
                                }
                            }
                        }

                        val totalCells = firstDowMon0 + ym.lengthOfMonth()
                        val rows = (totalCells + 6) / 7
                        for (r in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - firstDowMon0 + 1
                                    if (dayNum !in 1..ym.lengthOfMonth()) {
                                        Spacer(modifier = Modifier.weight(1f).height(28.dp))
                                    } else {
                                        val dt = ym.atDay(dayNum)
                                        val key = state.keyForDate(dt)
                                        val isSel = dt in allSelected
                                        val bg = key?.hex ?: pal.bg
                                        val fg = key?.inkColor ?: pal.muted
                                        val bd = if (isSel) pal.accentSky else (key?.borderColor ?: pal.border)

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(28.dp)
                                                .onGloballyPositioned { coords ->
                                                    cellBounds[dt] = coords.boundsInRoot()
                                                }
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(bg)
                                                .border(
                                                    width = if (isSel) 2.5.dp else 1.dp,
                                                    color = bd,
                                                    shape = RoundedCornerShape(7.dp)
                                                )
                                                .pointerInput(dt) {
                                                    detectTapGestures(
                                                        onTap = {
                                                            selectedDates = if (dt in selectedDates) {
                                                                selectedDates - dt
                                                            } else {
                                                                selectedDates + dt
                                                            }
                                                        },
                                                        onDoubleTap = {
                                                            clearSelection()
                                                            onDoubleTapDateToDaily(dt)
                                                        }
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = fg
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(if (allSelected.isNotEmpty()) 150.dp else 8.dp))
            }
        }

        // Contextual Floating Color & Custom Task Action Tray
        AnimatedVisibility(
            visible = allSelected.isNotEmpty(),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF181822))
                    .border(1.5.dp, Color(0xFF353545), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${allSelected.size} ${if (allSelected.size == 1) "day" else "days"} selected",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF38BDF8)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TrayHeaderButton(
                            text = if (editingKeysMode) "Done" else "Edit",
                            active = editingKeysMode,
                            onClick = {
                                editingKeysMode = !editingKeysMode
                                if (!editingKeysMode) {
                                    creatingKeyOpen = false
                                    editingKeyId = null
                                }
                            }
                        )
                        TrayHeaderButton(
                            text = "Clear",
                            onClick = {
                                state.colorDays(allSelected, null)
                                clearSelection()
                            }
                        )
                        TrayHeaderButton(text = "✕", onClick = { clearSelection() })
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
                                    if (editingKeysMode) {
                                        editingKeyId = pk.id
                                        draftKeyName = pk.name
                                        draftKeyColor = pk.hex
                                        creatingKeyOpen = true
                                    } else {
                                        state.colorDays(allSelected, pk.id)
                                        clearSelection()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = pk.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = pk.inkColor
                            )
                            if (editingKeysMode) {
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

                    // [+ Add Task] Pill
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.5.dp, Color(0xFF64748B), CircleShape)
                            .clickable {
                                editingKeyId = null
                                draftKeyName = ""
                                draftKeyColor = SwatchPalette[state.priorityKeys.size % SwatchPalette.size]
                                creatingKeyOpen = !creatingKeyOpen
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "+ Add Task",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }

                if (creatingKeyOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(draftKeyColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF252534))
                                    .border(1.dp, Color(0xFF3E3E54), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                if (draftKeyName.isEmpty()) {
                                    Text("Task name (e.g. Build Kotlin App)...", fontSize = 12.sp, color = Color(0xFF888898))
                                }
                                BasicTextField(
                                    value = draftKeyName,
                                    onValueChange = { if (it.length <= 26) draftKeyName = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    cursorBrush = SolidColor(Color(0xFF38BDF8)),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF38BDF8))
                                    .clickable {
                                        if (draftKeyName.isNotBlank()) {
                                            val savedId = state.addOrUpdatePriorityKey(editingKeyId, draftKeyName, draftKeyColor)
                                            if (editingKeyId == null && savedId.isNotEmpty()) {
                                                state.colorDays(allSelected, savedId)
                                                clearSelection()
                                            } else {
                                                creatingKeyOpen = false
                                                editingKeyId = null
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = if (editingKeyId != null) "Save" else "Add & Color",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0B101B)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SwatchPalette.forEach { sw ->
                                val active = sw == draftKeyColor
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(sw)
                                        .border(
                                            width = if (active) 2.5.dp else 0.dp,
                                            color = if (active) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { draftKeyColor = sw }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrayHeaderButton(
    text: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) Color(0xFF38BDF8) else Color(0xFF2A2A38))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF0B101B) else Color(0xFFE2E8F0)
        )
    }
}
