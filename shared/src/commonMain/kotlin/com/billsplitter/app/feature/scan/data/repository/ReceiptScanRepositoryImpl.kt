package com.billsplitter.app.feature.scan.data.repository

import com.billsplitter.app.feature.scan.data.source.ReceiptScanDataSource
import com.billsplitter.app.feature.scan.domain.model.ScanException
import com.billsplitter.app.feature.scan.domain.model.ScanResult
import com.billsplitter.app.feature.scan.domain.model.ScannedItem
import com.billsplitter.app.feature.scan.domain.repository.ReceiptScanRepository
import com.billsplitter.app.feature.settings.domain.model.AiProvider
import com.billsplitter.app.feature.settings.domain.repository.SettingsRepository
import kotlin.io.encoding.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ReceiptScanRepositoryImpl(
    private val settingsRepository: SettingsRepository,
    private val gemini: ReceiptScanDataSource,
    private val openAi: ReceiptScanDataSource,
) : ReceiptScanRepository {

    override suspend fun scan(jpeg: ByteArray): Result<ScanResult> = try {
        val settings = settingsRepository.settings.value
        if (!settings.hasKey) throw ScanException("ضيف الـ API key من الإعدادات الأول")
        val source = if (settings.provider == AiProvider.Gemini) gemini else openAi
        val raw = source.extract(Base64.encode(jpeg), settings.activeKey, settings.activeModel)
        Result.success(parseScanJson(raw))
    } catch (e: CancellationException) {
        throw e
    } catch (e: ScanException) {
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(ScanException(e.message ?: "unknown error"))
    }
}

private val fence = Regex("```json|```")
private val braces = Regex("\\{[\\s\\S]*\\}")

/** Same tolerant extraction as the PWA: strip code fences, grab the first {...} block. */
internal fun parseScanJson(raw: String): ScanResult {
    val clean = raw.trim().replace(fence, "").trim()
    val match = braces.find(clean)?.value ?: throw ScanException("الـ AI مردش JSON صح")
    val obj = try {
        Json.parseToJsonElement(match).jsonObject
    } catch (e: Exception) {
        throw ScanException("الـ AI مردش JSON صح")
    }
    val items = obj["items"]?.let { runCatching { it.jsonArray }.getOrNull() }.orEmpty().mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        ScannedItem(
            name = o["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "صنف",
            price = o["price"]?.num() ?: 0.0,
        )
    }
    return ScanResult(
        items = items,
        currency = obj["currency"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
        serviceRate = obj["serviceRate"]?.num(),
        vatRate = obj["vatRate"]?.num(),
    )
}

private fun kotlinx.serialization.json.JsonElement.num(): Double? {
    val p = this as? JsonPrimitive ?: return null
    return p.doubleOrNull ?: p.contentOrNull?.trim()?.toDoubleOrNull()
}
