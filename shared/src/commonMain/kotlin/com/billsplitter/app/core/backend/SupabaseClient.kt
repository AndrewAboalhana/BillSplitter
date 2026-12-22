/**
 * SupabaseClient
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.backend

import com.billsplitter.app.core.i18n.tr
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Minimal Supabase client over plain Ktor: GoTrue (auth), PostgREST (reads + RPC) and Edge Functions.
 * Authenticated calls refresh the access token once on 401, and sign the user out if the refresh fails.
 */
class SupabaseClient(
    private val http: HttpClient,
    private val config: BackendConfig,
    private val sessions: SessionStore,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val refreshLock = Mutex()

    // ───────── Auth ─────────

    /** Returns null when the project requires email confirmation (no session is issued yet). */
    suspend fun signUp(email: String, password: String, displayName: String): AuthSession? {
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
            put("data", buildJsonObject { put("display_name", displayName) })
        }
        val (status, text) = send(HttpMethod.Post, "${base()}/auth/v1/signup", body, token = null)
        if (status !in 200..299) throw errorFrom(status, text)
        val obj = parseObject(text)
        return if (obj["access_token"] != null) toSession(obj, displayName) else null
    }

    suspend fun signIn(email: String, password: String): AuthSession {
        val body = buildJsonObject { put("email", email); put("password", password) }
        val (status, text) = send(HttpMethod.Post, "${base()}/auth/v1/token?grant_type=password", body, token = null)
        if (status !in 200..299) throw errorFrom(status, text)
        return toSession(parseObject(text), fallbackName = email.substringBefore('@'))
    }

    /**
     * Native social sign-in: exchanges a Google/Apple ID token for a Supabase session (`grant_type=id_token`).
     * [nonce] is the raw nonce whose SHA-256 was put in the token request. [fallbackName] fills the profile name.
     */
    suspend fun signInWithIdToken(provider: String, idToken: String, nonce: String?, fallbackName: String?): AuthSession {
        val body = buildJsonObject { put("provider", provider); put("id_token", idToken); if (nonce != null) put("nonce", nonce) }
        val (status, text) = send(HttpMethod.Post, "${base()}/auth/v1/token?grant_type=id_token", body, token = null)
        if (status !in 200..299) throw errorFrom(status, text)
        return toSession(parseObject(text), fallbackName = fallbackName ?: "")
    }

    /** Anonymous sign-in (needs "Allow anonymous sign-ins" in Supabase Auth). Lets the scan quota work without an account. */
    suspend fun signInAnonymously(): AuthSession {
        val (status, text) = send(HttpMethod.Post, "${base()}/auth/v1/signup", buildJsonObject { }, token = null)
        if (status !in 200..299) throw errorFrom(status, text)
        return toSession(parseObject(text), fallbackName = tr("ضيف", "Guest"))
    }

    fun signOutLocal() = sessions.clear()

    // ───────── Data ─────────

    /** Calls a Postgres function; returns the JSON result (object, array or primitive). */
    suspend fun rpc(name: String, params: JsonObject = JsonObject(emptyMap())): JsonElement =
        parse(authed(HttpMethod.Post, "${base()}/rest/v1/rpc/$name", params))

    /** PostgREST read, e.g. get("groups?select=id,name&order=created_at.desc"). */
    suspend fun get(pathAndQuery: String): JsonElement =
        parse(authed(HttpMethod.Get, "${base()}/rest/v1/$pathAndQuery", null))

    /** PostgREST read for public tables (RLS open to anon): uses the session when there is one, else the anon key. */
    suspend fun publicGet(pathAndQuery: String): JsonElement {
        val token = sessions.session.value?.accessToken
        val (status, text) = send(HttpMethod.Get, "${base()}/rest/v1/$pathAndQuery", null, token)
        if (status == 401 && token != null) {
            val (s2, t2) = send(HttpMethod.Get, "${base()}/rest/v1/$pathAndQuery", null, null)
            if (s2 !in 200..299) throw errorFrom(s2, t2)
            return parse(t2)
        }
        if (status !in 200..299) throw errorFrom(status, text)
        return parse(text)
    }

    /** Invokes an Edge Function. Non-2xx responses throw [BackendException] carrying the JSON body. */
    suspend fun callFunction(name: String, body: JsonObject): JsonObject =
        parseObject(authed(HttpMethod.Post, "${base()}/functions/v1/$name", body))

    // ───────── Storage ─────────

    /** Signed-in user id, or null. */
    val currentUserId: String? get() = sessions.session.value?.userId

    /** Public-read object URL (bucket must be public). [version] busts caches after a re-upload. */
    fun publicObjectUrl(bucket: String, path: String, version: Int): String =
        "${config.url.trimEnd('/')}/storage/v1/object/public/$bucket/$path?v=$version"

    /** Uploads (upsert) raw bytes to Storage under the caller's RLS. */
    suspend fun uploadObject(bucket: String, path: String, bytes: ByteArray, mime: String) {
        storageCall(HttpMethod.Post, "${base()}/storage/v1/object/$bucket/$path") {
            header("x-upsert", "true")
            contentType(ContentType.parse(mime))
            setBody(bytes)
        }
    }

    suspend fun deleteObject(bucket: String, path: String) {
        storageCall(HttpMethod.Delete, "${base()}/storage/v1/object/$bucket/$path") { }
    }

    private suspend fun storageCall(method: HttpMethod, url: String, block: io.ktor.client.request.HttpRequestBuilder.() -> Unit) {
        suspend fun once(token: String): Pair<Int, String> = try {
            val r = http.request(url) {
                this.method = method
                header("apikey", config.anonKey)
                header("Authorization", "Bearer $token")
                block()
            }
            r.status.value to r.bodyAsText()
        } catch (e: CancellationException) { throw e } catch (e: Exception) { throw BackendException("network") }
        val first = sessions.session.value ?: throw BackendException("unauthorized", 401)
        var (status, text) = once(first.accessToken)
        if (status == 401 || status == 403 && text.contains("jwt", ignoreCase = true)) {
            val retry = once(refresh(first.accessToken)); status = retry.first; text = retry.second
        }
        if (status !in 200..299 && !(method == HttpMethod.Delete && status == 404)) throw errorFrom(status, text)
    }

    // ───────── Internals ─────────

    private fun base(): String {
        if (!config.isConfigured) throw BackendException("not_configured")
        return config.url.trimEnd('/')
    }

    private suspend fun authed(method: HttpMethod, url: String, body: JsonElement?): String {
        val first = sessions.session.value ?: throw BackendException("unauthorized", 401)
        var (status, text) = send(method, url, body, first.accessToken)
        if (status == 401) {
            val fresh = refresh(first.accessToken)
            val retry = send(method, url, body, fresh)
            status = retry.first; text = retry.second
        }
        if (status !in 200..299) throw errorFrom(status, text)
        return text
    }

    private suspend fun refresh(failedToken: String): String = refreshLock.withLock {
        val current = sessions.session.value ?: throw BackendException("unauthorized", 401)
        if (current.accessToken != failedToken) return current.accessToken // someone else already refreshed
        val body = buildJsonObject { put("refresh_token", current.refreshToken) }
        val (status, text) = send(HttpMethod.Post, "${base()}/auth/v1/token?grant_type=refresh_token", body, token = null)
        if (status !in 200..299) {
            // Only a definitive rejection ends the session; a network blip throws before reaching here.
            sessions.clear()
            throw BackendException("unauthorized", 401)
        }
        val session = toSession(parseObject(text), current.displayName)
        sessions.save(session)
        session.accessToken
    }

    private suspend fun send(method: HttpMethod, url: String, body: JsonElement?, token: String?): Pair<Int, String> =
        try {
            val response = http.request(url) {
                this.method = method
                header("apikey", config.anonKey)
                header("Authorization", "Bearer ${token ?: config.anonKey}")
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body.toString())
                }
            }
            response.status.value to response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackendException) {
            throw e
        } catch (e: Exception) {
            throw BackendException("network")
        }

    private fun parse(text: String): JsonElement =
        if (text.isBlank()) JsonNull else runCatching { json.parseToJsonElement(text) }.getOrDefault(JsonNull)

    private fun parseObject(text: String): JsonObject = (parse(text) as? JsonObject) ?: JsonObject(emptyMap())

    private fun toSession(obj: JsonObject, fallbackName: String): AuthSession {
        val user = obj["user"]?.jsonObject ?: throw BackendException("bad_response")
        val name = user["user_metadata"]?.let { (it as? JsonObject)?.get("display_name")?.jsonPrimitive?.contentOrNull }
        return AuthSession(
            accessToken = obj["access_token"]?.jsonPrimitive?.content ?: throw BackendException("bad_response"),
            refreshToken = obj["refresh_token"]?.jsonPrimitive?.content ?: throw BackendException("bad_response"),
            userId = user["id"]?.jsonPrimitive?.content ?: throw BackendException("bad_response"),
            email = user["email"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            displayName = name?.takeIf { it.isNotBlank() } ?: fallbackName,
            guest = user["email"]?.jsonPrimitive?.contentOrNull.isNullOrBlank(),
        )
    }

    /** Maps GoTrue ({error_code}), Edge Function ({error}) and PostgREST ({message}) errors to one stable code. */
    private fun errorFrom(status: Int, text: String): BackendException {
        val obj = parse(text) as? JsonObject
        fun str(key: String) = (obj?.get(key) as? JsonPrimitive)?.contentOrNull
        val code = str("error_code") ?: str("error") ?: str("message") ?: str("msg") ?: "http_$status"
        return BackendException(code, status, obj)
    }
}
