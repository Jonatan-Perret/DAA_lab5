// Auteurs : François de Courville, Jonatan Perret — DAA Labo 5
package ch.heigvd.iict.daa.lab5

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ImageRepository(context: Context) {

    companion object {
        private const val BASE_URL = "https://daa.iict.ch/images"
        private const val CACHE_MAX_AGE_MS = 5 * 60 * 1000L
    }

    val imagesCacheDir = File(context.cacheDir, "images_cache")

    suspend fun loadImage(id: Int): Bitmap? {
        val bytes = readFromCache(id)
            ?: downloadImage(id)?.also { writeToCache(id, it) }
            ?: return null
        return decode(bytes)
    }

    private suspend fun readFromCache(id: Int): ByteArray? = withContext(Dispatchers.IO) {
        val file = File(imagesCacheDir, "$id.jpg")
        if (!file.exists() || System.currentTimeMillis() - file.lastModified() >= CACHE_MAX_AGE_MS) {
            return@withContext null
        }
        try {
            file.readBytes()
        } catch (_: IOException) {
            // Le worker a pu supprimer le fichier entre-temps.
            null
        }
    }

    private suspend fun downloadImage(id: Int): ByteArray? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = URL("$BASE_URL/$id.jpg").openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.use { it.readBytes() }
            } else {
                null
            }
        } catch (_: IOException) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private suspend fun writeToCache(id: Int, bytes: ByteArray) = withContext(Dispatchers.IO) {
        try {
            imagesCacheDir.mkdirs()
            File(imagesCacheDir, "$id.jpg").writeBytes(bytes)
        } catch (_: IOException) {
            // L'image peut quand même être affichée à partir des octets téléchargés.
        }
    }

    private suspend fun decode(bytes: ByteArray): Bitmap? = withContext(Dispatchers.Default) {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
}
