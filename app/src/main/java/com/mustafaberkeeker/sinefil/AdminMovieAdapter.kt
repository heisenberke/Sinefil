package com.mustafaberkeeker.sinefil

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.DocumentSnapshot
import java.util.Locale

class AdminMovieAdapter(
    private val movies: List<DocumentSnapshot>,
    private val onDeleteClick: (DocumentSnapshot) -> Unit
) : RecyclerView.Adapter<AdminMovieAdapter.MovieViewHolder>() {

    class MovieViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val title: TextView =
            view.findViewById(R.id.tvAdminMovieTitle)

        val details: TextView =
            view.findViewById(R.id.tvAdminMovieDetails)

        val status: TextView =
            view.findViewById(R.id.tvAdminMovieStatus)

        val btnEdit: Button =
            view.findViewById(R.id.btnEditMovie)

        val btnDelete: Button =
            view.findViewById(R.id.btnDeleteMovie)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): MovieViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_admin_movie,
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

        val title = movie.getString("title")
            ?: "İsimsiz film"

        val price = movie.getDouble("price") ?: 0.0
        val stock = movie.getLong("stock") ?: 0L

        val isPublished =
            movie.getBoolean("isPublished") == true

        holder.title.text = title

        holder.details.text = String.format(
            Locale("tr", "TR"),
            "Fiyat: %.2f TL | Stok: %d",
            price,
            stock
        )

        holder.status.text = if (isPublished) {
            "YAYINDA"
        } else {
            "YAYINDA DEĞİL"
        }

        holder.btnEdit.setOnClickListener {

            val context = holder.itemView.context

            val intent = Intent(
                context,
                EditMovieActivity::class.java
            )

            intent.putExtra("movieId", movie.id)

            context.startActivity(intent)
        }

        holder.btnDelete.setOnClickListener {
            onDeleteClick(movie)
        }
    }

    override fun getItemCount(): Int = movies.size
}
