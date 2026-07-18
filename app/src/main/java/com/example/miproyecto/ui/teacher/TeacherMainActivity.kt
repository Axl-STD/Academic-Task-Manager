package com.example.miproyecto.ui.teacher

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.CircleCropTransformation
import com.example.miproyecto.R
import com.example.miproyecto.data.api.RetrofitClient
import com.example.miproyecto.data.model.Section
import com.example.miproyecto.data.model.User
import com.example.miproyecto.databinding.ActivityTeacherMainBinding
import com.example.miproyecto.databinding.DialogSelectUserBinding
import com.example.miproyecto.databinding.ItemUserSelectableBinding
import com.example.miproyecto.ui.login.LoginActivity
import com.example.miproyecto.utils.SessionManager
import kotlinx.coroutines.launch

class TeacherMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTeacherMainBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var sectionAdapter: SectionAdapter
    private var teacherId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTeacherMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        teacherId = sessionManager.getUser()?.id ?: -1

        setSupportActionBar(binding.toolbar)

        setupRecyclerView()

        binding.fabAddSection.setOnClickListener {
            showCreateSectionDialog()
        }

        loadSections()
    }

    private fun setupRecyclerView() {
        sectionAdapter = SectionAdapter { section ->
            showAddStudentsDialog(section)
        }
        binding.rvSections.apply {
            layoutManager = LinearLayoutManager(this@TeacherMainActivity)
            adapter = sectionAdapter
        }
    }

    private fun loadSections() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getMySections(teacherId)
                if (response.isSuccessful) {
                    sectionAdapter.submitList(response.body())
                }
            } catch (e: Exception) {
                Toast.makeText(this@TeacherMainActivity, "Error al cargar secciones", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCreateSectionDialog() {
        val editText = EditText(this)
        editText.hint = "Ej: Matemáticas 5to B"
        
        AlertDialog.Builder(this)
            .setTitle("Nueva Sección")
            .setMessage("Ingresa el nombre de la nueva clase:")
            .setView(editText)
            .setPositiveButton("Crear") { _, _ ->
                val name = editText.text.toString().trim()
                if (name.isNotEmpty()) {
                    createSection(name)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun createSection(name: String) {
        val section = Section(name = name, teacherId = teacherId)
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.createSection(section)
                if (response.isSuccessful) {
                    Toast.makeText(this@TeacherMainActivity, "Sección creada", Toast.LENGTH_SHORT).show()
                    loadSections()
                }
            } catch (e: Exception) {
                Toast.makeText(this@TeacherMainActivity, "Error al crear sección", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddStudentsDialog(section: Section) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getUsers()
                if (response.isSuccessful) {
                    val allStudents = (response.body() ?: emptyList()).filter { it.role?.lowercase() == "user" }
                    val dialogBinding = DialogSelectUserBinding.inflate(layoutInflater)
                    
                    val selectedIds = section.students.mapNotNull { it.id }.toMutableSet()
                    
                    val adapter = MultiSelectUserAdapter(selectedIds)
                    dialogBinding.rvUserList.apply {
                        layoutManager = LinearLayoutManager(this@TeacherMainActivity)
                        this.adapter = adapter
                    }
                    adapter.submitList(allStudents)

                    dialogBinding.etSearchUser.addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            val query = s.toString().lowercase()
                            adapter.submitList(allStudents.filter { 
                                it.username.lowercase().contains(query) || it.fullName.lowercase().contains(query) 
                            })
                        }
                        override fun afterTextChanged(s: Editable?) {}
                    })

                    AlertDialog.Builder(this@TeacherMainActivity)
                        .setTitle("Añadir Alumnos a ${section.name}")
                        .setView(dialogBinding.root)
                        .setPositiveButton("Guardar") { _, _ ->
                            saveStudentsToSection(section.id!!, selectedIds.toList())
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@TeacherMainActivity, "Error al cargar alumnos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveStudentsToSection(sectionId: Int, studentIds: List<Int>) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.addStudentsToSection(sectionId, studentIds)
                if (response.isSuccessful) {
                    Toast.makeText(this@TeacherMainActivity, "Alumnos asignados", Toast.LENGTH_SHORT).show()
                    loadSections()
                }
            } catch (e: Exception) {
                Toast.makeText(this@TeacherMainActivity, "Error al guardar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                showLogoutConfirmation()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Estás seguro de que deseas salir?")
            .setPositiveButton("Sí, salir") { _, _ ->
                sessionManager.logout()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    inner class MultiSelectUserAdapter(private val selectedIds: MutableSet<Int>) : 
        ListAdapter<User, MultiSelectUserAdapter.ViewHolder>(UserDiffCallback()) {
        
        inner class ViewHolder(val binding: ItemUserSelectableBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemUserSelectableBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val user = getItem(position)
            holder.binding.tvUsername.text = user.username
            holder.binding.tvFullName.text = user.fullName
            
            // Cargar imagen de perfil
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

            // Estado del CheckBox
            holder.binding.cbSelected.isChecked = selectedIds.contains(user.id)

            holder.binding.root.setOnClickListener {
                val userId = user.id ?: return@setOnClickListener
                if (selectedIds.contains(userId)) {
                    selectedIds.remove(userId)
                } else {
                    selectedIds.add(userId)
                }
                notifyItemChanged(position)
            }
        }
    }

    class UserDiffCallback : DiffUtil.ItemCallback<User>() {
        override fun areItemsTheSame(oldItem: User, newItem: User): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: User, newItem: User): Boolean = oldItem == newItem
    }
}
