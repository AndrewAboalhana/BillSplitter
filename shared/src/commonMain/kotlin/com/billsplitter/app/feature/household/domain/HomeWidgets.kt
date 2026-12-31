/**
 * HomeWidgets — the platform's Home Screen widgets. Bound where the platform has them (Android now); absent = nothing to do.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain

interface HomeWidgets {
    /** Offer or hide the widgets after the dashboard's switches, and redraw the ones on screen. Costs nothing when there are none. */
    fun sync()
}
