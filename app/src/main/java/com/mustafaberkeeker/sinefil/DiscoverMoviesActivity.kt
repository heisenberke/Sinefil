
package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.content.Context
import android.content.res.ColorStateList
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DiscoverMoviesActivity : AppCompatActivity() {

    private lateinit var rvTmdbMovies: RecyclerView
    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var adapter: TmdbMovieAdapter

    private lateinit var etSearch: EditText
    private lateinit var btnPopular: Button
    private lateinit var btnNowPlaying: Button
    private lateinit var btnTopRated: Button

    private val movies = mutableListOf<TmdbMovie>()

    private var activeCall: Call<TmdbMovieResponse>? = null

    private var selectedCategory = "popular"

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_discover_movies)

        val root = findViewById<View>(R.id.discoverMoviesRoot)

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

        rvTmdbMovies = findViewById(R.id.rvTmdbMovies)
        tvStatus = findViewById(R.id.tvDiscoverMoviesStatus)
        progressBar = findViewById(R.id.pbDiscoverMovies)

        etSearch = findViewById(R.id.etSearchTmdbMovies)
        btnPopular = findViewById(R.id.btnPopularMovies)
        btnNowPlaying = findViewById(R.id.btnNowPlayingMovies)
        btnTopRated = findViewById(R.id.btnTopRatedMovies)

        rvTmdbMovies.layoutManager = GridLayoutManager(this, 2)

        adapter = TmdbMovieAdapter(movies)
        rvTmdbMovies.adapter = adapter

        etSearch.isEnabled = true
        btnPopular.isEnabled = true
        btnNowPlaying.isEnabled = true
        btnTopRated.isEnabled = true

        btnPopular.setOnClickListener {
            selectCategory("popular")
        }

        btnNowPlaying.setOnClickListener {
            selectCategory("now_playing")
        }

        btnTopRated.setOnClickListener {
            selectCategory("top_rated")
        }

        etSearch.setOnEditorActionListener { _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_SEARCH) {

                val query = etSearch.text.toString().trim()

                hideKeyboard()

                if (query.isEmpty()) {
                    selectCategory(selectedCategory)
                } else {
                    updateCategoryButtons(true)
                    loadMovies(query)
                }

                true

            } else {
                false
            }
        }

        findViewById<Button>(
            R.id.btnBackFromDiscover
        ).setOnClickListener {
            finish()
        }

        selectCategory("popular")
    }

    private fun selectCategory(category: String) {

        selectedCategory = category

        etSearch.text.clear()

        hideKeyboard()

        updateCategoryButtons(false)

        loadMovies()
    }

    private fun loadMovies(query: String = "") {

        val token = BuildConfig.TMDB_ACCESS_TOKEN

        if (token.isBlank()) {
            tvStatus.text = "API erişim anahtarı bulunamadı."
            return
        }

        activeCall?.cancel()

        movies.clear()
        adapter.notifyDataSetChanged()

        progressBar.visibility = View.VISIBLE

        tvStatus.text = "Filmler yükleniyor..."

        val authorization = "Bearer $token"

        val call = if (query.isNotEmpty()) {

            TmdbClient.api.searchMovies(
                authorization = authorization,
                query = query
            )

        } else {

            when (selectedCategory) {

                "now_playing" ->
                    TmdbClient.api.getNowPlayingMovies(
                        authorization
                    )

                "top_rated" ->
                    TmdbClient.api.getTopRatedMovies(
                        authorization
                    )

                else ->
                    TmdbClient.api.getPopularMovies(
                        authorization
                    )
            }
        }

        activeCall = call

        call.enqueue(object : Callback<TmdbMovieResponse> {

            override fun onResponse(
                call: Call<TmdbMovieResponse>,
                response: Response<TmdbMovieResponse>
            ) {

                if (isFinishing || isDestroyed ||
                    call.isCanceled || call !== activeCall
                ) return

                activeCall = null

                progressBar.visibility = View.GONE

                val result = response.body()

                if (response.isSuccessful && result != null) {

                    movies.clear()
                    movies.addAll(result.results)

                    adapter.notifyDataSetChanged()

                    rvTmdbMovies.scrollToPosition(0)

                    tvStatus.text = if (movies.isEmpty()) {

                        "Film bulunamadı."

                    } else {

                        "${movies.size} film listelendi."
                    }

                } else {

                    tvStatus.text =
                        "Filmler yüklenemedi. Hata: ${response.code()}"
                }
            }

            override fun onFailure(
                call: Call<TmdbMovieResponse>,
                t: Throwable
            ) {

                if (isFinishing || isDestroyed ||
                    call.isCanceled || call !== activeCall
                ) return

                activeCall = null

                progressBar.visibility = View.GONE

                tvStatus.text =
                    "Filmler yüklenemedi. Bağlantını kontrol et."
            }
        })
    }

    private fun updateCategoryButtons(searching: Boolean) {

        val buttons = mapOf(
            "popular" to btnPopular,
            "now_playing" to btnNowPlaying,
            "top_rated" to btnTopRated
        )

        buttons.forEach { (category, button) ->

            val selected =
                category == selectedCategory && !searching

            val backgroundColor = if (selected) {
                R.color.gold
            } else {
                R.color.card_bg
            }

            val textColor = if (selected) {
                R.color.black_bg
            } else {
                R.color.gold
            }

            button.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, backgroundColor)
            )

            button.setTextColor(
                ContextCompat.getColor(this, textColor)
            )
        }
    }

    private fun hideKeyboard() {

        val keyboard = getSystemService(
            Context.INPUT_METHOD_SERVICE
        ) as InputMethodManager

        keyboard.hideSoftInputFromWindow(
            etSearch.windowToken, 0
        )

        etSearch.clearFocus()
    }

    override fun onDestroy() {

        activeCall?.cancel()
        activeCall = null

        super.onDestroy()
    }
}
