package com.warmap.app.model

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
import com.warmap.app.ui.theme.AppearanceMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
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

enum class AccountSubpage {
    NONE,
    STATISTICS,
    SETTINGS
}

data class PriorityKey(
    val id: String,
    val name: String,
    val hex: Color
) {
    val inkColor: Color
        get() = Color(0xFF141416)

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

data class MonthTaskItem(
    val text: String,
    val done: Boolean = false
)

data class MonthObjectiveItem(
    val text: String,
    val keyId: String = "delivery",
    val done: Boolean = false
)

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

data class DailySlotItem(
    val time: String,
    val text: String = "",
    val done: Boolean = false,
    val isNow: Boolean = false
)

data class DailyPaperData(
    val slots: List<DailySlotItem>,
    val focusPercent: Int = 80,
    val outputPercent: Int = 84
) {
    val meanPercent: Float
        get() = (focusPercent + outputPercent) / 2f
}

data class StatsPoint(
    val xTick: String,
    val label: String,
    val focus: Float,
    val output: Float,
    val targetDate: LocalDate?,
    val targetMonth: Int?
) {
    val mean: Float get() = (focus + output) / 2f
}

val SwatchPalette = listOf(
    Color(0xFF8B5CF6),
    Color(0xFFF97316),
    Color(0xFF14B8A6),
    Color(0xFFEC4899),
    Color(0xFF84CC16),
    Color(0xFF3B82F6),
    Color(0xFFEF4444),
    Color(0xFFFACC15),
    Color(0xFF22C55E),
    Color(0xFF06B6D4)
)

@Stable
class WarMapAppState(
    val today: LocalDate = LocalDate.now()
) {
    var appearanceMode by mutableStateOf(AppearanceMode.AUTO)
    var userName by mutableStateOf("Aziz Gofurov")

    var activeQuarter by mutableIntStateOf((today.monthValue - 1) / 3)
    var activeDate by mutableStateOf(today)
    var spotlightKeyId by mutableStateOf<String?>(null)

    // Left panel & subpages
    var accountDrawerOpen by mutableStateOf(false)
    var activeSubpage by mutableStateOf(AccountSubpage.NONE)
    var statsHorizon by mutableStateOf(StatsHorizon.WEEKLY)

    // Google Sheets 2-way deterministic Kotlin sync state (0 LLM tokens, 0 backend servers)
    var connectedSheetTitle by mutableStateOf<String?>("War Map ${today.year}")
    var lastSyncStatus by mutableStateOf("App ⇄ Google Sheet 2-way live")
    var syncToastMessage by mutableStateOf<String?>(null)
    val recentSheetPushes = mutableStateListOf(
        "✓ Imported Key legend + 12 Month tabs (JAN–DEC)"
    )

    // Priority Keys (Roman Pigment Colors — 1 Day = 1 Priority Color on Dashboard)
    val priorityKeys = mutableStateListOf(
        PriorityKey("delivery", "Project Delivery", Color(0xFFD4A024)),
        PriorityKey("training", "Agency Training", Color(0xFF4E8A47)),
        PriorityKey("booking", "Appt Booking", Color(0xFF2E5E99)),
        PriorityKey("sourcing", "Lead Sourcing", Color(0xFF8B3E7E)),
        PriorityKey("aos", "AOS", Color(0xFF2B7E84)),
        PriorityKey("sales", "Sales Calls", Color(0xFFB93829)),
        PriorityKey("college", "College Duty", Color(0xFFC85A32))
    )

    // Keyed by LocalDate
    val dayPriorities = mutableStateMapOf<LocalDate, String>()
    val monthTasks = mutableStateMapOf<LocalDate, List<MonthTaskItem>>()
    val monthObjectives = mutableStateMapOf<Int, List<MonthObjectiveItem>>()
    val dailyPapers = mutableStateMapOf<LocalDate, DailyPaperData>()

    init {
        seedInitialData()
    }

    fun firstName(): String {
        val first = userName.trim().split(Regex("\\s+")).firstOrNull().orEmpty().ifBlank { "Aziz" }
        return first.replaceFirstChar { it.uppercase() }
    }

    fun monogram(): String {
        val parts = userName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "AG"
        }
    }

    fun greetingPrefix(now: LocalTime = LocalTime.now()): String = when {
        now.hour < 12 -> "Good morning"
        now.hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }

    fun currentMantra(): String = MomentumMantras[today.dayOfYear % MomentumMantras.size]

    fun toggleSpotlight(keyId: String?) {
        spotlightKeyId = if (spotlightKeyId == keyId) null else keyId
    }

    fun keyForDate(date: LocalDate): PriorityKey? {
        val id = dayPriorities[date] ?: return null
        return priorityKeys.firstOrNull { it.id == id }
    }

    fun recordSheetPush(summary: String) {
        if (connectedSheetTitle == null) return
        val now = LocalTime.now()
        val ts = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"
        lastSyncStatus = "Last pushed to $connectedSheetTitle at $ts"
        recentSheetPushes.add(0, "✓ $ts · $summary")
        if (recentSheetPushes.size > 4) recentSheetPushes.removeAt(recentSheetPushes.lastIndex)
        syncToastMessage = "Sheet synced · $summary"
    }

    fun colorDays(dates: Set<LocalDate>, keyId: String?) {
        if (dates.isEmpty()) return
        dates.forEach { dt ->
            if (keyId == null) dayPriorities.remove(dt)
            else dayPriorities[dt] = keyId
        }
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
            val newId = "k_${System.currentTimeMillis()}"
            priorityKeys.add(PriorityKey(newId, clean, color))
            recordSheetPush("Added Key '$clean' to Sheet")
            newId
        }
    }

    fun deletePriorityKey(keyId: String) {
        priorityKeys.removeAll { it.id == keyId }
        val toClear = dayPriorities.filterValues { it == keyId }.keys.toList()
        toClear.forEach { dayPriorities.remove(it) }
        recordSheetPush("Removed Key from Dashboard")
    }

    fun getMonthTasksFor(date: LocalDate): List<MonthTaskItem> = monthTasks[date].orEmpty()

    fun addMonthTask(date: LocalDate, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        monthTasks[date] = getMonthTasksFor(date) + MonthTaskItem(clean, done = false)
        recordSheetPush("Added task on ${date.month.name.take(3)} ${date.dayOfMonth}")
    }

    fun toggleMonthTask(date: LocalDate, index: Int) {
        val cur = getMonthTasksFor(date).toMutableList()
        if (index !in cur.indices) return
        val toggled = !cur[index].done
        cur[index] = cur[index].copy(done = toggled)
        monthTasks[date] = cur
        recordSheetPush("${date.month.name.take(3)} ${date.dayOfMonth}: ${if (toggled) "Strikethrough" else "Unchecked"}")
    }

    fun rollMonthTasks(from: LocalDate, indices: Set<Int>, target: LocalDate) {
        if (indices.isEmpty() || from == target) return
        val src = getMonthTasksFor(from)
        val moving = indices.sorted().mapNotNull { src.getOrNull(it)?.copy(done = false) }
        monthTasks[from] = src.filterIndexed { i, _ -> i !in indices }
        monthTasks[target] = getMonthTasksFor(target) + moving
        activeDate = target
        recordSheetPush("Rolled ${moving.size} task(s) → ${target.month.name.take(3)} ${target.dayOfMonth}")
    }

    fun getMonthObjectivesFor(month: Int): List<MonthObjectiveItem> {
        return monthObjectives.getOrPut(month) {
            listOf(MonthObjectiveItem("Define campaign target", "sales", false))
        }
    }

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

    fun getPaperFor(date: LocalDate): DailyPaperData {
        return dailyPapers.getOrPut(date) {
            val doy = date.dayOfYear
            val mIdx = date.monthValue - 1
            val wave = sin(doy * 0.45) * 3.8 + cos(date.dayOfMonth * 0.8) * 1.8
            val f = (70 + mIdx * 1.15 + wave).roundToInt().coerceIn(60, 96)
            val o = (72 + mIdx * 1.18 + wave * 0.9 + 1.5).roundToInt().coerceIn(62, 97)
            DailyPaperData(slots = defaultEmptySlots(), focusPercent = f, outputPercent = o)
        }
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
            val sameTimeEmpty = dstSlots.indexOfFirst { it.time == item.time && it.text.isBlank() }
            val fallbackEmpty = dstSlots.indexOfFirst { it.text.isBlank() }
            val destIdx = if (sameTimeEmpty >= 0) sameTimeEmpty else fallbackEmpty
            if (destIdx >= 0) {
                dstSlots[destIdx] = dstSlots[destIdx].copy(text = item.text, done = false)
            }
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
            StatsHorizon.WEEKLY -> (-6..0).map { off ->
                val dt = today.plusDays(off.toLong())
                val p = getPaperFor(dt)
                val dowChar = dt.dayOfWeek.name.first()
                StatsPoint(
                    xTick = "$dowChar${dt.dayOfMonth}",
                    label = "${dt.month.name.take(3)} ${dt.dayOfMonth}${if (dt == today) " ★" else ""}",
                    focus = p.focusPercent.toFloat(),
                    output = p.outputPercent.toFloat(),
                    targetDate = dt,
                    targetMonth = null
                )
            }

            StatsHorizon.MONTHLY -> (-29..0).mapIndexed { idx, off ->
                val dt = today.plusDays(off.toLong())
                val p = getPaperFor(dt)
                StatsPoint(
                    xTick = if (idx % 6 == 0 || off == 0) "${dt.month.name.first()}${dt.dayOfMonth}" else "",
                    label = "${dt.month.name.take(3)} ${dt.dayOfMonth}${if (dt == today) " ★" else ""}",
                    focus = p.focusPercent.toFloat(),
                    output = p.outputPercent.toFloat(),
                    targetDate = dt,
                    targetMonth = null
                )
            }

            StatsHorizon.YEARLY -> (1..12).map { m ->
                val ym = YearMonth.of(today.year, m)
                val maxDay = if (m == today.monthValue) today.dayOfMonth else ym.lengthOfMonth()
                var sf = 0f
                var so = 0f
                for (d in 1..maxDay) {
                    val p = getPaperFor(LocalDate.of(today.year, m, d))
                    sf += p.focusPercent
                    so += p.outputPercent
                }
                StatsPoint(
                    xTick = ym.month.name.first().toString(),
                    label = "${ym.month.name.take(3)} ${today.year}",
                    focus = sf / maxDay,
                    output = so / maxDay,
                    targetDate = null,
                    targetMonth = m
                )
            }
        }
    }

    fun sevenDayMean(): Float {
        val pts = buildStatsSeries(StatsHorizon.WEEKLY)
        return pts.map { it.mean }.average().toFloat()
    }

    private fun defaultEmptySlots(): List<DailySlotItem> {
        val out = mutableListOf<DailySlotItem>()
        for (h in 6..21) {
            val hh = h.toString().padStart(2, '0')
            out.add(DailySlotItem("$hh:00"))
            out.add(DailySlotItem("$hh:30"))
        }
        return out
    }

    private fun seedInitialData() {
        val yr = today.year
        // Seed Q1, Q4 & Current Month Dashboard priority blocks
        for (d in 1..24) dayPriorities[LocalDate.of(yr, 1, d)] = "college"
        for (d in 26..31) dayPriorities[LocalDate.of(yr, 1, d)] = "delivery"
        for (d in 1..12) dayPriorities[LocalDate.of(yr, 10, d)] = "delivery"
        for (d in 13..22) dayPriorities[LocalDate.of(yr, 10, d)] = "booking"
        for (d in 1..10) dayPriorities[LocalDate.of(yr, 11, d)] = "booking"
        for (d in 11..20) dayPriorities[LocalDate.of(yr, 11, d)] = "sales"
        for (d in 21..30) dayPriorities[LocalDate.of(yr, 11, d)] = "delivery"

        val curYm = YearMonth.of(yr, today.monthValue)
        for (d in 1..curYm.lengthOfMonth()) {
            val dt = LocalDate.of(yr, today.monthValue, d)
            dayPriorities[dt] = when {
                d <= 6 -> "delivery"
                d <= 11 -> "sourcing"
                d in (today.dayOfMonth - 3)..(today.dayOfMonth - 2) -> "training"
                d in (today.dayOfMonth - 1)..(today.dayOfMonth + 1) -> "booking"
                d in (today.dayOfMonth + 2)..(today.dayOfMonth + 5) -> "sales"
                d <= 27 -> "delivery"
                else -> "aos"
            }
        }

        // Seed Month tasks around Today (days before, Today, and days after)
        monthTasks[today.minusDays(3)] = listOf(
            MonthTaskItem("Scrape 150 founder leads", done = true),
            MonthTaskItem("Verify founder emails", done = true),
            MonthTaskItem("AOS 1.5", done = true)
        )
        monthTasks[today.minusDays(2)] = listOf(
            MonthTaskItem("Imperium DM objection module", done = true),
            MonthTaskItem("Audit cold outreach scripts", done = true),
            MonthTaskItem("AOS 1.5", done = true)
        )
        monthTasks[today.minusDays(1)] = listOf(
            MonthTaskItem("AOS 1.5", done = true),
            MonthTaskItem("Send 40 personalized Looms", done = true),
            MonthTaskItem("Follow up warm Q4 leads", done = true),
            MonthTaskItem("Book 3 discovery calls", done = true)
        )
        monthTasks[today] = listOf(
            MonthTaskItem("AOS 1.5", done = true),
            MonthTaskItem("40 outbound DMs + Looms", done = true),
            MonthTaskItem("Follow up Loom viewers", done = false),
            MonthTaskItem("Confirm sales calendar", done = false)
        )
        monthTasks[today.plusDays(1)] = listOf(
            MonthTaskItem("AOS 1.5", done = false),
            MonthTaskItem("Follow-up wave #2 (Loom views)", done = false),
            MonthTaskItem("Prep discovery call dossiers", done = false)
        )
        monthTasks[today.plusDays(2)] = listOf(
            MonthTaskItem("Run 4 Q4 sales calls", done = false),
            MonthTaskItem("Send proposals & Stripe links", done = false),
            MonthTaskItem("AOS 1.5", done = false)
        )

        monthObjectives[today.monthValue] = listOf(
            MonthObjectiveItem("Close 3 new retainers before month-end", "sales", false),
            MonthObjectiveItem("Book 15+ qualified calls during current sprint", "booking", false),
            MonthObjectiveItem("Keep daily Mean Focus/Output ≥ 85%", "delivery", false)
        )

        // Seed Daily 30-Minute Increment Papers around Today
        seedPaper(
            today.minusDays(2), 85, 88,
            mapOf(
                "06:30" to ("AOS 1.5 morning review" to true),
                "09:00" to ("Imperium DM objection module (part 1)" to true),
                "09:30" to ("Imperium DM objection module (part 2)" to true),
                "11:00" to ("Rewrite 3 cold outreach hooks" to true),
                "20:30" to ("Night-before prep: Plan tomorrow in 30m" to true)
            )
        )
        seedPaper(
            today.minusDays(1), 86, 88,
            mapOf(
                "06:30" to ("AOS 1.5 morning & visualization" to true),
                "08:00" to ("Record & send Looms #1–20" to true),
                "09:30" to ("Record & send Looms #21–40" to true),
                "14:00" to ("Follow up warm leads" to true),
                "16:00" to ("DM Loom viewers → Book 3 calls" to true)
            )
        )
        seedPaper(
            today, 87, 85,
            mapOf(
                "06:30" to ("AOS 1.5 morning review" to true),
                "07:00" to ("Training & breakfast" to true),
                "08:00" to ("40 outbound DMs + Looms (block 1)" to true),
                "08:30" to ("40 outbound DMs + Looms (block 2)" to true),
                "09:30" to ("40 outbound DMs + Looms (block 3)" to true),
                "14:00" to ("Follow up Loom viewers (batch 1)" to true),
                "15:30" to ("Follow up Loom viewers (batch 2)" to false),
                "16:30" to ("Confirm sales calendar & reminders" to false),
                "20:30" to ("Night-before prep: Break tomorrow into 30m" to false)
            ),
            nowTime = "15:30"
        )
        seedPaper(
            today.plusDays(1), 82, 84,
            mapOf(
                "06:30" to ("AOS 1.5 morning review" to false),
                "08:30" to ("Follow-up wave #2 (Loom views)" to false),
                "14:00" to ("Prep discovery call dossiers" to false)
            ),
            nowTime = "08:30"
        )
        seedPaper(
            today.plusDays(2), 84, 86,
            mapOf(
                "06:30" to ("AOS 1.5 & sales script rehearsal" to false),
                "10:00" to ("Discovery Call #1" to false),
                "14:00" to ("Discovery Call #2" to false),
                "17:00" to ("Send proposals & Stripe links" to false)
            ),
            nowTime = "10:00"
        )
    }

    private fun seedPaper(
        date: LocalDate,
        focus: Int,
        output: Int,
        entries: Map<String, Pair<String, Boolean>>,
        nowTime: String? = null
    ) {
        val slots = defaultEmptySlots().map { slot ->
            val hit = entries[slot.time]
            if (hit != null) {
                slot.copy(text = hit.first, done = hit.second, isNow = slot.time == nowTime)
            } else {
                slot.copy(isNow = slot.time == nowTime)
            }
        }
        dailyPapers[date] = DailyPaperData(slots = slots, focusPercent = focus, outputPercent = output)
    }
}

@Composable
fun rememberWarMapAppState(today: LocalDate = LocalDate.now()): WarMapAppState {
    return remember(today) { WarMapAppState(today) }
}
