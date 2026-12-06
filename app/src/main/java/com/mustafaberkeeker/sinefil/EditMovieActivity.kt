package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

class EditMovieActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var tvStatus: TextView
    private lateinit var etTitle: EditText
    private lateinit var etGenre: EditText
    private lateinit var etDescription: EditText
    private lateinit var etPrice: EditText
    private lateinit var etStock: EditText
    private lateinit var etPosterUrl: EditText
    private lateinit var cbPublished: CheckBox
    private lateinit var btnUpdate: Button
    private lateinit var btnCancel: Button

    // Afiş kaldırma butonu
    private lateinit var btnRemovePoster: Button

    private var movieId = ""
    private var adminVerified = false
    private var movieLoaded = false
    private var saving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_movie)

        val root = findViewById<android.view.View>(
            R.id.editMovieRoot
        )

        val left = root.paddingLeft
        val top = root.paddingTop
        val right = root.paddingRight
        val bottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                left,
                top + bars.top,
                right,
                bottom + bars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(root)

        tvStatus = findViewById(R.id.tvEditMovieStatus)
        etTitle = findViewById(R.id.etEditMovieTitle)
        etGenre = findViewById(R.id.etEditMovieGenre)
        etDescription = findViewById(R.id.etEditMovieDescription)
        etPrice = findViewById(R.id.etEditMoviePrice)
        etStock = findViewById(R.id.etEditMovieStock)
        etPosterUrl = findViewById(R.id.etEditMoviePosterUrl)
        cbPublished = findViewById(R.id.cbEditMoviePublished)
        btnUpdate = findViewById(R.id.btnUpdateMovie)
        btnCancel = findViewById(R.id.btnCancelEditMovie)

        btnRemovePoster = findViewById(R.id.btnRemovePoster)

        movieId = intent.getStringExtra("movieId") ?: ""

        btnUpdate.isEnabled = false
        btnRemovePoster.isEnabled = false

        btnCancel.setOnClickListener {
            finish()
        }

        btnUpdate.setOnClickListener {
            validateAndUpdateMovie()
        }

        // Afiş kaldırma işlemi
        btnRemovePoster.setOnClickListener {
            removePoster()
        }

        checkAdminAndLoadMovie()
    }

    private fun checkAdminAndLoadMovie() {

        val user = auth.currentUser

        if (user == null) {
            finish()
            return
        }

        if (movieId.isBlank()) {
            tvStatus.text = "Film kimliği bulunamadı."
            return
        }

        tvStatus.text = "Yönetici yetkisi kontrol ediliyor..."

        db.collection("users")
            .document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                adminVerified =
                    document.exists() &&
                            document.getString("role") == "admin" &&
                            document.getBoolean("isActive") == true

                if (adminVerified) {
                    loadMovie()
                } else {
                    Toast.makeText(
                        this,
                        "Yetkisiz erişim.",
                        Toast.LENGTH_LONG
                    ).show()

                    finish()
                }
            }
            .addOnFailureListener {
                tvStatus.text = "Yetki doğrulanamadı."
            }
    }

    private fun loadMovie() {

        tvStatus.text = "Film bilgileri yükleniyor..."

        db.collection("movies")
            .document(movieId)
            .get(Source.SERVER)
            .addOnSuccessListener { movie ->

                if (!movie.exists()) {
                    tvStatus.text = "Film bulunamadı."
                    return@addOnSuccessListener
                }

                etTitle.setText(
                    movie.getString("title") ?: ""
                )

                etGenre.setText(
                    movie.getString("genre") ?: ""
                )

                etDescription.setText(
                    movie.getString("description") ?: ""
                )

                etPrice.setText(
                    movie.getDouble("price")?.toString() ?: ""
                )

                etStock.setText(
                    movie.getLong("stock")?.toString() ?: ""
                )

                etPosterUrl.setText(
                    movie.getString("posterUrl") ?: ""
                )

                cbPublished.isChecked =
                    movie.getBoolean("isPublished") == true

                movieLoaded = true

                btnUpdate.isEnabled = adminVerified
                btnRemovePoster.isEnabled = adminVerified

                tvStatus.text = "Film bilgileri yüklendi."
            }
            .addOnFailureListener { exception ->

                tvStatus.text =
                    "Film yüklenemedi: ${exception.localizedMessage}"
            }
    }

    // Afiş URL alanını temizle
    private fun removePoster() {

        if (!adminVerified || !movieLoaded || saving) {
            return
        }

        if (etPosterUrl.text.toString().isBlank()) {

            Toast.makeText(
                this,
                "Bu film için afiş bulunmuyor.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        etPosterUrl.text.clear()
        etPosterUrl.error = null

        tvStatus.text =
            "Afiş kaldırıldı. Kaydetmek için filmi güncelle."

        Toast.makeText(
            this,
            "Afiş URL'si temizlendi.",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun validateAndUpdateMovie() {

        if (!adminVerified || !movieLoaded || saving) {
            return
        }

        val title = etTitle.text.toString().trim()
        val genre = etGenre.text.toString().trim()
        val description = etDescription.text.toString().trim()
        val priceText = etPrice.text.toString().trim()
        val stockText = etStock.text.toString().trim()
        val posterUrl = etPosterUrl.text.toString().trim()
        val isPublished = cbPublished.isChecked

        if (title.length < 2 || title.length > 150) {
            etTitle.error = "Film adı 2-150 karakter olmalı."
            etTitle.requestFocus()
            return
        }

        if (genre.isBlank() || genre.length > 100) {
            etGenre.error = "Geçerli bir film türü gir."
            etGenre.requestFocus()
            return
        }

        if (description.isBlank() || description.length > 2000) {
            etDescription.error = "Geçerli bir film açıklaması gir."
            etDescription.requestFocus()
            return
        }

        val price = priceText
            .replace(',', '.')
            .toDoubleOrNull()

        if (price == null ||
            !price.isFinite() ||
            price <= 0.0 ||
            price > 100000.0
        ) {
            etPrice.error = "Geçerli bir fiyat gir."
            etPrice.requestFocus()
            return
        }

        val stock = stockText.toIntOrNull()

        if (stock == null || stock < 0 || stock > 100000) {
            etStock.error = "Stok 0-100000 arasında olmalı."
            etStock.requestFocus()
            return
        }

        // Afiş artık isteğe bağlı
        val validPosterUrl =
            posterUrl.isEmpty() ||
                    (
                            posterUrl.startsWith("https://") &&
                                    Patterns.WEB_URL.matcher(posterUrl).matches() &&
                                    posterUrl.length <= 2048
                            )

        if (!validPosterUrl) {
            etPosterUrl.error = "Geçerli bir HTTPS afiş URL'si gir."
            etPosterUrl.requestFocus()
            return
        }

        updateMovie(
            title,
            genre,
            description,
            price,
            stock,
            posterUrl,
            isPublished
        )
    }

    private fun updateMovie(
        title: String,
        genre: String,
        description: String,
        price: Double,
        stock: Int,
        posterUrl: String,
        isPublished: Boolean
    ) {

        saving = true

        btnUpdate.isEnabled = false
        btnCancel.isEnabled = false
        btnRemovePoster.isEnabled = false

        tvStatus.text = "Değişiklikler kaydediliyor..."

        val updatedMovie = hashMapOf<String, Any>(
            "title" to title,
            "genre" to genre,
            "description" to description,
            "price" to price,
            "stock" to stock,
            "posterUrl" to posterUrl,
            "isPublished" to isPublished
        )

        db.collection("movies")
            .document(movieId)
            .update(updatedMovie)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Film başarıyla güncellendi!",
                    Toast.LENGTH_LONG
                ).show()

                setResult(RESULT_OK)
                finish()
            }
            .addOnFailureListener { exception ->

                saving = false

                btnUpdate.isEnabled = adminVerified && movieLoaded
                btnCancel.isEnabled = true
                btnRemovePoster.isEnabled = adminVerified && movieLoaded

                tvStatus.text = "Film güncellenemedi."

                Toast.makeText(
                    this,
                    "Hata: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
