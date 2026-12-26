package com.warmap.shared.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.shared.model.SwatchPalette
import com.warmap.shared.model.WarMapAppState
import com.warmap.shared.ui.components.BentoCard
import com.warmap.shared.ui.components.KeyEditorForm
import com.warmap.shared.ui.components.PriorityKeyChip
import com.warmap.shared.ui.theme.LocalWarMapPalette
import com.warmap.shared.util.daysInMonthCompat
import com.warmap.shared.util.dowIsoNumber
import com.warmap.shared.util.monthFullName
import com.warmap.shared.util.plusDaysCompat
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

private val RomanQuarters = listOf("I", "II", "III", "IV")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: WarMapAppState,
    onOpenMonth: (Int) -> Unit,
    onOpenDaily: (LocalDate) -> Unit
) {
    val pal = LocalWarMapPalette.current
    var selectedDays by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }
    var dragPreviewDays by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }
    var editingKeys by remember { mutableStateOf(false) }
    var showKeyForm by remember { mutableStateOf(false) }
    var editingKeyId by remember { mutableStateOf<String?>(null) }
    var draftName by remember { mutableStateOf("") }
    var draftColor by remember { mutableStateOf(SwatchPalette.first()) }

    val allSelected = selectedDays + dragPreviewDays
    val pagerState = rememberPagerState(
        initialPage = state.activeQuarter.coerceIn(0, 3),
        pageCount = { 4 }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                if (state.activeQuarter != page) {
                    state.activeQuarter = page
                }
            }
    }

    LaunchedEffect(state.activeQuarter) {
        val target = state.activeQuarter.coerceIn(0, 3)
        if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(target)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "War Map",
                    color = pal.fg,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Serif
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    RomanQuarters.forEachIndexed { idx, numeral ->
                        val active = state.activeQuarter == idx
                        Text(
                            text = numeral,
                            color = if (active) pal.ctaFg else pal.fg,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) pal.ctaBg else pal.paper)
                                .border(1.dp, pal.bentoBorder, CircleShape)
                                .clickable {
                                    state.activeQuarter = idx
                                    coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    val allActive = state.spotlightKeyId == null
                    Text(
                        text = "All",
                        color = if (allActive) pal.ctaFg else pal.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (allActive) pal.ctaBg else pal.paper)
                            .border(1.dp, pal.bentoBorder, CircleShape)
                            .clickable { state.toggleSpotlight(null) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                items(state.priorityKeys, key = { it.id }) { key ->
                    PriorityKeyChip(
                        key = key,
                        filled = state.spotlightKeyId == key.id,
                        onClick = { state.toggleSpotlight(key.id) }
                    )
                }
            }

            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                pageSpacing = 12.dp
            ) { page ->
                val pageBounds = remember(page) { mutableStateMapOf<LocalDate, Rect>() }
                val pageMonths = remember(page) {
                    val start = page * 3 + 1
                    listOf(start, start + 1, start + 2)
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            var anchor: LocalDate? = null
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    val hit = pageBounds.entries.firstOrNull { it.value.contains(offset) }?.key
                                    anchor = hit
                                    if (hit != null) dragPreviewDays = setOf(hit)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val a = anchor ?: return@detectDragGesturesAfterLongPress
                                    val cur = pageBounds.entries.firstOrNull { it.value.contains(change.position) }?.key
                                    if (cur != null) {
                                        val (lo, hi) = if (a <= cur) a to cur else cur to a
                                        dragPreviewDays = generateSequence(lo) { it.plusDaysCompat(1) }
                                            .takeWhile { it <= hi }
                                            .toSet()
                                    }
                                },
                                onDragEnd = {
                                    selectedDays = selectedDays + dragPreviewDays
                                    dragPreviewDays = emptySet()
                                    anchor = null
                                },
                                onDragCancel = {
                                    dragPreviewDays = emptySet()
                                    anchor = null
                                }
                            )
                        },
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    pageMonths.forEach { month ->
                        QuarterMonthCard(
                            year = state.activeYear,
                            month = month,
                            state = state,
                            selectedDays = allSelected,
                            onTapDay = { date ->
                                selectedDays = if (date in selectedDays) selectedDays - date else selectedDays + date
                            },
                            onDoubleTapDay = onOpenDaily,
                            onOpenMonth = { onOpenMonth(month) },
                            onBounds = { date, rect -> pageBounds[date] = rect },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = allSelected.isNotEmpty(),
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.20f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        selectedDays = emptySet()
                        dragPreviewDays = emptySet()
                        showKeyForm = false
                        editingKeys = false
                    }
            )
        }

        AnimatedVisibility(
            visible = allSelected.isNotEmpty(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
            enter = slideInVertically(tween(340)) { it / 2 } + fadeIn(tween(240)),
            exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(160))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xF5181614))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${allSelected.size} ${if (allSelected.size == 1) "day" else "days"} selected",
                        color = pal.accentSky,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TrayPill(if (editingKeys) "Done" else "Edit", active = editingKeys) {
                            editingKeys = !editingKeys
                            if (!editingKeys) showKeyForm = false
                        }
                        TrayPill("Clear") {
                            state.colorDays(allSelected, null)
                            selectedDays = emptySet()
                        }
                        TrayPill("✕") {
                            selectedDays = emptySet()
                            editingKeys = false
                            showKeyForm = false
                        }
                    }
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
                                } else {
                                    state.colorDays(allSelected, key.id)
                                    selectedDays = emptySet()
                                }
                            },
                            onDelete = if (editingKeys) { { state.deletePriorityKey(key.id) } } else null
                        )
                    }
                    Text(
                        "+ Add Task",
                        color = Color(0xFFF2E9D8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                            .clickable {
                                editingKeyId = null; draftName = ""; draftColor = SwatchPalette.first(); showKeyForm = true
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                if (showKeyForm) {
                    KeyEditorForm(
                        name = draftName,
                        onNameChange = { draftName = it },
                        draftColor = draftColor,
                        onColorChange = { draftColor = it },
                        submitLabel = if (editingKeyId != null) "Save" else "Add & Color",
                        onSubmit = {
                            val id = state.addOrUpdatePriorityKey(editingKeyId, draftName, draftColor)
                            if (id.isNotEmpty() && editingKeyId == null && allSelected.isNotEmpty()) {
                                state.colorDays(allSelected, id)
                                selectedDays = emptySet()
                            }
                            showKeyForm = false
                        },
                        onCancel = { showKeyForm = false },
                        darkSurface = true
                    )
                }
            }
        }
    }
}

