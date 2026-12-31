/**
 * AnalysisRepositoryImpl — get_analysis → domain. [parseAnalysis] is internal for the unit test.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.analysis.domain.model.Analysis
import com.billsplitter.app.feature.analysis.domain.model.AnalysisBill
import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod
import com.billsplitter.app.feature.analysis.domain.model.CategorySpend
import com.billsplitter.app.feature.analysis.domain.model.DaySpend
import com.billsplitter.app.feature.analysis.domain.model.GroupsPart
import com.billsplitter.app.feature.analysis.domain.model.PricePoint
import com.billsplitter.app.feature.analysis.domain.model.PriceRise
import com.billsplitter.app.feature.analysis.domain.model.TaxSpend
import com.billsplitter.app.feature.analysis.domain.repository.AnalysisRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class AnalysisRepositoryImpl(private val client: SupabaseClient) : AnalysisRepository {
    override suspend fun analysis(period: AnalysisPeriod): Result<Analysis> = call {
        parseAnalysis(client.rpc("get_analysis", buildJsonObject { put("p_period", period.key) }) as? JsonObject ?: error("bad_analysis"))
    }

    private inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun JsonObject.str(k: String): String = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull.orEmpty()
private fun JsonObject.long(k: String): Long = str(k).toDoubleOrNull()?.toLong() ?: 0L
private fun JsonObject.int(k: String): Int = long(k).toInt()
private fun JsonObject.bool(k: String): Boolean = str(k) == "true"
private fun JsonObject.obj(k: String): JsonObject? = this[k] as? JsonObject
private fun JsonObject.rows(k: String): List<JsonObject> = (this[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

private fun JsonObject.line(k: String) = rows(k).map { DaySpend(it.int("i"), it.long("c")) }

internal fun parseAnalysis(o: JsonObject): Analysis = Analysis(
    period = AnalysisPeriod.entries.firstOrNull { it.key == o.str("period") } ?: AnalysisPeriod.Month,
    isPro = o.bool("pro"), from = o.str("from"), today = o.str("today"),
    daysTotal = o.int("days_total"), daysGone = o.int("days_gone"), prevDays = o.int("prev_days"),
    mineCents = o.long("mine_cents"), bills = o.int("bills"),
    prevCents = o.long("prev_cents"), prevSameCents = o.long("prev_same_cents"), prevSameBills = o.int("prev_same_bills"),
    days = o.line("days"), prevLine = o.line("prev_line"),
    groups = o.obj("groups")?.let { GroupsPart(it.long("paid_cents"), it.long("share_cents")) },
    list = o.rows("list").map { AnalysisBill(it.str("title"), it.str("day"), it.long("cents"), it.bool("group")) },
    categories = o.rows("categories").map { CategorySpend(it.str("k"), it.long("c")) },
    tax = o.obj("tax")?.let { TaxSpend(it.long("service_cents"), it.long("vat_cents"), it.long("base_cents")) },
    price = o.obj("price")?.let { p ->
        PriceRise(
            p.str("name"), p.str("category"), p.str("place"), p.long("old_cents"), p.str("old_day"), p.long("new_cents"), p.str("new_day"),
            p.int("times"), p.long("extra_cents"), p.rows("history").map { PricePoint(it.str("day"), it.long("cents")) },
        )
    },
    locked = o.bool("locked"),
)
