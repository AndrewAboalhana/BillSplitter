/**
 * AddExpenseUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groups.domain.model.Member

data class AddExpenseUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val groupName: String = "",
    val members: List<Member> = emptyList(),
    val title: String = "",
    val amountText: String = "",
    val paidById: String = "",
    val participantIds: Set<String> = emptySet(),
    /** True when several members paid: [payerAmounts] holds what each typed (member id -> amount text). */
    val multiPayer: Boolean = false,
    val payerAmounts: Map<String, String> = emptyMap(),
    /** "بالأصناف" is the chosen way: the amount and shares come from [itemSplits] and are read-only here. */
    val byItems: Boolean = false,
    /** Cents per member from the item split; null while some item still has nobody. Kept while "بالتساوي" is chosen. */
    val itemSplits: Map<String, Long>? = null,
    /** What each member's amount is made of. */
    val itemNames: Map<String, List<String>> = emptyMap(),
    val itemCount: Int = 0,
    val itemsLeft: Int = 0,
    /** At least one item has someone on it: worth keeping and worth asking before a new scan. */
    val hasItemSplit: Boolean = false,
    val confirmRescan: Boolean = false,
    val isSaving: Boolean = false,
    val formError: String? = null,
    /** Title of a same-amount expense added in the last 24 h; non-null shows the "already added?" dialog. */
    val duplicateOf: String? = null,
) : BaseUiState
