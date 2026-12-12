/**
 * LocalFiles
 *
 * Private app files on this device (Android: filesDir, iOS: Application Support). Used for things that must never
 * leave the phone, e.g. the background photo of a saved receipt memory. Names are flat ("memory-<id>.jpg").
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

expect class LocalFiles {
    fun write(name: String, bytes: ByteArray): Boolean
    fun read(name: String): ByteArray?
    fun delete(name: String)
}
