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
    /** Group split: everyone on the line (or nobody when everyone already was). */
    data class EveryoneToggled(val itemId: String) : AssignIntent
    /** Group split: unit-by-unit back to one split, keeping everyone who was on a unit. */
    data class UnitsMerged(val itemId: String) : AssignIntent
    /** Fix an item the AI read wrong; [itemId] null = add one it missed. */
    data class EditorOpened(val itemId: String?) : AssignIntent
    data object EditorDismissed : AssignIntent
    data class EditorSaved(val name: String, val unitPriceText: String, val qty: Int) : AssignIntent
    data object EditorDeleted : AssignIntent
    data object NextClicked : AssignIntent
    data object BackClicked : AssignIntent
}
