
package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import java.text.NumberFormat
import java.util.Locale

class AdminOrdersActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()

    private val db = FirebaseFirestore.getInstance()

    private lateinit var tvStatus: TextView

    private lateinit var tvTotalOrders: TextView

    private lateinit var tvPendingOrders: TextView

    private lateinit var tvDeliveredOrders: TextView

    private lateinit var tvTotalRevenue: TextView

    private lateinit var etSearchOrders: EditText

    private lateinit var spinnerOrderStatus: Spinner

    private lateinit var rvOrders: RecyclerView

    private lateinit var adapter: AdminOrderAdapter

    // Firestore'dan gelen tüm siparişler

    private val allOrders =
        mutableListOf<DocumentSnapshot>()

    // Ekranda gösterilecek siparişler

    private val orders =
        mutableListOf<DocumentSnapshot>()

    private val userNames =
        mutableMapOf<String, String>()

    private var adminVerified = false

    private var ordersLoaded = false

    private var selectedFilter = "all"

    private val turkishLocale = Locale("tr", "TR")

    private val currencyFormat =
        NumberFormat.getCurrencyInstance(turkishLocale)

    private val statusLabels = listOf(
        "Tüm siparişler",
        "Beklemede",
        "Hazırlanıyor",
        "Kargolandı",
        "Teslim edildi",
        "İptal edildi"
    )

    private val statusValues = listOf(
        "all",
        "pending",
        "preparing",
        "shipped",
        "delivered",
        "cancelled"
    )

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_admin_orders)

        val root = findViewById<View>(
            R.id.adminOrdersRoot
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
                left + bars.left,
                top + bars.top,
                right + bars.right,
                bottom + bars.bottom
            )

            insets
        }

        ViewCompat.requestApplyInsets(root)

        tvStatus = findViewById(
            R.id.tvAdminOrdersStatus
        )

        tvTotalOrders = findViewById(
            R.id.tvTotalOrders
        )

        tvPendingOrders = findViewById(
            R.id.tvPendingOrders
        )

        tvDeliveredOrders = findViewById(
            R.id.tvDeliveredOrders
        )

        tvTotalRevenue = findViewById(
            R.id.tvTotalRevenue
        )

        etSearchOrders = findViewById(
            R.id.etSearchOrders
        )

        spinnerOrderStatus = findViewById(
            R.id.spinnerOrderStatus
        )

        rvOrders = findViewById(
            R.id.rvAdminOrders
        )

        rvOrders.layoutManager =
            LinearLayoutManager(this)

        adapter = AdminOrderAdapter(
            orders,
            userNames
        )

        rvOrders.adapter = adapter

        setupStatusSpinner()

        setFilterControlsEnabled(false)

        etSearchOrders.doAfterTextChanged {

            applyFilters()
        }

        findViewById<Button>(
            R.id.btnBackFromOrders
        ).setOnClickListener {

            finish()
        }

        checkAdminAccess()
    }

    private fun setupStatusSpinner() {

        val spinnerAdapter =
            object : ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                statusLabels
            ) {

                override fun getView(
                    position: Int,
                    convertView: View?,
                    parent: ViewGroup
                ): View {

                    val view = super.getView(
                        position,
                        convertView,
                        parent
                    )

                    (view as? TextView)?.setTextColor(
                        ContextCompat.getColor(
                            this@AdminOrdersActivity,
                            R.color.gold
                        )
                    )

                    return view
                }

                override fun getDropDownView(
                    position: Int,
                    convertView: View?,
                    parent: ViewGroup
                ): View {

                    val view = super.getDropDownView(
                        position,
                        convertView,
                        parent
                    )

                    view.setBackgroundColor(
                        ContextCompat.getColor(
                            this@AdminOrdersActivity,
                            R.color.card_bg
                        )
                    )

                    (view as? TextView)?.setTextColor(
                        ContextCompat.getColor(
                            this@AdminOrdersActivity,
                            R.color.white
                        )
                    )

                    return view
                }
            }

        spinnerAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerOrderStatus.adapter = spinnerAdapter

        spinnerOrderStatus.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    selectedFilter =
                        statusValues.getOrElse(position) {
                            "all"
                        }

                    applyFilters()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                    selectedFilter = "all"

                    applyFilters()
                }
            }
    }

    private fun setFilterControlsEnabled(
        enabled: Boolean
    ) {

        etSearchOrders.isEnabled = enabled

        spinnerOrderStatus.isEnabled = enabled
    }

    private fun checkAdminAccess() {

        val user = auth.currentUser

        if (user == null) {

            finish()

            return
        }

        tvStatus.text =
            "Yönetici yetkisi kontrol ediliyor..."

        db.collection("users")
            .document(user.uid)
            .get(Source.SERVER)
            .addOnSuccessListener { document ->

                adminVerified =
                    document.exists() &&
                            document.getString("role") == "admin" &&
                            document.getBoolean("isActive") == true

                if (adminVerified) {

                    loadUserNames()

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

                adminVerified = false

                setFilterControlsEnabled(false)

                tvStatus.text =
                    "Yönetici yetkisi doğrulanamadı."

                Toast.makeText(
                    this,
                    "Yetki kontrolü başarısız.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun loadUserNames() {

        if (!adminVerified) return

        tvStatus.text =
            "Kullanıcı bilgileri yükleniyor..."

        db.collection("users")
            .get(Source.SERVER)
            .addOnSuccessListener { result ->

                userNames.clear()

                for (document in result.documents) {

                    val fullName =
                        document.getString("fullName")
                            ?: "İsimsiz kullanıcı"

                    userNames[document.id] = fullName
                }

                loadOrders()
            }
            .addOnFailureListener { exception ->

                userNames.clear()

                showLoadingError(
                    "Kullanıcı bilgileri yüklenemedi.",
                    exception
                )
            }
    }

    private fun loadOrders() {

        if (!adminVerified) return

        ordersLoaded = false

        setFilterControlsEnabled(false)

        tvStatus.text = "Siparişler yükleniyor..."

        db.collection("orders")
            .orderBy(
                "createdAt",
                Query.Direction.DESCENDING
            )
            .get(Source.SERVER)
            .addOnSuccessListener { result ->

                allOrders.clear()

                allOrders.addAll(result.documents)

                ordersLoaded = true

                updateOrderCounters()

                setFilterControlsEnabled(true)

                applyFilters()
            }
            .addOnFailureListener { exception ->

                showLoadingError(
                    "Siparişler yüklenemedi.",
                    exception
                )
            }
    }

    private fun applyFilters() {

        if (!adminVerified || !ordersLoaded) return

        val searchText =
            etSearchOrders.text.toString().trim()

        val nameSearch =
            searchText.lowercase(turkishLocale)

        val idSearch =
            searchText
                .removePrefix("#")
                .lowercase(Locale.ROOT)

        val filteredOrders = allOrders.filter { order ->

            val userId =
                order.getString("userId").orEmpty()

            val userName =
                userNames[userId].orEmpty()

            val status =
                order.getString("status")

            val matchesSearch =
                searchText.isEmpty() ||

                        userName
                            .lowercase(turkishLocale)
                            .contains(nameSearch) ||

                        (
                                idSearch.isNotEmpty() &&
                                        order.id
                                            .lowercase(Locale.ROOT)
                                            .contains(idSearch)
                                )

            val matchesFilter =
                selectedFilter == "all" ||
                        status == selectedFilter

            matchesSearch && matchesFilter
        }

        orders.clear()

        orders.addAll(filteredOrders)

        adapter.notifyDataSetChanged()

        tvStatus.text = when {

            allOrders.isEmpty() ->

                "Henüz sipariş bulunmuyor."

            orders.isEmpty() ->

                "Aramaya veya filtreye uygun sipariş bulunamadı."

            else ->

                "${orders.size} / ${allOrders.size} sipariş listelendi."
        }
    }

    private fun updateOrderCounters() {

        val totalOrders = allOrders.size

        val pendingOrders = allOrders.count {

            it.getString("status") == "pending"
        }

        val deliveredOrders = allOrders.count {

            it.getString("status") == "delivered"
        }

        val totalRevenue = allOrders
            .filter {

                it.getString("status") == "delivered"
            }
            .sumOf {

                (it.get("totalAmount") as? Number)
                    ?.toDouble() ?: 0.0
            }

        tvTotalOrders.text =
            totalOrders.toString()

        tvPendingOrders.text =
            pendingOrders.toString()

        tvDeliveredOrders.text =
            deliveredOrders.toString()

        tvTotalRevenue.text =
            currencyFormat.format(totalRevenue)
    }

    private fun showLoadingError(
        message: String,
        exception: Exception
    ) {

        ordersLoaded = false

        allOrders.clear()

        orders.clear()

        adapter.notifyDataSetChanged()

        setFilterControlsEnabled(false)

        tvTotalOrders.text = "—"

        tvPendingOrders.text = "—"

        tvDeliveredOrders.text = "—"

        tvTotalRevenue.text = "—"

        tvStatus.text = message

        Toast.makeText(
            this,
            "Hata: ${exception.localizedMessage}",
            Toast.LENGTH_LONG
        ).show()
    }
    override fun onResume() {

        super.onResume()

        if (::adapter.isInitialized && adminVerified) {

            loadOrders()
        }
    }
}
