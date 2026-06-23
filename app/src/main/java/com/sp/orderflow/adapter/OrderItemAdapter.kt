package com.sp.orderflow.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.sp.orderflow.R
import com.sp.orderflow.databinding.ItemOrderItemBinding
import java.util.Locale

data class OrderProduct(
    val name: String,
    val qty: String,
    val price: String,
    val variant: String = "Standard",
    val imageUrl: String? = null
)

class OrderItemAdapter(private val items: List<OrderProduct>) :
    RecyclerView.Adapter<OrderItemAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemOrderItemBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOrderItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.apply {
            tvProductName.text = item.name
            tvQuantity.text = "x${item.qty}"
            tvPrice.text = item.price
            tvVariant.text = item.variant
            
            if (!item.imageUrl.isNullOrEmpty()) {
                Glide.with(ivProduct.context)
                    .load(item.imageUrl)
                    .placeholder(R.drawable.ic_orders)
                    .into(ivProduct)
            } else {
                // Fallback for older orders without image URL
                val iconRes = when {
                    item.name.contains("Burger", true) -> R.drawable.veg_burger
                    item.name.contains("Pizza", true) -> R.drawable.ic_pizza
                    item.name.contains("Coke", true) -> R.drawable.coke_ic
                    item.name.contains("Chicken", true) -> R.drawable.ic_chicken
                    item.name.contains("French", true) -> R.drawable.ic_french
                    item.name.contains("Ice", true) -> R.drawable.ic_icecream
                    else -> R.drawable.ic_launcher_foreground
                }
                ivProduct.setImageResource(iconRes)
            }
            
            // Calculate total for this item
            val priceValue = item.price.replace("₹ ", "").replace(",", "").toDoubleOrNull() ?: 0.0
            val qtyValue = item.qty.toIntOrNull() ?: 1
            tvTotalItemPrice.text = String.format(Locale.getDefault(), "₹ %.2f", priceValue * qtyValue)
        }
    }

    override fun getItemCount() = items.size
}
