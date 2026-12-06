package com.mustafaberkeeker.sinefil

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

class ProfileActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etNewEmail: EditText
    private lateinit var etEmailPassword: EditText
    private lateinit var etCurrentPassword: EditText
    private lateinit var etNewPassword: EditText
    private lateinit var etConfirmPassword: EditText

    private lateinit var btnUpdateProfile: Button
    private lateinit var btnChangeEmail: Button
    private lateinit var btnChangePassword: Button
    private lateinit var btnDeactivateAccount: Button

    private lateinit var tvStatus: TextView
    private lateinit var tvBack: TextView

    private var profileLoaded = false
    private var isAdmin = false
    private var processing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val root = findViewById<View>(R.id.profileRoot)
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

        etFullName = findViewById(R.id.etProfileFullName)
        etEmail = findViewById(R.id.etProfileEmail)
        etNewEmail = findViewById(R.id.etNewEmail)
        etEmailPassword = findViewById(R.id.etEmailCurrentPassword)

        etCurrentPassword = findViewById(R.id.etCurrentPassword)
        etNewPassword = findViewById(R.id.etNewPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)

        btnUpdateProfile = findViewById(R.id.btnUpdateProfile)
        btnChangeEmail = findViewById(R.id.btnChangeEmail)
        btnChangePassword = findViewById(R.id.btnChangePassword)
        btnDeactivateAccount = findViewById(R.id.btnDeactivateAccount)

        tvStatus = findViewById(R.id.tvProfileStatus)
        tvBack = findViewById(R.id.tvBackFromProfile)

        tvBack.text = "‹  GERİ DÖN"
        tvBack.setOnClickListener { finish() }

        btnUpdateProfile.setOnClickListener { updateFullName() }
        btnChangeEmail.setOnClickListener { requestEmailChange() }
        btnChangePassword.setOnClickListener { changePassword() }
        btnDeactivateAccount.setOnClickListener {
            showDeactivateConfirmation()
        }

        updateControls()
        loadProfile()
    }

    // Profil bilgilerini yükle
    private fun loadProfile() {

        val user = auth.currentUser ?: run {
            signOutAndReturn()
            return
        }

        profileLoaded = false
        updateControls()

        etEmail.setText(user.email.orEmpty())

        db.collection("users").document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                val role = document.getString("role")
                val active = document.getBoolean("isActive") == true

                if (!document.exists() || !active ||
                    role !in listOf("admin", "user")
                ) {
                    signOutAndReturn()
                    return@addOnSuccessListener
                }

                isAdmin = role == "admin"

                tvBack.text = if (isAdmin) {
                    "‹  YÖNETİM PANELİNE DÖN"
                } else {
                    "‹  MAĞAZAYA DÖN"
                }

                etFullName.setText(
                    document.getString("fullName").orEmpty()
                )

                profileLoaded = true
                tvStatus.text = "Hesap bilgileri yüklendi."

                updateControls()
                syncVerifiedEmail()
            }
            .addOnFailureListener {
                tvStatus.text = "Bilgiler yüklenemedi: ${it.localizedMessage}"
            }
    }

    // Ad soyad güncelleme
    private fun updateFullName() {

        if (!canProcess()) return

        val user = auth.currentUser ?: return
        val name = etFullName.text.toString().trim()

        if (name.length !in 2..100) {
            etFullName.error = "Ad soyad 2-100 karakter olmalı."
            return
        }

        startProcess("Bilgiler güncelleniyor...")

        db.collection("users").document(user.uid)
            .update("fullName", name)
            .addOnSuccessListener {
                etFullName.setText(name)
                finishProcess("Bilgiler başarıyla güncellendi.")
                toast("Ad soyad güncellendi!")
            }
            .addOnFailureListener {
                finishProcess("Güncelleme başarısız: ${it.localizedMessage}")
            }
    }

    // E-posta değiştirme
    private fun requestEmailChange() {

        if (!canProcess()) return

        val user = auth.currentUser ?: return
        val currentEmail = user.email ?: return

        val newEmail = etNewEmail.text.toString().trim()
        val password = etEmailPassword.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            etNewEmail.error = "Geçerli bir e-posta girin."
            return
        }

        if (newEmail.equals(currentEmail, ignoreCase = true)) {
            etNewEmail.error = "Farklı bir e-posta adresi girin."
            return
        }

        if (password.isEmpty()) {
            etEmailPassword.error = "Mevcut şifrenizi girin."
            return
        }

        startProcess("Kimlik doğrulanıyor...")

        val credential = EmailAuthProvider.getCredential(
            currentEmail, password
        )

        user.reauthenticate(credential)
            .addOnSuccessListener {

                tvStatus.text = "Doğrulama bağlantısı gönderiliyor..."

                user.verifyBeforeUpdateEmail(newEmail)
                    .addOnSuccessListener {

                        etEmailPassword.text.clear()

                        finishProcess(
                            "Yeni e-posta adresinize doğrulama bağlantısı gönderildi."
                        )

                        toast("Lütfen yeni e-posta adresinizi doğrulayın.")
                    }
                    .addOnFailureListener {
                        finishProcess(
                            "Bağlantı gönderilemedi: ${it.localizedMessage}"
                        )
                    }
            }
            .addOnFailureListener {
                finishProcess(
                    "Kimlik doğrulama başarısız: ${it.localizedMessage}"
                )
            }
    }

    // Doğrulanmış e-postayı Firestore ile eşitle
    private fun syncVerifiedEmail() {

        if (!canProcess()) return

        val user = auth.currentUser ?: return

        user.reload()
            .addOnSuccessListener {

                val refreshedUser = auth.currentUser

                if (refreshedUser == null ||
                    refreshedUser.uid != user.uid
                ) return@addOnSuccessListener

                val authEmail = refreshedUser.email
                    ?: return@addOnSuccessListener

                etEmail.setText(authEmail)

                if (!refreshedUser.isEmailVerified) {
                    return@addOnSuccessListener
                }

                refreshedUser.getIdToken(true)
                    .addOnSuccessListener {

                        val userRef = db.collection("users")
                            .document(refreshedUser.uid)

                        userRef.get(Source.SERVER)
                            .addOnSuccessListener { document ->

                                if (document.getString("email") != authEmail) {

                                    userRef.update("email", authEmail)
                                        .addOnSuccessListener {
                                            if (!processing) {
                                                tvStatus.text =
                                                    "E-posta bilgileri eşitlendi."
                                            }
                                        }
                                        .addOnFailureListener {
                                            if (!processing) {
                                                tvStatus.text =
                                                    "E-posta eşitlenemedi."
                                            }
                                        }
                                }
                            }
                    }
            }
            .addOnFailureListener {
                if (!processing) {
                    tvStatus.text = "Hesap yenilenemedi: ${it.localizedMessage}"
                }
            }
    }

    override fun onResume() {
        super.onResume()

        if (profileLoaded && !processing) {
            syncVerifiedEmail()
        }
    }

    // Şifre değiştirme
    private fun changePassword() {

        if (!canProcess()) return

        val user = auth.currentUser ?: return
        val email = user.email ?: return

        val currentPassword = etCurrentPassword.text.toString()
        val newPassword = etNewPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        if (currentPassword.isEmpty()) {
            etCurrentPassword.error = "Mevcut şifrenizi girin."
            return
        }

        if (newPassword.length < 8) {
            etNewPassword.error = "Yeni şifre en az 8 karakter olmalı."
            return
        }

        if (newPassword != confirmPassword) {
            etConfirmPassword.error = "Yeni şifreler eşleşmiyor."
            return
        }

        if (currentPassword == newPassword) {
            etNewPassword.error = "Yeni şifre eskisinden farklı olmalı."
            return
        }

        startProcess("Mevcut şifre doğrulanıyor...")

        val credential = EmailAuthProvider.getCredential(
            email, currentPassword
        )

        user.reauthenticate(credential)
            .addOnSuccessListener {

                tvStatus.text = "Yeni şifre kaydediliyor..."

                user.updatePassword(newPassword)
                    .addOnSuccessListener {

                        etCurrentPassword.text.clear()
                        etNewPassword.text.clear()
                        etConfirmPassword.text.clear()

                        finishProcess("Şifreniz başarıyla güncellendi.")
                        toast("Şifreniz değiştirildi!")
                    }
                    .addOnFailureListener {
                        finishProcess(
                            "Şifre güncellenemedi: ${it.localizedMessage}"
                        )
                    }
            }
            .addOnFailureListener {
                finishProcess(
                    "Mevcut şifre doğrulanamadı: ${it.localizedMessage}"
                )
            }
    }

    // Hesap pasifleştirme onayı
    private fun showDeactivateConfirmation() {

        if (!canProcess() || isAdmin) return

        AlertDialog.Builder(this)
            .setTitle("Hesabı Pasifleştir")
            .setMessage(
                "Hesabınızı pasifleştirmek istediğinize emin misiniz?\n\n" +
                        "Hesabınızdan çıkış yapılacak ve tekrar giriş yapamayacaksınız. " +
                        "Hesabınızı yeniden açtırmak için uygulama yöneticisiyle " +
                        "iletişime geçmeniz gerekecek."
            )
            .setNegativeButton("VAZGEÇ", null)
            .setPositiveButton("PASİFLEŞTİR") { _, _ ->
                deactivateAccount()
            }
            .show()
    }

    private fun deactivateAccount() {

        if (!canProcess() || isAdmin) return

        val user = auth.currentUser ?: return

        startProcess("Hesap pasifleştiriliyor...")

        db.collection("users").document(user.uid)
            .update("isActive", false)
            .addOnSuccessListener {
                signOutAndReturn()
            }
            .addOnFailureListener {
                finishProcess(
                    "Hesap pasifleştirilemedi: ${it.localizedMessage}"
                )
            }
    }

    // Ortak işlem kontrolleri
    private fun canProcess(): Boolean {
        return profileLoaded && !processing &&
                auth.currentUser != null
    }

    private fun updateControls() {

        val enabled = profileLoaded && !processing

        etFullName.isEnabled = enabled
        etNewEmail.isEnabled = enabled
        etEmailPassword.isEnabled = enabled
        etCurrentPassword.isEnabled = enabled
        etNewPassword.isEnabled = enabled
        etConfirmPassword.isEnabled = enabled

        btnUpdateProfile.isEnabled = enabled
        btnChangeEmail.isEnabled = enabled
        btnChangePassword.isEnabled = enabled

        btnDeactivateAccount.visibility =
            if (profileLoaded && !isAdmin) View.VISIBLE
            else View.GONE

        btnDeactivateAccount.isEnabled = enabled && !isAdmin
    }

    private fun startProcess(message: String) {
        processing = true
        tvStatus.text = message
        updateControls()
    }

    private fun finishProcess(message: String) {
        processing = false
        tvStatus.text = message
        updateControls()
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

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
