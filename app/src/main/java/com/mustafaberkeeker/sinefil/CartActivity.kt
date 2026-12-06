
package com.mustafaberkeeker.sinefil

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import com.google.android.gms.tasks.Tasks
import java.text.NumberFormat
import java.util.Locale

class CartActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var adapter: CartAdapter
    private lateinit var tvStatus: TextView
    private lateinit var tvTotal: TextView

    private var listener: ListenerRegistration? = null
    private var requestVersion = 0
    private var isCheckingOut = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        val root = findViewById<View>(R.id.cartRoot)
        val originalTop = root.paddingTop
        val originalBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                view.paddingLeft,
                originalTop + bars.top,
                view.paddingRight,
                originalBottom + bars.bottom
            )
            insets
        }

        ViewCompat.requestApplyInsets(root)

        val back = findViewById<TextView>(R.id.tvBackToShop)
        val recycler = findViewById<RecyclerView>(R.id.recyclerCart)
        val checkout = findViewById<Button>(R.id.btnCheckout)

        tvStatus = findViewById(R.id.tvCartStatus)
        tvTotal = findViewById(R.id.tvCartTotal)

        back.setOnClickListener { finish() }

        checkout.setOnClickListener {
            if (!isCheckingOut) createOrder(checkout)
        }

        adapter = CartAdapter(
            mutableListOf(),
            onIncrease = { changeQuantity(it, 1) },
            onDecrease = { changeQuantity(it, -1) },
            onRemove = { removeItem(it) }
        )

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        val uid = auth.currentUser?.uid

        if (uid == null) {
            toast("Lütfen giriş yapın.")
            finish()
            return
        }

        checkout.isEnabled = true
        loadCart(uid)
    }

    // Sepetteki ürünleri getir
    private fun loadCart(uid: String) {
        listener = db.collection("carts")
            .document(uid)
            .collection("items")
            .addSnapshotListener(this) { snapshot, error ->

                val version = ++requestVersion

                if (error != null) {
                    tvStatus.text = "Sepet yüklenemedi."
                    return@addSnapshotListener
                }

                val documents = snapshot?.documents.orEmpty()

                if (documents.isEmpty()) {
                    showItems(emptyList())
                    return@addSnapshotListener
                }

                tvStatus.text = "Sepet güncelleniyor..."

                val result = mutableListOf<CartItem>()
                var remaining = documents.size
                var failed = false

                fun completeItem() {
                    remaining--

                    if (remaining == 0) {
                        showItems(result.sortedBy { it.title })

                        if (failed) {
                            tvStatus.text = "Bazı ürünler yüklenemedi."
                        }
                    }
                }

                documents.forEach { cartDoc ->
                    val movieId = cartDoc.id
                    val quantity = cartDoc.getLong("quantity")?.toInt() ?: 0

                    db.collection("movies").document(movieId)
                        .get()
                        .addOnSuccessListener { movie ->

                            if (version != requestVersion) {
                                return@addOnSuccessListener
                            }

                            if (movie.exists() &&
                                movie.getBoolean("isPublished") == true &&
                                quantity > 0
                            ) {
                                result.add(
                                    CartItem(
                                        movieId = movieId,
                                        title = movie.getString("title") ?: "",
                                        posterUrl = movie.getString("posterUrl") ?: "",
                                        price = movie.getDouble("price") ?: 0.0,
                                        stock = movie.getLong("stock")?.toInt() ?: 0,
                                        quantity = quantity
                                    )
                                )
                            }

                            completeItem()
                        }
                        .addOnFailureListener {
                            if (version != requestVersion) {
                                return@addOnFailureListener
                            }

                            failed = true
                            completeItem()
                        }
                }
            }
    }

    // Sepeti ekranda göster
    private fun showItems(items: List<CartItem>) {
        adapter.updateItems(items)

        val total = items.sumOf { it.price * it.quantity }
        val formatter = NumberFormat.getCurrencyInstance(Locale("tr", "TR"))

        tvTotal.text = "Toplam: ${formatter.format(total)}"

        tvStatus.text = if (items.isEmpty()) {
            "Sepetiniz boş."
        } else {
            "${items.size} farklı film sepetinizde."
        }
    }

    // Ürün adedini artır veya azalt
    private fun changeQuantity(item: CartItem, delta: Int) {
        if (isCheckingOut) return

        val uid = auth.currentUser?.uid ?: return

        val movieRef = db.collection("movies").document(item.movieId)

        val cartRef = db.collection("carts")
            .document(uid)
            .collection("items")
            .document(item.movieId)

        db.runTransaction { transaction ->
            val movie = transaction.get(movieRef)
            val cart = transaction.get(cartRef)

            if (!cart.exists() || !movie.exists() ||
                movie.getBoolean("isPublished") != true
            ) {
                throw FirebaseFirestoreException(
                    "Ürün bulunamadı.",
                    FirebaseFirestoreException.Code.ABORTED
                )
            }

            val current = cart.getLong("quantity") ?: 0L
            val next = current + delta
            val stock = movie.getLong("stock") ?: 0L

            if (next < 1 || next > stock || next > 99) {
                throw FirebaseFirestoreException(
                    "Geçersiz adet veya yetersiz stok.",
                    FirebaseFirestoreException.Code.ABORTED
                )
            }

            transaction.update(cartRef, "quantity", next)
            next

        }.addOnFailureListener {
            toast("Adet değiştirilemedi: ${it.localizedMessage}")
        }
    }

    // Ürünü sepetten kaldır
    private fun removeItem(item: CartItem) {
        if (isCheckingOut) return

        val uid = auth.currentUser?.uid ?: return

        db.collection("carts")
            .document(uid)
            .collection("items")
            .document(item.movieId)
            .delete()
            .addOnFailureListener {
                toast("Ürün kaldırılamadı.")
            }
    }

    // Sipariş oluştur
    private fun createOrder(button: Button) {
        if (isCheckingOut) return

        val uid = auth.currentUser?.uid ?: return

        isCheckingOut = true
        button.isEnabled = false
        tvStatus.text = "Sipariş hazırlanıyor..."

        val cartRef = db.collection("carts")
            .document(uid)
            .collection("items")

        cartRef.get(Source.SERVER)
            .addOnSuccessListener { cartSnapshot ->

                val cartDocs = cartSnapshot.documents

                if (cartDocs.isEmpty()) {
                    toast("Sepetiniz boş.")
                    resetCheckout(button)
                    return@addOnSuccessListener
                }

                if (cartDocs.size > 30) {
                    toast("Bir siparişte en fazla 30 farklı film olabilir.")
                    resetCheckout(button)
                    return@addOnSuccessListener
                }

                val movieTasks = cartDocs.map { cartDoc ->
                    db.collection("movies")
                        .document(cartDoc.id)
                        .get(Source.SERVER)
                }

                Tasks.whenAllSuccess<DocumentSnapshot>(movieTasks)
                    .addOnSuccessListener { movies ->

                        val orderItems = mutableListOf<Map<String, Any>>()
                        var total = 0.0
                        var valid = true

                        movies.forEachIndexed { index, movie ->
                            val cartDoc = cartDocs[index]
                            val quantity = cartDoc.getLong("quantity") ?: 0L
                            val stock = movie.getLong("stock") ?: 0L
                            val price = (movie.get("price") as? Number)
                                ?.toDouble() ?: -1.0

                            if (!movie.exists() ||
                                movie.getBoolean("isPublished") != true ||
                                quantity !in 1L..99L ||
                                quantity > stock ||
                                !price.isFinite() ||
                                price < 0
                            ) {
                                valid = false
                            } else {
                                val subtotal = price * quantity
                                total += subtotal

                                orderItems.add(
                                    mapOf(
                                        "movieId" to cartDoc.id,
                                        "title" to (movie.getString("title") ?: ""),
                                        "quantity" to quantity,
                                        "unitPrice" to price,
                                        "subtotal" to subtotal
                                    )
                                )
                            }
                        }

                        if (!valid || !total.isFinite()) {
                            toast("Sepetteki bazı filmler veya stoklar değişmiş.")
                            resetCheckout(button)
                            return@addOnSuccessListener
                        }

                        val orderRef = db.collection("orders").document()

                        val order = hashMapOf<String, Any>(
                            "userId" to uid,
                            "status" to "pending",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "items" to orderItems,
                            "totalAmount" to total,
                            "stockDeducted" to false
                        )

                        val batch = db.batch()
                        batch.set(orderRef, order)

                        cartDocs.forEach {
                            batch.delete(it.reference)
                        }

                        batch.commit()
                            .addOnSuccessListener {
                                toast("Siparişiniz oluşturuldu!")
                                resetCheckout(button)
                            }
                            .addOnFailureListener {
                                toast("Sipariş oluşturulamadı: ${it.localizedMessage}")
                                resetCheckout(button)
                            }

                    }.addOnFailureListener {
                        toast("Film bilgileri alınamadı: ${it.localizedMessage}")
                        resetCheckout(button)
                    }

            }.addOnFailureListener {
                toast("Sepet okunamadı: ${it.localizedMessage}")
                resetCheckout(button)
            }
    }

    private fun resetCheckout(button: Button) {
        isCheckingOut = false
        button.isEnabled = true
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        listener?.remove()
        super.onDestroy()
    }
}
