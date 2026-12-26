package com.warmap.shared.ui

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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.shared.model.AccountSubpage
import com.warmap.shared.model.WarMapAppState
import com.warmap.shared.model.WarMapSection
import com.warmap.shared.model.rememberWarMapAppState
import com.warmap.shared.sync.AuthDeepLinkBus
import com.warmap.shared.ui.components.GlassPillButton
import com.warmap.shared.ui.components.RomanHelmetLogo
import com.warmap.shared.ui.screens.DailyScreen
import com.warmap.shared.ui.screens.DashboardScreen
import com.warmap.shared.ui.screens.MonthScreen
import com.warmap.shared.ui.screens.SettingsSubpageScreen
import com.warmap.shared.ui.screens.StatisticsSubpageScreen
import com.warmap.shared.ui.screens.WarMapLeftDrawerContent
import com.warmap.shared.ui.theme.AppearanceMode
import com.warmap.shared.ui.theme.LocalWarMapPalette
import com.warmap.shared.ui.theme.SolarWindow
import com.warmap.shared.ui.theme.WarMapTheme
import com.warmap.shared.util.monthFullName
import com.warmap.shared.util.withMonthDayCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import warmap.shared.generated.resources.Res
import warmap.shared.generated.resources.roman_intro_wallpaper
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

        LaunchedEffect(Unit) {
            AuthDeepLinkBus.incomingAuth.collect { cb ->
                if (cb != null) {
                    state.completeMobileAuth(cb.token, cb.email)
                    AuthDeepLinkBus.incomingAuth.value = null
                }
            }
        }

        LaunchedEffect(state.isSignedIn, state.connectedSheetId) {
            if (state.isSignedIn && state.connectedSheetId != null) {
                state.syncFromSheet(keepView = false)
                while (true) {
                    delay(8000)
                    state.syncFromSheet(keepView = true)
                }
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

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(pal.bg)) {
            val fullWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val drawerWidth = maxWidth * 0.88f

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(drawerPushDp.dp.roundToPx(), 0) }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isDaily = pagerState.currentPage == WarMapSection.DAILY.index
                val activeMonthName = monthFullName(state.activeDate.monthNumber)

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
                            modifier = Modifier.weight(1f).clickable { state.accountDrawerOpen = true }.padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(pal.romanClay, pal.romanClayDeep))).border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(state.monogram(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif)
                            }
                            Text(state.currentMantra(), color = pal.fg, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RomanHelmetLogo(size = 34.dp)
                        GlassPillButton(
                            text = "◐ ${state.appearanceMode.label}",
                            mono = true,
                            onClick = {
                                state.appearanceMode = when (state.appearanceMode) {
                                    AppearanceMode.AUTO -> AppearanceMode.LIGHT
                                    AppearanceMode.LIGHT -> AppearanceMode.DARK
                                    AppearanceMode.DARK -> AppearanceMode.AUTO
                                }
                            }
                        )
                    }
                }

                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                    when (WarMapSection.fromIndex(page)) {
                        WarMapSection.DASHBOARD -> DashboardScreen(
                            state = state,
                            onOpenMonth = { month ->
                                state.activeDate = if (month == state.today.monthNumber) state.today else state.today.withMonthDayCompat(month, 1)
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

                LiquidGlassBottomDock(
                    currentPage = pagerState.currentPage,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    onSelectSection = { sec -> scope.launch { pagerState.animateScrollToPage(sec.index) } }
                )
            }

            if (pagerState.currentPage == 0 && !state.accountDrawerOpen) {
                Box(
                    modifier = Modifier.align(Alignment.CenterStart).width(20.dp).fillMaxHeight(0.7f).pointerInput(Unit) {
                        var dx = 0f
                        detectHorizontalDragGestures(onDragEnd = { if (dx > 40f) state.accountDrawerOpen = true; dx = 0f }, onHorizontalDrag = { _, amount -> dx += amount })
                    }
                )
            }

            AnimatedVisibility(visible = state.syncToastMessage != null, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 58.dp, end = 16.dp), enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
                Text("✓ ${state.syncToastMessage.orEmpty()}", color = Color(0xFF4ADE80), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.clip(CircleShape).background(Color(0xFF181822)).border(1.dp, Color(0xFF4ADE80).copy(alpha = 0.45f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp))
            }

            AnimatedVisibility(visible = state.accountDrawerOpen, enter = fadeIn(tween(220)), exit = fadeOut(tween(200))) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)).clickable { state.activeSubpage = AccountSubpage.NONE; state.accountDrawerOpen = false })
            }

            AnimatedVisibility(visible = state.accountDrawerOpen, enter = slideInHorizontally(tween(280)) { -fullWidthPx.roundToInt() }, exit = slideOutHorizontally(tween(240)) { -fullWidthPx.roundToInt() }) {
                var drawerDrag by remember { mutableFloatStateOf(0f) }
                WarMapLeftDrawerContent(
                    state = state,
                    onOpenSubpage = { state.activeSubpage = it },
                    onReplayIntro = { state.accountDrawerOpen = false; showIntro = true },
                    modifier = Modifier.width(drawerWidth).pointerInput(Unit) {
                        detectHorizontalDragGestures(onDragEnd = { if (drawerDrag < -55f) state.accountDrawerOpen = false; drawerDrag = 0f }, onHorizontalDrag = { _, d -> drawerDrag += d })
                    }
                )
            }

            AnimatedVisibility(visible = state.activeSubpage == AccountSubpage.STATISTICS, enter = slideInHorizontally(tween(300)) { fullWidthPx.roundToInt() } + fadeIn(tween(220)), exit = slideOutHorizontally(tween(240)) { fullWidthPx.roundToInt() } + fadeOut(tween(180))) {
                StatisticsSubpageScreen(
                    state = state,
                    onBack = { state.activeSubpage = AccountSubpage.NONE },
                    onJumpToDate = { dt -> state.activeDate = dt; state.activeSubpage = AccountSubpage.NONE; state.accountDrawerOpen = false; scope.launch { pagerState.animateScrollToPage(WarMapSection.DAILY.index) } },
                    onJumpToMonth = { m -> state.activeDate = state.today.withMonthDayCompat(m, 1); state.activeSubpage = AccountSubpage.NONE; state.accountDrawerOpen = false; scope.launch { pagerState.animateScrollToPage(WarMapSection.MONTH.index) } }
                )
            }

            AnimatedVisibility(visible = state.activeSubpage == AccountSubpage.SETTINGS, enter = slideInHorizontally(tween(300)) { fullWidthPx.roundToInt() } + fadeIn(tween(220)), exit = slideOutHorizontally(tween(240)) { fullWidthPx.roundToInt() } + fadeOut(tween(180))) {
                SettingsSubpageScreen(
                    state = state, solarWindow = solar, onBack = { state.activeSubpage = AccountSubpage.NONE },
                    onConnectGoogle = { state.startGoogleSignIn() },
                    onLinkSheetUrl = { url -> state.linkSheetUrl(url) },
                    onDisconnectSheet = { state.disconnectSheet() },
                    onTriggerManualSync = { state.syncFromSheet(keepView = true) }
                )
            }

            AnimatedVisibility(visible = showIntro, enter = fadeIn(tween(280)), exit = fadeOut(tween(380))) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1A1612)).clickable { showIntro = false }) {
                    Image(painter = painterResource(Res.drawable.roman_intro_wallpaper), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassBottomDock(currentPage: Int, pageOffsetFraction: Float, onSelectSection: (WarMapSection) -> Unit) {
    val pal = LocalWarMapPalette.current
    val sections = WarMapSection.entries
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFrac by remember { mutableFloatStateOf(currentPage.toFloat()) }
    val targetFrac = if (isScrubbing) scrubFrac else (currentPage + pageOffsetFraction).coerceIn(0f, 2f)
    val animatedFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = if (isScrubbing) spring(stiffness = 1600f, dampingRatio = 0.85f) else spring(stiffness = 460f, dampingRatio = 0.72f)
    )
    val pillScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f)
    )
    val highlightIdx = if (isScrubbing) scrubFrac.roundToInt().coerceIn(0, 2) else currentPage

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (isScrubbing) 10.dp else 6.dp, CircleShape)
            .clip(CircleShape)
            .background(pal.glassBg)
            .border(1.dp, if (isScrubbing) Color.White.copy(alpha = 0.45f) else pal.glassBorder, CircleShape)
            .padding(5.dp)
            .pointerInput(sections.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val tabW = w / sections.size
                    val startX = down.position.x
                    var moved = false
                    isScrubbing = true
                    scrubFrac = ((startX - tabW / 2f) / tabW).coerceIn(0f, 2f)
                    var lastIdx = scrubFrac.roundToInt().coerceIn(0, 2)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            val finalIdx = if (moved) {
                                scrubFrac.roundToInt().coerceIn(0, 2)
                            } else {
                                ((startX / w) * sections.size).toInt().coerceIn(0, 2)
                            }
                            isScrubbing = false
                            onSelectSection(sections[finalIdx])
                            break
                        }
                        if (abs(change.position.x - startX) > 4f) moved = true
                        scrubFrac = ((change.position.x - tabW / 2f) / tabW).coerceIn(0f, 2f)
                        val hoverIdx = scrubFrac.roundToInt().coerceIn(0, 2)
                        if (moved && hoverIdx != lastIdx) {
                            lastIdx = hoverIdx
                            onSelectSection(sections[hoverIdx])
                        }
                        change.consume()
                    }
                }
            }
    ) {
        val pillWidth = maxWidth / 3
        val pillOffsetX = pillWidth * animatedFrac

        Box(
            modifier = Modifier
                .offset { IntOffset(pillOffsetX.roundToPx(), 0) }
                .width(pillWidth)
                .height(38.dp)
                .scale(pillScale)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            pal.romanClay.copy(alpha = if (isScrubbing) 0.84f else 1f),
                            pal.romanClayDeep.copy(alpha = if (isScrubbing) 0.90f else 1f)
                        )
                    )
                )
                .border(
                    width = if (isScrubbing) 1.25.dp else 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isScrubbing) 0.65f else 0.38f),
                            Color.White.copy(alpha = if (isScrubbing) 0.14f else 0.08f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            sections.forEach { sec ->
                val isSelected = sec.index == highlightIdx
                Box(modifier = Modifier.weight(1f).height(38.dp), contentAlignment = Alignment.Center) {
                    Text(
                        sec.title,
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
