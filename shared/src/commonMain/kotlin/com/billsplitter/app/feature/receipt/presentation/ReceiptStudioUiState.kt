/**
 * ReceiptStudioUiState
 *
 * Studio state: receipt data, themes (built-in + custom), selected theme/style, caption, Pro flag, current page, theme editor.
 *
 * Created by Andrew Abo Alhana — AA
 */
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

/** Canvas pages: studio ("استوديو الفاتورة"), theme gallery ("ثيمات الفاتورة"), styles ("خصّص الفاتورة"). The theme editor ("ثيم جديد") shows whenever [ReceiptStudioUiState.editor] is set. */
enum class StudioPage { Main, Themes, Customize, Signature, Stickers }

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
    val page: StudioPage = StudioPage.Main,
    /** Background photo, JPEG ≤ 1280px, device-only (never uploaded or saved to memories). */
    val photo: ByteArray? = null,
    /** The user's saved InstaPay address (Settings); blank = not set → QR toggle explains where to add it. */
    val instapayAddress: String = "",
) : BaseUiState {
    /** Sharing a Pro theme or any custom style needs Pro; the default theme with default style is free. */
    val needsPro: Boolean get() = (theme.pro || style.usesPro) && !isPro
}
