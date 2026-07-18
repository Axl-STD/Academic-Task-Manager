package com.example.miproyecto.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Section(
    @Json(name = "id") val id: Int? = null,
    @Json(name = "name") val name: String,
    @Json(name = "teacher_id") val teacherId: Int,
    @Json(name = "students") val students: List<User> = emptyList()
)
