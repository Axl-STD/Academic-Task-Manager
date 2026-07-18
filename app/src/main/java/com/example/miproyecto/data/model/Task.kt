package com.example.miproyecto.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "tasks")
data class Task(
    @Json(name = "id") 
    @PrimaryKey 
    val id: Int? = null,

    @Json(name = "title") 
    val title: String? = null,

    @Json(name = "description") 
    val description: String? = null,

    @Json(name = "status") 
    val status: String? = "PENDING",

    @ColumnInfo(name = "creator_id")
    @Json(name = "creator_id") 
    val creatorId: Int? = null,

    @ColumnInfo(name = "creator_username")
    @Json(name = "creator_username") 
    val creatorUsername: String? = null,

    @ColumnInfo(name = "creator_image")
    @Json(name = "creator_image") 
    val creatorImage: String? = null,

    @ColumnInfo(name = "assigned_users")
    @Json(name = "assigned_users") 
    val assignedUsers: List<User> = emptyList(),

    @ColumnInfo(name = "assigned_user_ids")
    @Json(name = "assigned_user_ids") 
    val assignedUserIds: List<Int>? = null,
    
    //campos para Fechas y Recordatorios
    @ColumnInfo(name = "created_at")
    @Json(name = "created_at") 
    val createdAt: String? = null,

    @ColumnInfo(name = "due_date")
    @Json(name = "due_date") 
    val dueDate: String? = null, 

    @ColumnInfo(name = "reminder_date")
    @Json(name = "reminder_date") 
    val reminderDate: String? = null, 

    @ColumnInfo(name = "reminder_time")
    @Json(name = "reminder_time") 
    val reminderTime: String? = null, // Nueva campo para la hora

    @ColumnInfo(name = "reminder_frequency")
    @Json(name = "reminder_frequency") 
    val reminderFrequency: String? = "NONE", 
    
    // --- Control Grupal ---
    @ColumnInfo(name = "is_group_task")
    @Json(name = "is_group_task") 
    val isGroupTask: Boolean = false,

    @ColumnInfo(name = "completed_by_users")
    @Json(name = "completed_by_users") 
    val completedByUserIds: List<Int> = emptyList()
)
