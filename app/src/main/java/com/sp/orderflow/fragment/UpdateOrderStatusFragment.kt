package com.sp.orderflow.fragment

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.sp.orderflow.R
import com.sp.orderflow.databinding.FragmentUpdateOrderStatusBinding
import com.sp.orderflow.databinding.LayoutInvoiceBinding
import com.sp.orderflow.viewmodel.OrderViewModel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.core.graphics.createBitmap

class UpdateOrderStatusFragment : Fragment() {
    private var _binding: FragmentUpdateOrderStatusBinding? = null
    private val binding get() = _binding!!

    private val orderViewModel: OrderViewModel by activityViewModels()
    private val handler = Handler(Looper.getMainLooper())
    private var progressStatus = 0
    private var isDelivered = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUpdateOrderStatusBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initial UI State based on current order
        setupInitialTrackerState()

        binding.btnUpdate.setOnClickListener {
            if (isDelivered) {
                shareInvoice()
                findNavController().navigate(R.id.navigation_dashboard)
            } else {
                startStatusProcessing()
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun setupInitialTrackerState() {
        val currentOrder = orderViewModel.orders.value?.find { it.id == orderViewModel.selectedOrderId }
        val currentTime = getCurrentDateTime()

        // Step 1: Placed (Always Completed)
        setStepCompleted(binding.ivStep1, binding.line1, binding.tvLabel1, binding.tvTime1, currentTime)

        when (currentOrder?.status) {
            "Processing" -> {
                setStepCompleted(binding.ivStep2, binding.line2, binding.tvLabel2, binding.tvTime2, currentTime)
                binding.btnUpdate.text = "Ship Order"
            }
            "Delivered" -> {
                showFinalDeliveredState()
            }
            else -> {
                binding.btnUpdate.text = "Start Processing"
            }
        }
    }

    private fun getCurrentDateTime(): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun setStepCompleted(icon: ImageView, line: View?, label: TextView, timeLabel: TextView, time: String) {
        val green = ContextCompat.getColor(requireContext(), R.color.primary_green)
        val black = ContextCompat.getColor(requireContext(), R.color.black)
        
        icon.backgroundTintList = ColorStateList.valueOf(green)
        icon.setImageResource(android.R.drawable.checkbox_on_background)
        icon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.white))
        
        line?.setBackgroundColor(green)
        
        label.setTextColor(black)
        label.setTypeface(null, android.graphics.Typeface.BOLD)
        
        timeLabel.text = time
        timeLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_text))
    }

    @SuppressLint("SetTextI18n")
    private fun showFinalDeliveredState() {
        isDelivered = true
        val time = getCurrentDateTime()
        
        setStepCompleted(binding.ivStep1, binding.line1, binding.tvLabel1, binding.tvTime1, time)
        setStepCompleted(binding.ivStep2, binding.line2, binding.tvLabel2, binding.tvTime2, time)
        setStepCompleted(binding.ivStep3, binding.line3, binding.tvLabel3, binding.tvTime3, time)
        setStepCompleted(binding.ivStep4, binding.line4, binding.tvLabel4, binding.tvTime4, time)
        setStepCompleted(binding.ivStep5, null, binding.tvLabel5, binding.tvTime5, time)

        binding.btnUpdate.text = "Complete & Share Invoice"
        binding.progressBar.visibility = View.GONE
    }

    private fun startStatusProcessing() {
        binding.btnUpdate.isEnabled = false
        binding.progressBar.visibility = View.VISIBLE
        
        val totalSeconds = 15
        val interval = 1000L

        val runnable = object : Runnable {
            override fun run() {
                if (progressStatus <= totalSeconds) {
                    updateUIForProgress(progressStatus)
                    progressStatus++
                    handler.postDelayed(this, interval)
                } else {
                    showFinalDeliveredState()
                    orderViewModel.selectedOrderId?.let { id ->
                        orderViewModel.updateStatus(id, "Delivered")
                    }
                    binding.btnUpdate.isEnabled = true
                }
            }
        }
        handler.post(runnable)
    }

    private fun updateUIForProgress(seconds: Int) {
        val time = getCurrentDateTime()
        when (seconds) {
            0 -> setStepCompleted(binding.ivStep3, binding.line3, binding.tvLabel3, binding.tvTime3, time)
            7 -> setStepCompleted(binding.ivStep4, binding.line4, binding.tvLabel4, binding.tvTime4, time)
            14 -> setStepCompleted(binding.ivStep5, null, binding.tvLabel5, binding.tvTime5, time)
        }
    }

    @SuppressLint("SetTextI18n")
    private fun shareInvoice() {
        val invoiceBinding = LayoutInvoiceBinding.inflate(LayoutInflater.from(requireContext()))
        val order = orderViewModel.orders.value?.find { it.id == orderViewModel.selectedOrderId }
        
        invoiceBinding.tvInvOrderId.text = "Order ID: ${order?.id}"
        invoiceBinding.tvInvCustomer.text = "Customer: ${order?.customerName}"
        
        val amount = order?.amount?.replace("₹ ", "")?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        val subtotal = amount / 1.18
        val gst = amount - subtotal
        
        invoiceBinding.tvInvSubtotal.text = String.format(Locale.getDefault(), "₹ %.2f", subtotal)
        invoiceBinding.tvInvGst.text = String.format(Locale.getDefault(), "₹ %.2f", gst)
        invoiceBinding.tvInvTotal.text = String.format(Locale.getDefault(), "₹ %.2f", amount)

        invoiceBinding.root.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        invoiceBinding.root.layout(0, 0, invoiceBinding.root.measuredWidth, invoiceBinding.root.measuredHeight)

        val bitmap =
            createBitmap(invoiceBinding.root.measuredWidth, invoiceBinding.root.measuredHeight)
        val canvas = Canvas(bitmap)
        invoiceBinding.root.draw(canvas)
        
        val uri = saveBitmapAndGetUri(bitmap)
        if (uri != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                setPackage("com.whatsapp")
            }
            try { startActivity(intent) } catch (e: Exception) { startActivity(Intent.createChooser(intent, "Share Invoice")) }
        }
    }

    private fun saveBitmapAndGetUri(bitmap: Bitmap): Uri? {
        val file = File(File(requireContext().cacheDir, "images").apply { mkdirs() }, "invoice_${System.currentTimeMillis()}.jpg")
        val stream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
        stream.close()
        return FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.provider", file)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        handler.removeCallbacksAndMessages(null)
        _binding = null
    }
}
