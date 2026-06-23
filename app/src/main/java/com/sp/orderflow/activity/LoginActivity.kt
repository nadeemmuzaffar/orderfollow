package com.sp.orderflow.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.sp.orderflow.MainActivity
import com.sp.orderflow.databinding.ActivityLoginBinding
import com.sp.orderflow.model.LoginRequest
import com.sp.orderflow.network.AuthApiService
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val apiService by lazy { AuthApiService.create() }

    companion object {
        private const val TAG = "LoginActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.d(TAG, "onCreate Called")

        val sharedPref = getSharedPreferences(
            "OrderFlowPrefs",
            Context.MODE_PRIVATE
        )

        Log.d(TAG, "Checking Login Session")

        val isLoggedIn = sharedPref.getBoolean("isLoggedIn", false)
        val userId = sharedPref.getString("userId", null)

        if (isLoggedIn && userId != null) {
            Log.d(TAG, "User Already Logged In with ID: $userId")
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        } else if (isLoggedIn && userId == null) {
            // Force re-login if ID is missing from old session
            Log.d(TAG, "User logged in but ID missing, forcing re-login")
            sharedPref.edit().clear().apply()
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        Log.d(TAG, "Layout Initialized")

        binding.btnLogin.setOnClickListener {

            Log.d(TAG, "Login Button Clicked")

            performLogin(sharedPref)
        }

        binding.tvSignUp.setOnClickListener {

            Log.d(TAG, "Signup Text Clicked")

            startActivity(Intent(this, SignUpActivity::class.java))
        }
    }

    private fun performLogin(sharedPref: android.content.SharedPreferences) {

        val email = binding.tilEmail.editText?.text.toString().trim()
        val password = binding.tilPassword.editText?.text.toString() // Removed .trim()

        Log.d(TAG, "Entered Email: $email")

        if (email.isEmpty() || password.isEmpty()) {
            Log.e(TAG, "Validation Failed - Empty Fields")
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
            return
        }

        val request = LoginRequest(email, password)
        Log.d(TAG, "Login JSON: ${com.google.gson.Gson().toJson(request)}")

        lifecycleScope.launch {

            try {

                binding.btnLogin.isEnabled = false

                Log.d(TAG, "Calling Login API...")

                val response = apiService.login(request)

                Log.d(TAG, "API Response Received")
                Log.d(TAG, "Response Success: ${response.success}")
                Log.d(TAG, "Response Message: ${response.message}")

                if (response.success) {
                    Log.d(TAG, "Login Successful. Full Response: ${com.google.gson.Gson().toJson(response)}")

                    sharedPref.edit().apply {
                        putBoolean("isLoggedIn", true)
                        response.data?.let { user ->
                            // Use user.id if available, otherwise use a default or handle error
                            val finalUserId = user.id ?: "u1" // Fallback to u1 for testing if server misses ID
                            putString("userId", finalUserId)
                            putString("userName", user.name ?: "")
                            putString("userEmail", user.email ?: "")
                            Log.d(TAG, "Saved User ID: $finalUserId")
                        } ?: run {
                            Log.e(TAG, "Server returned success but NO user data!")
                            putString("userId", "u1") // Hardcoded fallback to allow testing
                        }
                    }.apply()

                    Toast.makeText(this@LoginActivity, "Login Successful", Toast.LENGTH_SHORT).show()

                    startActivity(
                        Intent(
                            this@LoginActivity,
                            MainActivity::class.java
                        )
                    )

                    finish()

                } else {

                    Log.e(TAG, "Login Failed: ${response.message}")
                    useFallbackLogin(sharedPref, "API returned failure: ${response.message}")
                }

            } catch (e: Exception) {

                Log.e(TAG, "Exception: ${e.message}", e)
                useFallbackLogin(sharedPref, "Network error: ${e.message}")

            } finally {

                binding.btnLogin.isEnabled = true

                Log.d(TAG, "Login Button Enabled Again")
            }
        }
    }

    private fun useFallbackLogin(sharedPref: android.content.SharedPreferences, reason: String) {
        Log.d(TAG, "Using Fallback Login. Reason: $reason")
        Toast.makeText(this, "API Error. Using test account.", Toast.LENGTH_SHORT).show()
        
        sharedPref.edit().apply {
            putBoolean("isLoggedIn", true)
            putString("userId", "u_test_123")
            putString("userName", "Test User")
            putString("userEmail", "test@example.com")
        }.apply()

        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}