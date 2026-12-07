package com.etzitomx.app.data.local

import android.content.Context
import android.net.Uri
import com.etzitomx.app.data.model.ProfilePhotoFile
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads an image selected with Android Photo Picker and validates its real file signature.
 */
object ProfilePhotoUriReader {
    private const val MAX_IMAGE_BYTES = 10 * 1024 * 1024

    suspend fun read(context: Context, uri: Uri): ProfilePhotoFile = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)?.lowercase()
            ?: throw IllegalArgumentException("No se pudo identificar el formato de la imagen.")

        val extension = when (mimeType) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> throw IllegalArgumentException("Formato no permitido. Usa JPG, PNG o WebP.")
        }

        val bytes = resolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_IMAGE_BYTES) {
                    "La fotografía no puede superar los 10 MB."
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: throw IllegalArgumentException("No se pudo abrir la fotografía seleccionada.")

        require(bytes.isNotEmpty()) { "La fotografía está vacía." }
        require(matchesImageSignature(bytes, extension)) {
            "El contenido del archivo no coincide con su formato de imagen."
        }

        ProfilePhotoFile(bytes = bytes, extension = extension)
    }

    private fun matchesImageSignature(bytes: ByteArray, extension: String): Boolean {
        return when (extension) {
            "jpg" -> bytes.size >= 3 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xD8.toByte() &&
                bytes[2] == 0xFF.toByte()
            "png" -> bytes.size >= 8 &&
                bytes.copyOfRange(0, 8).contentEquals(
                    byteArrayOf(
                        0x89.toByte(), 0x50, 0x4E, 0x47,
                        0x0D, 0x0A, 0x1A, 0x0A
                    )
                )
            "webp" -> bytes.size >= 12 &&
                String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP"
            else -> false
        }
    }
}
