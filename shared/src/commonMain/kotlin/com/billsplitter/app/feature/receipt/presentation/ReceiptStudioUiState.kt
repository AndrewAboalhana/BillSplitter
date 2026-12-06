package com.billsplitter.app.feature.receipt.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.feature.receipt.domain.model.ReceiptThemes

data class ReceiptStudioUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val data: ReceiptData = ReceiptData(),
    val themes: List<ReceiptTheme> = ReceiptThemes.all,
    val theme: ReceiptTheme = ReceiptThemes.default,
    val caption: String = "",
    val isPro: Boolean = false,
) : BaseUiState {
    /** Sharing a Pro theme needs Pro; the default theme is free. */
    val needsPro: Boolean get() = theme.pro && !isPro
}
