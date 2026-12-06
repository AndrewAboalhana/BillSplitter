package com.billsplitter.app.feature.scan.data.source

// Identical to the PWA prompt and now ALSO mirrored server-side in supabase/functions/scan-receipt/index.ts (the one that runs).
// Not used by the client any more; kept as the reference copy. Do not reword without re-testing on real receipts; change both together.
internal const val EXTRACT_PROMPT = """You are a receipt OCR assistant. Extract all items from this receipt image.
Return ONLY valid JSON (no explanation, no markdown, no code blocks):
{
  "currency": "EGP",
  "items": [{"name": "item name", "price": 25.50}],
  "serviceRate": 12,
  "vatRate": 14
}
Rules:
- price is a number (no currency symbols)
- if qty > 1, multiply price × qty to get total per line
- serviceRate and vatRate as percentage numbers (12 not 0.12), 0 if not found
- Keep item names short and clear
- If you cannot read the receipt clearly, return whatever items you can see"""
