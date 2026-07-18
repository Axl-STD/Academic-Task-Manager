package com.example.miproyecto.data.api

import com.example.miproyecto.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @POST("login.php")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("register.php")
    suspend fun register(@Body user: User): Response<User>

    @GET("get_users.php")
    suspend fun getUsers(): Response<List<User>>

    @POST("update_user.php")
    suspend fun updateUser(@Body user: User): Response<User>

    @Multipart
    @POST("upload_profile_image.php")
    suspend fun uploadProfileImage(
        @Part("user_id") userId: RequestBody,
        @Part image: MultipartBody.Part
    ): Response<User>

    @GET("get_task.php")
    suspend fun getTasks(@Query("user_id") userId: Int): Response<List<Task>>

    @GET("get_task.php")
    suspend fun getTaskDetails(@Query("id") id: Int): Response<Task>

    @POST("create_task.php")
    suspend fun createTask(@Body task: Task): Response<Task>

    @POST("update_task.php")
    suspend fun updateTask(@Body task: Task): Response<Task>

    @GET("delete_task.php")
    suspend fun deleteTask(@Query("id") id: Int): Response<Unit>

    // --- Endpoints para Secciones ---

    @POST("create_section.php")
    suspend fun createSection(@Body section: Section): Response<Section>

    @POST("add_students_to_section.php")
    suspend fun addStudentsToSection(
        @Query("section_id") sectionId: Int,
        @Body studentIds: List<Int>
    ): Response<Unit>

    @GET("get_my_sections.php")
    suspend fun getMySections(@Query("user_id") userId: Int): Response<List<Section>>

    @GET("get_classmates.php")
    suspend fun getClassmates(@Query("user_id") userId: Int): Response<List<User>>

    // --- Nuevos Endpoints para Tareas ---

    @POST("toggle_task_completion.php")
    suspend fun toggleTaskCompletion(
        @Query("task_id") taskId: Int,
        @Query("user_id") userId: Int
    ): Response<Task>
}
