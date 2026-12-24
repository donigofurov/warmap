package com.warmap.shared.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.warmap.shared.ui.theme.AppearanceMode
import com.warmap.shared.util.currentTime
import com.warmap.shared.util.dayOfYearCompat
import com.warmap.shared.util.daysInMonthCompat
import com.warmap.shared.util.minusDaysCompat
import com.warmap.shared.util.monthShortUpper
import com.warmap.shared.util.plusDaysCompat
import com.warmap.shared.util.todayDate
import kotlinx.datetime.LocalDate
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class WarMapSection(val title: String, val index: Int) {
    DASHBOARD("Dashboard", 0),
    MONTH("Month", 1),
    DAILY("Daily", 2);

    companion object {
        fun fromIndex(idx: Int): WarMapSection = entries.getOrElse(idx.coerceIn(0, 2)) { DASHBOARD }
    }
}

enum class StatsHorizon(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class AccountSubpage { NONE, STATISTICS, SETTINGS }

data class PriorityKey(val id: String, val name: String, val hex: Color) {
    val inkColor: Color get() = Color(0xFF141416)
    val borderColor: Color
        get() = Color(
            red = (hex.red * 0.72f).coerceIn(0f, 1f),
            green = (hex.green * 0.72f).coerceIn(0f, 1f),
            blue = (hex.blue * 0.72f).coerceIn(0f, 1f),
            alpha = 1f
        )
    val dailyBarBg: Color
        get() = Color(
            red = (0.07f + hex.red * 0.24f).coerceIn(0f, 1f),
            green = (0.07f + hex.green * 0.24f).coerceIn(0f, 1f),
            blue = (0.09f + hex.blue * 0.24f).coerceIn(0f, 1f),
            alpha = 1f
        )
}

data class MonthTaskItem(val text: String, val done: Boolean = false)
data class MonthObjectiveItem(val text: String, val keyId: String = "delivery", val done: Boolean = false)
data class DailySlotItem(val time: String, val text: String = "", val done: Boolean = false, val isNow: Boolean = false)
data class DailyPaperData(val slots: List<DailySlotItem>, val focusPercent: Int = 80, val outputPercent: Int = 84) {
    val meanPercent: Float get() = (focusPercent + outputPercent) / 2f
}
data class StatsPoint(val xTick: String, val label: String, val focus: Float, val output: Float, val targetDate: LocalDate?, val targetMonth: Int?) {
    val mean: Float get() = (focus + output) / 2f
}

val MomentumMantras = listOf(
    "Be intentional.",
    "Progress, not perfection.",
    "One thing at a time.",
    "Deep work over busy work.",
    "Embrace the challenge.",
    "Consistency is key.",
    "Make it happen.",
    "Show up for yourself today.",
    "Breathe. You've got this.",
    "Keep going.",
    "Command your day.",
    "Conquer the old self.",
    "Win the morning.",
    "Focus beats everything."
)

val SwatchPalette = listOf(
    Color(0xFF8B5CF6), Color(0xFFF97316), Color(0xFF14B8A6), Color(0xFFEC4899), Color(0xFF84CC16),
    Color(0xFF3B82F6), Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF06B6D4)
)

@Stable
class WarMapAppState(val today: LocalDate = todayDate()) {
    var appearanceMode by mutableStateOf(AppearanceMode.AUTO)
    var userName by mutableStateOf("Aziz Gofurov")
    var activeQuarter by mutableIntStateOf((today.monthNumber - 1) / 3)
    var activeDate by mutableStateOf(today)
    var spotlightKeyId by mutableStateOf<String?>(null)

    var accountDrawerOpen by mutableStateOf(false)
    var activeSubpage by mutableStateOf(AccountSubpage.NONE)
    var statsHorizon by mutableStateOf(StatsHorizon.WEEKLY)

    var connectedSheetTitle by mutableStateOf<String?>("War Map ${today.year}")
    var lastSyncStatus by mutableStateOf("App ⇄ Google Sheet 2-way live")
    var syncToastMessage by mutableStateOf<String?>(null)
    val recentSheetPushes = mutableStateListOf("✓ Imported Key legend + 12 Month tabs (JAN–DEC)")

