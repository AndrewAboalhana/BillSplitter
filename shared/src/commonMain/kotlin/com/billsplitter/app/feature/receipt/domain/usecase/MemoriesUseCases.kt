package com.billsplitter.app.feature.receipt.domain.usecase

import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMemory
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.feature.receipt.domain.repository.MemoriesRepository

class ListMemoriesUseCase(private val repo: MemoriesRepository) {
    suspend operator fun invoke(): Result<List<ReceiptMemory>> = repo.list()
}

class SaveMemoryUseCase(private val repo: MemoriesRepository) {
    suspend operator fun invoke(title: String, theme: ReceiptTheme, style: ReceiptStyle, data: ReceiptData, caption: String): Result<Unit> =
        repo.save(title.trim().ifBlank { "فاتورة" }.take(80), theme, style, data, caption)
}

class DeleteMemoryUseCase(private val repo: MemoriesRepository) {
    suspend operator fun invoke(id: String): Result<Unit> = repo.delete(id)
}
