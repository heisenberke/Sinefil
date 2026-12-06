
package com.mustafaberkeeker.sinefil

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.DocumentSnapshot
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import android.content.Intent
import android.widget.Button

class AdminOrderAdapter(
    private val orders: List<DocumentSnapshot>,
    private val userNames: Map<String, String>
) : RecyclerView.Adapter<AdminOrderAdapter.OrderViewHolder>() {

    private val turkishLocale = Locale("tr", "TR")

    private val currencyFormat =
        NumberFormat.getCurrencyInstance(turkishLocale)

    private val dateFormat =
        SimpleDateFormat(
            "dd.MM.yyyy - HH:mm",
            turkishLocale
        )

    class OrderViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val orderId: TextView =
            view.findViewById(R.id.tvAdminOrderId)

        val userName: TextView =
            view.findViewById(R.id.tvAdminOrderUser)

        val status: TextView =
            view.findViewById(R.id.tvAdminOrderStatus)

        val date: TextView =
            view.findViewById(R.id.tvAdminOrderDate)

        val itemCount: TextView =
            view.findViewById(R.id.tvAdminOrderItemCount)

        val total: TextView =
            view.findViewById(R.id.tvAdminOrderTotal)

        val btnDetail: Button =
            view.findViewById(R.id.btnAdminOrderDetail)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): OrderViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_admin_order,
                parent,
                false
            )

        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: OrderViewHolder,
        position: Int
    ) {

        val order = orders[position]

        val userId = order.getString("userId").orEmpty()

        val status = order.getString("status")

        val totalAmount =
            (order.get("totalAmount") as? Number)
                ?.toDouble() ?: 0.0

        val items = order.get("items") as? List<*>

        val itemCount = items?.size ?: 0

        val createdAt =
            order.getTimestamp("createdAt")?.toDate()

        val userName =
            userNames[userId] ?: "Kullanıcı bulunamadı"

        holder.orderId.text =
            "#${order.id.take(8).uppercase(Locale.ROOT)}"

        holder.userName.text = userName

        holder.date.text = if (createdAt != null) {
            dateFormat.format(createdAt)
        } else {
            "Tarih bulunamadı"
        }

        holder.itemCount.text =
            "$itemCount farklı ürün"

        holder.total.text =
            currencyFormat.format(totalAmount)

        val statusInfo = when (status) {

            "pending" ->
                Pair("BEKLEMEDE", "#FBBF24")

            "preparing" ->
                Pair("HAZIRLANIYOR", "#60A5FA")

            "shipped" ->
                Pair("KARGOLANDI", "#C084FC")

            "delivered" ->
                Pair("TESLİM EDİLDİ", "#86EFAC")

            "cancelled" ->
                Pair("İPTAL EDİLDİ", "#F87171")

            else ->
                Pair("BİLİNMİYOR", "#A1A1AA")
        }

        holder.status.text = statusInfo.first

        holder.status.setTextColor(
            Color.parseColor(statusInfo.second))

                    holder.btnDetail.setOnClickListener {

                val context = holder.itemView.context

                val intent = Intent(
                    context,
                    AdminOrderDetailActivity::class.java
                )

                intent.putExtra("orderId", order.id)

                context.startActivity(intent)
            }
    }

    override fun getItemCount(): Int = orders.size
}
