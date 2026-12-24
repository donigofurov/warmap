package com.warmap.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.app.R
import com.warmap.app.model.AccountSubpage
import com.warmap.app.model.WarMapAppState
import com.warmap.app.model.WarMapSection
import com.warmap.app.model.rememberWarMapAppState
import com.warmap.app.ui.components.GlassPillButton
import com.warmap.app.ui.components.RomanHelmetLogo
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
        val pagerState = rememberPagerState(initialPage = initialSection.index, pageCount = { 3 })

        var showIntro by remember(enableDailyWelcomeCheck) { mutableStateOf(enableDailyWelcomeCheck) }
        LaunchedEffect(showIntro) {
            if (showIntro) {
                delay(3800)
                showIntro = false
            }
        }

        LaunchedEffect(state.syncToastMessage) {
            if (state.syncToastMessage != null) {
                delay(1800)
                state.syncToastMessage = null
            }
        }

        val drawerPushDp by animateFloatAsState(
            targetValue = if (state.accountDrawerOpen) 56f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "drawerPush"
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(pal.bg)
        ) {
            val fullWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val drawerWidth = maxWidth * 0.88f

            // Main App Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(drawerPushDp.dp.roundToPx(), 0) }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // iOS 26 Liquid Glass Top Bar
                val isDaily = pagerState.currentPage == WarMapSection.DAILY.index
                val activeMonthName = state.activeDate.month.getDisplayName(TextStyle.FULL, Locale.US)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(pal.glassBg)
                        .border(1.dp, pal.glassBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isDaily) {
                        GlassPillButton(
                            text = activeMonthName,
                            leading = "‹",
                            onClick = { scope.launch { pagerState.animateScrollToPage(WarMapSection.MONTH.index) } }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { state.accountDrawerOpen = true }
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Brush.verticalGradient(listOf(pal.romanClay, pal.romanClayDeep)))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    state.monogram(),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Serif
                                )
                            }
                            Text(
                                text = state.currentMantra(),
                                color = pal.fg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Serif,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RomanHelmetLogo(size = 34.dp)
                        GlassPillButton(
                            text = "◐ ${state.appearanceMode.label}",
                            mono = true,
                            onClick = {
                                val next = when (state.appearanceMode) {
                                    AppearanceMode.AUTO -> AppearanceMode.LIGHT
                                    AppearanceMode.LIGHT -> AppearanceMode.DARK
                                    AppearanceMode.DARK -> AppearanceMode.AUTO
                                }
                                state.appearanceMode = next
                            }
                        )
                    }
                }

                // 3-Screen Horizontal Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    when (WarMapSection.fromIndex(page)) {
                        WarMapSection.DASHBOARD -> DashboardScreen(
                            state = state,
                            onOpenMonth = { month ->
                                state.activeDate = if (month == state.today.monthValue) state.today else state.today.withMonth(month).withDayOfMonth(1)
                                scope.launch { pagerState.animateScrollToPage(WarMapSection.MONTH.index) }
                            },
                            onOpenDaily = { date ->
                                state.activeDate = date
                                scope.launch { pagerState.animateScrollToPage(WarMapSection.DAILY.index) }
                            }
                        )
                        WarMapSection.MONTH -> MonthScreen(
                            state = state,
                            onBackToDashboard = { scope.launch { pagerState.animateScrollToPage(WarMapSection.DASHBOARD.index) } }
                        )
                        WarMapSection.DAILY -> DailyScreen(state = state)
                    }
                }

                // iOS 26 Liquid Glass Bottom Navigation Dock (Tap OR Hold & Scrub)
                LiquidGlassBottomDock(
                    currentPage = pagerState.currentPage,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    onSelectSection = { sec -> scope.launch { pagerState.animateScrollToPage(sec.index) } }
                )
            }

            // Left Edge Swipe Zone on Dashboard to open Drawer
            if (pagerState.currentPage == 0 && !state.accountDrawerOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(20.dp)
                        .fillMaxHeight(0.7f)
                        .pointerInput(Unit) {
                            var dx = 0f
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dx > 40f) state.accountDrawerOpen = true
                                    dx = 0f
                                },
                                onHorizontalDrag = { _, amount -> dx += amount }
                            )
                        }
                )
            }

            // Outbound Google Sheets Sync Toast
            AnimatedVisibility(
                visible = state.syncToastMessage != null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 58.dp, end = 16.dp),
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180))
            ) {
                Text(
                    text = "✓ ${state.syncToastMessage.orEmpty()}",
                    color = Color(0xFF4ADE80),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF181822))
                        .border(1.dp, Color(0xFF4ADE80).copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Drawer Scrim
            AnimatedVisibility(
                visible = state.accountDrawerOpen,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .clickable {
                            state.activeSubpage = AccountSubpage.NONE
                            state.accountDrawerOpen = false
                        }
                )
            }

            // Left Slide-Over Drawer
            AnimatedVisibility(
                visible = state.accountDrawerOpen,
                enter = slideInHorizontally(tween(280)) { -fullWidthPx.roundToInt() },
                exit = slideOutHorizontally(tween(240)) { -fullWidthPx.roundToInt() }
            ) {
                var drawerDrag by remember { mutableFloatStateOf(0f) }
                WarMapLeftDrawerContent(
                    state = state,
                    onOpenSubpage = { state.activeSubpage = it },
                    onReplayIntro = {
                        state.accountDrawerOpen = false
                        showIntro = true
                    },
                    modifier = Modifier
                        .width(drawerWidth)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (drawerDrag < -55f) state.accountDrawerOpen = false
                                    drawerDrag = 0f
                                },
                                onHorizontalDrag = { _, d -> drawerDrag += d }
                            )
                        }
                )
            }

            // Subpage 1: Statistics
            AnimatedVisibility(
                visible = state.activeSubpage == AccountSubpage.STATISTICS,
                enter = slideInHorizontally(tween(300)) { fullWidthPx.roundToInt() } + fadeIn(tween(220)),
                exit = slideOutHorizontally(tween(240)) { fullWidthPx.roundToInt() } + fadeOut(tween(180))
            ) {
                StatisticsSubpageScreen(
                    state = state,
                    onBack = { state.activeSubpage = AccountSubpage.NONE },
                    onJumpToDate = { dt ->
                        state.activeDate = dt
                        state.activeSubpage = AccountSubpage.NONE
                        state.accountDrawerOpen = false
                        scope.launch { pagerState.animateScrollToPage(WarMapSection.DAILY.index) }
                    },
                    onJumpToMonth = { m ->
                        state.activeDate = state.today.withMonth(m).withDayOfMonth(1)
                        state.activeSubpage = AccountSubpage.NONE
                        state.accountDrawerOpen = false
                        scope.launch { pagerState.animateScrollToPage(WarMapSection.MONTH.index) }
                    }
                )
            }

            // Subpage 2: Settings
            AnimatedVisibility(
                visible = state.activeSubpage == AccountSubpage.SETTINGS,
                enter = slideInHorizontally(tween(300)) { fullWidthPx.roundToInt() } + fadeIn(tween(220)),
                exit = slideOutHorizontally(tween(240)) { fullWidthPx.roundToInt() } + fadeOut(tween(180))
            ) {
                SettingsSubpageScreen(
                    state = state,
                    solarWindow = solar,
                    onBack = { state.activeSubpage = AccountSubpage.NONE },
                    onConnectMockSheet = { title ->
                        state.connectedSheetTitle = title
                        state.recordSheetPush("Connected $title")
                    },
                    onDisconnectSheet = {
                        state.connectedSheetTitle = null
                        state.lastSyncStatus = "Disconnected"
                    },
                    onTriggerManualSync = {
                        state.recordSheetPush("Manual 2-way sync complete")
                    }
                )
            }

            // Clean 3.8s Wallpaper-Only Launch Intro (Zero Text, Tap or Auto-Enter)
            AnimatedVisibility(
                visible = showIntro,
                enter = fadeIn(tween(280)),
                exit = fadeOut(tween(380))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1A1612))
                        .clickable { showIntro = false }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.roman_intro_wallpaper),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassBottomDock(
    currentPage: Int,
    pageOffsetFraction: Float,
    onSelectSection: (WarMapSection) -> Unit
) {
    val pal = LocalWarMapPalette.current
    val sections = WarMapSection.entries
    val frac = (currentPage + pageOffsetFraction).coerceIn(0f, 2f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(pal.glassBg)
            .border(1.dp, pal.glassBorder, CircleShape)
            .padding(5.dp)
            .pointerInput(sections.size) {
                detectTapGestures { pos ->
                    val idx = ((pos.x / size.width) * sections.size).toInt().coerceIn(0, 2)
                    onSelectSection(sections[idx])
                }
            }
    ) {
        val pillWidth = maxWidth / 3
        val pillOffsetX = pillWidth * frac

        // Sliding Terracotta Liquid Glass Pill
        Box(
            modifier = Modifier
                .offset { IntOffset(pillOffsetX.roundToPx(), 0) }
                .width(pillWidth)
                .height(38.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(pal.romanClay, pal.romanClayDeep)))
                .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            sections.forEach { sec ->
                val isSelected = sec.index == currentPage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clickable { onSelectSection(sec) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sec.title,
                        color = if (isSelected) Color.White else pal.muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
