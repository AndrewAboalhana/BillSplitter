/**
 * LocalFiles.ios — app-private files in Application Support/local (blind-written; verify via TestFlight).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithBytes
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
actual class LocalFiles {
    private val dir: String by lazy {
        val base = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).firstOrNull() as? String) ?: ""
        val d = "$base/local"
        NSFileManager.defaultManager.createDirectoryAtPath(d, true, null, null)
        d
    }
    private fun path(name: String) = "$dir/${name.replace("/", "_")}"

    actual fun write(name: String, bytes: ByteArray): Boolean {
        val data = bytes.usePinned { NSData.dataWithBytes(it.addressOf(0), bytes.size.toULong()) }
        return data.writeToFile(path(name), true)
    }

    actual fun read(name: String): ByteArray? {
        val data = NSData.dataWithContentsOfFile(path(name)) ?: return null
        val size = data.length.toInt()
        if (size == 0) return ByteArray(0)
        return ByteArray(size).apply { usePinned { memcpy(it.addressOf(0), data.bytes, data.length) } }
    }

    actual fun delete(name: String) { NSFileManager.defaultManager.removeItemAtPath(path(name), null) }
}
