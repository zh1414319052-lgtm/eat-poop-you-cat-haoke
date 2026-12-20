package dev.develsinthedetails.eatpoopyoucat.utilities

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

class Gzip {
    companion object {
        private const val BUFFER_SIZE = 8192

        @Throws(IOException::class)
        fun compress(bytes: ByteArray): ByteArray {
            return ByteArrayOutputStream(bytes.size.coerceAtLeast(256)).use { outputStream ->
                GZIPOutputStream(outputStream, BUFFER_SIZE).use { gos ->
                    gos.write(bytes)
                }
                outputStream.toByteArray()
            }
        }

        @Throws(IOException::class)
        fun compress(string: String): ByteArray {
            val bytes = string.toByteArray(Charsets.UTF_8)
            return compress(bytes)
        }

        @Throws(IOException::class)
        fun compress(string: String, outputStream: OutputStream) {
            val bytes = string.toByteArray(Charsets.UTF_8)
            GZIPOutputStream(outputStream, BUFFER_SIZE).use { gos ->
                gos.write(bytes)
            }
        }

        @Throws(IOException::class)
        fun decompress(compressed: ByteArray): ByteArray {
            return ByteArrayInputStream(compressed).use { inputStream ->
                GZIPInputStream(inputStream, BUFFER_SIZE).use { gis ->
                    gis.readBytes()
                }
            }
        }

        @Throws(IOException::class)
        fun decompressToString(compressed: ByteArray): String =
            decompress(compressed).decodeToString()
    }
}
