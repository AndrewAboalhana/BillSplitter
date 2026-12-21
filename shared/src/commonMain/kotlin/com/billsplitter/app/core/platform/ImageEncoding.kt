package com.billsplitter.app.core.platform

import androidx.compose.ui.graphics.ImageBitmap

/** Encodes a captured composable to PNG bytes. Android: Bitmap.compress. iOS: Skia encodeToData. */
expect fun ImageBitmap.toPngBytes(): ByteArray
