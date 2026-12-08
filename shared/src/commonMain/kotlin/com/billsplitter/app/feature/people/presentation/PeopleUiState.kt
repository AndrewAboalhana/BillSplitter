/**
 * PeopleUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.people.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.bill.domain.model.Person

data class PeopleUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val people: List<Person> = emptyList(),
    val nameInput: String = "",
) : BaseUiState
