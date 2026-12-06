// Auteurs : François de Courville, Jonatan Perret — DAA Labo 5
package ch.heigvd.iict.daa.lab5

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var repository: ImageRepository
    private lateinit var adapter: ImageAdapter
    private var imageDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Garde la grille à l'écart des barres système.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        repository = ImageRepository(this)
        // Le scope est annulé automatiquement à la destruction de l'activité.
        adapter = ImageAdapter(lifecycleScope, repository, ::showImage)
        val gallery = findViewById<RecyclerView>(R.id.recycler_view)
        gallery.layoutManager = GridLayoutManager(this, 3)
        gallery.adapter = adapter

        val periodicWork = PeriodicWorkRequestBuilder<CacheCleanWorker>(15, TimeUnit.MINUTES)
            .setInputData(cacheDirData())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "cache_clean_periodic",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicWork
        )
    }

    override fun onDestroy() {
        imageDialog?.dismiss()
        super.onDestroy()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_clear_cache) {
            clearCache()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun cacheDirData() =
        workDataOf(CacheCleanWorker.KEY_CACHE_DIR to repository.imagesCacheDir.absolutePath)

    private fun clearCache() {
        val request = OneTimeWorkRequestBuilder<CacheCleanWorker>()
            .setInputData(cacheDirData())
            .build()
        val workManager = WorkManager.getInstance(this)
        workManager.enqueue(request)

        // Rafraîchit la grille une fois le nettoyage terminé.
        workManager.getWorkInfoByIdLiveData(request.id).observe(this) { info ->
            if (info?.state == WorkInfo.State.SUCCEEDED) {
                adapter.notifyDataSetChanged()
            }
        }
    }

    private fun showImage(bitmap: Bitmap) {
        val dialog = Dialog(this, android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val image = ImageView(this).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.BLACK)
            setOnClickListener { dialog.dismiss() }
        }
        dialog.setContentView(image)
        imageDialog = dialog
        dialog.setOnDismissListener { imageDialog = null }
        dialog.show()
    }
}
