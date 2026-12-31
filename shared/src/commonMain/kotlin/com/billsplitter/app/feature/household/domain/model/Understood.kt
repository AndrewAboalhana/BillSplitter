/**
 * Understood — the AI's answer for one written line the phone couldn't place: a catalogue item, or a cleaned-up name for a new one.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

data class Understood(val line: Int, val key: String?, val name: String, val place: ShopPlace, val note: String)
