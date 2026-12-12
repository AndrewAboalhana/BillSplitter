/**
 * ReceiptStudioIntent
 *
 * User actions in Receipt Studio: theme/style picks, caption, theme editor, save memory, share, page navigation.
 *
 * Created by Andrew Abo Alhana — AA
 */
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
    data class StampTextChanged(val text: String) : ReceiptStudioIntent
    data object NewThemeClicked : ReceiptStudioIntent
    data object EditThemeClicked : ReceiptStudioIntent
    data object EditorCancelled : ReceiptStudioIntent
    data class EditorName(val v: String) : ReceiptStudioIntent
    data class EditorPaper(val v: Long) : ReceiptStudioIntent
    data class EditorInk(val v: Long) : ReceiptStudioIntent
    data class EditorAccent(val v: Long) : ReceiptStudioIntent
    data class EditorEmojis(val v: String) : ReceiptStudioIntent
    data class EditorStamp(val v: String) : ReceiptStudioIntent
    data object EditorSaved : ReceiptStudioIntent
    data object DeleteThemeClicked : ReceiptStudioIntent
    data object SaveMemoryClicked : ReceiptStudioIntent
    data object MemoriesClicked : ReceiptStudioIntent
    data object ShareClicked : ReceiptStudioIntent
    data object UpgradeClicked : ReceiptStudioIntent
    data class PageOpened(val page: StudioPage) : ReceiptStudioIntent
    /** Receipt moved / scaled / rotated on the photo stage. */
    data class LayoutChanged(val layout: com.billsplitter.app.feature.receipt.domain.model.StageLayout) : ReceiptStudioIntent
    /** Canvas "صورتك": a gallery photo as the background (compressed, device only). */
    data class PhotoPicked(val bytes: ByteArray) : ReceiptStudioIntent
    data object ChangePhotoClicked : ReceiptStudioIntent
    /** Canvas "توقيعك": strokes normalised 0..1 from the signature pad; empty = remove. */
    data class SignatureSaved(val strokes: List<List<Pair<Float, Float>>>) : ReceiptStudioIntent
    /** Canvas "QR إنستاباي". */
    data object InstapayToggled : ReceiptStudioIntent
    /** Canvas "ستيكرز": toggle one sticker (max 4). */
    data class StickerToggled(val emoji: String) : ReceiptStudioIntent
    data object BackClicked : ReceiptStudioIntent
}