@Composable
private fun QuarterMonthCard(
    year: Int,
    month: Int,
    state: WarMapAppState,
    selectedDays: Set<LocalDate>,
    onTapDay: (LocalDate) -> Unit,
    onDoubleTapDay: (LocalDate) -> Unit,
    onOpenMonth: () -> Unit,
    onBounds: (LocalDate, Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    val daysCount = daysInMonthCompat(year, month)
    val monthTitle = monthFullName(month)
    val offset = LocalDate(year, month, 1).dowIsoNumber() - 1
    val rows = (offset + daysCount + 6) / 7

    BentoCard(modifier = modifier.fillMaxWidth(), cornerRadius = 18.dp) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$monthTitle $year",
                color = pal.fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.clickable(onClick = onOpenMonth)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until 7) {
                            val dayNum = r * 7 + c - offset + 1
                            if (dayNum in 1..daysCount) {
                                val date = LocalDate(year, month, dayNum)
                                val key = state.keyForDate(date)
                                val isSel = date in selectedDays
                                val isDim = state.spotlightKeyId != null && key?.id != state.spotlightKeyId
                                val shape = RoundedCornerShape(7.dp)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .scale(if (isSel) 0.92f else 1f)
                                        .alpha(if (isDim) 0.24f else 1f)
                                        .clip(shape)
                                        .then(
                                            if (key != null) {
                                                Modifier
                                                    .background(Brush.verticalGradient(listOf(key.hex.copy(alpha = 0.94f), key.hex)))
                                                    .border(if (isSel) 2.dp else 1.dp, if (isSel) pal.accentSky else key.borderColor, shape)
                                            } else {
                                                Modifier
                                                    .background(pal.bg.copy(alpha = 0.72f))
                                                    .border(if (isSel) 2.dp else 1.dp, if (isSel) pal.accentSky else pal.fg.copy(alpha = 0.08f), shape)
                                            }
                                        )
                                        .onGloballyPositioned { coords -> onBounds(date, coords.boundsInRoot()) }
                                        .pointerInput(date) {
                                            detectTapGestures(onTap = { onTapDay(date) }, onDoubleTap = { onDoubleTapDay(date) })
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        color = key?.inkColor ?: pal.muted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace
                                    )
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
}

@Composable
private fun TrayPill(label: String, active: Boolean = false, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (active) Color(0xFF0B101B) else Color(0xFFD4D4DE),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) Color(0xFF38BDF8) else Color(0xFF2A2A38))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}
