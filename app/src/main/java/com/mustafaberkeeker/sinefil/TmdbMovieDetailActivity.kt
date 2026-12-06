package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import java.util.Locale

class TmdbMovieDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tmdb_movie_detail)

        val root = findViewById<View>(R.id.tmdbDetailRoot)

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                bars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(root)

        val title = intent.getStringExtra("title")
            ?: "Film adı bulunamadı"

        val originalTitle =
            intent.getStringExtra("originalTitle") ?: ""

        val overview = intent.getStringExtra("overview")
            ?.takeIf { it.isNotBlank() }
            ?: "Bu film için açıklama bulunmamaktadır."

        val releaseDate = intent.getStringExtra("releaseDate")
            ?.takeIf { it.isNotBlank() }
            ?: "Bilinmiyor"

        val rating = intent.getDoubleExtra("rating", 0.0)

        val posterPath = intent.getStringExtra("posterPath")

        findViewById<TextView>(
            R.id.tvDetailTitle
        ).text = title

        findViewById<TextView>(
            R.id.tvDetailOriginalTitle
        ).text = originalTitle

        findViewById<TextView>(
            R.id.tvDetailReleaseDate
        ).text = "Yayın tarihi: $releaseDate"

        findViewById<TextView>(
            R.id.tvDetailRating
        ).text = String.format(
            Locale.US,
            "★ %.1f / 10",
            rating
        )

        findViewById<TextView>(
            R.id.tvDetailOverview
        ).text = overview

        val poster = findViewById<ImageView>(
            R.id.ivDetailPoster
        )

        val posterUrl = posterPath
            ?.takeIf { it.isNotBlank() }
            ?.let {
                "https://image.tmdb.org/t/p/w500$it"
            }

        Glide.with(this)
            .load(posterUrl)
            .placeholder(R.color.border_gray)
            .error(R.color.border_gray)
            .fallback(R.color.border_gray)
            .into(poster)

        findViewById<Button>(
            R.id.btnBackFromTmdbDetail
        ).setOnClickListener {
            finish()
        }
    }
}
