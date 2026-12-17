/**
 * ReceiptScanRepositoryImpl
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.data.repository

import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.feature.scan.domain.model.ScanException
import com.billsplitter.app.feature.scan.domain.model.ScanQuota
import com.billsplitter.app.feature.scan.domain.model.ScanResult
import com.billsplitter.app.feature.scan.domain.model.ScannedItem
import com.billsplitter.app.feature.scan.domain.repository.ReceiptScanRepository
import com.billsplitter.app.feature.scan.domain.repository.ScanQuotaRepository
import kotlin.io.encoding.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Scans through the backend (Edge Function `scan-receipt`): the AI key and the daily limit live on the server.
 * The image is sent once, never stored or logged on the device or the server.
 */
class ReceiptScanRepositoryImpl(
    private val client: SupabaseClient,
    private val quotaRepository: ScanQuotaRepository,
    private val deviceId: com.billsplitter.app.core.platform.DeviceId,
) : ReceiptScanRepository {

    override suspend fun scan(jpeg: ByteArray): Result<ScanResult> = try {
        val response = client.callFunction("scan-receipt", buildJsonObject { put("image_base64", Base64.encode(jpeg)); put("device_id", deviceId.value) })
        val used = response["used"]?.jsonPrimitive?.intOrNull
        val limit = response["limit"]?.jsonPrimitive?.intOrNull
        if (used != null && limit != null) quotaRepository.update(ScanQuota(used, limit))
        Result.success(parseScanJson(response["text"]?.jsonPrimitive?.contentOrNull.orEmpty()))
    } catch (e: CancellationException) {
        throw e
    } catch (e: ScanException) {
        Result.failure(e)
    } catch (e: BackendException) {
        if (e.code == "daily_limit_reached") {
            val limit = e.body?.get("limit")?.jsonPrimitive?.intOrNull ?: 5
            quotaRepository.update(ScanQuota(used = limit, limit = limit))
        }
        Result.failure(ScanException(e.toUserMessage()))
    } catch (e: Exception) {
        Result.failure(ScanException(e.toUserMessage()))
    }
}

private val fence = Regex("```json|```")
private val braces = Regex("\\{[\\s\\S]*\\}")

/** Same tolerant extraction as the PWA: strip code fences, grab the first {...} block. */
internal fun parseScanJson(raw: String): ScanResult {
    val clean = raw.trim().replace(fence, "").trim()
    val match = braces.find(clean)?.value ?: throw ScanException(tr("الـ AI مردش JSON صح", "The AI didn't reply with valid JSON"))
    val obj = try {
        Json.parseToJsonElement(match).jsonObject
    } catch (e: Exception) {
        throw ScanException(tr("الـ AI مردش JSON صح", "The AI didn't reply with valid JSON"))
    }
    val items = obj["items"]?.let { runCatching { it.jsonArray }.getOrNull() }.orEmpty().mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        val price = o["price"]?.num() ?: 0.0
        ScannedItem(
            name = o["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: tr("صنف", "Item"),
            price = price,
            qty = consistentQty((o["qty"]?.num()?.toInt() ?: 1).coerceIn(1, 99), o["unitPrice"]?.num(), price),
        )
    }
    return ScanResult(
        items = items,
        currency = obj["currency"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
        serviceRate = obj["serviceRate"]?.num(),
        vatRate = obj["vatRate"]?.num(),
        delivery = obj["delivery"]?.num(),
        discount = obj["discount"]?.num(),
        discountPercent = obj["discountPercent"]?.flag() ?: false,
        tip = obj["tip"]?.num(),
        tipPercent = obj["tipPercent"]?.flag() ?: false,
        deposit = obj["deposit"]?.num(),
        merchant = obj["merchant"]?.jsonPrimitive?.contentOrNull?.trim()?.take(40)?.takeIf { it.isNotBlank() },
    )
}

private fun kotlinx.serialization.json.JsonElement.flag(): Boolean? {
    val p = this as? JsonPrimitive ?: return null
    return p.contentOrNull?.trim()?.lowercase()?.let { it == "true" || it == "1" || it == "yes" }
}

private fun kotlinx.serialization.json.JsonElement.num(): Double? {
    val p = this as? JsonPrimitive ?: return null
    return p.doubleOrNull ?: p.contentOrNull?.trim()?.toDoubleOrNull()
}

/**
 * Guards against the AI reading a quantity from the wrong row: when it also gave a unit price and
 * unit × qty doesn't match the line total, trust the prices (qty = total ÷ unit when that is a whole number, else 1).
 */
internal fun consistentQty(qty: Int, unitPrice: Double?, total: Double): Int {
    if (unitPrice == null || unitPrice <= 0.0 || total <= 0.0) return qty
    if (kotlin.math.abs(unitPrice * qty - total) <= 0.01 * total + 0.01) return qty
    val derived = total / unitPrice
    val rounded = kotlin.math.round(derived)
    return if (rounded >= 1 && kotlin.math.abs(derived - rounded) < 0.01) rounded.toInt().coerceIn(1, 99) else 1
}
