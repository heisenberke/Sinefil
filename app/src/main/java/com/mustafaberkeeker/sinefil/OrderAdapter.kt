package com.mustafaberkeeker.sinefil

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import android.graphics.Color

class OrderAdapter(
    private val orders: MutableList<Order>
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val number: TextView =
            view.findViewById(R.id.tvOrderNumber)

        val date: TextView =
            view.findViewById(R.id.tvOrderDate)

        val status: TextView =
            view.findViewById(R.id.tvOrderStatus)

        val movies: TextView =
            view.findViewById(R.id.tvOrderMovies)

        val total: TextView =
            view.findViewById(R.id.tvOrderTotal)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): OrderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order, parent, false)

        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: OrderViewHolder,
        position: Int
    ) {
        val order = orders[position]

        holder.number.text =
            "Sipariş #${order.orderId.take(8).uppercase()}"

        val dateFormat = SimpleDateFormat(
            "dd MMMM yyyy • HH:mm",
            Locale("tr", "TR")
        )

        holder.date.text = order.createdAt?.let {
            dateFormat.format(it.toDate())
        } ?: "Tarih bilgisi bekleniyor"

        val statusInfo = when (order.status) {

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
            Color.parseColor(statusInfo.second)
        )


        holder.movies.text = order.items.joinToString("\n") {
            "${it.title}  × ${it.quantity}"
        }

        val formatter =
            NumberFormat.getCurrencyInstance(Locale("tr", "TR"))

        holder.total.text =
            "Toplam: ${formatter.format(order.totalAmount)}"
    }

    override fun getItemCount(): Int = orders.size

    fun updateOrders(newOrders: List<Order>) {
        orders.clear()
        orders.addAll(newOrders)
        notifyDataSetChanged()
    }
}

