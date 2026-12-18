/**
 * DetectedAdjustmentsTest
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.bill

import com.billsplitter.app.feature.bill.data.BillRepositoryImpl
import com.billsplitter.app.feature.bill.domain.model.AdjustmentKind
import com.billsplitter.app.feature.bill.domain.model.DetectedAdjustments
import com.billsplitter.app.feature.bill.domain.usecase.ApplyDetectedAdjustmentsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DetectedAdjustmentsTest {
    private val repo = BillRepositoryImpl()
    private val apply = ApplyDetectedAdjustmentsUseCase(repo)

    @Test
    fun detectedValuesSwitchAdjustmentsOnWithTheirValues() {
        apply(DetectedAdjustments("EGP", serviceRate = 12.0, vatRate = 14.0, delivery = 25.0, discount = 10.0, discountPercent = true, tip = 5.0, deposit = 50.0))
        val b = repo.bill.value
        assertEquals("EGP", b.currency)
        AdjustmentKind.entries.forEach { assertTrue(b.isOn(it), "$it should be on") }
        assertEquals(25.0, b.delivery.value); assertFalse(b.delivery.percent)
        assertTrue(b.discount.percent); assertEquals(10.0, b.discount.value)
    }

    @Test
    fun reportedZeroSwitchesOffAndNullKeepsCurrent() {
        apply(DetectedAdjustments(serviceRate = 12.0, vatRate = 14.0, delivery = 25.0))
        apply(DetectedAdjustments(serviceRate = 0.0, vatRate = null, delivery = 0.0))
        val b = repo.bill.value
        assertFalse(b.isOn(AdjustmentKind.Service))
        assertTrue(b.isOn(AdjustmentKind.Tax), "null keeps the previous VAT")
        assertFalse(b.isOn(AdjustmentKind.Delivery))
    }

    @Test
    fun switchWithoutValueIsNotShownOn() {
        assertFalse(repo.bill.value.isOn(AdjustmentKind.Tax)) // vatOn defaults to true but rate is 0
        assertEquals(listOf("الخدمة", "التوصيل"), DetectedAdjustments(serviceRate = 12.0, vatRate = 0.0, delivery = 5.0).foundNames)
    }
}
