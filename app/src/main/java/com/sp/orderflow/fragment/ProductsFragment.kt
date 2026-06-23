package com.sp.orderflow.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.sp.orderflow.R
import com.sp.orderflow.activity.AddProductActivity
import com.sp.orderflow.activity.NoDataFoundActivity
import com.sp.orderflow.adapter.CategoryAdapter
import com.sp.orderflow.adapter.ProductAdapter
import com.sp.orderflow.adapter.OrderProduct
import com.sp.orderflow.databinding.DialogCheckoutBinding
import com.sp.orderflow.databinding.FragmentProductsBinding
import com.sp.orderflow.model.Order
import com.sp.orderflow.model.Product
import com.sp.orderflow.viewmodel.OrderViewModel
import java.util.Locale

class ProductsFragment : Fragment() {
    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!
    
    private val orderViewModel: OrderViewModel by activityViewModels()
    
    private val cartItems = mutableMapOf<Product, Int>()
    private lateinit var productAdapter: ProductAdapter
    
    private var allProducts = listOf<Product>()
    private var selectedCategory = "All"
    private var searchQuery = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupSearch()

        orderViewModel.categories.observe(viewLifecycleOwner) { categories ->
            val categoryNames = mutableListOf("All")
            categoryNames.addAll(categories.map { it.name })
            setupCategories(categoryNames)
        }

        orderViewModel.products.observe(viewLifecycleOwner) { products ->
            if (products.isNullOrEmpty()) {
                val intent = Intent(requireContext(), NoDataFoundActivity::class.java)
                startActivity(intent)
            }
            allProducts = products
            filterProducts()
        }

        orderViewModel.cartItems.observe(viewLifecycleOwner) { items ->
            // Sync local cart with server cart
            val adapterQuantities = mutableMapOf<Int, Int>()
            items.forEach { cartItem ->
                cartItem.product?.let { product ->
                    cartItems[product] = cartItem.quantity
                    adapterQuantities[product.id] = cartItem.quantity
                }
            }
            productAdapter.setQuantities(adapterQuantities)
            updateCartBar()
        }

        orderViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.swipeRefresh.isRefreshing = isLoading
            if (isLoading) {
                binding.shimmerView.startShimmer()
                binding.shimmerView.visibility = View.VISIBLE
                binding.rvProducts.visibility = View.GONE
            } else {
                binding.shimmerView.stopShimmer()
                binding.shimmerView.visibility = View.GONE
                binding.rvProducts.visibility = View.VISIBLE
            }
        }

        binding.swipeRefresh.setOnRefreshListener {
            orderViewModel.fetchProducts()
            orderViewModel.fetchCart()
        }

        binding.fabAddProduct.setOnClickListener {
            val intent = Intent(requireContext(), AddProductActivity::class.java)
            startActivity(intent)
        }
        
        binding.cvCartBar.setOnClickListener {
            showCheckoutDialog()
        }
    }

    private fun setupSearch() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                searchQuery = newText.orEmpty()
                filterProducts()
                return true
            }
        })
    }

    private fun filterProducts() {
        var filteredList = allProducts

        // Category Filter with Null Safety
        if (selectedCategory != "All") {
            filteredList = filteredList.filter { it.category.contains(selectedCategory, ignoreCase = true) }
        }

        // Search Filter with Null Safety
        if (searchQuery.isNotEmpty()) {
            filteredList = filteredList.filter { it.name.contains(searchQuery, ignoreCase = true) }
        }

        productAdapter.updateProducts(filteredList)
    }

    private fun showCheckoutDialog() {
        val dialogBinding = DialogCheckoutBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnConfirmOrder.setOnClickListener {
            val name = dialogBinding.tilName.editText?.text.toString()
            val address = dialogBinding.tilAddress.editText?.text.toString()
            val paymentMethod = if (dialogBinding.rbCod.isChecked) "COD" else "Online"

            if (name.isEmpty() || address.isEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.fill_all_details), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            placeOrder(name, address, paymentMethod, false)
            dialog.dismiss()
        }

        dialogBinding.btnShareWhatsapp.setOnClickListener {
            val name = dialogBinding.tilName.editText?.text.toString()
            val address = dialogBinding.tilAddress.editText?.text.toString()
            val paymentMethod = if (dialogBinding.rbCod.isChecked) "COD" else "Online"

            if (name.isEmpty() || address.isEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.fill_all_details), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            placeOrder(name, address, paymentMethod, true)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setupCategories(categories: List<String>) {
        binding.rvCategories.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = CategoryAdapter(categories) { category ->
                selectedCategory = category
                filterProducts()
            }
        }
    }

    private fun setupRecyclerView() {
        productAdapter = ProductAdapter(emptyList()) { product, qty ->
            if (qty > 0) {
                cartItems[product] = qty
                orderViewModel.addToCart(product, qty)
            } else {
                cartItems.remove(product)
                orderViewModel.addToCart(product, 0) // Assuming 0 removes it or updates to 0
            }
            updateCartBar()
        }
        binding.rvProducts.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = productAdapter
        }
    }

    private fun updateCartBar() {
        if (cartItems.isEmpty()) {
            binding.cvCartBar.visibility = View.GONE
        } else {
            binding.cvCartBar.visibility = View.VISIBLE
            val itemCount = cartItems.values.sum()
            var totalPrice = 0.0
            cartItems.forEach { (product, qty) ->
                totalPrice += product.price * qty
            }
            binding.tvCartCount.text = getString(R.string.items_count_format, itemCount)
            binding.tvCartTotal.text = String.format(Locale.getDefault(), "₹ %.2f", totalPrice)
        }
    }

    private fun placeOrder(name: String, address: String, payment: String, shouldShare: Boolean) {
        var subtotal = 0.0
        val orderItems = mutableListOf<OrderProduct>()
        val orderId = "ORD${System.currentTimeMillis().toString().takeLast(6)}"
        
        val textMessage = StringBuilder()
        textMessage.append("*New Order Received!* 🛍️\n\n")
        textMessage.append("*Order ID:* #$orderId\n")
        textMessage.append("*Customer:* $name\n")
        textMessage.append("*Address:* $address\n")
        textMessage.append("*Payment:* $payment\n\n")
        textMessage.append("*Items:*\n")

        cartItems.forEach { (product, qty) ->
            val itemTotal = product.price * qty
            subtotal += itemTotal
            
            val productName = product.name
            orderItems.add(OrderProduct(
                name = productName,
                qty = qty.toString(),
                price = String.format(Locale.getDefault(), "₹ %.2f", product.price),
                imageUrl = product.image
            ))
            textMessage.append("- $productName (x$qty): ₹ ${String.format(Locale.getDefault(), "%.2f", itemTotal)}\n")
        }

        val gst = subtotal * 0.18
        val finalTotal = subtotal + gst

        textMessage.append("\n*Summary:*\n")
        textMessage.append("Subtotal: ₹ ${String.format(Locale.getDefault(), "%.2f", subtotal)}\n")
        textMessage.append("GST (18%): ₹ ${String.format(Locale.getDefault(), "%.2f", gst)}\n")
        textMessage.append("*Total Amount: ₹ ${String.format(Locale.getDefault(), "%.2f", finalTotal)}*\n\n")
        
        textMessage.append("*Confirm Order in App:* \n")
        textMessage.append("orderflow://order/$orderId")

        val newOrder = Order(
            id = "#$orderId",
            customerName = name,
            amount = String.format(Locale.getDefault(), "₹ %.2f", finalTotal),
            status = "Pending",
            items = orderItems,
            address = address,
            paymentMethod = payment
        )
        orderViewModel.addOrder(newOrder)

        if (shouldShare) {
            shareToWhatsApp(textMessage.toString())
        }

        cartItems.clear()
        updateCartBar()
        
        val msg = if (shouldShare) "Order Placed & WhatsApp Message Generated!" else getString(R.string.order_placed_success)
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
    }

    private fun shareToWhatsApp(message: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }

        try {
            startActivity(intent)
        } catch (e: Exception) {
            val chooser = Intent.createChooser(intent, "Share Order")
            startActivity(chooser)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
