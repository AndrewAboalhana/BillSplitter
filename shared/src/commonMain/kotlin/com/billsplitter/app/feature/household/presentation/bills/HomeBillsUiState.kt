/**
 * HomeBillsUiState — everything «فواتير البيت» draws.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.bills

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.household.domain.model.HomeBill
import com.billsplitter.app.feature.household.domain.model.HomeBillDraft
import com.billsplitter.app.feature.household.domain.model.HomeBills
import com.billsplitter.app.feature.household.domain.model.HomeCatalog
import com.billsplitter.app.feature.household.domain.model.HomeMember
import com.billsplitter.app.feature.household.domain.model.NudgeTime
import com.billsplitter.app.feature.household.presentation.Face
import com.billsplitter.app.feature.household.presentation.HomeToast
import com.billsplitter.app.feature.household.presentation.Picture

internal sealed interface BillSheet {
    data object Kinds : BillSheet
    data class Edit(val draft: HomeBillDraft, val amount: String, val confirmRemove: Boolean = false) : BillSheet
    data class Info(val billId: String) : BillSheet
    data class Remind(val billId: String, val time: NudgeTime = NudgeTime.Now, val polite: Boolean = false) : BillSheet
    data class Pay(val billId: String, val amount: String) : BillSheet
}

internal data class HomeBillsUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val name: String = "",
    val catalog: HomeCatalog? = null,
    val bills: HomeBills? = null,
    val sheet: BillSheet? = null,
    val toast: HomeToast? = null,
    val isBusy: Boolean = false,
) : BaseUiState {
    fun bill(id: String): HomeBill? = bills?.bills?.firstOrNull { it.id == id }
    fun picture(kind: String): Picture = catalog?.bill(kind)?.let { Picture(it.art, it.tint) } ?: Picture(emptyList(), "#E2AE6C")
    /** A name left as it came follows the app's language. */
    fun title(kind: String, name: String): String = catalog?.bill(kind)?.let { k -> if (name == k.nameAr || name == k.nameEn || name.isBlank()) k.name else name } ?: name
    val me: String? get() = bills?.me?.id
}

internal fun HomeMember.face() = Face(userId ?: id, name, avatarUrl)
