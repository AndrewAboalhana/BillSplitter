/**
 * MemoriesRepositoryImpl
 *
 * Saved receipts ("memories", Pro, max 200) via RPCs; locked rows have no content.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptFont
import com.billsplitter.app.feature.receipt.domain.model.ReceiptLine
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMemory
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMotion
import com.billsplitter.app.feature.receipt.domain.model.ReceiptPaper
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStamp
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.feature.receipt.domain.model.ReceiptThemes
import com.billsplitter.app.feature.receipt.domain.repository.MemoriesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class MemoriesRepositoryImpl(private val client: SupabaseClient) : MemoriesRepository {
    override suspend fun list(): Result<List<ReceiptMemory>> = call {
        val rows = client.rpc("list_receipt_memories") as? JsonArray ?: JsonArray(emptyList())
        rows.mapNotNull { el -> (el as? JsonObject)?.let(::toMemory) }
    }

    override suspend fun save(title: String, theme: ReceiptTheme, style: ReceiptStyle, data: ReceiptData, caption: String): Result<String> = call {
        val res = client.rpc("save_receipt_memory", buildJsonObject {
            put("p_title", title)
            put("p_theme", theme.id)
            put("p_style", styleJson(style, theme))
            put("p_data", dataJson(data))
            put("p_caption", caption)
        })
        // RPC returns the new uuid (as a JSON string); used to keep the device-only photo next to it.
        res.toString().trim('"')
    }

    override suspend fun delete(id: String): Result<Unit> = call { client.rpc("delete_receipt_memory", buildJsonObject { put("p_id", id) }); Unit }

    private inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun styleJson(s: ReceiptStyle, theme: ReceiptTheme) = buildJsonObject {
        put("stamp_text", s.stampText)
        // A user-made theme is not in the app catalog, so its colors travel with the memory.
        if (theme.custom) put("custom_theme", buildJsonObject {
            put("name", theme.label); put("paper", theme.paper); put("ink", theme.ink); put("accent", theme.accent)
            put("emojis", theme.emojis.joinToString(" ")); put("stamp", theme.stampLabel)
        })
        put("font", s.font.id); put("background", s.background.id); put("paper", s.paper.id)
        put("stamp", s.stamp.id); put("motion", s.motion.id); put("watermark", s.watermark)
        // Extras (Pro). The background photo stays on the device: a memory with "photo" shows the calm background instead.
        if (s.signature.isNotEmpty) put("signature", s.signature.encode())
        if (s.instapayQr && s.instapayAddress.isNotBlank()) put("instapay", s.instapayAddress)
        if (s.stickers.isNotEmpty()) put("stickers", s.stickers.joinToString(" "))
        if (s.background == ReceiptBackground.Photo) put("layout", buildJsonObject {
            put("s", s.layout.scale); put("x", s.layout.x); put("y", s.layout.y); put("r", s.layout.rotation)
        })
    }

    private fun dataJson(d: ReceiptData) = buildJsonObject {
        put("currency", d.currency); put("total", d.total)
        put("lines", buildJsonArray { d.lines.forEach { l -> add(buildJsonObject { put("n", l.name); put("a", l.amount); if (l.detail.isNotBlank()) put("d", l.detail) }) } })
        if (d.title.isNotBlank()) put("title", d.title)
        if (d.meta.isNotBlank()) put("meta", d.meta)
        if (d.number.isNotBlank()) put("number", d.number)
        if (d.summary.isNotEmpty()) put("summary", buildJsonArray { d.summary.forEach { l -> add(buildJsonObject { put("n", l.name); put("a", l.amount) }) } })
    }

    private fun JsonElement?.str(): String? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull

    private fun customTheme(style: JsonObject?): ReceiptTheme? {
        val c = style?.get("custom_theme") as? JsonObject ?: return null
        fun n(k: String) = c[k]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
        return ReceiptTheme(
            id = "memory-custom", nameAr = c["name"].str().orEmpty(), paper = n("paper") ?: return null, ink = n("ink") ?: return null,
            accent = n("accent") ?: return null, emojis = c["emojis"].str().orEmpty().split(' ').filter { it.isNotBlank() },
            stamp = c["stamp"].str().orEmpty(), pro = true, custom = true,
        )
    }

    private fun toMemory(o: JsonObject): ReceiptMemory? {
        val id = o["id"].str() ?: return null
        val locked = o["locked"]?.jsonPrimitive?.booleanOrNull == true
        val st = o["style"] as? JsonObject
        val d = o["data"] as? JsonObject
        return ReceiptMemory(
            id = id,
            title = o["title"].str(),
            theme = if (locked) null else customTheme(st) ?: ReceiptThemes.byId(o["theme_id"].str()),
            style = st?.let {
                ReceiptStyle(
                    font = ReceiptFont.entries.firstOrNull { f -> f.id == it["font"].str() } ?: ReceiptFont.Default,
                    background = ReceiptBackground.entries.firstOrNull { f -> f.id == it["background"].str() } ?: ReceiptBackground.None,
                    paper = ReceiptPaper.entries.firstOrNull { f -> f.id == it["paper"].str() } ?: ReceiptPaper.Plain,
                    stamp = ReceiptStamp.entries.firstOrNull { f -> f.id == it["stamp"].str() } ?: ReceiptStamp.Text,
                    motion = ReceiptMotion.entries.firstOrNull { f -> f.id == it["motion"].str() } ?: ReceiptMotion.None,
                    watermark = it["watermark"]?.jsonPrimitive?.booleanOrNull ?: true,
                    stampText = it["stamp_text"].str().orEmpty(),
                    signature = com.billsplitter.app.feature.receipt.domain.model.Signature.decode(it["signature"].str()),
                    instapayQr = !it["instapay"].str().isNullOrBlank(),
                    instapayAddress = it["instapay"].str().orEmpty(),
                    layout = (it["layout"] as? JsonObject)?.let { l ->
                        fun f(k: String) = l[k]?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
                        com.billsplitter.app.feature.receipt.domain.model.StageLayout(f("s") ?: 0.6f, f("x") ?: 0f, f("y") ?: 0f, f("r") ?: -5f)
                    } ?: com.billsplitter.app.feature.receipt.domain.model.StageLayout(),
                    stickers = it["stickers"].str().orEmpty().split(' ').filter { s -> s.isNotBlank() }.take(com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle.MAX_STICKERS),
                )
            },
            data = d?.let {
                ReceiptData(
                    lines = (it["lines"] as? JsonArray)?.mapNotNull { l -> (l as? JsonObject)?.let { lo -> ReceiptLine(lo["n"].str().orEmpty(), lo["a"].str().orEmpty(), lo["d"].str().orEmpty()) } }.orEmpty(),
                    title = it["title"].str().orEmpty(),
                    meta = it["meta"].str().orEmpty(),
                    number = it["number"].str().orEmpty(),
                    summary = (it["summary"] as? JsonArray)?.mapNotNull { l -> (l as? JsonObject)?.let { lo -> ReceiptLine(lo["n"].str().orEmpty(), lo["a"].str().orEmpty()) } }.orEmpty(),
                    total = it["total"].str().orEmpty(),
                    currency = it["currency"].str().orEmpty(),
                )
            },
            caption = o["caption"].str().orEmpty(),
            createdAt = o["created_at"].str().orEmpty(),
            locked = locked,
        )
    }
}
