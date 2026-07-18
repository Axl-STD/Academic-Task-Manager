package com.example.miproyecto.ui.admin

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.CircleCropTransformation
import com.example.miproyecto.R
import com.example.miproyecto.data.api.RetrofitClient
import com.example.miproyecto.data.model.User
import com.example.miproyecto.databinding.ActivityAdminMainBinding
import com.example.miproyecto.databinding.DialogSelectUserBinding
import com.example.miproyecto.databinding.ItemUserSelectableBinding
import com.example.miproyecto.ui.login.LoginActivity
import com.example.miproyecto.ui.register.RegisterActivity
import com.example.miproyecto.utils.SessionManager
import kotlinx.coroutines.launch

class AdminMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminMainBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        binding.cardRegisterUser.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.cardViewUsers.setOnClickListener {
            showUserListDialog()
        }

        binding.btnAdminLogout.setOnClickListener {
            sessionManager.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun showUserListDialog() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getUsers()
                if (response.isSuccessful) {
                    val allUsers = response.body() ?: emptyList()
                    val dialogBinding = DialogSelectUserBinding.inflate(layoutInflater)
                    
                    // Adaptamos el diálogo de búsqueda para el Admin
                    val adapter = AdminUserAdapter()
                    dialogBinding.rvUserList.apply {
                        layoutManager = LinearLayoutManager(this@AdminMainActivity)
                        this.adapter = adapter
                    }
                    adapter.submitList(allUsers)

                    dialogBinding.etSearchUser.addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            val query = s.toString().lowercase()
                            adapter.submitList(allUsers.filter { 
                                it.username.lowercase().contains(query) || it.fullName.lowercase().contains(query) 
                            })
                        }
                        override fun afterTextChanged(s: Editable?) {}
                    })

                    AlertDialog.Builder(this@AdminMainActivity)
                        .setTitle("Usuarios Registrados")
                        .setView(dialogBinding.root)
                        .setPositiveButton("Cerrar", null)
                        .show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@AdminMainActivity, "Error al cargar usuarios", Toast.LENGTH_SHORT).show()
            }
        }
    }

    inner class AdminUserAdapter : ListAdapter<User, AdminUserAdapter.ViewHolder>(UserDiffCallback()) {
        inner class ViewHolder(val binding: ItemUserSelectableBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemUserSelectableBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val user = getItem(position)
            holder.binding.tvUsername.text = "${user.username} (${user.role})"
            holder.binding.tvFullName.text = user.fullName
            holder.binding.cbSelected.visibility = android.view.View.GONE // No necesitamos checkbox aquí
            
            if (!user.profileImage.isNullOrBlank()) {
                val fullUrl = "${RetrofitClient.BASE_URL}${user.profileImage}"
                holder.binding.ivUserAvatar.load(fullUrl) {
                    transformations(CircleCropTransformation())
                    placeholder(R.drawable.ic_launcher_foreground)
                    error(R.drawable.ic_launcher_foreground)
                }
            } else {
                holder.binding.ivUserAvatar.setImageResource(android.R.drawable.ic_menu_gallery)
            }
        }
    }

    class UserDiffCallback : androidx.recyclerview.widget.DiffUtil.ItemCallback<User>() {
        override fun areItemsTheSame(oldItem: User, newItem: User): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: User, newItem: User): Boolean = oldItem == newItem
    }
}
