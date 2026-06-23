package com.sp.orderflow.fragment

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.button.MaterialButton
import com.sp.orderflow.R
import com.sp.orderflow.adapter.OrderItemAdapter
import com.sp.orderflow.databinding.FragmentOrderDetailsBinding
import com.sp.orderflow.viewmodel.OrderViewModel
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import androidx.core.graphics.createBitmap

class OrderDetailsFragment : Fragment() {
    private var _binding: FragmentOrderDetailsBinding? = null
    private val binding get() = _binding!!
    
    private val orderViewModel: OrderViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrderDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Handle argument from deep link
        val argOrderId = arguments?.getString("orderId")
        if (argOrderId != null) {
            orderViewModel.selectedOrderId = if (argOrderId.startsWith("#")) argOrderId else "#$argOrderId"
        }
        
        setupOrderData()

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnUpdateStatus.setOnClickListener {
            showPaymentDialog()
        }

        binding.btnShareWhatsapp.setOnClickListener {
            shareBillOnWhatsapp()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun showPaymentDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_payment_confirmation, null)
        val dialog = AlertDialog.Builder(requireContext(), R.style.CustomAlertDialog)
            .setView(dialogView)
            .create()

        val orderId = orderViewModel.selectedOrderId ?: ""
        val order = orderViewModel.orders.value?.find { it.id == orderId }
        
        val amountStr = order?.amount ?: "₹ 0"
        
        dialogView.findViewById<TextView>(R.id.tvOrderAmount).text = "Amount: $amountStr"

        dialogView.findViewById<MaterialButton>(R.id.btnPaymentSuccess).setOnClickListener {
            dialog.dismiss()
            updateOrderStatusToProcessing()
        }

        dialogView.findViewById<MaterialButton>(R.id.btnPaymentFailed).setOnClickListener {
            dialog.dismiss()
            Toast.makeText(requireContext(), "Payment Failed. Cannot proceed.", Toast.LENGTH_SHORT).show()
        }

        dialogView.findViewById<MaterialButton>(R.id.btnCancel).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateOrderStatusToProcessing() {
        val orderId = orderViewModel.selectedOrderId ?: return
        orderViewModel.updateStatus(orderId, "Processing")
        Toast.makeText(requireContext(), "Payment Success! Status updated to Processing.", Toast.LENGTH_LONG).show()
        setupOrderData()
    }

    @SuppressLint("SetTextI18n")
    private fun setupOrderData() {
        val orderId = orderViewModel.selectedOrderId ?: return
        val order = orderViewModel.orders.value?.find { it.id == orderId }
        
        order?.let {
            binding.tvOrderId.text = it.id
            binding.tvStatusLabel.text = it.status
            binding.tvCustomerName.text = it.customerName
            binding.tvCustomerAddress.text = it.address
            binding.tvPaymentMethod.text = if (it.paymentMethod == "COD") "Cash on Delivery" else "Paid Online"
            
            if (it.paymentMethod == "COD") {
                binding.ivPaymentIcon.setImageResource(R.drawable.ic_orders) 
                binding.tvPaymentDetail.text = "Pay at the time of delivery"
            } else {
                binding.ivPaymentIcon.setImageResource(android.R.drawable.ic_menu_agenda)
                binding.tvPaymentDetail.text = "**** **** **** 4242"
            }

            when (it.status) {
                "Pending" -> {
                    binding.tvStatusLabel.setBackgroundResource(R.drawable.bg_status_pending)
                    binding.tvStatusLabel.setTextColor(requireContext().getColor(R.color.orange))
                }
                "Processing" -> {
                    binding.tvStatusLabel.setBackgroundResource(R.drawable.bg_status_confirmed)
                    binding.tvStatusLabel.setTextColor(requireContext().getColor(R.color.primary_green))
                }
                "Delivered" -> {
                    binding.tvStatusLabel.setBackgroundResource(R.drawable.bg_status_delivered)
                    binding.tvStatusLabel.setTextColor(requireContext().getColor(R.color.primary_green))
                }
            }

            if (it.status == "Delivered") {
                binding.btnUpdateStatus.visibility = View.GONE
            } else {
                binding.btnUpdateStatus.visibility = View.VISIBLE
                binding.btnUpdateStatus.text = if (it.status == "Pending") "Confirm Payment & Process" else "Update Tracking Status"
                
                if (it.status == "Processing") {
                    binding.btnUpdateStatus.setOnClickListener {
                        findNavController().navigate(R.id.action_orderDetailsFragment_to_updateOrderStatusFragment)
                    }
                } else {
                    binding.btnUpdateStatus.setOnClickListener {
                        showPaymentDialog()
                    }
                }
            }
            
            val amountStr = it.amount.replace("₹ ", "").replace(",", "")
            val totalAmount = amountStr.toDoubleOrNull() ?: 0.0
            
            val subtotal = totalAmount / 1.18
            val gst = totalAmount - subtotal
            
            binding.tvSubtotal.text = String.format(Locale.getDefault(), "₹ %.2f", subtotal)
            binding.tvGst.text = String.format(Locale.getDefault(), "₹ %.2f", gst)
            binding.tvTotalAmount.text = String.format(Locale.getDefault(), "₹ %.2f", totalAmount)
            binding.tvPaymentAmount.text = String.format(Locale.getDefault(), "₹ %.2f", totalAmount)

            binding.rvOrderItems.apply {
                layoutManager = LinearLayoutManager(requireContext())
                adapter = OrderItemAdapter(it.items)
            }
        }
    }

    private fun shareBillOnWhatsapp() {
        binding.billContainer.post {
            val bitmap = createBitmapFromView(binding.billContainer)
            val uri = saveBitmapAndGetUri(bitmap)
            
            if (uri != null) {
                val intent = Intent(Intent.ACTION_SEND)
                intent.type = "image/jpeg"
                intent.putExtra(Intent.EXTRA_STREAM, uri)
                intent.setPackage("com.whatsapp")
                try {
                    startActivity(intent)
                } catch (e: Exception) {
                    val shareIntent = Intent.createChooser(intent, "Share Bill")
                    startActivity(shareIntent)
                }
            }
        }
    }

    private fun createBitmapFromView(view: View): Bitmap {
        val bitmap = createBitmap(view.width, view.height)
        val canvas = Canvas(bitmap)
        val bgDrawable = view.background
        if (bgDrawable != null) {
            bgDrawable.draw(canvas)
        } else {
            canvas.drawColor(android.graphics.Color.WHITE)
        }
        view.draw(canvas)
        return bitmap
    }

    private fun saveBitmapAndGetUri(bitmap: Bitmap): Uri? {
        val imagesFolder = File(requireContext().cacheDir, "images")
        imagesFolder.mkdirs()
        val file = File(imagesFolder, "bill_${System.currentTimeMillis()}.jpg")
        val stream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
        stream.flush()
        stream.close()
        return FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.provider", file)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
