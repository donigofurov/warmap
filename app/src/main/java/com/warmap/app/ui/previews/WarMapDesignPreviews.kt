package com.warmap.app.ui.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.warmap.app.model.AccountSubpage
import com.warmap.app.model.StatsHorizon
import com.warmap.app.model.WarMapAppState
import com.warmap.app.model.WarMapSection
import com.warmap.app.ui.WarMapApp
import com.warmap.app.ui.screens.MonthScreen
import com.warmap.app.ui.screens.SettingsSubpageScreen
import com.warmap.app.ui.screens.StatisticsSubpageScreen
import com.warmap.app.ui.screens.WarMapLeftDrawerContent
import com.warmap.app.ui.theme.AppearanceMode
import com.warmap.app.ui.theme.LocalWarMapPalette
import com.warmap.app.ui.theme.SolarWindow
import com.warmap.app.ui.theme.WarMapTheme
import java.time.LocalDate

/**
 * Open this file in Google Android Studio (Split or Design view) to preview
 * all 8 screens of the War Map design side-by-side!
 */
private val PreviewDate: LocalDate = LocalDate.of(2026, 12, 15)

@Preview(name = "1. Dashboard (Dark)", widthDp = 400, heightDp = 790, showBackground = true)
@Composable
fun PreviewDashboardDark() {
    val st = remember { WarMapAppState(PreviewDate).apply { appearanceMode = AppearanceMode.DARK } }
    WarMapApp(state = st, initialSection = WarMapSection.DASHBOARD, enableDailyWelcomeCheck = false)
}

@Preview(name = "2. Dashboard (Light)", widthDp = 400, heightDp = 790, showBackground = true)
@Composable
fun PreviewDashboardLight() {
    val st = remember { WarMapAppState(PreviewDate).apply { appearanceMode = AppearanceMode.LIGHT } }
    WarMapApp(state = st, initialSection = WarMapSection.DASHBOARD, enableDailyWelcomeCheck = false)
}

@Preview(name = "3. Month — Sam Yellow Today (Full Grid)", widthDp = 400, heightDp = 790, showBackground = true)
@Composable
fun PreviewMonthFullGrid() {
    val st = remember { WarMapAppState(PreviewDate).apply { appearanceMode = AppearanceMode.DARK } }
    WarMapApp(state = st, initialSection = WarMapSection.MONTH, enableDailyWelcomeCheck = false)
}

@Preview(name = "4. Month — Tasks Drawer Peek", widthDp = 400, heightDp = 790, showBackground = true)
@Composable
fun PreviewMonthDrawerPeek() {
    val st = remember { WarMapAppState(PreviewDate).apply { appearanceMode = AppearanceMode.DARK } }
    WarMapTheme(mode = AppearanceMode.DARK) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LocalWarMapPalette.current.bg)
                .padding(16.dp)
        ) {
            MonthScreen(state = st, onBackToDashboard = {})
        }
    }
}

@Preview(name = "5. Daily — 30m Paper, Drag Tasks & Rating", widthDp = 400, heightDp = 790, showBackground = true)
@Composable
fun PreviewDailyPaper() {
    val st = remember { WarMapAppState(PreviewDate).apply { appearanceMode = AppearanceMode.DARK } }
    WarMapApp(state = st, initialSection = WarMapSection.DAILY, enableDailyWelcomeCheck = false)
}

@Preview(name = "6. Left Slide-Over Panel (Aziz Profile)", widthDp = 400, heightDp = 790, showBackground = true)
@Composable
fun PreviewLeftDrawer() {
    val st = remember {
        WarMapAppState(PreviewDate).apply {
            appearanceMode = AppearanceMode.DARK
            accountDrawerOpen = true
        }
    }
    WarMapTheme(mode = AppearanceMode.DARK) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LocalWarMapPalette.current.bg)
        ) {
            WarMapLeftDrawerContent(state = st, onOpenSubpage = {}, onReplayIntro = {})
        }
    }
}

@Preview(name = "7. Statistics — Yearly W/M/Y Chart", widthDp = 400, heightDp = 790, showBackground = true)
@Composable
fun PreviewStatisticsYearly() {
    val st = remember {
        WarMapAppState(PreviewDate).apply {
            appearanceMode = AppearanceMode.DARK
            statsHorizon = StatsHorizon.YEARLY
            activeSubpage = AccountSubpage.STATISTICS
        }
    }
    WarMapTheme(mode = AppearanceMode.DARK) {
        StatisticsSubpageScreen(state = st, onBack = {}, onJumpToDate = {}, onJumpToMonth = {})
    }
}

@Preview(name = "8. Settings — Sunrise Auto & Sheets Sync", widthDp = 400, heightDp = 790, showBackground = true)
@Composable
fun PreviewSettingsScreen() {
    val st = remember { WarMapAppState(PreviewDate).apply { appearanceMode = AppearanceMode.DARK } }
    val solar = SolarWindow.forDate(PreviewDate)
    WarMapTheme(mode = AppearanceMode.DARK, solarWindow = solar) {
        SettingsSubpageScreen(
            state = st,
            solarWindow = solar,
            onBack = {},
            onConnectMockSheet = {},
            onDisconnectSheet = {},
            onTriggerManualSync = {}
        )
    }
}
