// Auteurs : François de Courville, Jonatan Perret — DAA Labo 5
package ch.heigvd.iict.daa.lab5

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class CacheCleanWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_CACHE_DIR = "cache_dir"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val path = inputData.getString(KEY_CACHE_DIR) ?: return@withContext Result.failure()
        val directory = File(path)
        if (!directory.exists()) return@withContext Result.success()

        // Une suppression qui échoue empêche de signaler un nettoyage réussi.
        val files = directory.listFiles() ?: return@withContext Result.failure()
        var cleared = true
        for (file in files) {
            if (file.isFile && !file.delete()) cleared = false
        }
        if (cleared) Result.success() else Result.failure()
    }
}
