/**
 * ImageCompressor.ios
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy

// UNTESTED on device when this package was generated (no Mac available). First task on a Mac/CI: run a real scan on iOS.
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun compressToJpeg(bytes: ByteArray, maxSide: Int, quality: Int): ByteArray {
    val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
    val image = UIImage.imageWithData(data) ?: return bytes
    val (w, h) = image.size.useContents { width to height }
    val scale = minOf(1.0, maxSide.toDouble() / maxOf(w, h))
    val nw = w * scale
    val nh = h * scale
    // Redrawing also bakes in EXIF orientation.
    UIGraphicsBeginImageContextWithOptions(CGSizeMake(nw, nh), true, 1.0)
    image.drawInRect(CGRectMake(0.0, 0.0, nw, nh))
    val resized = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    val jpeg = UIImageJPEGRepresentation(resized ?: image, quality / 100.0) ?: return bytes
    return ByteArray(jpeg.length.toInt()).also { out ->
        if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), jpeg.bytes, jpeg.length) }
    }
}
