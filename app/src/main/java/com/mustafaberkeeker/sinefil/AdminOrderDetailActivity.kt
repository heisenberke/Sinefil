
package com.mustafaberkeeker.sinefil

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

class AdminOrderDetailActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var orderId: String
    private lateinit var tvMessage: TextView
    private lateinit var tvOrderId: TextView
    private lateinit var tvOrderDate: TextView
    private lateinit var tvOrderStatus: TextView
    private lateinit var tvCustomerName: TextView
    private lateinit var tvCustomerEmail: TextView
    private lateinit var tvTotalQuantity: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var layoutOrderItems: LinearLayout
    private lateinit var btnUpdateStatus: Button

    private var adminVerified = false
    private var orderLoaded = false
    private var updatingOrder = false
    private var currentStatus = ""

    private val locale = Locale("tr", "TR")
    private val currencyFormat = NumberFormat.getCurrencyInstance(locale)
    private val dateFormat = SimpleDateFormat("dd.MM.yyyy - HH:mm", locale)

    private val statuses = linkedMapOf(
        "pending" to Pair("Beklemede", "#FBBF24"),
        "preparing" to Pair("Hazırlanıyor", "#60A5FA"),
        "shipped" to Pair("Kargolandı", "#C084FC"),
        "delivered" to Pair("Teslim edildi", "#86EFAC"),
        "cancelled" to Pair("İptal edildi", "#F87171")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_order_detail)

        val root = findViewById<View>(R.id.adminOrderDetailRoot)
        val left = root.paddingLeft
        val top = root.paddingTop
        val right = root.paddingRight
        val bottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                left + bars.left, top + bars.top,
                right + bars.right, bottom + bars.bottom
            )
            insets
        }

        ViewCompat.requestApplyInsets(root)

        tvMessage = findViewById(R.id.tvOrderDetailMessage)
        tvOrderId = findViewById(R.id.tvDetailOrderId)
        tvOrderDate = findViewById(R.id.tvDetailOrderDate)
        tvOrderStatus = findViewById(R.id.tvDetailOrderStatus)
        tvCustomerName = findViewById(R.id.tvDetailCustomerName)
        tvCustomerEmail = findViewById(R.id.tvDetailCustomerEmail)
        tvTotalQuantity = findViewById(R.id.tvDetailTotalQuantity)
        tvTotalAmount = findViewById(R.id.tvDetailTotalAmount)
        layoutOrderItems = findViewById(R.id.layoutOrderItems)
        btnUpdateStatus = findViewById(R.id.btnUpdateOrderStatus)

        btnUpdateStatus.isEnabled = false
        btnUpdateStatus.setOnClickListener { showStatusUpdateDialog() }

        findViewById<Button>(R.id.btnBackFromOrderDetail)
            .setOnClickListener { finish() }

        orderId = intent.getStringExtra("orderId").orEmpty()

        if (orderId.isBlank()) {
            toast("Sipariş bilgisi bulunamadı.")
            finish()
            return
        }

        checkAdminAccess()
    }

    // Yönetici yetkisini kontrol et
    private fun checkAdminAccess() {
        val user = auth.currentUser

        if (user == null) {
            finish()
            return
        }

        tvMessage.text = "Yönetici yetkisi kontrol ediliyor..."

        db.collection("users").document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->
                adminVerified = document.exists() &&
                        document.getString("role") == "admin" &&
                        document.getBoolean("isActive") == true

                if (adminVerified) {
                    loadOrderDetails()
                } else {
                    toast("Yetkisiz erişim.")
                    finish()
                }
            }
            .addOnFailureListener {
                adminVerified = false
                tvMessage.text = "Yönetici yetkisi doğrulanamadı."
                toast("Yetki kontrolü başarısız.")
            }
    }

    // Sipariş bilgilerini getir
    private fun loadOrderDetails() {
        if (!adminVerified) return

        orderLoaded = false
        updateStatusButton()
        tvMessage.text = "Sipariş bilgileri yükleniyor..."

        db.collection("orders").document(orderId)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->
                if (!document.exists()) {
                    toast("Sipariş bulunamadı.")
                    finish()
                    return@addOnSuccessListener
                }

                displayOrderDetails(document)
                orderLoaded = true
                updateStatusButton()

                loadCustomerDetails(
                    document.getString("userId").orEmpty()
                )
            }
            .addOnFailureListener {
                orderLoaded = false
                tvMessage.text = "Sipariş bilgileri yüklenemedi."
                toast("Hata: ${it.localizedMessage}")
            }
    }

    // Sipariş bilgilerini ekrana yazdır
    private fun displayOrderDetails(document: DocumentSnapshot) {
        tvOrderId.text = "#${document.id.take(8).uppercase(Locale.ROOT)}"

        val date = document.getTimestamp("createdAt")?.toDate()
        tvOrderDate.text =
            "Sipariş tarihi: ${date?.let { dateFormat.format(it) } ?: "Bilinmiyor"}"

        currentStatus = document.getString("status").orEmpty()
        displayOrderStatus(currentStatus)

        tvTotalAmount.text = formatPrice(document.get("totalAmount"))

        val items = document.get("items") as? List<*> ?: emptyList<Any>()
        displayOrderItems(items)
    }

    private fun displayOrderStatus(status: String) {
        val info = statuses[status] ?: Pair("Bilinmiyor", "#A1A1AA")

        tvOrderStatus.text = "Durum: ${info.first.uppercase(locale)}"
        tvOrderStatus.setTextColor(Color.parseColor(info.second))
    }

    // Siparişteki filmleri listele
    private fun displayOrderItems(items: List<*>) {
        layoutOrderItems.removeAllViews()
        var totalQuantity = 0L

        for (rawItem in items) {
            val item = rawItem as? Map<*, *> ?: continue
            val title = item["title"] as? String ?: "Bilinmeyen film"
            val quantity = (item["quantity"] as? Number)?.toLong() ?: 0L

            totalQuantity += quantity

            val view = LayoutInflater.from(this).inflate(
                R.layout.item_admin_order_detail,
                layoutOrderItems,
                false
            )

            view.findViewById<TextView>(R.id.tvDetailItemTitle).text = title

            view.findViewById<TextView>(R.id.tvDetailItemQuantity).text =
                "Adet: $quantity"

            view.findViewById<TextView>(R.id.tvDetailItemUnitPrice).text =
                "Birim fiyat: ${formatPrice(item["unitPrice"])}"

            view.findViewById<TextView>(R.id.tvDetailItemSubtotal).text =
                formatPrice(item["subtotal"])

            layoutOrderItems.addView(view)
        }

        if (layoutOrderItems.childCount == 0) {
            val message = TextView(this)
            message.text = "Siparişte ürün bulunamadı."
            message.setTextColor(Color.parseColor("#A1A1AA"))
            message.textSize = 14f
            layoutOrderItems.addView(message)
        }

        tvTotalQuantity.text = "Toplam ürün adedi: $totalQuantity"
    }

    // Müşteri bilgilerini getir
    private fun loadCustomerDetails(userId: String) {
        if (userId.isBlank()) {
            tvCustomerName.text = "Kullanıcı bulunamadı"
            tvCustomerEmail.text = "—"
            tvMessage.text = "Sipariş yüklendi, müşteri bilgisi eksik."
            return
        }

        db.collection("users").document(userId)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    tvCustomerName.text =
                        document.getString("fullName") ?: "İsimsiz kullanıcı"

                    tvCustomerEmail.text =
                        document.getString("email") ?: "—"

                    tvMessage.text = "Sipariş bilgileri yüklendi."
                } else {
                    tvCustomerName.text = "Kullanıcı bulunamadı"
                    tvCustomerEmail.text = "—"
                    tvMessage.text = "Sipariş yüklendi, müşteri bulunamadı."
                }
            }
            .addOnFailureListener {
                tvCustomerName.text = "Kullanıcı bilgisi alınamadı"
                tvCustomerEmail.text = "—"
                tvMessage.text = "Sipariş yüklendi, müşteri bilgileri alınamadı."
            }
    }

    private fun getAllowedStatuses(status: String): List<String> {
        return statuses.keys.filter { it != status }
    }

    private fun getStatusLabel(status: String): String {
        return statuses[status]?.first ?: "Bilinmiyor"
    }

    private fun updateStatusButton() {
        val allowed = getAllowedStatuses(currentStatus)

        btnUpdateStatus.isEnabled =
            adminVerified && orderLoaded && !updatingOrder && allowed.isNotEmpty()

        btnUpdateStatus.text = when {
            updatingOrder -> "GÜNCELLENİYOR..."
            orderLoaded && allowed.isEmpty() -> "DURUM DEĞİŞTİRİLEMEZ"
            else -> "SİPARİŞ DURUMUNU GÜNCELLE"
        }
    }

    // Sipariş durumu seçim penceresi
    private fun showStatusUpdateDialog() {
        if (!adminVerified || !orderLoaded || updatingOrder) return

        val allowed = getAllowedStatuses(currentStatus)
        if (allowed.isEmpty()) return

        val labels = allowed.map { getStatusLabel(it) }.toTypedArray()
        var selectedIndex = 0

        AlertDialog.Builder(this)
            .setTitle("Sipariş durumunu güncelle")
            .setSingleChoiceItems(labels, selectedIndex) { _, which ->
                selectedIndex = which
            }
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Devam et") { _, _ ->
                val newStatus = allowed[selectedIndex]

                AlertDialog.Builder(this)
                    .setTitle("Güncellemeyi onayla")
                    .setMessage(
                        "${getStatusLabel(currentStatus)} yerine " +
                                "${getStatusLabel(newStatus)} seçilecek. Onaylıyor musunuz?"
                    )
                    .setNegativeButton("Vazgeç", null)
                    .setPositiveButton("Onayla") { _, _ ->
                        updateOrderStatus(newStatus)
                    }
                    .show()
            }
            .show()
    }

    // Sipariş durumunu ve stokları güncelle
    private fun updateOrderStatus(newStatus: String) {
        if (!adminVerified || !orderLoaded || updatingOrder) return
        if (newStatus !in getAllowedStatuses(currentStatus)) return

        updatingOrder = true
        updateStatusButton()
        tvMessage.text = "Sipariş durumu güncelleniyor..."

        val orderRef = db.collection("orders").document(orderId)
        val expectedStatus = currentStatus

        db.runTransaction { transaction ->
            val order = transaction.get(orderRef)

            check(order.exists()) { "Sipariş bulunamadı." }

            val serverStatus = order.getString("status").orEmpty()

            check(serverStatus == expectedStatus) {
                "Sipariş durumu değişmiş. Lütfen tekrar deneyin."
            }

            check(newStatus in getAllowedStatuses(serverStatus)) {
                "Geçersiz durum geçişi."
            }

            val stockDeducted = order.getBoolean("stockDeducted") ?: false

            val shouldDeduct = newStatus in listOf(
                "preparing", "shipped", "delivered"
            )

            // Stok değişikliği gerekiyorsa
            if (stockDeducted != shouldDeduct) {
                val items = order.get("items") as? List<*>
                    ?: error("Sipariş ürünleri bulunamadı.")

                check(items.size in 1..30) {
                    "Geçersiz sipariş ürünleri."
                }

                val quantities = mutableMapOf<String, Long>()

                for (rawItem in items) {
                    val item = rawItem as? Map<*, *>
                        ?: error("Geçersiz ürün bilgisi.")

                    val movieId = item["movieId"] as? String
                        ?: error("Film kimliği eksik.")

                    val quantity = item["quantity"] as? Long
                        ?: error("Geçersiz ürün adedi.")

                    check(
                        movieId.isNotBlank() &&
                                !movieId.contains('/') &&
                                quantity in 1L..99L &&
                                movieId !in quantities
                    ) {
                        "Geçersiz sipariş ürünü."
                    }

                    quantities[movieId] = quantity
                }

                // Önce bütün filmleri oku ve stokları hesapla
                val stockUpdates = quantities.map { (movieId, quantity) ->
                    val movieRef = db.collection("movies").document(movieId)
                    val movie = transaction.get(movieRef)

                    check(movie.exists()) {
                        "Siparişteki film artık mevcut değil: $movieId"
                    }

                    val stock = movie.getLong("stock")
                        ?: error("Film stok bilgisi eksik.")

                    val title = movie.getString("title") ?: movieId

                    check(stock in 0L..100000L) {
                        "Geçersiz stok: $title"
                    }

                    check(!shouldDeduct || movie.getBoolean("isPublished") == true) {
                        "Film yayında değil: $title"
                    }

                    val newStock = if (shouldDeduct) {
                        stock - quantity
                    } else {
                        stock + quantity
                    }

                    check(newStock in 0L..100000L) {
                        "Yetersiz stok veya stok sınırı: $title"
                    }

                    movieRef to newStock
                }

                // Kontroller başarılıysa stokları güncelle
                stockUpdates.forEach { (movieRef, newStock) ->
                    transaction.update(movieRef, "stock", newStock)
                }
            }

            transaction.update(
                orderRef,
                mapOf(
                    "status" to newStatus,
                    "stockDeducted" to shouldDeduct
                )
            )

            newStatus

        }.addOnSuccessListener { updatedStatus ->
            updatingOrder = false
            currentStatus = updatedStatus

            displayOrderStatus(currentStatus)
            updateStatusButton()

            tvMessage.text = "Sipariş durumu başarıyla güncellendi."
            toast("Sipariş durumu güncellendi.", Toast.LENGTH_SHORT)

        }.addOnFailureListener {
            updatingOrder = false
            updateStatusButton()
            toast("Güncelleme başarısız: ${it.localizedMessage}")
            loadOrderDetails()
        }
    }

    // Para birimi biçimlendirme
    private fun formatPrice(value: Any?): String {
        return (value as? Number)?.let {
            currencyFormat.format(it.toDouble())
        } ?: "—"
    }

    // Bildirim mesajı
    private fun toast(message: String, duration: Int = Toast.LENGTH_LONG) {
        Toast.makeText(this, message, duration).show()
    }
}
