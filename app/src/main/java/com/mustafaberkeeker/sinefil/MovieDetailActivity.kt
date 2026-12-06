package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.util.Locale
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.firestore.FirebaseFirestoreException
import android.content.Intent

class MovieDetailActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_movie_detail)

        val detailRoot = findViewById<View>(R.id.detailRoot)

        ViewCompat.setOnApplyWindowInsetsListener(detailRoot) { view, insets ->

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

        ViewCompat.requestApplyInsets(detailRoot)

        val btnViewCart = findViewById<Button>(R.id.btnViewCart)

        btnViewCart.setOnClickListener {
            startActivity(
                Intent(this, CartActivity::class.java)
            )
        }

        db = FirebaseFirestore.getInstance()

        val tvBack = findViewById<TextView>(R.id.tvBack)
        val poster = findViewById<ImageView>(R.id.ivDetailPoster)
        val title = findViewById<TextView>(R.id.tvDetailTitle)
        val genre = findViewById<TextView>(R.id.tvDetailGenre)
        val description = findViewById<TextView>(R.id.tvDetailDescription)
        val price = findViewById<TextView>(R.id.tvDetailPrice)
        val stock = findViewById<TextView>(R.id.tvDetailStock)
        val btnAddToCart = findViewById<Button>(R.id.btnAddToCart)

        tvBack.setOnClickListener {
            finish()
        }

        val movieId = intent.getStringExtra("movieId")

        if (movieId.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Film bilgisi bulunamadı.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        if (FirebaseAuth.getInstance().currentUser == null) {
            Toast.makeText(
                this,
                "Lütfen giriş yapın.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        db.collection("movies")
            .document(movieId)
            .get()
            .addOnSuccessListener { document ->

                if (!document.exists() ||
                    document.getBoolean("isPublished") != true
                ) {
                    Toast.makeText(
                        this,
                        "Film bulunamadı veya yayından kaldırıldı.",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                    return@addOnSuccessListener
                }

                val movieTitle =
                    document.getString("title") ?: ""

                val movieGenre =
                    document.getString("genre") ?: ""

                val movieDescription =
                    document.getString("description")
                        ?.takeIf { it.isNotBlank() }
                        ?: "Bu film için henüz açıklama eklenmemiştir."

                val moviePrice =
                    document.getDouble("price") ?: 0.0

                val movieStock =
                    document.getLong("stock")?.toInt() ?: 0

                btnAddToCart.isEnabled = movieStock > 0

                btnAddToCart.setOnClickListener {
                    if (movieStock > 0) {
                        addMovieToCart(movieId, btnAddToCart)
                    }
                }

                val posterUrl =
                    document.getString("posterUrl") ?: ""

                title.text = movieTitle
                genre.text = movieGenre
                description.text = movieDescription

                val formatter =
                    NumberFormat.getCurrencyInstance(
                        Locale("tr", "TR")
                    )

                price.text = formatter.format(moviePrice)

                stock.text = if (movieStock > 0) {
                    "Stokta $movieStock adet mevcut"
                } else {
                    "Stokta yok"
                }

                // Afiş yoksa varsayılan görsel göster
                Glide.with(this)
                    .load(
                        posterUrl.takeIf { it.isNotBlank() }
                    )
                    .placeholder(
                        android.R.drawable.ic_menu_gallery
                    )
                    .fallback(
                        android.R.drawable.ic_menu_gallery
                    )
                    .error(
                        android.R.drawable.ic_menu_report_image
                    )
                    .fitCenter()
                    .into(poster)
            }
            .addOnFailureListener {

                description.text = "Film açıklaması yüklenemedi."

                Toast.makeText(
                    this,
                    "Film detayları yüklenemedi.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun addMovieToCart(
        movieId: String,
        button: Button
    ) {

        val userId = FirebaseAuth.getInstance().currentUser?.uid

        if (userId == null) {
            Toast.makeText(
                this,
                "Lütfen giriş yapın.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        button.isEnabled = false

        val cartItemRef = db.collection("carts")
            .document(userId)
            .collection("items")
            .document(movieId)

        val movieRef = db.collection("movies").document(movieId)

        db.runTransaction { transaction ->

            val movieSnapshot = transaction.get(movieRef)
            val cartSnapshot = transaction.get(cartItemRef)

            val isPublished =
                movieSnapshot.getBoolean("isPublished") == true

            val stock =
                movieSnapshot.getLong("stock") ?: 0L

            val currentQuantity =
                if (cartSnapshot.exists()) {
                    cartSnapshot.getLong("quantity") ?: 0L
                } else {
                    0L
                }

            if (!movieSnapshot.exists() ||
                !isPublished ||
                currentQuantity >= stock ||
                currentQuantity >= 99
            ) {
                throw FirebaseFirestoreException(
                    "Film stokta yok veya sepet limiti doldu.",
                    FirebaseFirestoreException.Code.ABORTED
                )
            }

            val newQuantity = currentQuantity + 1

            val cartItem = hashMapOf(
                "movieId" to movieId,
                "quantity" to newQuantity
            )

            transaction.set(cartItemRef, cartItem)

            newQuantity

        }.addOnSuccessListener { quantity ->

            Toast.makeText(
                this,
                "Sepete eklendi! Adet: $quantity",
                Toast.LENGTH_SHORT
            ).show()

            button.isEnabled = true

        }.addOnFailureListener { error ->

            Toast.makeText(
                this,
                "Sepete eklenemedi: ${error.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()

            button.isEnabled = true
        }
    }
}
