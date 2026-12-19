/**
 * CustomThemesRepository
 *
 * Domain contract for custom themes.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.domain.repository

import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme

/** User-made themes, stored on the device. */
interface CustomThemesRepository {
    fun list(): List<ReceiptTheme>
    fun save(theme: ReceiptTheme)
    fun delete(id: String)
}
