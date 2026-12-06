package com.mustafaberkeeker.sinefil

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

class AdminActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var tvStatus: TextView
    private lateinit var buttons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        val root = findViewById<View>(R.id.adminRoot)
        val top = root.paddingTop
        val bottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                view.paddingLeft,
                top + bars.top,
                view.paddingRight,
                bottom + bars.bottom
            )
            insets
        }

        ViewCompat.requestApplyInsets(root)

        tvStatus = findViewById(R.id.tvAdminStatus)

        val btnMovies = findViewById<Button>(R.id.btnAdminMovies)
        val btnUsers = findViewById<Button>(R.id.btnAdminUsers)
        val btnOrders = findViewById<Button>(R.id.btnAdminOrders)
        val btnProfile = findViewById<Button>(R.id.btnAdminProfile)
        val btnLogout = findViewById<Button>(R.id.btnAdminLogout)

        buttons = listOf(
            btnMovies, btnUsers, btnOrders, btnProfile, btnLogout
        )

        btnMovies.setOnClickListener {
            startActivity(Intent(this, AdminMoviesActivity::class.java))
        }

        btnUsers.setOnClickListener {
            startActivity(Intent(this, AdminUsersActivity::class.java))
        }

        btnOrders.setOnClickListener {
            startActivity(Intent(this, AdminOrdersActivity::class.java))
        }

        btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        btnLogout.setOnClickListener {
            signOutAndReturn()
        }

        checkAdminAccess()
    }

    private fun checkAdminAccess() {

        val user = auth.currentUser

        if (user == null) {
            signOutAndReturn()
            return
        }

        buttons.forEach { it.isEnabled = false }
        tvStatus.text = "Yönetici yetkisi doğrulanıyor..."

        db.collection("users").document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                val isAdmin = document.exists() &&
                        document.getBoolean("isActive") == true &&
                        document.getString("role") == "admin"

                if (isAdmin) {
                    tvStatus.text = "Yönetici olarak giriş yapıldı."
                    buttons.forEach { it.isEnabled = true }
                } else {
                    signOutAndReturn()
                }
            }
            .addOnFailureListener {
                signOutAndReturn()
            }
    }

    private fun signOutAndReturn() {

        auth.signOut()

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}
