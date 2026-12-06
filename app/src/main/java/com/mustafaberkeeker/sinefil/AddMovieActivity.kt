
package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

class AddMovieActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var etTitle: EditText
    private lateinit var etGenre: EditText
    private lateinit var etDescription: EditText
    private lateinit var etPrice: EditText
    private lateinit var etStock: EditText
    private lateinit var etPosterUrl: EditText
    private lateinit var cbPublished: CheckBox
    private lateinit var btnSave: Button

    private var adminVerified = false
    private var saving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_movie)

        val root = findViewById<android.view.View>(
            R.id.addMovieRoot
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

        etTitle = findViewById(R.id.etMovieTitle)
        etGenre = findViewById(R.id.etMovieGenre)
        etDescription = findViewById(R.id.etMovieDescription)
        etPrice = findViewById(R.id.etMoviePrice)
        etStock = findViewById(R.id.etMovieStock)
        etPosterUrl = findViewById(R.id.etMoviePosterUrl)
        cbPublished = findViewById(R.id.cbMoviePublished)
        btnSave = findViewById(R.id.btnSaveMovie)

        btnSave.isEnabled = false

        findViewById<Button>(
            R.id.btnCancelAddMovie
        ).setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            validateAndSaveMovie()
        }

        checkAdminAccess()
    }

    private fun checkAdminAccess() {

        val user = auth.currentUser

        if (user == null) {
            finish()
            return
        }

        db.collection("users")
            .document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                adminVerified =
                    document.exists() &&
                            document.getString("role") == "admin" &&
                            document.getBoolean("isActive") == true

                btnSave.isEnabled = adminVerified

                if (!adminVerified) {
                    Toast.makeText(
                        this,
                        "Yönetici yetkisi bulunamadı.",
                        Toast.LENGTH_LONG
                    ).show()

                    finish()
                }
            }
            .addOnFailureListener {

                Toast.makeText(
                    this,
                    "Yetki doğrulanamadı.",
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
    }

    private fun validateAndSaveMovie() {

        if (!adminVerified || saving) return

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
            etPrice.error = "Fiyat 0 ile 100000 TL arasında olmalı."
            etPrice.requestFocus()
            return
        }

        val stock = stockText.toIntOrNull()

        if (stock == null || stock < 0 || stock > 100000) {
            etStock.error = "Stok 0-100000 arasında olmalı."
            etStock.requestFocus()
            return
        }

        // Afiş URL'si artık isteğe bağlı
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

        saveMovie(
            title,
            genre,
            description,
            price,
            stock,
            posterUrl,
            isPublished
        )
    }

    private fun saveMovie(
        title: String,
        genre: String,
        description: String,
        price: Double,
        stock: Int,
        posterUrl: String,
        isPublished: Boolean
    ) {

        saving = true
        btnSave.isEnabled = false

        val movie = hashMapOf<String, Any>(
            "title" to title,
            "genre" to genre,
            "description" to description,
            "price" to price,
            "stock" to stock,
            "posterUrl" to posterUrl,
            "isPublished" to isPublished
        )

        db.collection("movies")
            .add(movie)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Film başarıyla eklendi!",
                    Toast.LENGTH_LONG
                ).show()

                setResult(RESULT_OK)
                finish()
            }
            .addOnFailureListener { exception ->

                saving = false
                btnSave.isEnabled = adminVerified

                Toast.makeText(
                    this,
                    "Film eklenemedi: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
