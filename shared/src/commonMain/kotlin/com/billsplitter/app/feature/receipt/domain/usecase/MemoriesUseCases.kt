/**
 * MemoriesUseCases
 *
 * Memories use cases (list / save / delete).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.domain.usecase

import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMemory
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.feature.receipt.domain.repository.MemoriesRepository

class ListMemoriesUseCase(private val repo: MemoriesRepository) {
    suspend operator fun invoke(): Result<List<ReceiptMemory>> = repo.list()
}

class SaveMemoryUseCase(private val repo: MemoriesRepository) {
    suspend operator fun invoke(title: String, theme: ReceiptTheme, style: ReceiptStyle, data: ReceiptData, caption: String): Result<String> =
        repo.save(title.trim().ifBlank { tr("فاتورة", "Receipt") }.take(80), theme, style, data, caption)
}

class DeleteMemoryUseCase(private val repo: MemoriesRepository) {
    suspend operator fun invoke(id: String): Result<Unit> = repo.delete(id)
}

class ListCustomThemesUseCase(private val repo: com.billsplitter.app.feature.receipt.domain.repository.CustomThemesRepository) {
    operator fun invoke() = repo.list()
}

class SaveCustomThemeUseCase(private val repo: com.billsplitter.app.feature.receipt.domain.repository.CustomThemesRepository) {
    operator fun invoke(theme: ReceiptTheme) = repo.save(theme)
}

class DeleteCustomThemeUseCase(private val repo: com.billsplitter.app.feature.receipt.domain.repository.CustomThemesRepository) {
    operator fun invoke(id: String) = repo.delete(id)
}
