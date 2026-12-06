// Auteurs : François de Courville, Jonatan Perret — DAA Labo 5
package ch.heigvd.iict.daa.lab5

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ImageAdapter(
    private val scope: CoroutineScope,
    private val repository: ImageRepository,
    private val onImageClick: (Bitmap) -> Unit
) : RecyclerView.Adapter<ImageAdapter.ImageViewHolder>() {

    class ImageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.image_view)
        val progress: ProgressBar = view.findViewById(R.id.progress_bar)
        var job: Job? = null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_image, parent, false)
        val holder = ImageViewHolder(view)
        view.setOnClickListener {
            // Ouvre l'image déjà affichée dans cette cellule.
            val bitmap = (holder.image.drawable as? BitmapDrawable)?.bitmap
            if (bitmap != null) onImageClick(bitmap)
        }
        return holder
    }

    override fun getItemCount() = 10_001 // Identifiants de 0 à 10 000.

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        // Une cellule réutilisée ne doit plus recevoir son ancienne image.
        holder.job?.cancel()
        holder.image.setImageDrawable(null)
        holder.progress.visibility = View.VISIBLE

        holder.job = scope.launch {
            val bitmap = repository.loadImage(position)
            if (!isActive) return@launch
            holder.image.setImageBitmap(bitmap)
            holder.progress.visibility = View.GONE
        }
    }

    override fun onViewRecycled(holder: ImageViewHolder) {
        super.onViewRecycled(holder)
        holder.job?.cancel()
        holder.job = null
    }
}
