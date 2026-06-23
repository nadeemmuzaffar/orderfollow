package com.sp.orderflow.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.sp.orderflow.R
import com.sp.orderflow.adapter.OrderAdapter
import com.sp.orderflow.databinding.FragmentOrdersBinding
import com.sp.orderflow.model.Order
import com.sp.orderflow.viewmodel.OrderViewModel

class OrdersFragment : Fragment() {
    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!
    
    private val orderViewModel: OrderViewModel by activityViewModels()
    private var currentFilter = "All"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        orderViewModel.orders.observe(viewLifecycleOwner) { orders ->
            filterOrders(currentFilter, orders)
            binding.swipeRefresh.isRefreshing = false
        }

        orderViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.swipeRefresh.isRefreshing = isLoading
            if (isLoading) {
                binding.shimmerView.startShimmer()
                binding.shimmerView.visibility = View.VISIBLE
                binding.rvOrders.visibility = View.GONE
            } else {
                binding.shimmerView.stopShimmer()
                binding.shimmerView.visibility = View.GONE
                binding.rvOrders.visibility = View.VISIBLE
            }
        }

        binding.swipeRefresh.setOnRefreshListener {
            orderViewModel.fetchProducts()
            // If you had a fetchOrders, you'd call it here
            // For now, let's just use it to sync everything
        }
        
        setupTabs()
    }

    private fun setupTabs() {
        binding.tvTabAll.setOnClickListener {
            currentFilter = "All"
            filterOrders(currentFilter, orderViewModel.orders.value ?: emptyList())
            updateTabUI(binding.tvTabAll)
        }
        binding.tvTabPending.setOnClickListener {
            currentFilter = "Pending"
            filterOrders(currentFilter, orderViewModel.orders.value ?: emptyList())
            updateTabUI(binding.tvTabPending)
        }
        binding.tvTabConfirmed.setOnClickListener {
            currentFilter = "Confirmed"
            filterOrders(currentFilter, orderViewModel.orders.value ?: emptyList())
            updateTabUI(binding.tvTabConfirmed)
        }
        binding.tvTabDelivered.setOnClickListener {
            currentFilter = "Delivered"
            filterOrders(currentFilter, orderViewModel.orders.value ?: emptyList())
            updateTabUI(binding.tvTabDelivered)
        }
    }

    private fun filterOrders(status: String, allOrders: List<Order>) {
        val filteredList = if (status == "All") {
            allOrders
        } else {
            allOrders.filter { it.status == status }
        }
        setupRecyclerView(filteredList)
    }

    private fun updateTabUI(selectedTab: TextView) {
        val tabs = listOf(binding.tvTabAll, binding.tvTabPending, binding.tvTabConfirmed, binding.tvTabDelivered)
        
        tabs.forEach { tab ->
            if (tab == selectedTab) {
                tab.setBackgroundResource(R.drawable.bg_tab_selected)
                tab.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            } else {
                tab.setBackgroundResource(R.drawable.bg_tab_unselected)
                tab.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_text))
            }
        }
    }

    private fun setupRecyclerView(orders: List<Order>) {
        binding.rvOrders.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = OrderAdapter(
                orders = orders,
                onItemClick = { order ->
                    orderViewModel.selectedOrderId = order.id
                    findNavController().navigate(R.id.action_navigation_orders_to_orderDetailsFragment)
                },
                onDeleteClick = { order ->
                    showDeleteConfirmationDialog(order)
                }
            )
        }
    }

    private fun showDeleteConfirmationDialog(order: Order) {
        android.util.Log.d("OrdersFragment", "Showing Delete Dialog for Order: ${order.id}")
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Order")
            .setMessage("Are you sure you want to delete order ${order.id}?")
            .setPositiveButton("Delete") { _, _ ->
                android.util.Log.d("OrdersFragment", "Delete Confirmed for: ${order.id}")
                orderViewModel.deleteOrder(order)
                Toast.makeText(requireContext(), "Order deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel") { _, _ ->
                android.util.Log.d("OrdersFragment", "Delete Cancelled")
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