    val priorityKeys = mutableStateListOf(
        PriorityKey("delivery", "Project Delivery", Color(0xFFD4A024)),
        PriorityKey("training", "Agency Training", Color(0xFF4E8A47)),
        PriorityKey("booking", "Appt Booking", Color(0xFF2E5E99)),
        PriorityKey("sourcing", "Lead Sourcing", Color(0xFF8B3E7E)),
        PriorityKey("aos", "AOS", Color(0xFF2B7E84)),
        PriorityKey("sales", "Sales Calls", Color(0xFFB93829)),
        PriorityKey("college", "College Duty", Color(0xFFC85A32))
    )

    val dayPriorities = mutableStateMapOf<LocalDate, String>()
    val monthTasks = mutableStateMapOf<LocalDate, List<MonthTaskItem>>()
    val monthObjectives = mutableStateMapOf<Int, List<MonthObjectiveItem>>()
    val dailyPapers = mutableStateMapOf<LocalDate, DailyPaperData>()

    init { seedInitialData() }

    fun monogram(): String {
        val parts = userName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "AG"
        }
    }

    fun currentMantra(): String = MomentumMantras[today.dayOfYearCompat() % MomentumMantras.size]
    fun toggleSpotlight(keyId: String?) { spotlightKeyId = if (spotlightKeyId == keyId) null else keyId }
    fun keyForDate(date: LocalDate): PriorityKey? = dayPriorities[date]?.let { id -> priorityKeys.firstOrNull { it.id == id } }

    fun recordSheetPush(summary: String) {
        if (connectedSheetTitle == null) return
        val now = currentTime()
        val ts = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"
        lastSyncStatus = "Last pushed to $connectedSheetTitle at $ts"
        recentSheetPushes.add(0, "✓ $ts · $summary")
        if (recentSheetPushes.size > 4) recentSheetPushes.removeAt(recentSheetPushes.lastIndex)
        syncToastMessage = "Sheet synced · $summary"
    }

    fun colorDays(dates: Set<LocalDate>, keyId: String?) {
        if (dates.isEmpty()) return
        dates.forEach { if (keyId == null) dayPriorities.remove(it) else dayPriorities[it] = keyId }
        val label = if (keyId == null) "Cleared" else priorityKeys.firstOrNull { it.id == keyId }?.name ?: keyId
        recordSheetPush("Dashboard: ${dates.size}d → $label")
    }

    fun addOrUpdatePriorityKey(editId: String?, name: String, color: Color): String {
        val clean = name.trim()
        if (clean.isEmpty()) return editId.orEmpty()
        return if (editId != null) {
            val idx = priorityKeys.indexOfFirst { it.id == editId }
            if (idx >= 0) {
                priorityKeys[idx] = PriorityKey(editId, clean, color)
                recordSheetPush("Updated Key '$clean'")
            }
            editId
        } else {
            val newId = "k_${priorityKeys.size}_${clean.hashCode()}"
            priorityKeys.add(PriorityKey(newId, clean, color))
            recordSheetPush("Added Key '$clean'")
            newId
        }
    }

    fun deletePriorityKey(keyId: String) {
        priorityKeys.removeAll { it.id == keyId }
        dayPriorities.filterValues { it == keyId }.keys.toList().forEach { dayPriorities.remove(it) }
        recordSheetPush("Removed Key from Dashboard")
    }

    fun getMonthTasksFor(date: LocalDate): List<MonthTaskItem> = monthTasks[date].orEmpty()

    fun addMonthTask(date: LocalDate, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        monthTasks[date] = getMonthTasksFor(date) + MonthTaskItem(clean, done = false)
        recordSheetPush("Added task on ${monthShortUpper(date.monthNumber)} ${date.dayOfMonth}")
    }

    fun toggleMonthTask(date: LocalDate, index: Int) {
        val cur = getMonthTasksFor(date).toMutableList()
        if (index !in cur.indices) return
        val toggled = !cur[index].done
        cur[index] = cur[index].copy(done = toggled)
        monthTasks[date] = cur
        recordSheetPush("${monthShortUpper(date.monthNumber)} ${date.dayOfMonth}: ${if (toggled) "Done" else "Open"}")
    }

    fun rollMonthTasks(from: LocalDate, indices: Set<Int>, target: LocalDate) {
        if (indices.isEmpty() || from == target) return
        val src = getMonthTasksFor(from)
        val moving = indices.sorted().mapNotNull { src.getOrNull(it)?.copy(done = false) }
        monthTasks[from] = src.filterIndexed { i, _ -> i !in indices }
        monthTasks[target] = getMonthTasksFor(target) + moving
        activeDate = target
        recordSheetPush("Rolled ${moving.size} task(s) → ${monthShortUpper(target.monthNumber)} ${target.dayOfMonth}")
    }

    fun getMonthObjectivesFor(month: Int): List<MonthObjectiveItem> =
        monthObjectives.getOrPut(month) { listOf(MonthObjectiveItem("Define campaign target", "sales", false)) }

    fun toggleMonthObjective(month: Int, index: Int) {
        val cur = getMonthObjectivesFor(month).toMutableList()
        if (index !in cur.indices) return
        val toggled = !cur[index].done
        cur[index] = cur[index].copy(done = toggled)
        monthObjectives[month] = cur
        recordSheetPush("Objective ${index + 1}: ${if (toggled) "Conquered" else "Reopened"}")
    }

    fun addMonthObjective(month: Int, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val cur = getMonthObjectivesFor(month)
        val cycle = listOf("sales", "booking", "delivery", "training")
        monthObjectives[month] = cur + MonthObjectiveItem(clean, cycle[cur.size % cycle.size], false)
        recordSheetPush("Added objective: $clean")
    }

    fun getPaperFor(date: LocalDate): DailyPaperData = dailyPapers.getOrPut(date) {
        val doy = date.dayOfYearCompat()
        val mIdx = date.monthNumber - 1
        val wave = sin(doy * 0.45) * 3.8 + cos(date.dayOfMonth * 0.8) * 1.8
        val f = (70 + mIdx * 1.15 + wave).roundToInt().coerceIn(60, 96)
        val o = (72 + mIdx * 1.18 + wave * 0.9 + 1.5).roundToInt().coerceIn(62, 97)
        DailyPaperData(slots = defaultEmptySlots(), focusPercent = f, outputPercent = o)
    }

    fun updateSlotText(date: LocalDate, slotIndex: Int, newText: String) {
        val p = getPaperFor(date)
        if (slotIndex !in p.slots.indices) return
        val updated = p.slots.toMutableList()
        updated[slotIndex] = updated[slotIndex].copy(text = newText)
        dailyPapers[date] = p.copy(slots = updated)
    }

    fun toggleSlotDone(date: LocalDate, slotIndex: Int) {
        val p = getPaperFor(date)
        if (slotIndex !in p.slots.indices) return
        val updated = p.slots.toMutableList()
        updated[slotIndex] = updated[slotIndex].copy(done = !updated[slotIndex].done)
        dailyPapers[date] = p.copy(slots = updated)
    }

    fun rollDailySlots(from: LocalDate, slotIndices: Set<Int>, target: LocalDate) {
        if (slotIndices.isEmpty() || from == target) return
        val srcPaper = getPaperFor(from)
        val dstSlots = getPaperFor(target).slots.toMutableList()
        val srcSlots = srcPaper.slots.toMutableList()
        slotIndices.sorted().forEach { idx ->
            val item = srcSlots.getOrNull(idx) ?: return@forEach
            if (item.text.isBlank()) return@forEach
            val destIdx = dstSlots.indexOfFirst { it.time == item.time && it.text.isBlank() }
                .takeIf { it >= 0 } ?: dstSlots.indexOfFirst { it.text.isBlank() }
            if (destIdx >= 0) dstSlots[destIdx] = dstSlots[destIdx].copy(text = item.text, done = false)
            srcSlots[idx] = item.copy(text = "", done = false)
        }
        dailyPapers[from] = srcPaper.copy(slots = srcSlots)
        dailyPapers[target] = getPaperFor(target).copy(slots = dstSlots)
        activeDate = target
    }

    fun updateRatings(date: LocalDate, focus: Int? = null, output: Int? = null) {
        val p = getPaperFor(date)
        dailyPapers[date] = p.copy(
            focusPercent = (focus ?: p.focusPercent).coerceIn(0, 100),
            outputPercent = (output ?: p.outputPercent).coerceIn(0, 100)
        )
    }

    fun buildStatsSeries(horizon: StatsHorizon): List<StatsPoint> {
        return when (horizon) {
            StatsHorizon.WEEKLY -> (-6..0).map { offset ->
                val dt = today.plusDaysCompat(offset)
                val p = getPaperFor(dt)
                StatsPoint("${dt.dayOfMonth}", "${monthShortUpper(dt.monthNumber)} ${dt.dayOfMonth}", p.focusPercent.toFloat(), p.outputPercent.toFloat(), dt, null)
            }
            StatsHorizon.MONTHLY -> (-27..0 step 2).map { offset ->
                val dt = today.plusDaysCompat(offset)
                val p = getPaperFor(dt)
                StatsPoint("${dt.dayOfMonth}", "${monthShortUpper(dt.monthNumber)} ${dt.dayOfMonth}", p.focusPercent.toFloat(), p.outputPercent.toFloat(), dt, null)
            }
            StatsHorizon.YEARLY -> (1..today.monthNumber).map { m ->
                val days = daysInMonthCompat(today.year, m)
                val limit = if (m == today.monthNumber) today.dayOfMonth else days
                var sumF = 0f; var sumO = 0f
                for (d in 1..limit) {
                    val p = getPaperFor(LocalDate(today.year, m, d))
                    sumF += p.focusPercent; sumO += p.outputPercent
                }
                val mon = monthShortUpper(m)
                StatsPoint(mon, "$mon ${today.year}", sumF / limit, sumO / limit, null, m)
            }
        }
    }

    private fun defaultEmptySlots(): List<DailySlotItem> {
        val out = mutableListOf<DailySlotItem>()
        for (h in 6..21) {
            val hh = h.toString().padStart(2, '0')
            out.add(DailySlotItem(time = "$hh:00"))
            out.add(DailySlotItem(time = "$hh:30"))
        }
        return out
    }

    private fun seedInitialData() {
        val curM = today.monthNumber
        val daysInCur = daysInMonthCompat(today.year, curM)
        for (d in 1..daysInCur) {
            dayPriorities[LocalDate(today.year, curM, d)] = when {
                d <= 6 -> "delivery"
                d <= 11 -> "sourcing"
                d <= 13 -> "training"
                d <= today.dayOfMonth + 1 -> "booking"
                d <= today.dayOfMonth + 5 -> "sales"
                d <= 27 -> "delivery"
                else -> "aos"
            }
        }

        monthTasks[today.minusDaysCompat(1)] = listOf(
            MonthTaskItem("AOS 1.5", done = true),
            MonthTaskItem("Send 40 personalized Looms", done = true),
            MonthTaskItem("Book 3 discovery calls", done = true)
        )
        monthTasks[today] = listOf(
            MonthTaskItem("AOS 1.5", done = true),
            MonthTaskItem("40 outbound DMs + Looms", done = true),
            MonthTaskItem("Follow up Loom viewers", done = false),
            MonthTaskItem("Confirm sales calendar", done = false)
        )
        monthTasks[today.plusDaysCompat(1)] = listOf(
            MonthTaskItem("AOS 1.5", done = false),
            MonthTaskItem("Prep discovery dossiers", done = false)
        )

        monthObjectives[curM] = listOf(
            MonthObjectiveItem("Close 3 new retainers before month-end", "sales", false),
            MonthObjectiveItem("Book 15+ qualified calls during sprint", "booking", false),
            MonthObjectiveItem("Keep daily Mean Focus/Output ≥ 85%", "delivery", false)
        )

        seedPaper(today, 87, 85, mapOf(
            "06:30" to ("AOS 1.5 morning review" to true),
            "08:00" to ("40 outbound DMs + Looms" to true),
            "15:30" to ("Follow up Loom viewers" to false),
            "16:30" to ("Confirm sales calendar" to false)
        ), nowTime = "15:30")
    }

    private fun seedPaper(date: LocalDate, focus: Int, output: Int, entries: Map<String, Pair<String, Boolean>>, nowTime: String? = null) {
        val slots = defaultEmptySlots().map { slot ->
            val hit = entries[slot.time]
            if (hit != null) slot.copy(text = hit.first, done = hit.second, isNow = slot.time == nowTime)
            else slot.copy(isNow = slot.time == nowTime)
        }
        dailyPapers[date] = DailyPaperData(slots = slots, focusPercent = focus, outputPercent = output)
    }
}

@Composable
fun rememberWarMapAppState(today: LocalDate = todayDate()): WarMapAppState = remember(today) { WarMapAppState(today) }
