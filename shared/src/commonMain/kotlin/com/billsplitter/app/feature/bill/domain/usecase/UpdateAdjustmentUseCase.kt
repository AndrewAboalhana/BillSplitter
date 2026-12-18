/**
 * UpdateAdjustmentUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.model.Adjustment
import com.billsplitter.app.feature.bill.domain.model.AdjustmentKind
import com.billsplitter.app.feature.bill.domain.repository.BillRepository

/** Switches an adjustment on/off and/or changes its value. Null arguments keep the current setting. */
class UpdateAdjustmentUseCase(private val repository: BillRepository) {
    operator fun invoke(kind: AdjustmentKind, on: Boolean? = null, value: Double? = null, percent: Boolean? = null) =
        repository.update { b ->
            fun Adjustment.next() = Adjustment(on ?: this.on, value ?: this.value, percent ?: this.percent)
            when (kind) {
                AdjustmentKind.Tax -> b.copy(vatOn = on ?: b.vatOn, vatRate = value ?: b.vatRate)
                AdjustmentKind.Service -> b.copy(serviceOn = on ?: b.serviceOn, serviceRate = value ?: b.serviceRate)
                AdjustmentKind.Discount -> b.copy(discount = b.discount.next())
                AdjustmentKind.Delivery -> b.copy(delivery = b.delivery.next().copy(percent = false))
                AdjustmentKind.Tip -> b.copy(tip = b.tip.next())
                AdjustmentKind.Deposit -> b.copy(deposit = b.deposit.next().copy(percent = false))
            }
        }
}
