
package com.mustafaberkeeker.sinefil

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.text.NumberFormat
import java.util.Locale

class MovieAdapter(
    private val movies: MutableList<Movie>,
    private val onMovieClick: (Movie) -> Unit
) : RecyclerView.Adapter<MovieAdapter.MovieViewHolder>() {

    class MovieViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val poster: ImageView =
            itemView.findViewById(R.id.ivMoviePoster)

        val title: TextView =
            itemView.findViewById(R.id.tvMovieTitle)

        val genre: TextView =
            itemView.findViewById(R.id.tvMovieGenre)

        val price: TextView =
            itemView.findViewById(R.id.tvMoviePrice)

        val stock: TextView =
            itemView.findViewById(R.id.tvMovieStock)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): MovieViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_movie, parent, false)

        return MovieViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: MovieViewHolder,
        position: Int
    ) {
        val movie = movies[position]

        holder.title.text = movie.title
        holder.genre.text = movie.genre

        val formatter =
            NumberFormat.getCurrencyInstance(Locale("tr", "TR"))

        holder.price.text = formatter.format(movie.price)

        holder.stock.text = if (movie.stock > 0) {
            "Stok: ${movie.stock}"
        } else {
            "Stokta yok"
        }

        // Afiş yoksa varsayılan görsel göster
        Glide.with(holder.itemView)
            .load(movie.posterUrl.takeIf { it.isNotBlank() })
            .placeholder(android.R.drawable.ic_menu_gallery)
            .fallback(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .centerCrop()
            .into(holder.poster)

        holder.itemView.setOnClickListener {
            onMovieClick(movie)
        }
    }

    override fun getItemCount(): Int = movies.size

    fun updateMovies(newMovies: List<Movie>) {
        movies.clear()
        movies.addAll(newMovies)
        notifyDataSetChanged()
    }
}
