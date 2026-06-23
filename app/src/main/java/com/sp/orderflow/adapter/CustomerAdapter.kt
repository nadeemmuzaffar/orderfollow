package com.sp.orderflow.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.sp.orderflow.databinding.ItemCustomerBinding
import com.sp.orderflow.model.Customer

class CustomerAdapter(
    private val customers: List<Customer>,
    private val onItemClick: (Customer) -> Unit
) : RecyclerView.Adapter<CustomerAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemCustomerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCustomerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val customer = customers[position]
        holder.binding.apply {
            tvCustomerName.text = customer.name
            tvCustomerPhone.text = customer.phone
            tvTotalOrders.text = "Total Orders: ${customer.totalOrders}"
            
            root.setOnClickListener {
                onItemClick(customer)
            }
        }
    }

    override fun getItemCount() = customers.size
}
