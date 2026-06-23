package com.sp.orderflow.activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.sp.orderflow.databinding.ActivitySignUpBinding
import com.sp.orderflow.model.SignupRequest
import com.sp.orderflow.network.AuthApiService
import kotlinx.coroutines.launch

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private val apiService by lazy { AuthApiService.create() }

    companion object {
        private const val TAG = "SignUpActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.d(TAG, "onCreate Called")

        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSignUp.setOnClickListener {
            Log.d(TAG, "SignUp Button Clicked")
            performSignup()
        }

        binding.tvLogin.setOnClickListener {
            Log.d(TAG, "Login Text Clicked")
            finish()
        }
    }

    private fun performSignup() {

        val name = binding.tilName.editText?.text.toString().trim()
        val email = binding.tilEmail.editText?.text.toString().trim()
        val phone = binding.tilPhone.editText?.text.toString().trim()
        val password = binding.tilPassword.editText?.text.toString().trim()

        Log.d(TAG, "Name: $name")
        Log.d(TAG, "Email: $email")
        Log.d(TAG, "Phone: $phone")
        Log.d(TAG, "Password: $password")

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {

            Log.e(TAG, "Validation Failed - Empty Fields")

            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val request = SignupRequest(name, email, phone, password, password)

        Log.d(TAG, "Signup API Calling...")
        Log.d(TAG, "Request JSON: ${com.google.gson.Gson().toJson(request)}")

        lifecycleScope.launch {

            try {

                val response = apiService.signup(request)

                Log.d(TAG, "API Response Success: ${response.success}")
                Log.d(TAG, "API Response Message: ${response.message}")

                if (response.success) {

                    Toast.makeText(
                        this@SignUpActivity,
                        response.message,
                        Toast.LENGTH_SHORT
                    ).show()

                    Log.d(TAG, "Signup Successful")

                    startActivity(
                        Intent(
                            this@SignUpActivity,
                            LoginActivity::class.java
                        )
                    )

                    finish()

                } else {

                    Log.e(TAG, "Signup Failed: ${response.message}")

                    Toast.makeText(
                        this@SignUpActivity,
                        response.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: retrofit2.HttpException) {
                val errorBody = e.response()?.errorBody()?.string()
                Log.e(TAG, "HTTP Error: $errorBody")
                Toast.makeText(this@SignUpActivity, "Error: $errorBody", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Log.e(TAG, "Exception: ${e.message}", e)
                Toast.makeText(
                    this@SignUpActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}