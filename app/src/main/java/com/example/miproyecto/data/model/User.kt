package com.example.miproyecto.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "users")
data class User(
    @Json(name = "id") @PrimaryKey val id: Int? = null,
    @Json(name = "username") val username: String = "",
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "email") val email: String? = null,
    @Json(name = "role") val role: String? = "user",
    @Json(name = "password") val password: String? = null,
    @Json(name = "profile_image") val profileImage: String? = null
)
