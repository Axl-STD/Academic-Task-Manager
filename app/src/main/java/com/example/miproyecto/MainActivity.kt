package com.example.miproyecto

import android.content.Intent
import android.graphics.drawable.AnimationDrawable
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ActionMode
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.miproyecto.data.api.RetrofitClient
import com.example.miproyecto.data.local.AppDatabase
import com.example.miproyecto.databinding.ActivityMainBinding
import com.example.miproyecto.ui.admin.AdminMainActivity
import com.example.miproyecto.ui.login.LoginActivity
import com.example.miproyecto.ui.profile.ProfileActivity
import com.example.miproyecto.ui.task.TaskAdapter
import com.example.miproyecto.ui.task.TaskDetailActivity
import com.example.miproyecto.ui.teacher.TeacherMainActivity
import com.example.miproyecto.utils.NetworkUtils
import com.example.miproyecto.utils.SessionManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var taskAdapter: TaskAdapter
    private var actionMode: ActionMode? = null
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        db = AppDatabase.getDatabase(this)
        
        if (!sessionManager.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // --- ANIMACIÓN DE FONDO ---
        val animationDrawable = binding.mainRootLayout.background as AnimationDrawable
        animationDrawable.setEnterFadeDuration(2500)
        animationDrawable.setExitFadeDuration(2500)
        animationDrawable.start()

        val user = sessionManager.getUser()
        when (user?.role?.lowercase()) {
            "admin" -> {
                startActivity(Intent(this, AdminMainActivity::class.java))
                finish()
                return
            }
            "docente" -> {
                startActivity(Intent(this, TeacherMainActivity::class.java))
                finish()
                return
            }
        }

        setSupportActionBar(binding.toolbar)
        setupRecyclerView()

        binding.fabAddTask.setOnClickListener {
            if (NetworkUtils.isNetworkAvailable(this)) {
                startActivity(Intent(this, TaskDetailActivity::class.java))
            } else {
                Toast.makeText(this, "No puedes crear tareas sin conexión", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val user = sessionManager.getUser()
        if (sessionManager.isLoggedIn() && user?.role?.lowercase() != "docente" && user?.role?.lowercase() != "admin") {
            loadTasks()
        }
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(
            onTaskClick = { task ->
                val intent = Intent(this, TaskDetailActivity::class.java).apply {
                    putExtra("TASK_ID", task.id)
                }
                startActivity(intent)
            },
            onStatusChange = { task, isChecked ->
                if (NetworkUtils.isNetworkAvailable(this)) {
                    updateTaskStatus(task, isChecked)
                } else {
                    Toast.makeText(this, "No puedes cambiar el estado sin conexión", Toast.LENGTH_SHORT).show()
                    loadTasks() 
                }
            },
            onSelectionChange = { count ->
                if (count > 0) {
                    if (actionMode == null) {
                        actionMode = startSupportActionMode(actionModeCallback)
                    }
                    actionMode?.title = "$count seleccionadas"
                } else {
                    actionMode?.finish()
                }
            }
        )
        binding.rvTasks.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = taskAdapter
        }
    }

    private val actionModeCallback = object : ActionMode.Callback {
        override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
            mode.menuInflater.inflate(R.menu.selection_menu, menu)
            return true
        }
        override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false
        override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
            return when (item.itemId) {
                R.id.action_delete_selected -> {
                    if (NetworkUtils.isNetworkAvailable(this@MainActivity)) {
                        deleteSelectedTasks()
                    } else {
                        Toast.makeText(this@MainActivity, "No puedes eliminar tareas sin conexión", Toast.LENGTH_SHORT).show()
                    }
                    true
                }
                else -> false
            }
        }
        override fun onDestroyActionMode(mode: ActionMode) {
            taskAdapter.setSelectionMode(false)
            actionMode = null
        }
    }

    private fun deleteSelectedTasks() {
        val idsToDelete = taskAdapter.getSelectedTaskIds()
        lifecycleScope.launch {
            var allSuccess = true
            idsToDelete.forEach { id ->
                try {
                    val response = RetrofitClient.instance.deleteTask(id)
                    if (!response.isSuccessful) allSuccess = false
                } catch (e: Exception) {
                    allSuccess = false
                }
            }
            if (allSuccess) {
                Toast.makeText(this@MainActivity, "Tareas eliminadas", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@MainActivity, "Error al eliminar algunas tareas", Toast.LENGTH_SHORT).show()
            }
            actionMode?.finish()
            loadTasks()
        }
    }

    private fun loadTasks() {
        val user = sessionManager.getUser() ?: return
        val isOnline = NetworkUtils.isNetworkAvailable(this)
        
        binding.tvOfflineBanner.visibility = if (isOnline) View.GONE else View.VISIBLE

        lifecycleScope.launch {
            if (isOnline) {
                try {
                    val response = RetrofitClient.instance.getTasks(user.id!!)
                    if (response.isSuccessful && response.body() != null) {
                        val tasks = response.body()!!
                        taskAdapter.submitList(tasks)
                        db.taskDao().deleteAllTasks()
                        db.taskDao().insertTasks(tasks)
                    }
                } catch (e: Exception) {
                    loadTasksFromLocal()
                }
            } else {
                loadTasksFromLocal()
            }
        }
    }

    private suspend fun loadTasksFromLocal() {
        val localTasks = db.taskDao().getAllTasks()
        taskAdapter.submitList(localTasks)
    }

    private fun updateTaskStatus(task: com.example.miproyecto.data.model.Task, isCompleted: Boolean) {
        val updatedTask = task.copy(status = if (isCompleted) "COMPLETED" else "PENDING")
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.updateTask(updatedTask)
                if (!response.isSuccessful) {
                    loadTasks()
                }
            } catch (e: Exception) {
                loadTasks()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_profile -> {
                startActivity(Intent(this, ProfileActivity::class.java))
                true
            }
            R.id.action_logout -> {
                sessionManager.logout()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
