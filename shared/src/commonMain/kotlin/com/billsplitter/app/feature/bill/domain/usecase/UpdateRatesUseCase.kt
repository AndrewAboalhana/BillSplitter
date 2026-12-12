/**
 * UpdateRatesUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill.domain.usecase

import com.billsplitter.app.feature.bill.domain.repository.BillRepository

class UpdateRatesUseCase(private val repository: BillRepository) {
    operator fun invoke(serviceRate: Double? = null, vatRate: Double? = null, currency: String? = null) =
        repository.update {
            it.copy(
                serviceRate = serviceRate ?: it.serviceRate,
                vatRate = vatRate ?: it.vatRate,
                currency = currency ?: it.currency,
            )
        }
}
