package com.mustafaberkeeker.sinefil

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class CinemaNewsAdapter(
    private val articles: List<GNewsArticle>
) : RecyclerView.Adapter<CinemaNewsAdapter.NewsViewHolder>() {

    class NewsViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val image: ImageView =
            view.findViewById(R.id.ivNewsImage)

        val title: TextView =
            view.findViewById(R.id.tvNewsTitle)

        val description: TextView =
            view.findViewById(R.id.tvNewsDescription)

        val source: TextView =
            view.findViewById(R.id.tvNewsSource)

        val date: TextView =
            view.findViewById(R.id.tvNewsDate)

        val btnRead: Button =
            view.findViewById(R.id.btnReadNews)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): NewsViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cinema_news, parent, false)

        return NewsViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: NewsViewHolder,
        position: Int
    ) {

        val article = articles[position]

        holder.title.text = article.title

        holder.description.text =
            article.description ?: "Açıklama bulunamadı."

        holder.source.text = "Kaynak: ${article.source.name}"

        holder.date.text =
            "Yayın tarihi: ${article.publishedAt.take(10)}"

        Glide.with(holder.itemView)
            .load(article.image)
            .placeholder(R.color.border_gray)
            .error(R.color.border_gray)
            .fallback(R.color.border_gray)
            .centerCrop()
            .into(holder.image)

        holder.btnRead.setOnClickListener {

            val context = holder.itemView.context
            val uri = Uri.parse(article.url)

            if (uri.scheme == "https" || uri.scheme == "http") {

                try {

                    val intent = Intent(Intent.ACTION_VIEW, uri)

                    context.startActivity(intent)

                } catch (e: ActivityNotFoundException) {

                    Toast.makeText(
                        context,
                        "Haber bağlantısı açılamadı.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    override fun getItemCount(): Int {
        return articles.size
    }
}
