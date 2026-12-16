package com.warmap.app.sync

import androidx.compose.ui.graphics.Color
import com.warmap.app.model.MonthTaskItem
import com.warmap.app.model.PriorityKey
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Pure Deterministic On-Device Kotlin Google Sheets War Map Sync Engine.
 * - Uses ZERO LLM tokens ($0.00)
 * - Uses ZERO Python/intermediate backend servers ($0/month)
 * - Communicates directly between the user's Android device and Google Sheets REST API v4
 *   (`https://sheets.googleapis.com/v4/spreadsheets/{spreadsheetId}`).
 */
object GoogleSheetsWarMapSync {

    private val SHEET_URL_REGEX = Regex("/spreadsheets/d/([a-zA-Z0-9-_]+)")

    fun extractSpreadsheetId(urlOrId: String): String? {
        val trimmed = urlOrId.trim()
        val match = SHEET_URL_REGEX.find(trimmed)
        if (match != null) return match.groupValues[1]
        return trimmed.takeIf { it.length > 20 && !it.contains("/") }
    }

    /**
     * Builds the exact Google Sheets API v4 `spreadsheets.batchUpdate` JSON payload
     * to toggle horizontal strikethrough on a Monthly War Map task cell (`JAN`..`DEC`).
     */
    fun buildMonthTaskStrikethroughPayload(
        sheetGid: Int,
        rowIndex: Int,
        colIndex: Int,
        text: String,
        done: Boolean
    ): JSONObject {
        val cellData = JSONObject()
            .put("userEnteredValue", JSONObject().put("stringValue", text))
            .put(
                "userEnteredFormat",
                JSONObject().put(
                    "textFormat",
                    JSONObject().put("strikethrough", done)
                )
            )

        val updateCells = JSONObject()
            .put(
                "range",
                JSONObject()
                    .put("sheetId", sheetGid)
                    .put("startRowIndex", rowIndex)
                    .put("endRowIndex", rowIndex + 1)
                    .put("startColumnIndex", colIndex)
                    .put("endColumnIndex", colIndex + 1)
            )
            .put(
                "rows",
                JSONArray().put(
                    JSONObject().put("values", JSONArray().put(cellData))
                )
            )
            .put("fields", "userEnteredValue,userEnteredFormat.textFormat.strikethrough")

        return JSONObject().put(
            "requests",
            JSONArray().put(JSONObject().put("updateCells", updateCells))
        )
    }

    /**
     * Builds the exact Google Sheets API v4 `spreadsheets.batchUpdate` JSON payload
     * to paint 1 single solid priority background color onto a Dashboard day cell.
     */
    fun buildDashboardDayColorPayload(
        dashboardGid: Int,
        rowIndex: Int,
        colIndex: Int,
        color: Color
    ): JSONObject {
        val rgb = JSONObject()
            .put("red", color.red.toDouble())
            .put("green", color.green.toDouble())
            .put("blue", color.blue.toDouble())

        val repeatCell = JSONObject()
            .put(
                "range",
                JSONObject()
                    .put("sheetId", dashboardGid)
                    .put("startRowIndex", rowIndex)
                    .put("endRowIndex", rowIndex + 1)
                    .put("startColumnIndex", colIndex)
                    .put("endColumnIndex", colIndex + 1)
            )
            .put(
                "cell",
                JSONObject().put(
                    "userEnteredFormat",
                    JSONObject().put("backgroundColor", rgb)
                )
            )
            .put("fields", "userEnteredFormat.backgroundColor")

        return JSONObject().put(
            "requests",
            JSONArray().put(JSONObject().put("repeatCell", repeatCell))
        )
    }

    data class ParsedWarMapSheet(
        val title: String,
        val keys: List<PriorityKey>,
        val dayPriorities: Map<LocalDate, String>,
        val monthTasks: Map<LocalDate, List<MonthTaskItem>>
    )
}
