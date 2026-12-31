/**
 * HomeSession — what a home screen should do when it opens (Home card "+", a tapped notification). Read once, then cleared.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain

import kotlinx.coroutines.flow.MutableStateFlow

sealed interface HomeStart {
    /** The write sheet. */
    data object Write : HomeStart
    /** The list grouped by place. */
    data object List : HomeStart
    /** "How much did you pay?" of one bill. */
    data class Pay(val billId: String) : HomeStart
}

class HomeSession { val start = MutableStateFlow<HomeStart?>(null) }
