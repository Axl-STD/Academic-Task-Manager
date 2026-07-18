package com.example.miproyecto.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.miproyecto.data.local.converter.Converters
import com.example.miproyecto.data.local.dao.TaskDao
import com.example.miproyecto.data.model.Task
import com.example.miproyecto.data.model.User

@Database(entities = [Task::class, User::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mi_proyecto_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
