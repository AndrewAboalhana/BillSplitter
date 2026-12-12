/**
 * BuildReceiptTextUseCase
 *
 * Plain-text version of the receipt, used as the share caption and the fallback when the PNG capture fails.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.domain.usecase

import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme

/** Plain-text version of the receipt for the share sheet (PNG capture comes later). */
class BuildReceiptTextUseCase {
    operator fun invoke(data: ReceiptData, theme: ReceiptTheme, caption: String, watermark: Boolean, stampText: String = ""): String = buildString {
        if (theme.emojis.isNotEmpty()) appendLine(theme.emojis.joinToString(" "))
        appendLine("🧾 Split")
        data.lines.forEach { appendLine("${it.name}: ${it.amount} ${data.currency}") }
        appendLine("— — —")
        appendLine(tr("الإجمالي: ${data.total} ${data.currency}", "Total: ${data.total} ${data.currency}"))
        if (caption.isNotBlank()) appendLine(caption.trim())
        appendLine(stampText.ifBlank { theme.stampLabel })
        if (watermark) append(com.billsplitter.app.feature.receipt.domain.model.APP_WATERMARK)
    }.trimEnd()
}
