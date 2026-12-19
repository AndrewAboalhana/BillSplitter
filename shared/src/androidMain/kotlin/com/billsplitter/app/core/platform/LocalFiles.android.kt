/**
 * LocalFiles.android — app-private files under context.filesDir/local.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import android.content.Context
import java.io.File

actual class LocalFiles(context: Context) {
    private val dir = File(context.filesDir, "local").apply { mkdirs() }
    private fun f(name: String) = File(dir, name.replace("/", "_"))
    actual fun write(name: String, bytes: ByteArray): Boolean = runCatching { f(name).writeBytes(bytes); true }.getOrDefault(false)
    actual fun read(name: String): ByteArray? = runCatching { f(name).takeIf { it.exists() }?.readBytes() }.getOrNull()
    actual fun delete(name: String) { runCatching { f(name).delete() } }
}
