package com.mustafaberkeeker.sinefil

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.text.NumberFormat
import java.util.Locale

class CartAdapter(
    private val items: MutableList<CartItem>,
    private val onIncrease: (CartItem) -> Unit,
    private val onDecrease: (CartItem) -> Unit,
    private val onRemove: (CartItem) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val poster: ImageView = view.findViewById(R.id.ivCartPoster)
        val title: TextView = view.findViewById(R.id.tvCartTitle)
        val unitPrice: TextView = view.findViewById(R.id.tvCartUnitPrice)
        val quantity: TextView = view.findViewById(R.id.tvCartQuantity)
        val subtotal: TextView = view.findViewById(R.id.tvCartSubtotal)

        val increase: Button = view.findViewById(R.id.btnIncrease)
        val decrease: Button = view.findViewById(R.id.btnDecrease)
        val remove: TextView = view.findViewById(R.id.tvRemoveItem)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CartViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cart, parent, false)

        return CartViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: CartViewHolder,
        position: Int
    ) {
        val item = items[position]
        val formatter =
            NumberFormat.getCurrencyInstance(Locale("tr", "TR"))

        holder.title.text = item.title
        holder.unitPrice.text = "${formatter.format(item.price)} / adet"
        holder.quantity.text = item.quantity.toString()
        holder.subtotal.text =
            formatter.format(item.price * item.quantity)

        holder.increase.isEnabled =
            item.quantity < item.stock && item.quantity < 99
        holder.decrease.isEnabled = item.quantity > 1

        Glide.with(holder.itemView)
            .load(item.posterUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .centerCrop()
            .into(holder.poster)

        holder.increase.setOnClickListener { onIncrease(item) }
        holder.decrease.setOnClickListener { onDecrease(item) }
        holder.remove.setOnClickListener { onRemove(item) }
    }

    override fun getItemCount(): Int = items.size

    fun updateItems(newItems: List<CartItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
