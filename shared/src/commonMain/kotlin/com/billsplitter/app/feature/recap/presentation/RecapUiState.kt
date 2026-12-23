/**
 * RecapUiState — the loaded recap, the open page and (Pro) the card finish.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import androidx.compose.ui.graphics.Color
import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.core.ui.RecapColors
import com.billsplitter.app.feature.recap.domain.model.Recap
import com.billsplitter.app.feature.recap.domain.model.RecapPage
import com.billsplitter.app.feature.recap.domain.model.recapPages

/** Share-card finishes (canvas WrapP6). [ground] null = moving foil; [story] = colour around the card in the exported image. */
enum class RecapFinish(val ground: Color?, val ink: Color, val dot: Color, val story: Color) {
    Foil(null, RecapColors.Forest, RecapColors.Forest, RecapColors.Night),
    Lime(RecapColors.Lime, RecapColors.Forest, RecapColors.Orange, RecapColors.Forest),
    Fire(RecapColors.Orange, RecapColors.Ink, RecapColors.Paper, RecapColors.Ink),
    Lavender(RecapColors.Lilac, RecapColors.Ink, RecapColors.Orange, RecapColors.Ink),
    Woods(RecapColors.Forest, RecapColors.Lime, RecapColors.Orange, RecapColors.Lime),
}

data class RecapUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val recap: Recap? = null,
    val page: Int = 0,
    val finish: RecapFinish = RecapFinish.Foil,
) : BaseUiState {
    val pages: List<RecapPage> = recap?.let(::recapPages).orEmpty()
}
