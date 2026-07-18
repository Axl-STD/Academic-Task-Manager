package com.example.miproyecto.ui.register

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.miproyecto.R
import com.example.miproyecto.data.api.RetrofitClient
import com.example.miproyecto.data.model.User
import com.example.miproyecto.databinding.ActivityRegisterBinding
import com.example.miproyecto.utils.SessionManager
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        
        // SEGURIDAD: Solo el ADMIN ve el selector de roles
        val currentUser = sessionManager.getUser()
        if (currentUser?.role?.lowercase() == "admin") {
            binding.tvRoleLabel.visibility = View.VISIBLE
            binding.rgRole.visibility = View.VISIBLE
            binding.tvRegisterTitle.text = "Registrar Nuevo Usuario"
        } else {
            binding.tvRoleLabel.visibility = View.GONE
            binding.rgRole.visibility = View.GONE
        }

        binding.btnRegister.setOnClickListener {
            register()
        }
    }

    private fun register() {
        val fullName = binding.etFullName.text.toString().trim()
        val username = binding.etUsername.text.toString().trim()
        val email = binding.etRegisterEmail.text.toString().trim()
        val password = binding.etRegisterPassword.text.toString().trim()
        
        // Si el selector está oculto, el rol siempre es USER
        val role = if (binding.rgRole.visibility == View.VISIBLE && binding.rbTeacher.isChecked) {
            "DOCENTE"
        } else {
            "USER"
        }

        if (!validateForm(fullName, username, email, password)) return

        binding.pbRegister.visibility = View.VISIBLE
        binding.btnRegister.isEnabled = false

        lifecycleScope.launch {
            try {
                val newUser = User(
                    fullName = fullName,
                    username = username,
                    email = email,
                    role = role,
                    password = password
                )
                val response = RetrofitClient.instance.register(newUser)
                if (response.isSuccessful) {
                    val msg = if (role == "DOCENTE") "Docente registrado con éxito" else "Registro exitoso"
                    Toast.makeText(this@RegisterActivity, msg, Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    val errorMsg = response.errorBody()?.string() ?: response.message()
                    Toast.makeText(this@RegisterActivity, "Error: $errorMsg", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@RegisterActivity, "Error de red", Toast.LENGTH_SHORT).show()
            } finally {
                binding.pbRegister.visibility = View.GONE
                binding.btnRegister.isEnabled = true
            }
        }
    }

    private fun validateForm(fullName: String, username: String, email: String, password: String): Boolean {
        var isValid = true
        if (fullName.isEmpty()) { binding.tilFullName.error = "Obligatorio"; isValid = false }
        if (username.isEmpty()) { binding.tilUsername.error = "Obligatorio"; isValid = false }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) { 
            binding.tilRegisterEmail.error = "Correo inválido"; isValid = false 
        }
        if (password.length < 6) { binding.tilRegisterPassword.error = "Mínimo 6 caracteres"; isValid = false }
        return isValid
    }
}
