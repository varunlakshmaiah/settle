package dev.oneos.launcher.service

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Where Android's own picture message service puts what it fetched, and reads the answer it sends (P-28). It passes through
 * memory and is never a file (rule 3). Not exported: only Android is given each address, for one use.
 */
class PduProvider : ContentProvider() {

    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val key = uri.lastPathSegment ?: return null
        val (read, write) = ParcelFileDescriptor.createPipe()
        if ('w' in mode) {
            // Made here too: this process may have been started again since it was asked for.
            val into = coming.computeIfAbsent(key) { CompletableFuture() }
            thread {
                val bytes = ByteArrayOutputStream()
                try {
                    ParcelFileDescriptor.AutoCloseInputStream(read).use { from ->
                        val buffer = ByteArray(16_384)
                        while (bytes.size() <= MOST) {
                            val n = from.read(buffer)
                            if (n < 0) break
                            bytes.write(buffer, 0, n)
                        }
                    }
                    into.complete(if (bytes.size() > MOST) ByteArray(0) else bytes.toByteArray())
                } catch (e: IOException) {
                    into.complete(ByteArray(0))
                }
            }
            return write
        }
        val bytes = going.remove(key)
        thread {
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(write).use { it.write(bytes ?: ByteArray(0)) }
            } catch (e: IOException) {
                // Android gave up reading it.
            }
        }
        return read
    }

    override fun getType(uri: Uri): String = "application/vnd.wap.mms-message"
    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0

    companion object {
        // Far more than any operator lets through.
        private const val MOST = 10_000_000
        private val coming = ConcurrentHashMap<String, CompletableFuture<ByteArray>>()
        private val going = ConcurrentHashMap<String, ByteArray>()

        private fun address(authority: String, key: String): Uri = Uri.parse("content://$authority/$key")

        fun expect(authority: String): Uri {
            val key = UUID.randomUUID().toString()
            coming[key] = CompletableFuture()
            return address(authority, key)
        }

        /** What came, once, or null. */
        fun take(uri: Uri): ByteArray? = try {
            coming.remove(uri.lastPathSegment.orEmpty())?.get(5, TimeUnit.SECONDS)?.takeIf { it.isNotEmpty() }
        } catch (e: java.util.concurrent.TimeoutException) {
            null
        }

        fun forget(uri: Uri) { coming.remove(uri.lastPathSegment.orEmpty()) }

        fun offer(authority: String, bytes: ByteArray): Uri {
            val key = UUID.randomUUID().toString()
            going[key] = bytes
            return address(authority, key)
        }
    }
}
