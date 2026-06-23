package com.sp.orderflow.adapter

import android.app.Dialog
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.sp.orderflow.databinding.DialogProductDetailBinding
import com.sp.orderflow.databinding.ItemProductBinding
import com.sp.orderflow.model.Product
import java.util.Locale

class ProductAdapter(
    private var products: List<Product>,
    private val onQuantityChanged: (Product, Int) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    private val productQuantities = mutableMapOf<Int, Int>()

    class ProductViewHolder(val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]
        holder.binding.apply {
            tvProductName.text = product.name
            tvProductPrice.text = String.format(Locale.getDefault(), "₹ %.2f", product.price)
            
            tvOriginalPrice.visibility = View.GONE

            Glide.with(ivProduct.context)
                .load(product.image)
                .into(ivProduct)

            val qty = productQuantities[product.id] ?: 0
            updateQuantityUI(holder, qty)

            ivProduct.setOnClickListener {
                showProductDetailDialog(holder.itemView.context, product)
            }

            btnAdd.setOnClickListener {
                productQuantities[product.id] = 1
                updateQuantityUI(holder, 1)
                onQuantityChanged(product, 1)
            }

            ivPlus.setOnClickListener {
                val currentQty = productQuantities[product.id] ?: 0
                val newQty = currentQty + 1
                productQuantities[product.id] = newQty
                updateQuantityUI(holder, newQty)
                onQuantityChanged(product, newQty)
            }

            ivMinus.setOnClickListener {
                val currentQty = productQuantities[product.id] ?: 0
                if (currentQty > 0) {
                    val newQty = currentQty - 1
                    if (newQty == 0) {
                        productQuantities.remove(product.id)
                    } else {
                        productQuantities[product.id] = newQty
                    }
                    updateQuantityUI(holder, newQty)
                    onQuantityChanged(product, newQty)
                }
            }
        }
    }

    private fun updateQuantityUI(holder: ProductViewHolder, qty: Int) {
        holder.binding.apply {
            if (qty > 0) {
                btnAdd.visibility = View.GONE
                llQuantityControl.visibility = View.VISIBLE
                tvQuantity.text = qty.toString()
            } else {
                btnAdd.visibility = View.VISIBLE
                llQuantityControl.visibility = View.GONE
            }
        }
    }

    private fun showProductDetailDialog(context: android.content.Context, product: Product) {
        val dialog = Dialog(context, android.R.style.Theme_Light_NoTitleBar_Fullscreen)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val binding = DialogProductDetailBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)

        binding.tvProductNameLarge.text = product.name
        binding.tvPriceLarge.text = String.format(Locale.getDefault(), "₹ %.2f", product.price)
        binding.tvProductDesc.text = product.category
        
        Glide.with(context)
            .load(product.image)
            .into(binding.ivProductLarge)

        binding.btnClose.setOnClickListener {
            dialog.dismiss()
        }

        binding.btnAddToCartLarge.setOnClickListener {
            val currentQty = productQuantities[product.id] ?: 0
            val newQty = currentQty + 1
            productQuantities[product.id] = newQty
            onQuantityChanged(product, newQty)
            notifyDataSetChanged()
            dialog.dismiss()
        }

        dialog.show()
    }

    fun updateProducts(newProducts: List<Product>) {
        this.products = newProducts
        notifyDataSetChanged()
    }

    fun setQuantities(quantities: Map<Int, Int>) {
        this.productQuantities.clear()
        this.productQuantities.putAll(quantities)
        notifyDataSetChanged()
    }

    override fun getItemCount() = products.size
}
