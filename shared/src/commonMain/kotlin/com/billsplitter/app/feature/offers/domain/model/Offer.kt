/**
 * Offer — one upcoming partner discount ("قريباً مع Split" card).
 *
 * - [shopName]: partner shop / café name shown under the headline.
 * - [title]: the deal headline in the current language (e.g. "خصم ٢٠٪").
 * - [subtitle]: when/condition line (e.g. "لما تقسّم بـ Split").
 * - [startsAtMs]: when the offer started (epoch ms); only live offers are listed.
 * - [endsAtMs]: when it ends (epoch ms), or null for no end date.
 * - [placeType], [address], [mapsUrl], [lat]/[lng], [phone]: optional place info set from the dashboard.
 * - [details]: longer terms shown in the details sheet. [badge]: small tag on the card (default "مع split.").
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.offers.domain.model

data class Offer(
    val id: String,
    val shopName: String,
    val title: String,
    val subtitle: String,
    val startsAtMs: Long,
    val endsAtMs: Long? = null,
    val placeType: PlaceType? = null,
    val address: String = "",
    val mapsUrl: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val phone: String = "",
    val details: String = "",
    val badge: String = "",
) {
    /** True when the offer has something the map button can open. */
    val hasLocation: Boolean get() = mapsUrl != null || (lat != null && lng != null)

    /** Google Maps link for the place: the saved link, else a search on the coordinates. Opens the maps app when installed. */
    val mapLink: String? get() = mapsUrl ?: if (lat != null && lng != null) "https://www.google.com/maps/search/?api=1&query=$lat,$lng" else null
}

enum class PlaceType { Restaurant, Cafe, Other }
