package com.sp.orderflow.adapter

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.sp.orderflow.R
import com.sp.orderflow.databinding.ItemOrderBinding
import com.sp.orderflow.model.Order

class OrderAdapter(
    private val orders: List<Order>,
    private val onItemClick: (Order) -> Unit,
    private val onDeleteClick: (Order) -> Unit
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orders[position]
        holder.binding.apply {
            tvOrderId.text = order.id
            tvCustomerName.text = order.customerName
            tvAmount.text = order.amount
            tvStatus.text = order.status

            val statusColor = when (order.status) {
                "Pending" -> ContextCompat.getColor(root.context, R.color.orange)
                "Confirmed", "Delivered" -> ContextCompat.getColor(root.context, R.color.primary_green)
                else -> ContextCompat.getColor(root.context, R.color.black)
            }
            tvStatus.setTextColor(statusColor)

            root.setOnClickListener {
                Log.d("OrderAdapter", "Order Clicked: ${order.id}")
                onItemClick(order)
            }

            ivDelete.setOnClickListener {
                Log.d("OrderAdapter", "Delete Button Clicked for Order: ${order.id}")
                onDeleteClick(order)
            }
        }
    }

    override fun getItemCount() = orders.size
}
