/**
 * BackendException
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.backend

import kotlinx.serialization.json.JsonObject

/**
 * Failure talking to the backend. [code] is a stable machine code: "network", "unauthorized", "not_configured",
 * an Auth error_code (invalid_credentials…), or the message raised by an RPC (forbidden, invalid_invite…).
 */
class BackendException(val code: String, val status: Int = 0, val body: JsonObject? = null) : Exception(code)
