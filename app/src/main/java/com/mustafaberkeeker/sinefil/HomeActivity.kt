package com.mustafaberkeeker.sinefil

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
class HomeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var movieAdapter: MovieAdapter
    private lateinit var tvEmptyMovies: TextView

    private val allMovies = mutableListOf<Movie>()
    private var movieListener: ListenerRegistration? = null
    private var currentSearch = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        val homeRoot = findViewById<View>(R.id.homeRoot)

        ViewCompat.setOnApplyWindowInsetsListener(homeRoot) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                systemBars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(homeRoot)
        val btnOpenCart = findViewById<Button>(R.id.btnOpenCart)
        btnOpenCart.setOnClickListener {
            startActivity(
                Intent(this, CartActivity::class.java)
            )
        }
        val btnOpenOrders =
            findViewById<Button>(R.id.btnOpenOrders)
        btnOpenOrders.setOnClickListener {
            startActivity(
                Intent(this, OrdersActivity::class.java)
            )
        }
        val btnOpenProfile =
            findViewById<Button>(R.id.btnOpenProfile)

        findViewById<Button>(
            R.id.btnDiscoverMovies
        ).setOnClickListener {
            val intent = Intent(
                this,
                DiscoverMoviesActivity::class.java
            )
            startActivity(intent)
        }
        findViewById<Button>(
            R.id.btnCinemaNews
        ).setOnClickListener {

            val intent = Intent(
                this,
                CinemaNewsActivity::class.java
            )

            startActivity(intent)
        }

        btnOpenProfile.setOnClickListener {
            startActivity(
                Intent(this, ProfileActivity::class.java)
            )
        }

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val tvWelcome =
            findViewById<TextView>(R.id.tvWelcome)

        val btnLogout =
            findViewById<Button>(R.id.btnLogout)

        val etSearchMovie =
            findViewById<EditText>(R.id.etSearchMovie)

        val recyclerMovies =
            findViewById<RecyclerView>(R.id.recyclerMovies)

        tvEmptyMovies =
            findViewById(R.id.tvEmptyMovies)

        movieAdapter = MovieAdapter(mutableListOf()) { movie ->

            val intent = Intent(
                this,
                MovieDetailActivity::class.java
            )

            intent.putExtra("movieId", movie.id)

            startActivity(intent)
        }


        recyclerMovies.layoutManager =
            GridLayoutManager(this, 2)

        recyclerMovies.adapter = movieAdapter

        val userId = auth.currentUser?.uid

        if (userId == null) {
            goToLogin()
            return
        }

        // Kullanıcı profilini doğrula
        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->

                val isActive =
                    document.getBoolean("isActive") ?: false

                val role = document.getString("role")

                if (!document.exists() ||
                    !isActive ||
                    role !in listOf("user", "admin")
                ) {
                    auth.signOut()
                    goToLogin()
                    return@addOnSuccessListener
                }

                val fullName =
                    document.getString("fullName")
                        ?: "Sinefil Kullanıcısı"

                tvWelcome.text = "Hoş Geldin, $fullName!"

                // Profil doğrulandıktan sonra filmleri getir
                listenMovies()
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Kullanıcı profili alınamadı.",
                    Toast.LENGTH_LONG
                ).show()

                auth.signOut()
                goToLogin()
            }

        // Film arama
        etSearchMovie.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    currentSearch = s.toString()
                    filterMovies()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )

        // Çıkış
        btnLogout.setOnClickListener {
            movieListener?.remove()
            auth.signOut()
            goToLogin()
        }
    }

    private fun listenMovies() {

        movieListener?.remove()

        movieListener = db.collection("movies")
            .whereEqualTo("isPublished", true)
            .addSnapshotListener(this) { snapshot, error ->

                if (error != null) {
                    tvEmptyMovies.visibility = View.VISIBLE
                    tvEmptyMovies.text =
                        "Filmler yüklenemedi: ${error.localizedMessage}"
                    return@addSnapshotListener
                }

                allMovies.clear()

                snapshot?.documents?.forEach { document ->

                    val title =
                        document.getString("title") ?: ""

                    val genre =
                        document.getString("genre") ?: ""

                    val price =
                        document.getDouble("price") ?: 0.0

                    val stock =
                        document.getLong("stock")?.toInt() ?: 0

                    val posterUrl =
                        document.getString("posterUrl") ?: ""

                    if (title.isNotBlank()) {
                        allMovies.add(
                            Movie(
                                id = document.id,
                                title = title,
                                genre = genre,
                                price = price,
                                stock = stock,
                                posterUrl = posterUrl
                            )
                        )
                    }
                }

                allMovies.sortBy { it.title }
                filterMovies()
            }
    }

    private fun filterMovies() {

        val filtered = allMovies.filter { movie ->
            movie.title.contains(
                currentSearch,
                ignoreCase = true
            ) || movie.genre.contains(
                currentSearch,
                ignoreCase = true
            )
        }

        movieAdapter.updateMovies(filtered)

        tvEmptyMovies.visibility =
            if (filtered.isEmpty()) View.VISIBLE else View.GONE

        tvEmptyMovies.text =
            if (allMovies.isEmpty()) {
                "Henüz yayınlanan film bulunmuyor."
            } else {
                "Aramanıza uygun film bulunamadı."
            }
    }

    private fun goToLogin() {

        val intent =
            Intent(this, MainActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        movieListener?.remove()
        super.onDestroy()
    }
}
