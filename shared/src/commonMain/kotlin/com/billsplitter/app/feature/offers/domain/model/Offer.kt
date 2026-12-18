/**
 * Offer — one upcoming partner discount ("قريباً مع Split" card).
 *
 * - [shopName]: partner shop / café name shown under the headline.
 * - [title]: the deal headline in the current language (e.g. "خصم ٢٠٪").
 * - [subtitle]: when/condition line (e.g. "لما تقسّم بـ Split").
 * - [startsAtMs]: when the offer starts (epoch ms); used for the "from <date>" caption and ordering.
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
)
