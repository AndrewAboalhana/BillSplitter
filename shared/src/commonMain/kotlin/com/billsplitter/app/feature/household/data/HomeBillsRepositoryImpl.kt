/**
 * HomeBillsRepositoryImpl — «فواتير البيت» over the home-bill functions.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.household.domain.model.HomeBillDraft
import com.billsplitter.app.feature.household.domain.model.HomeBills
import com.billsplitter.app.feature.household.domain.model.NudgeTime
import com.billsplitter.app.feature.household.domain.model.PayResult
import com.billsplitter.app.feature.household.domain.repository.HomeBillsRepository
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

class HomeBillsRepositoryImpl(private val client: SupabaseClient) : HomeBillsRepository {
    private suspend fun call(name: String, params: JsonObjectBuilder.() -> Unit) = client.rpc(name, buildJsonObject(params))

    override suspend fun bills(groupId: String): Result<HomeBills> = remote { parseHomeBills(call("get_home_bills") { put("p_group", groupId) } as? JsonObject ?: error("bad_bills"), client.avatar()) }

    override suspend fun save(groupId: String, bill: HomeBillDraft): Result<Unit> = remote {
        call("save_home_bill") {
            put("p_group", groupId)
            put("p_bill", buildJsonObject {
                bill.id?.let { put("id", it) }
                put("kind", bill.kind); put("name", bill.name); put("cents", bill.cents?.let { JsonPrimitive(it) } ?: JsonNull); put("due", bill.due); put("monthly", bill.monthly)
                put("shared", bill.shared); put("only_us", bill.onlyUs); put("auto", bill.autoRemind); put("people", JsonArray(bill.people.map { JsonPrimitive(it) }))
            })
        }
        Unit
    }

    override suspend fun remove(billId: String, undo: Boolean): Result<Unit> = remote { call("remove_home_bill") { put("p_bill", billId); put("p_undo", undo) }; Unit }
    override suspend fun claim(billId: String, cycle: Int, on: Boolean): Result<Unit> = remote { call("claim_home_bill") { put("p_bill", billId); put("p_cycle", cycle); put("p_on", on) }; Unit }

    override suspend fun pay(billId: String, cycle: Int, cents: Long, split: Boolean, memberId: String?): Result<PayResult> = remote {
        val o = call("pay_home_bill") { put("p_bill", billId); put("p_cycle", cycle); put("p_cents", cents); put("p_split", split); memberId?.let { put("p_member", it) } } as? JsonObject ?: error("bad_pay")
        PayResult((o["closed"] as? JsonPrimitive)?.contentOrNull == "true", (o["next_due"] as? JsonPrimitive)?.contentOrNull)
    }

    override suspend fun nudge(billId: String, time: NudgeTime, polite: Boolean): Result<Unit> = remote { call("nudge_home_bill") { put("p_bill", billId); put("p_when", time.key); put("p_polite", polite) }; Unit }
}
