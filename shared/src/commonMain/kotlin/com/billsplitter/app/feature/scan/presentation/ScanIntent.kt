/**
 * ScanIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.presentation

import com.billsplitter.app.feature.bill.domain.model.AdjustmentKind

sealed interface ScanIntent {
    data object CameraClicked : ScanIntent
    data object GalleryClicked : ScanIntent
    class ImagePicked(val bytes: ByteArray) : ScanIntent
    data object EnterManuallyClicked : ScanIntent
    data object RetryClicked : ScanIntent
    /** Limit card: "اعرف عن Pro" (Pro = 30 scans a day). */
    data object ProClicked : ScanIntent
    data class AddItem(val name: String, val priceText: String) : ScanIntent
    data class ItemRemoved(val id: String) : ScanIntent
    /** Fix an item the AI read wrong (name and/or price). */
    data class ItemEdited(val id: String, val name: String, val priceText: String, val qty: Int = 1) : ScanIntent
    data class AdjustmentToggled(val kind: AdjustmentKind, val on: Boolean) : ScanIntent
    data class AdjustmentEditClicked(val kind: AdjustmentKind) : ScanIntent
    data object AdjustmentEditDismissed : ScanIntent
    /** Saves the edited value; the adjustment is switched on when the value is above zero. */
    data class AdjustmentSaved(val kind: AdjustmentKind, val valueText: String, val percent: Boolean) : ScanIntent
    data object ConsentAccepted : ScanIntent
    data object ConsentDismissed : ScanIntent
    data object NextClicked : ScanIntent
    data object SettingsClicked : ScanIntent
    data object BackClicked : ScanIntent
}
