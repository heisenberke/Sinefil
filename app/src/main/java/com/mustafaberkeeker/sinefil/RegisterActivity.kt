package com.mustafaberkeeker.sinefil


import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etRegisterEmail)
        val etPassword = findViewById<EditText>(R.id.etRegisterPassword)
        val etConfirmPassword =
            findViewById<EditText>(R.id.etConfirmPassword)

        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvGoLogin = findViewById<TextView>(R.id.tvGoLogin)

        btnRegister.setOnClickListener {

            val fullName = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            when {
                fullName.isEmpty() || email.isEmpty() ||
                        password.isEmpty() || confirmPassword.isEmpty() -> {
                    showMessage("Lütfen tüm alanları doldurun.")
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = "Geçerli bir e-posta girin."
                }

                password.length < 6 -> {
                    etPassword.error = "Şifre en az 6 karakter olmalıdır."
                }

                password != confirmPassword -> {
                    etConfirmPassword.error = "Şifreler eşleşmiyor."
                }

                else -> {
                    btnRegister.isEnabled = false

                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(this) { task ->

                            if (task.isSuccessful) {

                                val userId = auth.currentUser?.uid

                                if (userId == null) {
                                    btnRegister.isEnabled = true
                                    showMessage("Kullanıcı bilgisi alınamadı.")
                                    return@addOnCompleteListener
                                }

                                val user = hashMapOf(
                                    "fullName" to fullName,
                                    "email" to email,
                                    "role" to "user",
                                    "isActive" to true
                                )

                                db.collection("users")
                                    .document(userId)
                                    .set(user)
                                    .addOnSuccessListener {

                                        showMessage("Kayıt başarılı!")

                                        auth.signOut()
                                        finish()
                                    }
                                    .addOnFailureListener { e ->
                                        btnRegister.isEnabled = true
                                        showMessage(
                                            "Profil kaydedilemedi: ${e.localizedMessage}"
                                        )
                                    }

                            } else {
                                btnRegister.isEnabled = true
                                showMessage(
                                    "Kayıt başarısız: ${task.exception?.localizedMessage}"
                                )
                            }
                        }
                }
            }
        }

        tvGoLogin.setOnClickListener {
            finish()
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
