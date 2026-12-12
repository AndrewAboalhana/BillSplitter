/**
 * AssignIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.assign.presentation

sealed interface AssignIntent {
    /** Pick the person whose items are being tapped (Figma PersonPill). */
    data class PersonSelected(val personId: String) : AssignIntent
    /** Tap an item: toggles it for the selected person. */
    data class ItemClicked(val itemId: String) : AssignIntent
    data object SplitAllClicked : AssignIntent
    /** Group item split: toggle one member on one item directly (no "selected person"). */
    data class ItemPersonToggled(val itemId: String, val personId: String) : AssignIntent
    data object NextClicked : AssignIntent
    data object BackClicked : AssignIntent
}
