package com.billsplitter.app.feature.scan.presentation

sealed interface ScanIntent {
    data object CameraClicked : ScanIntent
    data object GalleryClicked : ScanIntent
    class ImagePicked(val bytes: ByteArray) : ScanIntent
    data object EnterManuallyClicked : ScanIntent
    data object RetryClicked : ScanIntent
    data class AddItem(val name: String, val priceText: String) : ScanIntent
    data class ItemRemoved(val id: String) : ScanIntent
    data class ServiceRateChanged(val text: String) : ScanIntent
    data class VatRateChanged(val text: String) : ScanIntent
    data object ConsentAccepted : ScanIntent
    data object ConsentDismissed : ScanIntent
    data object NextClicked : ScanIntent
    data object SettingsClicked : ScanIntent
    data object BackClicked : ScanIntent
}
