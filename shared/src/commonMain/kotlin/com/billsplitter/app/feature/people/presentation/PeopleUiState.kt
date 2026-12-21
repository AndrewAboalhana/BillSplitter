/**
 * PeopleUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.people.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.pro.domain.model.SavedPerson

data class PeopleUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val people: List<Person> = emptyList(),
    val nameInput: String = "",
    val isPro: Boolean = false,
    /** Saved names (Pro). When Pro lapsed they come back locked with no name: shown blurred. */
    val saved: List<SavedPerson> = emptyList(),
) : BaseUiState {
    val lockedCount: Int get() = saved.count { it.locked }
}
