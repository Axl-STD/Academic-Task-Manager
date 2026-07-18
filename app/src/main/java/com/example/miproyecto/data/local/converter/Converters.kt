package com.example.miproyecto.data.local.converter

import androidx.room.TypeConverter
import com.example.miproyecto.data.model.User
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    @TypeConverter
    fun fromUserList(value: List<User>?): String? {
        val type = Types.newParameterizedType(List::class.java, User::class.java)
        val adapter = moshi.adapter<List<User>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toUserList(value: String?): List<User>? {
        if (value == null) return null
        val type = Types.newParameterizedType(List::class.java, User::class.java)
        val adapter = moshi.adapter<List<User>>(type)
        return adapter.fromJson(value)
    }

    @TypeConverter
    fun fromIntList(value: List<Int>?): String? {
        val type = Types.newParameterizedType(List::class.java, Integer::class.java)
        val adapter = moshi.adapter<List<Int>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toIntList(value: String?): List<Int>? {
        if (value == null) return null
        val type = Types.newParameterizedType(List::class.java, Integer::class.java)
        val adapter = moshi.adapter<List<Int>>(type)
        return adapter.fromJson(value)
    }
}
