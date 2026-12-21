/**
 * MemoriesRepository
 *
 * Domain contract for memories (list / save / delete).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.domain.repository

import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMemory
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme

interface MemoriesRepository {
    suspend fun list(): Result<List<ReceiptMemory>>
    suspend fun save(title: String, theme: ReceiptTheme, style: ReceiptStyle, data: ReceiptData, caption: String): Result<String>
    suspend fun delete(id: String): Result<Unit>
}
