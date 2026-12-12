/**
 * SavedPeopleRepositoryImpl
 *
 * Saved names (Pro) over Supabase RPCs; locked rows come back without names when Pro lapsed.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.data

import com.billsplitter.app.core.backend.SupabaseClient
import com.billsplitter.app.feature.pro.domain.model.SavedPerson
import com.billsplitter.app.feature.pro.domain.repository.SavedPeopleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SavedPeopleRepositoryImpl(private val client: SupabaseClient) : SavedPeopleRepository {
    override suspend fun list(): Result<List<SavedPerson>> = call {
        val rows = client.rpc("list_saved_people") as? JsonArray ?: JsonArray(emptyList())
        rows.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            SavedPerson(
                id = id,
                name = o["name"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull },
                locked = o["locked"]?.jsonPrimitive?.booleanOrNull == true,
            )
        }
    }

    override suspend fun save(name: String): Result<Unit> = call { client.rpc("save_person", buildJsonObject { put("p_name", name) }); Unit }

    override suspend fun delete(id: String): Result<Unit> = call { client.rpc("delete_saved_person", buildJsonObject { put("p_id", id) }); Unit }

    private inline fun <T> call(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
