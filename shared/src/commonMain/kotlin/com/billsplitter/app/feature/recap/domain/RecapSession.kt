/**
 * RecapSession
 *
 * Which period the recap screen shows; set by the entry point just before navigating (routes carry no arguments).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.domain

import com.billsplitter.app.feature.recap.domain.model.RecapPeriod
import kotlinx.coroutines.flow.MutableStateFlow

class RecapSession {
    val period = MutableStateFlow<RecapPeriod?>(null)
}
