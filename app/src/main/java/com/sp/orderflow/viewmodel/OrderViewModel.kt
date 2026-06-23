package com.sp.orderflow.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.sp.orderflow.adapter.OrderProduct
import com.sp.orderflow.model.AddToCartRequest
import com.sp.orderflow.model.CartItem
import com.sp.orderflow.model.Order
import com.sp.orderflow.model.Product
import com.sp.orderflow.model.RemoveCartRequest
import com.sp.orderflow.network.ProductApiService
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import androidx.core.content.edit

class OrderViewModel(application: Application) : AndroidViewModel(application) {
    private val sharedPref = application.getSharedPreferences("OrderFlowPrefs", Context.MODE_PRIVATE)
    
    private val _orders = MutableLiveData<MutableList<Order>>(mutableListOf())
    val orders: LiveData<MutableList<Order>> = _orders
    
    private val _products = MutableLiveData<List<Product>>()
    val products: LiveData<List<Product>> = _products

    private val _cartItems = MutableLiveData<List<CartItem>>()
    val cartItems: LiveData<List<CartItem>> = _cartItems

    private val _banners = MutableLiveData<List<com.sp.orderflow.model.Banner>>()
    val banners: LiveData<List<com.sp.orderflow.model.Banner>> = _banners

    private val _categories = MutableLiveData<List<com.sp.orderflow.model.Category>>()
    val categories: LiveData<List<com.sp.orderflow.model.Category>> = _categories

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    var selectedOrderId: String? = null
    
    private val _totalProducts = MutableLiveData(0)
    val totalProducts: LiveData<Int> = _totalProducts

    private val apiService = ProductApiService.create()

    private val staticProducts = listOf(
        Product(1, "Veg Burger", 99.0, "Burgers", "https://img.freepik.com/free-photo/fresh-tasty-burger-with-fries_144627-11516.jpg"),
        Product(2, "Cheese Pizza", 249.0, "Pizza", "https://img.freepik.com/free-photo/top-view-pepperoni-pizza-with-mushroom-sausages-bell-pepper-olive-corn-black-wooden_141793-2158.jpg"),
        Product(3, "French Fries", 79.0, "Sides", "https://img.freepik.com/free-photo/crispy-french-fries-with-ketchup-mayonnaise_1150-26588.jpg"),
        Product(4, "Cool Drink", 40.0, "Beverages", "https://img.freepik.com/free-photo/delicious-cola-glass-with-ice_23-2150857930.jpg")
    )

    private val staticBanners = listOf(
        com.sp.orderflow.model.Banner(1, "https://img.freepik.com/free-vector/flat-food-horizontal-banner-template_23-2149117622.jpg"),
        com.sp.orderflow.model.Banner(2, "https://img.freepik.com/free-vector/gradient-food-horizontal-banner-template_23-2149015243.jpg")
    )

    private val staticCategories = listOf(
        com.sp.orderflow.model.Category(1, "Burgers", "https://cdn-icons-png.flaticon.com/512/3075/3075977.png"),
        com.sp.orderflow.model.Category(2, "Pizza", "https://cdn-icons-png.flaticon.com/512/3595/3595455.png"),
        com.sp.orderflow.model.Category(3, "Sides", "https://cdn-icons-png.flaticon.com/512/1046/1046786.png"),
        com.sp.orderflow.model.Category(4, "Drinks", "https://cdn-icons-png.flaticon.com/512/3050/3050130.png")
    )

    init {
        loadOrders()
        fetchProducts()
        fetchCart()
        startAutoRefresh()
    }

