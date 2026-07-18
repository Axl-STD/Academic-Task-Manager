package com.example.miproyecto.ui.task

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.work.*
import coil.ImageLoader
import coil.load
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.transform.CircleCropTransformation
import com.example.miproyecto.R
import com.example.miproyecto.data.api.RetrofitClient
import com.example.miproyecto.data.local.AppDatabase
import com.example.miproyecto.data.model.Task
import com.example.miproyecto.data.model.User
import com.example.miproyecto.databinding.ActivityTaskDetailBinding
import com.example.miproyecto.databinding.DialogSelectUserBinding
import com.example.miproyecto.databinding.ItemUserSmallBinding
import com.example.miproyecto.databinding.ItemUserSelectableBinding
import com.example.miproyecto.utils.NetworkUtils
import com.example.miproyecto.utils.SessionManager
import com.example.miproyecto.worker.TaskReminderWorker
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class TaskDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTaskDetailBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var db: AppDatabase
    private var taskId: Int? = null
    private var currentTask: Task? = null
    private var assignedUsers = mutableListOf<User>()
    private var completedByUserIds = mutableListOf<Int>()
    private var creatorId: Int = -1
    private var creatorUsername: String? = null
    private var creatorImage: String? = null
    private lateinit var userAdapter: SelectedUserAdapter
    private val calendar = Calendar.getInstance()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val monthDayFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private val personalReminderDates = mutableListOf<String>()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Toast.makeText(this, "Permiso concedido", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaskDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        db = AppDatabase.getDatabase(this)
        creatorId = sessionManager.getUser()?.id ?: -1

        taskId = intent.getIntExtra("TASK_ID", -1).takeIf { it != -1 }

        checkNotificationPermission()
        setupRecyclerView()
        setupDateTimePickers()
        setupFrequencyDropdown()
        setupGroupTaskSwitch()

        if (taskId != null) {
            loadTaskDetails(taskId!!)
            loadPersonalReminders()
        } else {
            binding.groupAssignedUsers.visibility = View.GONE
            binding.btnDeleteTask.visibility = View.GONE
        }

        binding.btnSaveTask.setOnClickListener { saveTask() }
        binding.btnDeleteTask.setOnClickListener { showDeleteConfirmationDialog() }
        binding.btnAddUser.setOnClickListener { showAddUserDialog() }
        binding.btnCompleteMyPart.setOnClickListener { toggleMyCompletion() }
    }

    private fun setupGroupTaskSwitch() {
        binding.switchGroupTask.setOnCheckedChangeListener { _, isChecked ->
            binding.groupAssignedUsers.visibility = if (isChecked) View.VISIBLE else View.GONE
            binding.btnCompleted.visibility = if (isChecked) View.GONE else View.VISIBLE
            val isCreator = sessionManager.getUser()?.id == creatorId
            binding.btnAddUser.visibility = if (isChecked && isCreator) View.VISIBLE else View.GONE
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setupDateTimePickers() {
        binding.etDueDate.setOnClickListener {
            if (sessionManager.getUser()?.id == creatorId || taskId == null) {
                showDatePicker(null) { date -> binding.etDueDate.setText(date) }
            }
        }

        binding.etAddReminderDate.setOnClickListener {
            if (personalReminderDates.size >= 5) return@setOnClickListener
            showDatePicker(monthDayFormat) { date ->
                if (!personalReminderDates.contains(date)) {
                    addReminderChip(date)
                    savePersonalReminders()
                    currentTask?.let { scheduleWork(it) }
                }
            }
        }

        binding.etReminderTime.setOnClickListener {
            showTimePicker { time ->
                binding.etReminderTime.setText(time)
                savePersonalReminders()
                currentTask?.let { scheduleWork(it) }
            }
        }
    }

    private fun showDatePicker(format: SimpleDateFormat?, onDateSelected: (String) -> Unit) {
        val f = format ?: dateFormat
        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth)
            onDateSelected(f.format(calendar.time))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun addReminderChip(date: String) {
        if (!personalReminderDates.contains(date)) personalReminderDates.add(date)
        val chip = Chip(this).apply {
            text = date
            isCloseIconVisible = true
            // Estilos sincronizados con los de compañeros
            setChipBackgroundColorResource(R.color.chip_bg_color)
            setTextColor(ContextCompat.getColor(context, R.color.chip_text_color))
            setCloseIconTintResource(R.color.chip_close_icon_tint)

            setOnCloseIconClickListener {
                binding.cgReminderDates.removeView(this)
                personalReminderDates.remove(date)
                savePersonalReminders()
                currentTask?.let { scheduleWork(it) }
            }
        }
        binding.cgReminderDates.addView(chip)
    }

    private fun showTimePicker(onTimeSelected: (String) -> Unit) {
        TimePickerDialog(this, { _, hourOfDay, minute ->
            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
            calendar.set(Calendar.MINUTE, minute)
            onTimeSelected(timeFormat.format(calendar.time))
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
    }

    private fun setupFrequencyDropdown() {
        val frequencies = arrayOf("NONE", "DAILY", "WEEKLY")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, frequencies)
        binding.actvFrequency.setAdapter(adapter)
        binding.actvFrequency.setOnItemClickListener { _, _, _, _ ->
            savePersonalReminders()
            currentTask?.let { scheduleWork(it) }
        }
    }

    private fun loadPersonalReminders() {
        val prefs = getSharedPreferences("PersonalReminders", Context.MODE_PRIVATE)
        val currentUserId = sessionManager.getUser()?.id ?: return
        val tId = taskId ?: return
        personalReminderDates.clear()
        binding.cgReminderDates.removeAllViews()
        val datesStr = prefs.getString("dates_${tId}_$currentUserId", "") ?: ""
        if (datesStr.isNotEmpty()) datesStr.split(",").forEach { addReminderChip(it) }
        binding.etReminderTime.setText(prefs.getString("time_${tId}_$currentUserId", "09:00"))
        binding.actvFrequency.setText(prefs.getString("freq_${tId}_$currentUserId", "NONE"), false)
    }

    private fun savePersonalReminders() {
        val prefs = getSharedPreferences("PersonalReminders", Context.MODE_PRIVATE)
        val currentUserId = sessionManager.getUser()?.id ?: return
        val tId = taskId ?: return
        prefs.edit().apply {
            putString("dates_${tId}_$currentUserId", personalReminderDates.joinToString(","))
            putString("time_${tId}_$currentUserId", binding.etReminderTime.text.toString())
            putString("freq_${tId}_$currentUserId", binding.actvFrequency.text.toString())
            apply()
        }
    }

    private fun showDeleteConfirmationDialog() {
        AlertDialog.Builder(this).setTitle("Eliminar").setMessage("¿Confirmar?")
            .setPositiveButton("Sí") { _, _ -> deleteTask() }.setNegativeButton("No", null).show()
    }

    private fun setupRecyclerView() {
        userAdapter = SelectedUserAdapter { user ->
            assignedUsers.removeAll { it.id == user.id }
            updateUserListDisplay()
        }
        binding.rvAssignedUsers.apply {
            layoutManager = LinearLayoutManager(this@TaskDetailActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = userAdapter
        }
    }

    private fun updateUserListDisplay() {
        val currentUserId = sessionManager.getUser()?.id
        val displayList = assignedUsers.toMutableList()
        if (!displayList.any { it.id == creatorId } && creatorId != -1) {
            displayList.add(0, User(id = creatorId, username = creatorUsername ?: "Creador", profileImage = creatorImage))
        }
        val filtered = displayList.filter { it.id != currentUserId }
        userAdapter.submitList(filtered)
    }

    private fun showAddUserDialog() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getClassmates(creatorId)
                if (response.isSuccessful) {
                    val currentUserId = sessionManager.getUser()?.id
                    val allUsers = (response.body() ?: emptyList()).filter { it.id != currentUserId }
                    val dialogBinding = DialogSelectUserBinding.inflate(layoutInflater)
                    val selectAdapter = SelectUserAdapter { selectedUser ->
                        if (!assignedUsers.any { it.id == selectedUser.id }) {
                            assignedUsers.add(selectedUser); updateUserListDisplay()
                        }
                    }
                    dialogBinding.rvUserList.apply { layoutManager = LinearLayoutManager(this@TaskDetailActivity); adapter = selectAdapter }
                    selectAdapter.submitList(allUsers)
                    val dialog = AlertDialog.Builder(this@TaskDetailActivity).setTitle("Asignar").setView(dialogBinding.root).setPositiveButton("Cerrar", null).create()
                    dialogBinding.etSearchUser.addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            val query = s.toString().lowercase()
                            selectAdapter.submitList(allUsers.filter { it.username.lowercase().contains(query) || it.fullName.lowercase().contains(query) })
                        }
                        override fun afterTextChanged(s: Editable?) {}
                    })
                    dialog.show()
                }
            } catch (e: Exception) { Toast.makeText(this@TaskDetailActivity, "Error", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun loadTaskDetails(id: Int) {
        val isOnline = NetworkUtils.isNetworkAvailable(this)
        lifecycleScope.launch {
            if (isOnline) {
                try {
                    val response = RetrofitClient.instance.getTaskDetails(id)
                    if (response.isSuccessful && response.body() != null) {
                        val task = response.body()!!
                        displayTask(task)
                        db.taskDao().insertTask(task) // Cachear para modo offline
                    }
                } catch (e: Exception) { loadFromLocal(id) }
            } else {
                loadFromLocal(id)
            }
        }
    }

    private suspend fun loadFromLocal(id: Int) {
        val localTask = db.taskDao().getTaskById(id)
        if (localTask != null) {
            displayTask(localTask)
            Toast.makeText(this, "Viendo datos locales (Sin conexión)", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "No se encontró información local", Toast.LENGTH_SHORT).show()
        }
    }

    private fun displayTask(task: Task) {
        currentTask = task
        val currentUserId = sessionManager.getUser()?.id
        val isCreator = currentUserId == task.creatorId

        binding.etTaskTitle.isEnabled = isCreator
        binding.etTaskDescription.isEnabled = isCreator
        binding.etDueDate.isEnabled = isCreator
        binding.switchGroupTask.isEnabled = isCreator
        binding.btnDeleteTask.visibility = if (isCreator) View.VISIBLE else View.GONE
        binding.btnSaveTask.visibility = if (isCreator) View.VISIBLE else View.GONE
        binding.btnAddUser.visibility = if (isCreator && task.isGroupTask) View.VISIBLE else View.GONE
        binding.btnPending.isEnabled = isCreator
        binding.btnInProgress.isEnabled = isCreator
        binding.btnCompleted.visibility = if (task.isGroupTask) View.GONE else View.VISIBLE
        binding.btnCompleted.isEnabled = isCreator && !task.isGroupTask

        binding.etTaskTitle.setText(task.title ?: "")
        binding.etTaskDescription.setText(task.description ?: "")
        binding.etDueDate.setText(task.dueDate ?: "")
        binding.switchGroupTask.isChecked = task.isGroupTask
        binding.groupAssignedUsers.visibility = if (task.isGroupTask) View.VISIBLE else View.GONE
        
        when (task.status) {
            "PENDING" -> binding.toggleGroupStatus.check(R.id.btnPending)
            "IN_PROGRESS" -> binding.toggleGroupStatus.check(R.id.btnInProgress)
            "COMPLETED" -> binding.toggleGroupStatus.check(R.id.btnCompleted)
        }

        creatorId = task.creatorId ?: -1
        creatorUsername = task.creatorUsername
        creatorImage = task.creatorImage
        assignedUsers = task.assignedUsers.toMutableList()
        completedByUserIds = task.completedByUserIds.toMutableList()
        
        updateUserListDisplay()
        updateCompletionButton(task)
    }

    private fun updateCompletionButton(task: Task) {
        val currentUserId = sessionManager.getUser()?.id ?: return
        val isCreator = currentUserId == creatorId
        val isAssigned = assignedUsers.any { it.id == currentUserId }
        if ((isCreator || isAssigned) && task.status != "COMPLETED") {
            binding.btnCompleteMyPart.visibility = View.VISIBLE
            val alreadyCompleted = completedByUserIds.contains(currentUserId)
            binding.btnCompleteMyPart.text = if (task.isGroupTask) (if (alreadyCompleted) "Desmarcar mi parte" else "Marcar mi parte como completada")
            else (if (alreadyCompleted) "Desmarcar tarea" else "Marcar como completada")
        } else {
            binding.btnCompleteMyPart.visibility = View.GONE
        }
    }

    private fun toggleMyCompletion() {
        if (!NetworkUtils.isNetworkAvailable(this)) {
            Toast.makeText(this, "Requiere internet para sincronizar progreso", Toast.LENGTH_SHORT).show()
            return
        }
        val tId = taskId ?: return
        val uId = sessionManager.getUser()?.id ?: return
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.toggleTaskCompletion(tId, uId)
                if (response.isSuccessful) loadTaskDetails(tId)
            } catch (e: Exception) { Toast.makeText(this@TaskDetailActivity, "Error", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun scheduleWork(task: Task) {
        val workManager = WorkManager.getInstance(this)
        val currentUserId = sessionManager.getUser()?.id ?: return
        val tagBase = "task_${task.id}_user_$currentUserId"
        workManager.cancelAllWorkByTag(tagBase)
        val taskTitle = task.title ?: "Recordatorio"

        personalReminderDates.forEach { dateStr ->
            val parts = dateStr.split("/")
            if (parts.size == 2) {
                val reminderCal = Calendar.getInstance().apply {
                    set(Calendar.MONTH, parts[1].toInt() - 1); set(Calendar.DAY_OF_MONTH, parts[0].toInt()); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0)
                    if (timeInMillis < System.currentTimeMillis()) add(Calendar.YEAR, 1)
                }
                val data = workDataOf("TASK_TITLE" to taskTitle, "TASK_DESCRIPTION" to "Hoy vence tu recordatorio", "TASK_ID" to (task.id ?: 0))
                val request = OneTimeWorkRequestBuilder<TaskReminderWorker>().setInitialDelay(reminderCal.timeInMillis - System.currentTimeMillis(), TimeUnit.MILLISECONDS).setInputData(data).addTag(tagBase).build()
                workManager.enqueue(request)
            }
        }

        val frequency = binding.actvFrequency.text.toString()
        val timeStr = binding.etReminderTime.text.toString()
        if (frequency != "NONE" && timeStr.isNotEmpty()) {
            val timeParts = timeStr.split(":")
            val recurringCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, timeParts[0].toInt()); set(Calendar.MINUTE, timeParts[1].toInt()); set(Calendar.SECOND, 0)
                if (timeInMillis < System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
            }
            val interval = if (frequency == "DAILY") 1L else 7L
            val data = workDataOf("TASK_TITLE" to taskTitle, "TASK_DESCRIPTION" to "Recordatorio de tarea", "TASK_ID" to (task.id ?: 0))
            val periodicRequest = PeriodicWorkRequestBuilder<TaskReminderWorker>(interval, TimeUnit.DAYS).setInitialDelay(recurringCal.timeInMillis - System.currentTimeMillis(), TimeUnit.MILLISECONDS).setInputData(data).addTag(tagBase).build()
            workManager.enqueueUniquePeriodicWork("${tagBase}_periodic", ExistingPeriodicWorkPolicy.REPLACE, periodicRequest)
        }
    }

    private fun saveTask() {
        if (!NetworkUtils.isNetworkAvailable(this)) {
            Toast.makeText(this, "Requiere internet para guardar cambios", Toast.LENGTH_SHORT).show()
            return
        }
        val title = binding.etTaskTitle.text.toString().trim()
        val description = binding.etTaskDescription.text.toString().trim()
        val dueDate = binding.etDueDate.text.toString().trim()
        val isGroup = binding.switchGroupTask.isChecked
        val status = when (binding.toggleGroupStatus.checkedButtonId) {
            R.id.btnPending -> "PENDING"; R.id.btnInProgress -> "IN_PROGRESS"; R.id.btnCompleted -> "COMPLETED"; else -> "PENDING"
        }
        if (title.isEmpty()) return
        val task = Task(id = taskId, title = title, description = description, status = status, creatorId = creatorId, assignedUserIds = assignedUsers.mapNotNull { it.id }, dueDate = dueDate.ifEmpty { null }, isGroupTask = isGroup)
        lifecycleScope.launch {
            try {
                val response = if (taskId == null) RetrofitClient.instance.createTask(task) else RetrofitClient.instance.updateTask(task)
                if (response.isSuccessful) {
                    val savedTask = response.body() ?: task
                    savePersonalReminders(); scheduleWork(savedTask); finish()
                }
            } catch (e: Exception) { Toast.makeText(this@TaskDetailActivity, "Error", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun deleteTask() {
        if (!NetworkUtils.isNetworkAvailable(this)) {
            Toast.makeText(this, "Requiere internet para eliminar", Toast.LENGTH_SHORT).show()
            return
        }
        taskId?.let { id ->
            lifecycleScope.launch {
                try {
                    val response = RetrofitClient.instance.deleteTask(id)
                    if (response.isSuccessful) {
                        WorkManager.getInstance(this@TaskDetailActivity).cancelAllWorkByTag("task_${id}_user_$creatorId")
                        finish()
                    }
                } catch (e: Exception) { Toast.makeText(this@TaskDetailActivity, "Error", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    inner class SelectedUserAdapter(private val onRemove: (User) -> Unit) : ListAdapter<User, SelectedUserAdapter.ViewHolder>(UserDiffCallback()) {
        inner class ViewHolder(val binding: ItemUserSmallBinding) : RecyclerView.ViewHolder(binding.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemUserSmallBinding.inflate(LayoutInflater.from(parent.context), parent, false); return ViewHolder(binding)
        }
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val user = getItem(position); val isCompleted = completedByUserIds.contains(user.id)
            holder.binding.chipUser.text = if (isCompleted) "${user.username} - Completado" else user.username
            if (isCompleted) holder.binding.chipUser.setTextColor(Color.parseColor("#4CAF50")) else holder.binding.chipUser.setTextColor(Color.BLACK)
            
            val imageLoader = ImageLoader.Builder(this@TaskDetailActivity)
                .okHttpClient { RetrofitClient.getUnsafeOkHttpClient() }
                .build()

            if (!user.profileImage.isNullOrBlank()) {
                val fullUrl = "${RetrofitClient.BASE_URL}${user.profileImage}"
                val request = ImageRequest.Builder(this@TaskDetailActivity)
                    .data(fullUrl)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .transformations(CircleCropTransformation())
                    .target { drawable ->
                        holder.binding.chipUser.chipIcon = drawable; holder.binding.chipUser.isChipIconVisible = true
                    }.build(); imageLoader.enqueue(request)
            } else holder.binding.chipUser.isChipIconVisible = false
            holder.binding.chipUser.isCloseIconVisible = (sessionManager.getUser()?.id == creatorId && user.id != creatorId)
            holder.binding.chipUser.setOnCloseIconClickListener { onRemove(user) }
        }
    }

    inner class SelectUserAdapter(private val onSelect: (User) -> Unit) : ListAdapter<User, SelectUserAdapter.ViewHolder>(UserDiffCallback()) {
        inner class ViewHolder(val binding: ItemUserSelectableBinding) : RecyclerView.ViewHolder(binding.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemUserSelectableBinding.inflate(LayoutInflater.from(parent.context), parent, false); return ViewHolder(binding)
        }
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val user = getItem(position); holder.binding.tvUsername.text = user.username; holder.binding.tvFullName.text = user.fullName
            
            val imageLoader = ImageLoader.Builder(this@TaskDetailActivity)
                .okHttpClient { RetrofitClient.getUnsafeOkHttpClient() }
                .build()

            if (!user.profileImage.isNullOrBlank()) {
                val fullUrl = "${RetrofitClient.BASE_URL}${user.profileImage}"
                holder.binding.ivUserAvatar.load(fullUrl, imageLoader) { 
                    memoryCachePolicy(CachePolicy.ENABLED)
                    diskCachePolicy(CachePolicy.ENABLED)
                    transformations(CircleCropTransformation()); placeholder(R.drawable.ic_launcher_foreground); error(R.drawable.ic_launcher_foreground) 
                }
            } else holder.binding.ivUserAvatar.setImageResource(android.R.drawable.ic_menu_gallery)
            holder.binding.root.setOnClickListener { onSelect(user) }
        }
    }

    class UserDiffCallback : DiffUtil.ItemCallback<User>() {
        override fun areItemsTheSame(oldItem: User, newItem: User): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: User, newItem: User): Boolean = oldItem == newItem
    }
}
