package com.sp.orderflow.model

import com.google.gson.annotations.SerializedName

data class SignupRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("phoneNumber") val phoneNumber: String,
    @SerializedName("password") val password: String,
    @SerializedName("confirmPassword") val confirmPassword: String
)

data class SignupResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String
)
