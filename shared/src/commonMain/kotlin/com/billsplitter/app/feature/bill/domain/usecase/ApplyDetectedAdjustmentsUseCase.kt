/**
 * ApplyDetectedAdjustmentsUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Adjustment
import com.billsplitter.app.feature.bill.domain.model.DetectedAdjustments
import com.billsplitter.app.feature.bill.domain.repository.BillRepository

/**
 * Puts what the scan detected into the bill. A value > 0 switches that adjustment on; a reported 0 switches it off;
 * null (the model said nothing) keeps the current setting. The user can still edit or toggle everything afterwards.
 */
class ApplyDetectedAdjustmentsUseCase(private val repository: BillRepository) {
    operator fun invoke(d: DetectedAdjustments) = repository.update { b ->
        fun Adjustment.detected(value: Double?, percent: Boolean) =
            if (value == null) this else Adjustment(on = value > 0.0, value = value.coerceAtLeast(0.0), percent = percent)
        b.copy(
            currency = d.currency ?: b.currency,
            merchant = d.merchant ?: b.merchant,
            serviceRate = d.serviceRate?.coerceAtLeast(0.0) ?: b.serviceRate,
            serviceOn = d.serviceRate?.let { it > 0.0 } ?: b.serviceOn,
            vatRate = d.vatRate?.coerceAtLeast(0.0) ?: b.vatRate,
            vatOn = d.vatRate?.let { it > 0.0 } ?: b.vatOn,
            delivery = b.delivery.detected(d.delivery, percent = false),
            discount = b.discount.detected(d.discount, d.discountPercent),
            tip = b.tip.detected(d.tip, d.tipPercent),
            deposit = b.deposit.detected(d.deposit, percent = false),
        )
    }
}
