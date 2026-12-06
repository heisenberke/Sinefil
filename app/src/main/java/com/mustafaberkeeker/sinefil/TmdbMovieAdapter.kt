package com.mustafaberkeeker.sinefil

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.Locale
import android.content.Intent

class TmdbMovieAdapter(
    private val movies: List<TmdbMovie>
) : RecyclerView.Adapter<TmdbMovieAdapter.MovieViewHolder>() {

    class MovieViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        val poster: ImageView =
            itemView.findViewById(R.id.ivTmdbMoviePoster)

        val title: TextView =
            itemView.findViewById(R.id.tvTmdbMovieTitle)

        val year: TextView =
            itemView.findViewById(R.id.tvTmdbMovieYear)

        val rating: TextView =
            itemView.findViewById(R.id.tvTmdbMovieRating)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): MovieViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_tmdb_movie,
                parent,
                false
            )

        return MovieViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: MovieViewHolder,
        position: Int
    ) {

        val movie = movies[position]

        holder.title.text = movie.title

        holder.year.text =
            movie.releaseDate
                ?.takeIf { it.length >= 4 }
                ?.take(4)
                ?: "—"

        holder.rating.text = String.format(
            Locale.US,
            "★ %.1f",
            movie.voteAverage
        )

        val posterUrl = movie.posterPath
            ?.takeIf { it.isNotBlank() }
            ?.let {
                "https://image.tmdb.org/t/p/w500$it"
            }

        Glide.with(holder.itemView)
            .load(posterUrl)
            .placeholder(R.color.border_gray)
            .error(R.color.border_gray)
            .fallback(R.color.border_gray)
            .centerCrop()
            .into(holder.poster)

        holder.itemView.setOnClickListener {

            val context = holder.itemView.context

            val intent = Intent(
                context,
                TmdbMovieDetailActivity::class.java
            )

            intent.putExtra("title", movie.title)
            intent.putExtra("originalTitle", movie.originalTitle)
            intent.putExtra("overview", movie.overview)
            intent.putExtra("releaseDate", movie.releaseDate)
            intent.putExtra("rating", movie.voteAverage)
            intent.putExtra("posterPath", movie.posterPath)

            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int {

        return movies.size
    }
}
