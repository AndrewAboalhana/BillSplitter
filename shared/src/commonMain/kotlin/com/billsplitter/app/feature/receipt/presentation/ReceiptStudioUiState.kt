package com.billsplitter.app.feature.receipt.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptThemes

/** The "make your own theme" form (Pro). */
data class ThemeEditor(
    val name: String = "",
    val paper: Long = 0xFFFFFFFF,
    val ink: Long = 0xFF1E2B2A,
    val accent: Long = 0xFF2F5D50,
    val emojis: String = "",
    val stamp: String = "",
)

data class ReceiptStudioUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val data: ReceiptData = ReceiptData(),
    val themes: List<ReceiptTheme> = ReceiptThemes.all,
    val theme: ReceiptTheme = ReceiptThemes.default,
    val caption: String = "",
    val isPro: Boolean = false,
    val style: ReceiptStyle = ReceiptStyle.Default,
    /** Bumped to replay the card motion. */
    val playKey: Int = 0,
    val editor: ThemeEditor? = null,
) : BaseUiState {
    /** Sharing a Pro theme or any custom style needs Pro; the default theme with default style is free. */
    val needsPro: Boolean get() = (theme.pro || style.isCustom) && !isPro
}
