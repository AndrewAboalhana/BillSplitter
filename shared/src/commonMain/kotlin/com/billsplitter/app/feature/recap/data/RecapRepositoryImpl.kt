/**
 * RecapRepositoryImpl
 *
 * get_recap / recap_cards → domain. [parseRecap] is internal for the unit test.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapCard
import com.billsplitter.app.feature.recap.domain.model.RecapCount
import com.billsplitter.app.feature.recap.domain.model.RecapDay
import com.billsplitter.app.feature.recap.domain.model.RecapMonth
import com.billsplitter.app.feature.recap.domain.model.RecapPeriod
import com.billsplitter.app.feature.recap.domain.model.RecapPersona
import com.billsplitter.app.feature.recap.domain.repository.RecapRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class RecapRepositoryImpl(private val client: SupabaseClient) : RecapRepository {
    override suspend fun recap(period: RecapPeriod): Result<Recap> = call {
        val res = client.rpc("get_recap", buildJsonObject {
            put("p_year", period.year)
            put("p_month", period.month?.let { JsonPrimitive(it) } ?: JsonNull)
        })
        parseRecap(res as? JsonObject ?: error("bad_recap"))
    }

    override suspend fun cards(): Result<List<RecapCard>> = call {
        (client.rpc("recap_cards") as? JsonArray).orEmpty().mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            RecapCard(RecapPeriod(o.int("year") ?: return@mapNotNull null, o.int("month")), o.int("bills") ?: 0, o.int("need") ?: 0, o.str("pro") == "true")
        }
    }

    private inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun JsonObject.str(k: String): String? = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
private fun JsonObject.int(k: String): Int? = str(k)?.toIntOrNull()
private fun JsonObject.obj(k: String): JsonObject? = this[k] as? JsonObject
private fun JsonObject.rows(k: String): List<JsonObject> = (this[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
private fun JsonObject.count(k: String): RecapCount? = obj(k)?.toCount()
private fun JsonObject.toCount(): RecapCount? = str("name")?.let { RecapCount(it, int("count") ?: 0) }

/** {"d":"2026-10-22","n":4} */
private fun JsonObject.toDay(): RecapDay? {
    val p = str("d")?.split('-')?.mapNotNull { it.toIntOrNull() } ?: return null
    return if (p.size == 3) RecapDay(p[1], p[2], int("n") ?: 1) else null
}

internal fun parseRecap(o: JsonObject): Recap = Recap(
    period = RecapPeriod(o.int("year") ?: 0, o.int("month")),
    isPro = o.str("pro") == "true",
    name = o.str("name").orEmpty(),
    username = o.str("username"),
    bills = o.int("bills") ?: 0,
    minBills = o.int("min_bills") ?: 5,
    people = o.int("people") ?: 0,
    groupBills = o.int("group_bills") ?: 0,
    firstPayer = o.int("first_payer") ?: 0,
    settled = o.int("settled") ?: 0,
    biggestTable = o.int("table") ?: 0,
    litDays = o.int("days") ?: 0,
    persona = RecapPersona.of(o.str("persona")),
    partner = o.count("partner"),
    place = o.count("place"),
    days = o.rows("day_list").mapNotNull { it.toDay() },
    streakWeeks = o.int("streak") ?: 0,
    mineCents = o.str("mine_cents")?.toLongOrNull() ?: 0,
    bestDay = o.obj("best_day")?.toDay(),
    bestDayTitle = o.obj("best_day")?.str("title").orEmpty(),
    prevBills = o.int("prev_bills"),
    months = o.rows("months").map { RecapMonth(it.int("n") ?: 0, it.str("cents")?.toLongOrNull() ?: 0) },
    topPeople = o.rows("top_people").mapNotNull { it.toCount() },
    newcomer = o.obj("newcomer")?.let { n -> n.str("name")?.let { it to (n.int("month") ?: 1) } },
)
