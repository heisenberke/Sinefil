package com.mustafaberkeeker.sinefil

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.util.Locale
import com.google.firebase.firestore.FieldValue

class AdminUsersActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var tvStatus: TextView
    private lateinit var tvTotalUsers: TextView
    private lateinit var tvActiveUsers: TextView
    private lateinit var etSearchUsers: EditText
    private lateinit var rvUsers: RecyclerView

    private lateinit var btnFilterAll: Button
    private lateinit var btnFilterActive: Button
    private lateinit var btnFilterInactive: Button
    private lateinit var adapter: AdminUserAdapter

    private val allUsers = mutableListOf<DocumentSnapshot>()
    private val users = mutableListOf<DocumentSnapshot>()

    private var adminVerified = false
    private var usersLoaded = false
    private var updatingUser = false
    private var selectedFilter = "all"

    private val turkishLocale = Locale("tr", "TR")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_users)

        val root = findViewById<View>(R.id.adminUsersRoot)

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

        tvStatus = findViewById(R.id.tvUsersStatus)
        tvTotalUsers = findViewById(R.id.tvTotalUsers)
        tvActiveUsers = findViewById(R.id.tvActiveUsers)
        etSearchUsers = findViewById(R.id.etSearchUsers)
        rvUsers = findViewById(R.id.rvAdminUsers)

        btnFilterAll = findViewById(R.id.btnFilterAllUsers)
        btnFilterActive = findViewById(R.id.btnFilterActiveUsers)
        btnFilterInactive = findViewById(R.id.btnFilterInactiveUsers)

        adapter = AdminUserAdapter(
            users,
            onDeactivateClick = { showAccountConfirmation(it, false) },
            onActivateClick = { showAccountConfirmation(it, true) },
            onEditClick = { showEditDialog(it) },
            onDeleteClick = { showDeleteConfirmation(it) }
        )

        rvUsers.layoutManager = LinearLayoutManager(this)
        rvUsers.adapter = adapter

        setFilterControlsEnabled(false)

        findViewById<Button>(R.id.btnBackFromUsers)
            .setOnClickListener { finish() }

        etSearchUsers.doAfterTextChanged { applyFilters() }

        btnFilterAll.setOnClickListener { selectFilter("all") }
        btnFilterActive.setOnClickListener { selectFilter("active") }
        btnFilterInactive.setOnClickListener { selectFilter("inactive") }

        updateFilterButtons()
        checkAdminAccess()
    }

    // Yönetici yetki kontrolü
    private fun checkAdminAccess() {

        val user = auth.currentUser

        if (user == null) {
            finish()
            return
        }

        tvStatus.text = "Yönetici yetkisi kontrol ediliyor..."

        db.collection("users").document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                adminVerified = document.exists() &&
                        document.getString("role") == "admin" &&
                        document.getBoolean("isActive") == true

                if (adminVerified) {
                    loadUsers()
                } else {
                    toast("Yetkisiz erişim.")
                    finish()
                }
            }
            .addOnFailureListener {
                adminVerified = false
                tvStatus.text = "Yönetici yetkisi doğrulanamadı."
                toast("Yetki kontrolü başarısız.")
            }
    }

    // Kullanıcıları Firestore'dan getir
    private fun loadUsers() {

        if (!adminVerified) return

        usersLoaded = false
        setFilterControlsEnabled(false)
        tvStatus.text = "Kullanıcılar yükleniyor..."

        db.collection("users")
            .get(Source.SERVER)
            .addOnSuccessListener { result ->

                allUsers.clear()

                allUsers.addAll(result.documents.sortedBy {
                    it.getString("fullName").orEmpty()
                        .lowercase(turkishLocale)
                })

                usersLoaded = true

                updateUserCounters()
                setFilterControlsEnabled(true)
                applyFilters()
            }
            .addOnFailureListener {

                usersLoaded = false

                allUsers.clear()
                users.clear()
                adapter.notifyDataSetChanged()

                setFilterControlsEnabled(false)

                tvTotalUsers.text = "—"
                tvActiveUsers.text = "—"
                tvStatus.text = "Kullanıcılar yüklenemedi."

                toast("Hata: ${it.localizedMessage}")
            }
    }

    // Kullanıcı üzerinde işlem yapılabilir mi?
    private fun canManageUser(user: DocumentSnapshot): Boolean {

        return adminVerified &&
                usersLoaded &&
                !updatingUser &&
                auth.currentUser != null &&
                user.id != auth.currentUser?.uid &&
                user.getString("role") == "user"
    }

    // Kullanıcı düzenleme penceresi
    private fun showEditDialog(user: DocumentSnapshot) {

        if (!canManageUser(user)) return

        val oldName = user.getString("fullName").orEmpty()
        val email = user.getString("email") ?: "E-posta bulunamadı"

        val input = EditText(this).apply {
            hint = "Ad Soyad"
            setText(oldName)

            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_CAP_WORDS

            setSingleLine(true)
            setSelection(text.length)
        }

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            val padding = (24 * resources.displayMetrics.density).toInt()

            setPadding(padding, 0, padding, 0)
            addView(input)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Kullanıcıyı düzenle")
            .setMessage(email)
            .setView(container)
            .setNegativeButton("İPTAL", null)
            .setPositiveButton("KAYDET", null)
            .create()

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {

                val newName = input.text.toString().trim()

                if (newName.length !in 2..100) {
                    input.error = "Ad soyad 2-100 karakter olmalıdır."
                    return@setOnClickListener
                }

                if (newName == oldName) {
                    toast("Herhangi bir değişiklik yapılmadı.")
                    return@setOnClickListener
                }

                if (!canManageUser(user)) {
                    dialog.dismiss()
                    return@setOnClickListener
                }

                dialog.dismiss()

                updateUser(
                    user,
                    "fullName",
                    newName,
                    "Kullanıcı bilgileri güncellendi."
                )
            }
    }

    // Aktifleştirme ve pasifleştirme onayı
    private fun showAccountConfirmation(
        user: DocumentSnapshot,
        activate: Boolean
    ) {

        if (!canManageUser(user)) return
        if (user.getBoolean("isActive") != !activate) return

        val name = user.getString("fullName") ?: "İsimsiz kullanıcı"

        val title = if (activate) {
            "Hesap aktifleştirilsin mi?"
        } else {
            "Hesap pasifleştirilsin mi?"
        }

        val message = if (activate) {
            "$name adlı kullanıcı uygulamaya tekrar giriş yapabilecek."
        } else {
            "$name adlı kullanıcının hesabı pasifleştirilecek.\n\n" +
                    "Hesap bilgileri ve siparişleri korunacak."
        }

        val buttonText = if (activate) {
            "AKTİFLEŞTİR"
        } else {
            "PASİFLEŞTİR"
        }

        val successMessage = if (activate) {
            "Hesap başarıyla aktifleştirildi."
        } else {
            "Hesap başarıyla pasifleştirildi."
        }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("İPTAL", null)
            .setPositiveButton(buttonText) { _, _ ->
                updateUser(user, "isActive", activate, successMessage)
            }
            .show()
    }

    // Kullanıcı silme onay penceresi
    private fun showDeleteConfirmation(user: DocumentSnapshot) {

        if (!canManageUser(user)) return

        val name = user.getString("fullName") ?: "İsimsiz kullanıcı"
        val email = user.getString("email").orEmpty()

        AlertDialog.Builder(this)
            .setTitle("Hesap silinsin mi?")
            .setMessage(
                "$name\n$email\n\n" +
                        "Kullanıcının profil kaydı silinecek ve " +
                        "uygulamaya erişimi engellenecektir.\n\n" +
                        "Sipariş geçmişi korunacaktır.\n\n" +
                        "Authentication kaydı silinmeyecektir."
            )
            .setNegativeButton("İPTAL", null)
            .setPositiveButton("SİL") { _, _ ->
                deleteUser(user)
            }
            .show()
    }

    // Kullanıcı silme işlemi
    private fun deleteUser(user: DocumentSnapshot) {

        if (!canManageUser(user)) return

        updatingUser = true
        setFilterControlsEnabled(false)
        tvStatus.text = "Kullanıcı siliniyor..."

        val userRef = db.collection("users")
            .document(user.id)

        val deletedUserRef = db.collection("deletedUsers")
            .document(user.id)

        val deletedUser = hashMapOf(
            "deletedAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()

        batch.set(deletedUserRef, deletedUser)
        batch.delete(userRef)

        batch.commit()
            .addOnSuccessListener {

                updatingUser = false
                toast("Kullanıcı kaydı başarıyla silindi.")
                loadUsers()
            }
            .addOnFailureListener {

                updatingUser = false
                setFilterControlsEnabled(usersLoaded)
                tvStatus.text = "Kullanıcı silinemedi."

                toast("Hata: ${it.localizedMessage}")
            }
    }

    // Kullanıcı güncelleme işlemi
    private fun updateUser(
        user: DocumentSnapshot,
        field: String,
        value: Any,
        successMessage: String
    ) {

        if (!canManageUser(user)) return
        if (field !in listOf("fullName", "isActive")) return

        updatingUser = true
        setFilterControlsEnabled(false)
        tvStatus.text = "Kullanıcı güncelleniyor..."

        db.collection("users").document(user.id)
            .update(field, value)
            .addOnSuccessListener {

                updatingUser = false
                toast(successMessage)
                loadUsers()
            }
            .addOnFailureListener {

                updatingUser = false
                setFilterControlsEnabled(usersLoaded)

                tvStatus.text = "Kullanıcı güncellenemedi."

                toast("Hata: ${it.localizedMessage}")
            }
    }

    // Filtre seçimi
    private fun selectFilter(filter: String) {

        selectedFilter = filter
        updateFilterButtons()
        applyFilters()
    }

    // Arama ve filtreleme
    private fun applyFilters() {

        if (!adminVerified || !usersLoaded) return

        val query = etSearchUsers.text.toString().trim()

        val nameQuery = query.lowercase(turkishLocale)
        val emailQuery = query.lowercase(Locale.ROOT)

        val filtered = allUsers.filter { user ->

            val name = user.getString("fullName")
                .orEmpty().lowercase(turkishLocale)

            val email = user.getString("email")
                .orEmpty().lowercase(Locale.ROOT)

            val active = user.getBoolean("isActive") == true

            val matchesSearch =
                name.contains(nameQuery) || email.contains(emailQuery)

            val matchesFilter = when (selectedFilter) {
                "active" -> active
                "inactive" -> !active
                else -> true
            }

            matchesSearch && matchesFilter
        }

        users.clear()
        users.addAll(filtered)
        adapter.notifyDataSetChanged()

        tvStatus.text = when {
            allUsers.isEmpty() -> "Kayıtlı kullanıcı bulunamadı."
            users.isEmpty() -> "Aramana uygun kullanıcı bulunamadı."
            else -> "${users.size} / ${allUsers.size} kullanıcı listelendi."
        }
    }

    // Kullanıcı sayaçları
    private fun updateUserCounters() {

        tvTotalUsers.text = allUsers.size.toString()

        tvActiveUsers.text = allUsers.count {
            it.getBoolean("isActive") == true
        }.toString()
    }

    // Filtre kontrolleri
    private fun setFilterControlsEnabled(enabled: Boolean) {

        etSearchUsers.isEnabled = enabled
        btnFilterAll.isEnabled = enabled
        btnFilterActive.isEnabled = enabled
        btnFilterInactive.isEnabled = enabled
    }

    private fun updateFilterButtons() {

        setFilterButtonStyle(btnFilterAll, selectedFilter == "all")
        setFilterButtonStyle(btnFilterActive, selectedFilter == "active")
        setFilterButtonStyle(btnFilterInactive, selectedFilter == "inactive")
    }

    private fun setFilterButtonStyle(button: Button, selected: Boolean) {

        val background = if (selected) R.color.gold else R.color.card_bg
        val textColor = if (selected) R.color.black_bg else R.color.gold

        button.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, background)
        )

        button.setTextColor(ContextCompat.getColor(this, textColor))
    }

    private fun toast(message: String) {

        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}