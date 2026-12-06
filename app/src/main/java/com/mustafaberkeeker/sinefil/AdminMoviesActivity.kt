package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import androidx.appcompat.app.AlertDialog
import android.widget.Toast

class AdminMoviesActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var rvMovies: RecyclerView
    private lateinit var tvStatus: TextView

    private val movies = mutableListOf<DocumentSnapshot>()
    private var deletingMovie = false
    private lateinit var adapter: AdminMovieAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_movies)

        val root = findViewById<android.view.View>(
            R.id.adminMoviesRoot
        )

        val initialLeft = root.paddingLeft
        val initialTop = root.paddingTop
        val initialRight = root.paddingRight
        val initialBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                initialLeft,
                initialTop + bars.top,
                initialRight,
                initialBottom + bars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(root)

        tvStatus = findViewById(R.id.tvMoviesStatus)
        rvMovies = findViewById(R.id.rvAdminMovies)

        adapter = AdminMovieAdapter(movies) { movie ->
            showDeleteConfirmation(movie)
        }

        rvMovies.layoutManager = LinearLayoutManager(this)
        rvMovies.adapter = adapter

        findViewById<Button>(
            R.id.btnBackToAdmin
        ).setOnClickListener {
            finish()
        }
        val btnAddMovie = findViewById<Button>(
            R.id.btnAddMovie
        )

        btnAddMovie.isEnabled = false

        btnAddMovie.setOnClickListener {
            startActivity(
                android.content.Intent(
                    this,
                    AddMovieActivity::class.java
                )
            )
        }
    }
    override fun onResume() {
        super.onResume()

        if (::adapter.isInitialized) {
            checkAdminAndLoadMovies()
        }
    }

    private fun showDeleteConfirmation(movie: DocumentSnapshot) {

        if (deletingMovie) return

        val title = movie.getString("title")
            ?: "İsimsiz film"

        val isPublished =
            movie.getBoolean("isPublished") == true

        if (isPublished) {

            AlertDialog.Builder(this)
                .setTitle("Film yayında")
                .setMessage(
                    "Bu filmi silmeden önce " +
                            "düzenleme ekranından yayından kaldırmalısın."
                )
                .setPositiveButton("TAMAM", null)
                .show()

            return
        }

        AlertDialog.Builder(this)
            .setTitle("Film silinsin mi?")
            .setMessage(
                "$title kalıcı olarak silinecek.\n\n" +
                        "Bu işlem geri alınamaz."
            )
            .setNegativeButton("İPTAL", null)
            .setPositiveButton("SİL") { _, _ ->
                deleteMovie(movie.id)
            }
            .show()
    }

    private fun deleteMovie(movieId: String) {

        if (deletingMovie) return

        deletingMovie = true

        tvStatus.text = "Film siliniyor..."

        db.collection("movies")
            .document(movieId)
            .delete()
            .addOnSuccessListener {

                deletingMovie = false

                Toast.makeText(
                    this,
                    "Film başarıyla silindi.",
                    Toast.LENGTH_LONG
                ).show()

                checkAdminAndLoadMovies()
            }
            .addOnFailureListener { exception ->

                deletingMovie = false

                tvStatus.text = "Film silinemedi."

                Toast.makeText(
                    this,
                    "Hata: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun checkAdminAndLoadMovies() {

        val user = auth.currentUser

        if (user == null) {
            finish()
            return
        }

        tvStatus.text = "Yönetici yetkisi kontrol ediliyor..."

        db.collection("users")
            .document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                val isAdmin =
                    document.getString("role") == "admin"

                val isActive =
                    document.getBoolean("isActive") == true

                if (document.exists() && isAdmin && isActive) {

                    findViewById<Button>(
                        R.id.btnAddMovie
                    ).isEnabled = true

                    loadMovies()

                } else {
                    tvStatus.text = "Yetkisiz erişim."
                    finish()
                }
            }
            .addOnFailureListener {
                tvStatus.text =
                    "Yetki doğrulanamadı: ${it.localizedMessage}"
            }
    }

    private fun loadMovies() {

        tvStatus.text = "Filmler yükleniyor..."

        db.collection("movies")
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->

                movies.clear()
                movies.addAll(snapshot.documents)

                adapter.notifyDataSetChanged()

                tvStatus.text = if (movies.isEmpty()) {
                    "Henüz film bulunmuyor."
                } else {
                    "${movies.size} film listelendi."
                }
            }
            .addOnFailureListener { exception ->
                tvStatus.text =
                    "Filmler yüklenemedi: ${exception.localizedMessage}"
            }
    }
}


