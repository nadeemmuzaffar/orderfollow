package com.sp.orderflow.activity

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.sp.orderflow.databinding.ActivityAddProductBinding
import java.io.File
import java.io.FileOutputStream

class AddProductActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddProductBinding
    private var selectedImageUri: Uri? = null

    private val selectImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data: Intent? = result.data
            selectedImageUri = data?.data
            if (selectedImageUri != null) {
                binding.ivSelectedImage.setImageURI(selectedImageUri)
                binding.ivSelectedImage.visibility = View.VISIBLE
                binding.llUploadPlaceholder.visibility = View.GONE
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupCategoryDropdown()

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.cvUploadImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            selectImageLauncher.launch(intent)
        }

        binding.btnSaveProduct.setOnClickListener {
            val name = binding.etProductName.text.toString().trim()
            val price = binding.etPrice.text.toString().trim()
            val category = binding.etCategory.text.toString().trim()
            val description = binding.etDescription.text.toString().trim()

            if (name.isEmpty() || price.isEmpty() || category.isEmpty()) {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            shareProductWithImage(name, price, category, description)
        }
    }

    private fun setupCategoryDropdown() {
        val categories = arrayOf("Beauty", "Fragrances", "Furniture", "Groceries", "Other")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        binding.etCategory.setAdapter(adapter)
    }

    private fun shareProductWithImage(name: String, price: String, category: String, description: String) {
        val message = StringBuilder()
        message.append("*New Product Added!* 🚀\n\n")
        message.append("*Name:* $name\n")
        message.append("*Price:* ₹ $price\n")
        message.append("*Category:* $category\n")
        if (description.isNotEmpty()) {
            message.append("*Description:* $description\n")
        }

        val sharedImageUri = getLocalBitmapUri()

        if (sharedImageUri != null) {
            // Sharing IMAGE + TEXT together
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, sharedImageUri)
                putExtra(Intent.EXTRA_TEXT, message.toString())
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                startActivity(shareIntent)
                finish()
            } catch (e: Exception) {
                // If specific package fails, try general chooser
                val chooser = Intent.createChooser(shareIntent, "Share Product")
                startActivity(chooser)
                finish()
            }
        } else {
            // Fallback to TEXT ONLY if image is missing or error
            val textIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message.toString())
                setPackage("com.whatsapp")
            }
            try {
                startActivity(textIntent)
                finish()
            } catch (e: Exception) {
                val chooser = Intent.createChooser(textIntent, "Share Product")
                startActivity(chooser)
                finish()
            }
        }
    }

    private fun getLocalBitmapUri(): Uri? {
        if (selectedImageUri == null) return null
        return try {
            val contentResolver = contentResolver
            val inputStream = contentResolver.openInputStream(selectedImageUri!!)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            val imagesFolder = File(cacheDir, "shared_images")
            imagesFolder.mkdirs()
            val file = File(imagesFolder, "product_share.jpg")
            val out = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.close()
            FileProvider.getUriForFile(this, "$packageName.provider", file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
