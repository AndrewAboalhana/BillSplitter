/**
 * ShoppingIntent — every action in «هات معاك».
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.shopping

import com.billsplitter.app.feature.household.domain.model.QtyUnit
import com.billsplitter.app.feature.household.domain.model.ShopPlace
import com.billsplitter.app.feature.household.domain.model.ShopSection

internal sealed interface ShoppingIntent {
    /** Shown, resumed, or a while passed. */
    data object Refresh : ShoppingIntent
    data object Hidden : ShoppingIntent
    data object BackClicked : ShoppingIntent
    data object TurnOnClicked : ShoppingIntent
    data object ToastClicked : ShoppingIntent

    // Grid
    data class QueryChanged(val text: String) : ShoppingIntent
    data class SectionPicked(val section: ShopSection?) : ShoppingIntent
    data class TileClicked(val key: String) : ShoppingIntent
    data object SentenceAdded : ShoppingIntent
    data object QuickClosed : ShoppingIntent
    data object ListClicked : ShoppingIntent
    data class DueAnswered(val stillHave: Boolean) : ShoppingIntent

    // One item
    data class DetailsClicked(val key: String) : ShoppingIntent
    data class AmountPicked(val key: String, val amount: Double) : ShoppingIntent
    data class Stepped(val key: String, val up: Boolean) : ShoppingIntent
    data class UnitPicked(val key: String, val unit: QtyUnit) : ShoppingIntent
    data class NoteChanged(val key: String, val note: String) : ShoppingIntent
    data class UrgentToggled(val key: String) : ShoppingIntent
    data class WeeklyToggled(val key: String) : ShoppingIntent
    data class Removed(val key: String) : ShoppingIntent
    data class ClaimToggled(val itemId: String) : ShoppingIntent
    data class SwapAnswered(val itemId: String, val yes: Boolean) : ShoppingIntent

    // Sheets
    data object SheetClosed : ShoppingIntent
    data object WriteClicked : ShoppingIntent
    data class WriteChanged(val text: String) : ShoppingIntent
    data object ExampleClicked : ShoppingIntent
    /** "Let the AI understand these". */
    data object UnderstandClicked : ShoppingIntent
    data object AiConsentAccepted : ShoppingIntent
    data object AiConsentDismissed : ShoppingIntent
    data object WriteAdded : ShoppingIntent
    data object NewItemClicked : ShoppingIntent
    data class NewItemNamed(val name: String) : ShoppingIntent
    data class NewItemPlaced(val place: ShopPlace) : ShoppingIntent
    data object CameraClicked : ShoppingIntent
    data object GalleryClicked : ShoppingIntent
    data object MicClicked : ShoppingIntent
    /** What the phone heard. */
    data class Heard(val text: String) : ShoppingIntent
    data class PhotoPicked(val jpeg: ByteArray) : ShoppingIntent
    data object NewItemSaved : ShoppingIntent

    // Trip
    data object GoShoppingClicked : ShoppingIntent
    data class PlaceToggled(val place: ShopPlace) : ShoppingIntent
    data object TripStarted : ShoppingIntent
    data object TripOpened : ShoppingIntent
    data class GotToggled(val itemId: String) : ShoppingIntent
    data class MissingClicked(val itemId: String) : ShoppingIntent
    data class SwapPicked(val key: String) : ShoppingIntent
    data object SwapAsked : ShoppingIntent
    data object SwapTaken : ShoppingIntent
    data object DoneClicked : ShoppingIntent
    data class CostChanged(val text: String) : ShoppingIntent
    data class TripEnded(val split: Boolean) : ShoppingIntent
}