    private fun startAutoRefresh() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(30000) // Refresh every 30 seconds
                Log.d("OrderViewModel", "Auto-refreshing data...")
                fetchProducts()
                fetchCart()
            }
        }
    }

    fun fetchCart() {
        val userId = sharedPref.getString("userId", null)
        if (userId == null) return

        viewModelScope.launch {
            try {
                val response = apiService.getCart(userId)
                if (response.success) {
                    _cartItems.value = response.data
                } else {
                    _cartItems.value = emptyList() // Fallback for cart
                }
            } catch (e: Exception) {
                Log.e("OrderViewModel", "Error fetching cart: ${e.message}")
                _cartItems.value = emptyList()
            }
        }
    }

    fun addToCart(product: Product, quantity: Int) {
        val userId = sharedPref.getString("userId", null)
        if (userId == null) {
            val allKeys = sharedPref.all.keys.toString()
            Log.e("OrderViewModel", "User not logged in. Available Keys: $allKeys")
            return
        }

        viewModelScope.launch {
            try {
                if (quantity > 0) {
                    val request = AddToCartRequest(
                        userId = userId,
                        productId = "p${product.id}",
                        name = product.name,
                        price = product.price,
                        quantity = quantity
                    )
                    
                    Log.d("OrderViewModel", "Sending to Server: ${com.google.gson.Gson().toJson(request)}")
                    
                    val response = apiService.addToCart(request)
                    if (response.success) {
                        Log.d("OrderViewModel", "Server Success: ${response.message}")
                        fetchCart() // Refresh cart from server
                    } else {
                        Log.e("OrderViewModel", "Server Failed: ${response.message}")
                    }
                } else {
                    removeFromCart(product)
                }
            } catch (e: Exception) {
                Log.e("OrderViewModel", "Network Error: ${e.message}")
            }
        }
    }

    fun removeFromCart(product: Product) {
        val userId = sharedPref.getString("userId", null)
        if (userId == null) return

        viewModelScope.launch {
            try {
                val request = RemoveCartRequest(userId, "p${product.id}")
                Log.d("OrderViewModel", "Removing from server: ${com.google.gson.Gson().toJson(request)}")
                val response = apiService.removeCart(request)
                if (response.success) {
                    Log.d("OrderViewModel", "Removed: ${response.message}")
                    fetchCart()
                }
            } catch (e: Exception) {
                Log.e("OrderViewModel", "Remove error: ${e.message}")
            }
        }
    }

    fun fetchProducts() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                Log.d("OrderViewModel", "Fetching home data from API...")
                val response = apiService.getHomeData()
                Log.d("OrderViewModel", "Received ${response.data.products.size} products")
                if (response.data.products.isEmpty()) {
                    loadStaticData()
                } else {
                    _products.value = response.data.products
                    _banners.value = response.data.banners
                    _categories.value = response.data.categories
                    _totalProducts.value = response.data.products.size
                }
            } catch (e: Exception) {
                Log.e("OrderViewModel", "Error fetching home data, loading static data: ${e.message}")
                _errorMessage.value = "API failed. Showing offline data."
                loadStaticData()
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun loadStaticData() {
        _products.value = staticProducts
        _banners.value = staticBanners
        _categories.value = staticCategories
        _totalProducts.value = staticProducts.size
    }

    fun addOrder(order: Order) {
        val currentList = _orders.value ?: mutableListOf()
        currentList.add(0, order) 
        _orders.value = currentList
        saveOrders()
    }

    fun deleteOrder(order: Order) {
        val userId = sharedPref.getString("userId", null)
        Log.d("OrderViewModel", "deleteOrder called for: ${order.id}, UserID: $userId")
        
        viewModelScope.launch {
            try {
                if (userId != null) {
                    // Extracting ID from #ORD123456 -> ORD123456
                    val productIdForDelete = order.id.replace("#", "")
                    val request = RemoveCartRequest(userId, productIdForDelete)
                    
                    Log.d("OrderViewModel", "API Call: removeCart")
                    Log.d("OrderViewModel", "Request Body: ${com.google.gson.Gson().toJson(request)}")
                    
                    val response = apiService.removeCart(request)
                    
                    Log.d("OrderViewModel", "API Response Success: ${response.success}")
                    Log.d("OrderViewModel", "API Response Message: ${response.message}")
                    
                    if (response.success) {
                        Log.d("OrderViewModel", "Order ${order.id} deleted from server successfully")
                    } else {
                        Log.e("OrderViewModel", "Server failed to delete order: ${response.message}")
                    }
                } else {
                    Log.e("OrderViewModel", "Cannot delete from server: UserID is null")
                }
            } catch (e: Exception) {
                Log.e("OrderViewModel", "Exception during deleteOrder API call: ${e.message}")
                e.printStackTrace()
            }
            
            // Delete locally regardless of server result for UI responsiveness
            val currentList = _orders.value ?: mutableListOf()
            val removed = currentList.remove(order)
            if (removed) {
                _orders.value = currentList
                saveOrders()
                Log.d("OrderViewModel", "Order ${order.id} removed from local list")
            }
        }
    }

    fun updateStatus(orderId: String, newStatus: String) {
        val currentList = _orders.value ?: return
        val index = currentList.indexOfFirst { it.id == orderId }
        if (index != -1) {
            val order = currentList[index]
            currentList[index] = order.copy(status = newStatus)
            _orders.value = currentList
            saveOrders()
        }
    }

    private fun saveOrders() {
        val jsonArray = JSONArray()
        _orders.value?.forEach { order ->
            val orderJson = JSONObject()
            orderJson.put("id", order.id)
            orderJson.put("customerName", order.customerName)
            orderJson.put("amount", order.amount)
            orderJson.put("status", order.status)
            orderJson.put("address", order.address)
            orderJson.put("paymentMethod", order.paymentMethod)
            
            val itemsArray = JSONArray()
            order.items.forEach { item ->
                val itemJson = JSONObject()
                itemJson.put("name", item.name)
                itemJson.put("qty", item.qty)
                itemJson.put("price", item.price)
                if (item.imageUrl != null) itemJson.put("imageUrl", item.imageUrl)
                itemsArray.put(itemJson)
            }
            orderJson.put("items", itemsArray)
            jsonArray.put(orderJson)
        }
        sharedPref.edit { putString("saved_orders", jsonArray.toString()) }
    }

    private fun loadOrders() {
        val savedOrders = sharedPref.getString("saved_orders", null)
        if (savedOrders != null) {
            try {
                val jsonArray = JSONArray(savedOrders)
                val loadedOrders = mutableListOf<Order>()
                for (i in 0 until jsonArray.length()) {
                    val orderJson = jsonArray.getJSONObject(i)
                    val itemsArray = orderJson.optJSONArray("items")
                    val itemsList = mutableListOf<OrderProduct>()
                    
                    if (itemsArray != null) {
                        for (j in 0 until itemsArray.length()) {
                            val itemJson = itemsArray.getJSONObject(j)
                            val imageUrl = if (itemJson.has("imageUrl")) itemJson.getString("imageUrl") else null
                            itemsList.add(OrderProduct(
                                itemJson.getString("name"),
                                itemJson.getString("qty"),
                                itemJson.getString("price"),
                                imageUrl = imageUrl
                            ))
                        }
                    }

                    loadedOrders.add(Order(
                        orderJson.getString("id"),
                        orderJson.getString("customerName"),
                        orderJson.getString("amount"),
                        orderJson.getString("status"),
                        itemsList,
                        orderJson.optString("address", ""),
                        orderJson.optString("paymentMethod", "COD")
                    ))
                }
                _orders.value = loadedOrders
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
