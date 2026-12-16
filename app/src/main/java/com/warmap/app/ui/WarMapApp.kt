package com.warmap.app.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.app.model.AccountSubpage
import com.warmap.app.model.WarMapAppState
import com.warmap.app.model.WarMapSection
import com.warmap.app.model.rememberWarMapAppState
import com.warmap.app.ui.screens.BrandWordmark
import com.warmap.app.ui.screens.DailyScreen
import com.warmap.app.ui.screens.DashboardScreen
import com.warmap.app.ui.screens.MonthScreen
import com.warmap.app.ui.screens.SettingsSubpageScreen
import com.warmap.app.ui.screens.StatisticsSubpageScreen
import com.warmap.app.ui.screens.WarMapLeftDrawerContent
import com.warmap.app.ui.theme.AppearanceMode
import com.warmap.app.ui.theme.LocalWarMapPalette
import com.warmap.app.ui.theme.SolarWindow
import com.warmap.app.ui.theme.WarMapTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WarMapApp(
    state: WarMapAppState = rememberWarMapAppState(),
    initialSection: WarMapSection = WarMapSection.DASHBOARD,
    enableDailyWelcomeCheck: Boolean = true
) {
    val solar = remember(state.today) { SolarWindow.forDate(state.today) }

    WarMapTheme(mode = state.appearanceMode, solarWindow = solar) {
        val pal = LocalWarMapPalette.current
        val scope = rememberCoroutineScope()
        val pagerState = rememberPagerState(
            initialPage = initialSection.index,
            pageCount = { 3 }
        )

        // Once-Per-Day Welcome Curtain (Only shown on the 1st open of each calendar day — 0ms instant skip after!)
        val context = LocalContext.current
        var showWelcomeCurtain by remember { mutableStateOf(false) }

        LaunchedEffect(enableDailyWelcomeCheck, state.today) {
            if (!enableDailyWelcomeCheck) return@LaunchedEffect
            val prefs = context.getSharedPreferences("warmap_prefs", Context.MODE_PRIVATE)
            val todayKey = state.today.toString()
            val lastSeen = prefs.getString("last_welcome_date", null)
            if (lastSeen != todayKey) {
                prefs.edit().putString("last_welcome_date", todayKey).apply()
                showWelcomeCurtain = true
                delay(1450)
                showWelcomeCurtain = false
            }
        }

        // Auto-hide green outbound Google Sheets sync toast
        LaunchedEffect(state.syncToastMessage) {
            if (state.syncToastMessage != null) {
                delay(1800)
                state.syncToastMessage = null
            }
        }

        val drawerPushDp by animateFloatAsState(
            targetValue = if (state.accountDrawerOpen) 34f else 0f,
            label = "drawerPush"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(pal.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Main App Content Layer
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(drawerPushDp.dp.roundToPx(), 0) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Header: [AG] Good afternoon, Aziz on Left · warmap. + [◐ Auto / ☀ / ☾] on Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { state.accountDrawerOpen = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(pal.surface)
                                .border(1.dp, pal.border, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.monogram(),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = pal.fg
                            )
                        }
                        Text(
                            text = "${state.greetingPrefix()}, ${state.firstName()}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = pal.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrandWordmark()
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(pal.surface)
                                .border(1.dp, pal.border, CircleShape)
                                .clickable {
                                    val modes = AppearanceMode.entries
                                    state.appearanceMode = modes[(modes.indexOf(state.appearanceMode) + 1) % modes.size]
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val iconText = when (state.appearanceMode) {
                                AppearanceMode.AUTO -> "◐ Auto"
                                AppearanceMode.LIGHT -> "☀"
                                AppearanceMode.DARK -> "☾"
                            }
                            Text(
                                text = iconText,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = pal.fg
                            )
                        }
                    }
                }

                // Locked-Height 3-Section HorizontalPager (Dashboard <-> Month <-> Daily)
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = false,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { pageIdx ->
                    when (WarMapSection.fromIndex(pageIdx)) {
                        WarMapSection.DASHBOARD -> DashboardScreen(
                            state = state,
                            onOpenMonth = { monthNum ->
                                val yr = state.today.year
                                state.activeDate = if (monthNum == state.today.monthValue) {
                                    state.today
                                } else {
                                    LocalDate.of(yr, monthNum, 1)
                                }
                                scope.launch { pagerState.animateScrollToPage(WarMapSection.MONTH.index) }
                            },
                            onDoubleTapDateToDaily = { dt ->
                                state.activeDate = dt
                                scope.launch { pagerState.animateScrollToPage(WarMapSection.DAILY.index) }
                            }
                        )

                        WarMapSection.MONTH -> MonthScreen(
                            state = state,
                            onBackToDashboard = {
                                scope.launch { pagerState.animateScrollToPage(WarMapSection.DASHBOARD.index) }
                            }
                        )

                        WarMapSection.DAILY -> DailyScreen(
                            state = state,
                            onBackToMonth = {
                                scope.launch { pagerState.animateScrollToPage(WarMapSection.MONTH.index) }
                            }
                        )
                    }
                }

                // Pinned Bottom 3-Section Dock (Tap OR Hold & Swipe Left/Right to Scrub!)
                ScrubbableBottomDock(
                    currentPage = pagerState.currentPage + pagerState.currentPageOffsetFraction,
                    onSelectPage = { idx ->
                        scope.launch { pagerState.animateScrollToPage(idx.coerceIn(0, 2)) }
                    }
                )
            }

            // iPhone Left & Right Screen-Edge Swipe Gesture Strips
            var leftEdgeDx by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(22.dp)
                    .fillMaxHeight(0.78f)
                    .pointerInput(pagerState.currentPage) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                leftEdgeDx += dragAmount
                            },
                            onDragEnd = {
                                if (leftEdgeDx > 55f) {
                                    if (pagerState.currentPage == 0) {
                                        // On Dashboard: Left-edge inward swipe opens Account/Settings Drawer!
                                        state.accountDrawerOpen = true
                                    } else {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                }
                                leftEdgeDx = 0f
                            },
                            onDragCancel = { leftEdgeDx = 0f }
                        )
                    }
            )

            var rightEdgeDx by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(22.dp)
                    .fillMaxHeight(0.78f)
                    .pointerInput(pagerState.currentPage) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                rightEdgeDx += dragAmount
                            },
                            onDragEnd = {
                                if (rightEdgeDx < -55f && pagerState.currentPage < 2) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                                rightEdgeDx = 0f
                            },
                            onDragCancel = { rightEdgeDx = 0f }
                        )
                    }
            )

            // Outbound Google Sheets Sync Pulse Pill
            AnimatedVisibility(
                visible = state.syncToastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 52.dp, end = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF181822))
                        .border(1.dp, Color(0xFF4ADE80).copy(alpha = 0.5f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "✓ ${state.syncToastMessage.orEmpty()}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4ADE80)
                    )
                }
            }

            // Left Drawer Scrim
            AnimatedVisibility(
                visible = state.accountDrawerOpen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable {
                            state.activeSubpage = AccountSubpage.NONE
                            state.accountDrawerOpen = false
                        }
                )
            }

            // Left Slide-Over Panel (Swipe left anywhere on it to close!)
            AnimatedVisibility(
                visible = state.accountDrawerOpen,
                enter = slideInHorizontally { -it },
                exit = slideOutHorizontally { -it }
            ) {
                var closeDx by remember { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, dragAmount -> closeDx += dragAmount },
                                onDragEnd = {
                                    if (closeDx < -60f) {
                                        state.activeSubpage = AccountSubpage.NONE
                                        state.accountDrawerOpen = false
                                    }
                                    closeDx = 0f
                                },
                                onDragCancel = { closeDx = 0f }
                            )
                        }
                ) {
                    WarMapLeftDrawerContent(
                        state = state,
                        onOpenSubpage = { sub -> state.activeSubpage = sub }
                    )
                }
            }

            // Dedicated Full-Screen Statistics Subpage
            AnimatedVisibility(
                visible = state.activeSubpage == AccountSubpage.STATISTICS,
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it }
            ) {
                StatisticsSubpageScreen(
                    state = state,
                    onBack = { state.activeSubpage = AccountSubpage.NONE },
                    onOpenDay = { dt ->
                        state.activeDate = dt
                        state.activeSubpage = AccountSubpage.NONE
                        state.accountDrawerOpen = false
                        scope.launch { pagerState.animateScrollToPage(WarMapSection.DAILY.index) }
                    },
                    onOpenMonth = { monthNum ->
                        state.activeDate = LocalDate.of(state.today.year, monthNum, 1)
                        state.activeSubpage = AccountSubpage.NONE
                        state.accountDrawerOpen = false
                        scope.launch { pagerState.animateScrollToPage(WarMapSection.MONTH.index) }
                    }
                )
            }

            // Dedicated Full-Screen Settings Subpage
            AnimatedVisibility(
                visible = state.activeSubpage == AccountSubpage.SETTINGS,
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it }
            ) {
                SettingsSubpageScreen(
                    state = state,
                    solarWindow = solar,
                    onBack = { state.activeSubpage = AccountSubpage.NONE }
                )
            }

            // Once-Per-Day Welcome Curtain ("Good morning, Aziz.")
            AnimatedVisibility(
                visible = showWelcomeCurtain,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val todayKey = state.keyForDate(state.today)
                val dow = state.today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                val mShortCap = state.today.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(pal.bg)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(pal.accentSky.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .clickable { showWelcomeCurtain = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrandWordmark()
                        Text(
                            text = "${state.greetingPrefix()}, ${state.firstName()}.",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = pal.fg
                        )
                        Text(
                            text = "$dow, $mShortCap ${state.today.dayOfMonth} · Today's focus is ${todayKey?.name ?: "Unassigned"}.",
                            fontSize = 13.sp,
                            color = pal.muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrubbableBottomDock(
    currentPage: Float,
    onSelectPage: (Int) -> Unit
) {
    val pal = LocalWarMapPalette.current
    var dragT by remember { mutableStateOf<Float?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(pal.surface)
            .border(1.dp, pal.border, CircleShape)
            .padding(6.dp)
    ) {
        val totalW = maxWidth
        val pillW = totalW / 3f
        val density = LocalDensity.current
        val pillWPx = with(density) { pillW.toPx() }.coerceAtLeast(1f)
        val displayT = (dragT ?: currentPage).coerceIn(0f, 2f)
        val activeIdx = displayT.roundToInt().coerceIn(0, 2)

        // Sliding Active Pill
        Box(
            modifier = Modifier
                .offset { IntOffset((displayT * pillWPx).roundToInt(), 0) }
                .width(pillW)
                .height(38.dp)
                .clip(CircleShape)
                .background(pal.ctaBg)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .pointerInput(pillWPx) {
                    detectTapGestures { offset ->
                        val slot = (offset.x / pillWPx).toInt().coerceIn(0, 2)
                        onSelectPage(slot)
                    }
                }
                .pointerInput(pillWPx) {
                    var startSlot = 0f
                    var totalDx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            startSlot = (startOffset.x / pillWPx).toInt().coerceIn(0, 2).toFloat()
                            totalDx = 0f
                            dragT = startSlot
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            totalDx += dragAmount
                            dragT = (startSlot + totalDx / pillWPx).coerceIn(0f, 2f)
                        },
                        onDragEnd = {
                            val target = (dragT ?: startSlot).roundToInt().coerceIn(0, 2)
                            dragT = null
                            onSelectPage(target)
                        },
                        onDragCancel = { dragT = null }
                    )
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            WarMapSection.entries.forEach { sec ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sec.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeIdx == sec.index) pal.ctaFg else pal.muted
                    )
                }
            }
        }
    }
}
