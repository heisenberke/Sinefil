package com.mustafaberkeeker.sinefil

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        val tvRegister = findViewById<TextView>(R.id.tvRegister)
        val tvForgotPassword =
            findViewById<TextView>(R.id.tvForgotPassword)

        // Kayıt ekranına geçiş
        tvRegister.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        // Giriş işlemi
        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            when {
                email.isEmpty() || password.isEmpty() -> {
                    showMessage("Lütfen tüm alanları doldurun.")
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = "Geçerli bir e-posta girin."
                }

                else -> {
                    btnLogin.isEnabled = false

                    auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener(this) { task ->

                            if (task.isSuccessful) {
                                checkUserStatus(btnLogin)
                            } else {
                                btnLogin.isEnabled = true
                                showMessage(
                                    "Giriş başarısız. E-posta veya şifrenizi kontrol edin."
                                )
                            }
                        }
                }
            }
        }

        // Şifre sıfırlama
        tvForgotPassword.setOnClickListener {

            val email = etEmail.text.toString().trim()

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = "Önce geçerli e-posta adresinizi girin."
            } else {
                auth.sendPasswordResetEmail(email)
                    .addOnSuccessListener {
                        showMessage(
                            "Hesap mevcutsa şifre sıfırlama e-postası gönderilecektir."
                        )
                    }
                    .addOnFailureListener {
                        showMessage(
                            "İşlem gerçekleştirilemedi. Daha sonra tekrar deneyin."
                        )
                    }
            }
        }
    }

    private fun checkUserStatus(btnLogin: Button) {

        val userId = auth.currentUser?.uid

        if (userId == null) {
            btnLogin.isEnabled = true
            showMessage("Kullanıcı bilgisi bulunamadı.")
            return
        }

        db.collection("users")
            .document(userId)
            .get(com.google.firebase.firestore.Source.SERVER)
            .addOnSuccessListener { document ->

                btnLogin.isEnabled = true

                if (!document.exists()) {
                    auth.signOut()
                    showMessage("Kullanıcı profili bulunamadı.")
                    return@addOnSuccessListener
                }

                val isActive = document.getBoolean("isActive") ?: false
                val role = document.getString("role")

                if (!isActive) {
                    auth.signOut()
                    showMessage("Hesabınız pasif durumdadır.")
                    return@addOnSuccessListener
                }
                when (role) {
                    "user" -> {
                        val intent = Intent(
                            this,
                            HomeActivity::class.java
                        )
                        startActivity(intent)
                        finish()
                    }
                    "admin" -> {
                        val intent = Intent(
                            this,
                            AdminActivity::class.java
                        )
                        startActivity(intent)
                        finish()
                    }
                    else -> {
                        auth.signOut()
                        showMessage("Geçersiz kullanıcı rolü.")
                    }
                }

            }
            .addOnFailureListener {
                btnLogin.isEnabled = true
                auth.signOut()
                showMessage("Kullanıcı bilgileri alınamadı.")
            }
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }

}
