package com.example.doi_fix.data.model

import com.google.gson.annotations.SerializedName

data class LoginResponse(
    val success: Boolean,
    val message: String,
    val data: UserData?
)

data class UserData(
    val id: String?,
    @SerializedName("full_name") val fullName: String?,
    val email: String?,
    @SerializedName("profile_image") val profileImage: String? // TAMBAHKAN INI
)