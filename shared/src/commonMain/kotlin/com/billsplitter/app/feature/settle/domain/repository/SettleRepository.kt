/**
 * SettleRepository — who owes whom across my groups, and the "I paid" / "got it" answers (settle_claims migration).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.domain.repository

import com.billsplitter.app.feature.settle.domain.model.ClaimResult
import com.billsplitter.app.feature.settle.domain.model.SettleGroup

interface SettleRepository {
    suspend fun overview(): Result<List<SettleGroup>>
    /** I paid [toId]. Recorded at once when they have no account, otherwise it waits for their answer. */
    suspend fun claimPayment(groupId: String, toId: String, amountCents: Long): Result<ClaimResult>
    suspend fun respond(claimId: String, received: Boolean): Result<Unit>
    suspend fun cancel(claimId: String): Result<Unit>
    /** Asks the receiver again; false = already asked today. */
    suspend fun nudge(claimId: String): Result<Boolean>
    /** [fromId] paid me (without telling the app first). */
    suspend fun markReceived(groupId: String, fromId: String, amountCents: Long): Result<Unit>
}
