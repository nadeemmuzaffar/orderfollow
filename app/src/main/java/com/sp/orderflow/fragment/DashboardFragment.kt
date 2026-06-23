package com.sp.orderflow.fragment

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayoutMediator
import com.sp.orderflow.R
import com.sp.orderflow.adapter.OrderAdapter
import com.sp.orderflow.adapter.SliderAdapter
import com.sp.orderflow.databinding.FragmentDashboardBinding
import com.sp.orderflow.viewmodel.OrderViewModel
import java.util.Locale

class DashboardFragment : Fragment() {
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val orderViewModel: OrderViewModel by activityViewModels()
    private val sliderHandler = Handler(Looper.getMainLooper())
    private lateinit var sliderRunnable: Runnable
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    @SuppressLint("SetTextI18n")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        orderViewModel.banners.observe(viewLifecycleOwner) { banners ->
            if (banners.isNotEmpty()) {
                setupSlider(banners.map { it.image })
            }
        }

        orderViewModel.orders.observe(viewLifecycleOwner) { orders ->
            updateStats(orders)
            setupRecyclerView(orders)
            updateGraph(orders)
        }

        orderViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            if (isLoading) {
                binding.shimmerView.startShimmer()
                binding.shimmerView.visibility = View.VISIBLE
                binding.rvRecentOrders.visibility = View.GONE
            } else {
                binding.shimmerView.stopShimmer()
                binding.shimmerView.visibility = View.GONE
                binding.rvRecentOrders.visibility = View.VISIBLE
            }
        }
        binding.tvActiveChats.text = "12"
        binding.tvAbandonedCarts.text = "5"
        binding.tvSupportTickets.text = "3"
    }

    private fun setupSlider(sliderImages: List<String>) {
        val sliderAdapter = SliderAdapter(sliderImages)
        binding.viewPagerSlider.adapter = sliderAdapter

        // Re-attach TabLayoutMediator if it was already attached
        try {
            TabLayoutMediator(binding.tabIndicator, binding.viewPagerSlider) { _, _ -> }.attach()
        } catch (e: Exception) {}
        
        if (::sliderRunnable.isInitialized) {
            sliderHandler.removeCallbacks(sliderRunnable)
        }
        
        sliderRunnable = Runnable {
            if (_binding != null) {
                val currentItem = binding.viewPagerSlider.currentItem
                val nextItem = if (currentItem == sliderImages.size - 1) 0 else currentItem + 1
                binding.viewPagerSlider.setCurrentItem(nextItem, true)
                sliderHandler.postDelayed(sliderRunnable, 3000)
            }
        }
        sliderHandler.postDelayed(sliderRunnable, 3000)
    }
    
    private fun updateStats(orders: List<com.sp.orderflow.model.Order>) {
        val totalOrders = orders.size
        
        var totalSales = 0.0
        orders.forEach { order ->
            val amount = order.amount.replace("₹ ", "").replace(",", "").toDoubleOrNull() ?: 0.0
            totalSales += amount
        }

        binding.tvTotalOrders.text = totalOrders.toString()
        binding.tvSalesValue.text = String.format(Locale.getDefault(), "₹ %.0f", totalSales)
        val waOrders = (totalOrders * 0.7).toInt() // Assume 70% from WhatsApp
        val waSales = totalSales * 0.6
        binding.tvWhatsAppSales.text = String.format(Locale.getDefault(), "WhatsApp: ₹ %.0f (%d orders)", waSales, waOrders)
    }

    private fun updateGraph(orders: List<com.sp.orderflow.model.Order>) {
        val points = if (orders.isEmpty()) {
            listOf(0.2f, 0.4f, 0.3f, 0.6f, 0.5f, 0.7f, 0.6f, 0.8f)
        } else {
            val basePoints = mutableListOf(0.2f, 0.3f, 0.25f, 0.45f, 0.4f, 0.6f)
            val salesRatio = (orders.size.toFloat() / 20f).coerceIn(0.1f, 0.3f)
            basePoints.add(0.6f + salesRatio)
            basePoints.add(0.7f + salesRatio)
            basePoints
        }
        binding.sparkLineView.setData(points)
    }

    private fun setupRecyclerView(orders: List<com.sp.orderflow.model.Order>) {
        binding.rvRecentOrders.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = OrderAdapter(
                orders = orders.take(5),
                onItemClick = { order ->
                    orderViewModel.selectedOrderId = order.id
                    findNavController().navigate(R.id.action_navigation_dashboard_to_orderDetailsFragment)
                },
                onDeleteClick = { order ->
                    showDeleteConfirmationDialog(order)
                }
            )
            isNestedScrollingEnabled = false
        }
    }

    private fun showDeleteConfirmationDialog(order: com.sp.orderflow.model.Order) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Order")
            .setMessage("Are you sure you want to delete order ${order.id}?")
            .setPositiveButton("Delete") { _, _ ->
                orderViewModel.deleteOrder(order)
                Toast.makeText(requireContext(), "Order deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (::sliderRunnable.isInitialized) {
            sliderHandler.postDelayed(sliderRunnable, 3000)
        }
    }

    override fun onPause() {
        super.onPause()
        if (::sliderRunnable.isInitialized) {
            sliderHandler.removeCallbacks(sliderRunnable)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
