package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CinemaNewsActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var adapter: CinemaNewsAdapter

    private val articles = mutableListOf<GNewsArticle>()

    private var activeCall: Call<GNewsResponse>? = null

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cinema_news)

        val root = findViewById<View>(R.id.cinemaNewsRoot)

        val left = root.paddingLeft
        val top = root.paddingTop
        val right = root.paddingRight
        val bottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                left + bars.left,
                top + bars.top,
                right + bars.right,
                bottom + bars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(root)

        tvStatus = findViewById(R.id.tvNewsStatus)

        progressBar = findViewById(R.id.pbCinemaNews)

        val recyclerView = findViewById<RecyclerView>(
            R.id.rvCinemaNews
        )

        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = CinemaNewsAdapter(articles)

        recyclerView.adapter = adapter

        findViewById<Button>(
            R.id.btnBackFromNews
        ).setOnClickListener {
            finish()
        }

        loadNews()
    }

    private fun loadNews() {

        val apiKey = BuildConfig.GNEWS_API_KEY

        if (apiKey.isBlank()) {
            tvStatus.text = "API anahtarı bulunamadı."
            return
        }

        progressBar.visibility = View.VISIBLE

        tvStatus.text = "Haberler yükleniyor..."

        val call = GNewsClient.api.getCinemaNews(
            apiKey = apiKey
        )

        activeCall = call

        call.enqueue(object : Callback<GNewsResponse> {

            override fun onResponse(
                call: Call<GNewsResponse>,
                response: Response<GNewsResponse>
            ) {

                if (isFinishing || isDestroyed ||
                    call.isCanceled
                ) return

                activeCall = null

                progressBar.visibility = View.GONE

                val result = response.body()

                if (response.isSuccessful && result != null) {

                    articles.clear()

                    articles.addAll(result.articles.orEmpty())

                    adapter.notifyDataSetChanged()

                    tvStatus.text = if (articles.isEmpty()) {

                        "Haber bulunamadı."

                    } else {

                        "${articles.size} haber listelendi."
                    }

                } else {

                    tvStatus.text =
                        "Haberler yüklenemedi. Hata: ${response.code()}"
                }
            }

            override fun onFailure(
                call: Call<GNewsResponse>,
                t: Throwable
            ) {

                if (isFinishing || isDestroyed ||
                    call.isCanceled
                ) return

                activeCall = null

                progressBar.visibility = View.GONE

                tvStatus.text =
                    "Haberler yüklenemedi. İnternet bağlantını kontrol et."
            }
        })
    }

    override fun onDestroy() {

        activeCall?.cancel()
        activeCall = null

        super.onDestroy()
    }
}
