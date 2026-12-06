package com.billsplitter.app.feature.pro.domain.repository

import com.billsplitter.app.feature.pro.domain.model.ProState
import kotlinx.coroutines.flow.StateFlow

interface ProRepository {
    val state: StateFlow<ProState>
    suspend fun refresh(): Result<Unit>
    /** Sends a store purchase token to the server; returns true when the user is Pro afterwards, false when still pending. */
    suspend fun verify(purchaseToken: String): Result<Boolean>
    fun clear()
}
