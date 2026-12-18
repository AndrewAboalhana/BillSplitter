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
    /** Multi-unit line ("5× Nachos"): open / close its unit rows. */
    data class ItemExpandToggled(val itemId: String) : AssignIntent
    /** Toggle the selected person on unit [k] of a multi-unit line (switches it to per-unit mode). */
    data class UnitClicked(val itemId: String, val k: Int) : AssignIntent
    /** Group split: toggle one member on unit [k] of a multi-unit line. */
    data class UnitPersonToggled(val itemId: String, val k: Int, val personId: String) : AssignIntent
    /** Per-unit line: every unit on everyone ([everyone] = true) or back to one shared line (false). */
    data class UnitsReset(val itemId: String, val everyone: Boolean) : AssignIntent
    /** Group item split: toggle one member on one item directly (no "selected person"). */
    data class ItemPersonToggled(val itemId: String, val personId: String) : AssignIntent
    data object NextClicked : AssignIntent
    data object BackClicked : AssignIntent
}
