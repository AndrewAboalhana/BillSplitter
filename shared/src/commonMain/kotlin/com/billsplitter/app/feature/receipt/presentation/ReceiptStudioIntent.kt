package com.billsplitter.app.feature.receipt.presentation

sealed interface ReceiptStudioIntent {
    data class ThemeSelected(val id: String) : ReceiptStudioIntent
    data class CaptionChanged(val text: String) : ReceiptStudioIntent
    data class FontSelected(val value: com.billsplitter.app.feature.receipt.domain.model.ReceiptFont) : ReceiptStudioIntent
    data class BackgroundSelected(val value: com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground) : ReceiptStudioIntent
    data class PaperSelected(val value: com.billsplitter.app.feature.receipt.domain.model.ReceiptPaper) : ReceiptStudioIntent
    data class StampSelected(val value: com.billsplitter.app.feature.receipt.domain.model.ReceiptStamp) : ReceiptStudioIntent
    data class MotionSelected(val value: com.billsplitter.app.feature.receipt.domain.model.ReceiptMotion) : ReceiptStudioIntent
    data class WatermarkToggled(val show: Boolean) : ReceiptStudioIntent
    data object ReplayClicked : ReceiptStudioIntent
    data object SaveMemoryClicked : ReceiptStudioIntent
    data object MemoriesClicked : ReceiptStudioIntent
    data object ShareClicked : ReceiptStudioIntent
    data object UpgradeClicked : ReceiptStudioIntent
    data object BackClicked : ReceiptStudioIntent
}
