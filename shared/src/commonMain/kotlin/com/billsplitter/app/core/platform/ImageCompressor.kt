/**
 * ImageCompressor
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/** Downscale to [maxSide] px on the longest edge, JPEG-encode, return raw JPEG bytes. */
expect fun compressToJpeg(bytes: ByteArray, maxSide: Int = 1024, quality: Int = 82): ByteArray
