package com.example.miproyecto.ui.profile

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.ImageLoader
import coil.load
import coil.request.CachePolicy
import coil.transform.CircleCropTransformation
import com.example.miproyecto.data.api.RetrofitClient
import com.example.miproyecto.data.model.User
import com.example.miproyecto.databinding.ActivityProfileBinding
import com.example.miproyecto.utils.SessionManager
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var sessionManager: SessionManager
    private var currentUser: User? = null

    private val pickMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            uploadProfileImage(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        currentUser = sessionManager.getUser()

        loadUserData()

        binding.btnUpdateProfile.setOnClickListener {
            updateProfile()
        }

        binding.fabEditPhoto.setOnClickListener {
            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    private fun loadUserData() {
        currentUser?.let { user ->
            binding.etFullName.setText(user.fullName)
            binding.etEmail.setText(user.email)
            binding.tvUsernameTitle.text = "@${user.username}"
            
            if (!user.profileImage.isNullOrBlank()) {
                val fullUrl = "${RetrofitClient.BASE_URL}${user.profileImage}"
                
                val imageLoader = ImageLoader.Builder(this)
                    .crossfade(true)
                    .okHttpClient { RetrofitClient.getUnsafeOkHttpClient() }
                    .build()

                binding.ivProfilePicture.load(fullUrl, imageLoader) {
                    diskCachePolicy(CachePolicy.ENABLED)
                    memoryCachePolicy(CachePolicy.ENABLED)
                    transformations(CircleCropTransformation())
                }
            } else {
                binding.ivProfilePicture.setImageResource(android.R.drawable.ic_menu_gallery)
            }
        }
    }

    private fun uploadProfileImage(uri: Uri) {
        val userId = currentUser?.id ?: return
        
        val file = File(cacheDir, "profile_temp.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        }

        val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("image", file.name, requestFile)
        val userIdPart = userId.toString().toRequestBody("text/plain".toMediaTypeOrNull())

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.uploadProfileImage(userIdPart, body)
                if (response.isSuccessful && response.body() != null) {
                    val updatedUser = response.body()!!
                    sessionManager.saveSession(sessionManager.getToken() ?: "", updatedUser)
                    currentUser = updatedUser
                    loadUserData()
                    Toast.makeText(this@ProfileActivity, "Foto actualizada", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, "Error de red", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateProfile() {
        val fullName = binding.etFullName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()

        if (fullName.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Todos los campos son obligatorios", Toast.LENGTH_SHORT).show()
            return
        }

        val updatedUser = currentUser?.copy(
            fullName = fullName,
            email = email
        ) ?: return

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.updateUser(updatedUser)
                if (response.isSuccessful && response.body() != null) {
                    val savedUser = response.body()!!
                    sessionManager.saveSession(sessionManager.getToken() ?: "", savedUser)
                    Toast.makeText(this@ProfileActivity, "Perfil actualizado", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, "Error de red", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
