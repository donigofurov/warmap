package com.warmap.shared.sync

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val RAILWAY_BASE_URL = "https://warmap-web-production.up.railway.app"
const val DEFAULT_SHEET_ID = "1bgS-lLmbpe9rVQZx3sL0jBaY3VcRAXehc0KRwtfEYKo"

@Serializable
data class SheetKeyDto(
    val kid: String = "",
    val name: String = "",
    val hex: String = "#8b5cf6"
)

@Serializable
data class ColoredDayDto(
    val m: Int = 0,
    val day: Int = 1,
    val hex: String = "#ffffff"
)

@Serializable
data class SheetReadResponse(
    val ok: Boolean = false,
    val error: String? = null,
    val sheetTitle: String = "War Map 2027",
    val keys: List<SheetKeyDto> = emptyList(),
    val coloredDays: List<ColoredDayDto> = emptyList(),
    val months: List<List<List<String>>> = emptyList(),
    val monthsDone: List<List<List<Boolean>>> = emptyList()
)

@Serializable
data class DayCoordDto(val m: Int, val day: Int)

@Serializable
data class SheetWriteRequest(
    val sheetId: String,
    val action: String,
    val month: Int? = null,
    val monthShort: String? = null,
    val day: Int? = null,
    val text: String? = null,
    val done: Boolean? = null,
    val days: List<DayCoordDto>? = null,
    val hex: String? = null,
    val name: String? = null,
    val oldName: String? = null
)

@Serializable
data class SheetWriteResponse(
    val ok: Boolean = false,
    val error: String? = null
)

class WarMapSyncClient(
    private val baseUrl: String = RAILWAY_BASE_URL
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
    }

    private val http = HttpClient {
        install(ContentNegotiation) {
            json(this@WarMapSyncClient.json)
        }
    }

    suspend fun readSheet(sheetId: String, bearerToken: String): Result<SheetReadResponse> = runCatching {
        val res = http.get("$baseUrl/api/sheet/read") {
            parameter("sheetId", sheetId)
            header(HttpHeaders.Authorization, "Bearer $bearerToken")
        }
        val body = res.body<SheetReadResponse>()
        if (!res.status.isSuccess() || !body.ok) {
            error(body.error ?: "HTTP ${res.status.value}")
        }
        body
    }

    suspend fun writeSheet(bearerToken: String, request: SheetWriteRequest): Result<SheetWriteResponse> = runCatching {
        val res = http.post("$baseUrl/api/sheet/write") {
            header(HttpHeaders.Authorization, "Bearer $bearerToken")
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        val body = res.body<SheetWriteResponse>()
        if (!res.status.isSuccess() || !body.ok) {
            error(body.error ?: "HTTP ${res.status.value}")
        }
        body
    }

    fun mobileAuthUrl(): String = "$baseUrl/api/auth/google?mobile=1"

    companion object {
        private val SheetIdRegex = Regex("/spreadsheets/d/([a-zA-Z0-9-_]+)")
        fun extractSheetId(urlOrId: String): String? {
            val trimmed = urlOrId.trim()
            if (trimmed.isEmpty()) return null
            val match = SheetIdRegex.find(trimmed)
            if (match != null) return match.groupValues[1]
            return if (trimmed.length >= 20 && trimmed.all { it.isLetterOrDigit() || it == '-' || it == '_' }) trimmed else null
        }
    }
}
