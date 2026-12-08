/**
 * BillModels
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.model

import com.billsplitter.app.core.i18n.tr
data class Person(
    val id: String,
    val name: String,
    val emoji: String,
    val colorIndex: Int,
    /** "ده أنا" — the user marked this person as themselves (at most one per bill). */
    val isMe: Boolean = false,
)

data class BillItem(
    val id: String,
    val name: String,
    val price: Double,
)

enum class AdjustmentKind { Tax, Service, Discount, Delivery, Tip, Deposit }

/** An optional bill adjustment: [percent] = true means [value] is a % of the subtotal, otherwise a fixed amount. */
data class Adjustment(val on: Boolean = false, val value: Double = 0.0, val percent: Boolean = false)

/** Everything the receipt scan could read besides the items. Null = not reported; 0 = the receipt has none. */
data class DetectedAdjustments(
    val currency: String? = null,
    val serviceRate: Double? = null,
    val vatRate: Double? = null,
    val delivery: Double? = null,
    val discount: Double? = null,
    val discountPercent: Boolean = false,
    val tip: Double? = null,
    val tipPercent: Boolean = false,
    val deposit: Double? = null,
    val merchant: String? = null,
) {
    /** Arabic names of the adjustments that were found (value > 0), for the "detected" message. */
    val foundNames: List<String>
        get() = buildList {
            if ((serviceRate ?: 0.0) > 0.0) add(tr("الخدمة", "Service"))
            if ((vatRate ?: 0.0) > 0.0) add(tr("الضريبة", "VAT"))
            if ((delivery ?: 0.0) > 0.0) add(tr("التوصيل", "Delivery"))
            if ((discount ?: 0.0) > 0.0) add(tr("الخصم", "Discount"))
            if ((tip ?: 0.0) > 0.0) add(tr("البقشيش", "Tip"))
            if ((deposit ?: 0.0) > 0.0) add(tr("العربون", "Deposit"))
        }
}

data class Bill(
    val items: List<BillItem> = emptyList(),
    val people: List<Person> = emptyList(),
    /** itemId -> personIds sharing it */
    val assignments: Map<String, Set<String>> = emptyMap(),
    val serviceRate: Double = 0.0,
    val vatRate: Double = 0.0,
    val currency: String = "",
    /** Shop / restaurant name (from the scan; empty when unknown or typed manually). */
    val merchant: String = "",
    val serviceOn: Boolean = true,
    val vatOn: Boolean = true,
    /** Applied to the items before service and VAT. */
    val discount: Adjustment = Adjustment(percent = true),
    /** Fixed amount, split equally between the people. */
    val delivery: Adjustment = Adjustment(),
    val tip: Adjustment = Adjustment(percent = true),
    /** Already paid in advance; deducted from the total, split by each person's share. */
    val deposit: Adjustment = Adjustment(),
    /** User chose to type items instead of scanning; shows the items step even when the list is empty. */
    val manualEntry: Boolean = false,
) {
    val effectiveServiceRate: Double get() = if (serviceOn) serviceRate else 0.0
    val effectiveVatRate: Double get() = if (vatOn) vatRate else 0.0
    val assignedCount: Int get() = items.count { assignments[it.id].orEmpty().isNotEmpty() }
    val unassigned: List<BillItem> get() = items.filter { assignments[it.id].orEmpty().isEmpty() }

    /** The current value of [kind] (a rate for tax/service, otherwise % or amount). */
    fun valueOf(kind: AdjustmentKind): Double = when (kind) {
        AdjustmentKind.Tax -> vatRate
        AdjustmentKind.Service -> serviceRate
        AdjustmentKind.Discount -> discount.value
        AdjustmentKind.Delivery -> delivery.value
        AdjustmentKind.Tip -> tip.value
        AdjustmentKind.Deposit -> deposit.value
    }

    /** What the switch shows: on AND it has a value (a switch that is on with 0 would change nothing). */
    fun isOn(kind: AdjustmentKind): Boolean = valueOf(kind) > 0.0 && when (kind) {
        AdjustmentKind.Tax -> vatOn
        AdjustmentKind.Service -> serviceOn
        AdjustmentKind.Discount -> discount.on
        AdjustmentKind.Delivery -> delivery.on
        AdjustmentKind.Tip -> tip.on
        AdjustmentKind.Deposit -> deposit.on
    }
}

data class ShareLine(val name: String, val share: Double, val splitCount: Int)

data class PersonShare(
    val person: Person,
    val lines: List<ShareLine>,
    val subtotal: Double,
    val service: Double,
    val vat: Double,
    val total: Double,
    val discount: Double = 0.0,
    val delivery: Double = 0.0,
    val tip: Double = 0.0,
    val deposit: Double = 0.0,
)

data class BillTotals(
    val net: Double,
    val service: Double,
    val vat: Double,
    val total: Double,
    val discount: Double = 0.0,
    val delivery: Double = 0.0,
    val tip: Double = 0.0,
    val deposit: Double = 0.0,
)
