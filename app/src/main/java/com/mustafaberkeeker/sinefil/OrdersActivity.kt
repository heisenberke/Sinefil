package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class OrdersActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var adapter: OrderAdapter
    private lateinit var tvStatus: TextView

    private var ordersListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_orders)

        val root = findViewById<View>(R.id.ordersRoot)

        val originalTop = root.paddingTop
        val originalBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                view.paddingLeft,
                originalTop + bars.top,
                view.paddingRight,
                originalBottom + bars.bottom
            )
            insets
        }

        ViewCompat.requestApplyInsets(root)

        val back = findViewById<TextView>(R.id.tvBackFromOrders)
        val recycler = findViewById<RecyclerView>(R.id.recyclerOrders)

        tvStatus = findViewById(R.id.tvOrdersStatus)

        back.setOnClickListener { finish() }

        adapter = OrderAdapter(mutableListOf())

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        val uid = auth.currentUser?.uid

        if (uid == null) {
            tvStatus.text = "Lütfen giriş yapın."
            return
        }

        ordersListener = db.collection("orders")
            .whereEqualTo("userId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener(this) { snapshot, error ->

                if (error != null) {
                    tvStatus.text =
                        "Siparişler yüklenemedi: ${error.localizedMessage}"
                    return@addSnapshotListener
                }

                val orders = snapshot?.documents.orEmpty().mapNotNull { doc ->

                    val rawItems = doc.get("items") as? List<*>
                        ?: emptyList<Any>()

                    val items = rawItems.mapNotNull { raw ->
                        val data = raw as? Map<*, *>
                            ?: return@mapNotNull null

                        OrderItem(
                            movieId = data["movieId"] as? String ?: "",
                            title = data["title"] as? String ?: "",
                            quantity = (data["quantity"] as? Number)
                                ?.toInt() ?: 0,
                            unitPrice = (data["unitPrice"] as? Number)
                                ?.toDouble() ?: 0.0,
                            subtotal = (data["subtotal"] as? Number)
                                ?.toDouble() ?: 0.0
                        )
                    }

                    Order(
                        orderId = doc.id,
                        status = doc.getString("status") ?: "pending",
                        createdAt = doc.getTimestamp("createdAt"),
                        totalAmount = (doc.get("totalAmount") as? Number)
                            ?.toDouble() ?: 0.0,
                        items = items
                    )
                }

                adapter.updateOrders(orders)

                tvStatus.text = if (orders.isEmpty()) {
                    "Henüz siparişiniz bulunmuyor."
                } else {
                    "${orders.size} sipariş bulundu."
                }
            }
    }

    override fun onDestroy() {
        ordersListener?.remove()
        super.onDestroy()
    }
}
