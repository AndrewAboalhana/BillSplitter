/**
 * ReceiptPrompt
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.data.source

// Identical to the PWA prompt and now ALSO mirrored server-side in supabase/functions/scan-receipt/index.ts (the one that runs).
// Not used by the client any more; kept as the reference copy. Do not reword without re-testing on real receipts; change both together.
internal const val EXTRACT_PROMPT = """You are a receipt OCR assistant. Extract all items from this receipt image.
Return ONLY valid JSON (no explanation, no markdown, no code blocks):
{
  "merchant": "shop or restaurant name",
  "currency": "EGP",
  "items": [{"name": "item name", "qty": 1, "unitPrice": 25.50, "price": 25.50}],
  "serviceRate": 12,
  "serviceAmount": 0,
  "vatRate": 14,
  "vatAmount": 0,
  "delivery": 0,
  "discount": 0,
  "discountPercent": false,
  "tip": 0,
  "tipPercent": false,
  "deposit": 0
}
Rules:
- merchant is the shop/restaurant name printed on the receipt (short, as printed), "" if not printed
- price is a number (no currency symbols)
- read each table row straight across (Arabic receipts are right-to-left: the quantity column, often "العدد" or "الكمية", is usually on the right, then the item, unit price "س. وحدة", and line total "الإجمالي")
- qty is the quantity printed on that same row (1 if none is printed); unitPrice is that row's unit price; price is that row's line total
- check every row: unitPrice × qty must equal price; if not, re-read the row
- serviceRate and vatRate as percentage numbers (12 not 0.12), 0 if not found
- when service (or "service fee") or VAT/tax is printed only as an amount with no %, put that amount in serviceAmount / vatAmount and leave the rate 0
- delivery, tip and deposit are amounts in the receipt currency; discount is an amount, or a percentage when the receipt shows a % (then discountPercent true); tipPercent true only when the tip is printed as a %
- use 0 for anything not printed on the receipt; never guess
- do NOT list service, VAT/tax, delivery, discount, tip or deposit lines as items
- Keep item names short and clear
- If you cannot read the receipt clearly, return whatever items you can see"""
