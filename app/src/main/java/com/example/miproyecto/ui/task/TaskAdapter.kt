package com.example.miproyecto.ui.task

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.ImageLoader
import coil.load
import com.example.miproyecto.R
import com.example.miproyecto.data.api.RetrofitClient
import com.example.miproyecto.data.model.Task
import com.example.miproyecto.data.model.User
import com.example.miproyecto.databinding.ItemTaskBinding
import com.example.miproyecto.utils.SessionManager
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.RelativeCornerSize

class TaskAdapter(
    private val onTaskClick: (Task) -> Unit,
    private val onStatusChange: (Task, Boolean) -> Unit,
    private val onSelectionChange: (Int) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskDiffCallback()) {

    private val selectedTasks = mutableSetOf<Int>()
    private var isSelectionMode = false

    fun setSelectionMode(enabled: Boolean) {
        isSelectionMode = enabled
        if (!enabled) selectedTasks.clear()
        notifyDataSetChanged()
    }

    fun isSelectionMode() = isSelectionMode

    fun getSelectedTaskIds(): List<Int> = selectedTasks.toList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TaskViewHolder(private val binding: ItemTaskBinding) : RecyclerView.ViewHolder(binding.root) {
        private val sessionManager = SessionManager(binding.root.context)
        private val currentUserId = sessionManager.getUser()?.id

        fun bind(task: Task) {
            binding.tvTaskTitle.text = task.title
            binding.tvTaskDescription.text = task.description
            
            when (task.status) {
                "PENDING" -> {
                    binding.tvStatus.text = "PENDIENTE"
                    binding.tvStatus.setTextColor(Color.RED)
                }
                "IN_PROGRESS" -> {
                    binding.tvStatus.text = "EN PROGRESO"
                    binding.tvStatus.setTextColor(Color.BLUE)
                }
                "COMPLETED" -> {
                    binding.tvStatus.text = "TERMINADO"
                    binding.tvStatus.setTextColor(Color.parseColor("#006400"))
                }
                else -> {
                    binding.tvStatus.text = task.status
                    binding.tvStatus.setTextColor(Color.GRAY)
                }
            }
            
            setupAssignedUsersAvatars(task)

            val isSelected = selectedTasks.contains(task.id)
            binding.root.setBackgroundColor(if (isSelected) Color.parseColor("#D3D3D3") else Color.TRANSPARENT)
            binding.tvStatus.visibility = View.VISIBLE

            binding.root.setOnClickListener {
                if (isSelectionMode) {
                    toggleSelection(task.id!!)
                } else {
                    onTaskClick(task)
                }
            }

            binding.root.setOnLongClickListener {
                if (!isSelectionMode) {
                    isSelectionMode = true
                    toggleSelection(task.id!!)
                    true
                } else false
            }
        }

        private fun setupAssignedUsersAvatars(task: Task) {
            binding.layoutUserAvatars.removeAllViews()
            
            val displayUsers = mutableListOf<User>()
            
            if (task.creatorId != currentUserId && task.creatorUsername != null) {
                displayUsers.add(User(
                    id = task.creatorId,
                    username = task.creatorUsername,
                    fullName = "", 
                    email = "",
                    profileImage = task.creatorImage
                ))
            }
            
            task.assignedUsers.forEach { user ->
                if (user.id != currentUserId) {
                    displayUsers.add(user)
                }
            }

            val imageLoader = ImageLoader.Builder(binding.root.context)
                .okHttpClient { RetrofitClient.getUnsafeOkHttpClient() }
                .build()

            displayUsers.take(4).forEach { user ->
                val imageView = ShapeableImageView(binding.root.context).apply {
                    val size = (24 * resources.displayMetrics.density).toInt()
                    layoutParams = LinearLayout.LayoutParams(size, size).apply {
                        marginEnd = (4 * resources.displayMetrics.density).toInt()
                    }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    shapeAppearanceModel = shapeAppearanceModel.toBuilder()
                        .setAllCornerSizes(RelativeCornerSize(0.5f))
                        .build()
                    strokeColor = android.content.res.ColorStateList.valueOf(Color.parseColor("#DDDDDD"))
                    strokeWidth = 1f * resources.displayMetrics.density
                }

                if (!user.profileImage.isNullOrBlank()) {
                    val url = "${RetrofitClient.BASE_URL}${user.profileImage}"
                    imageView.load(url, imageLoader)
                } else {
                    imageView.setImageResource(android.R.drawable.ic_menu_gallery)
                    imageView.setPadding(4, 4, 4, 4)
                }
                binding.layoutUserAvatars.addView(imageView)
            }

            if (displayUsers.isEmpty()) {
                binding.tvUsers.text = "Solo tú"
            } else {
                val firstUser = displayUsers[0].username
                val count = displayUsers.size
                binding.tvUsers.text = if (count > 1) "$firstUser y ${count - 1} más" else firstUser
            }
        }

        private fun toggleSelection(taskId: Int) {
            if (selectedTasks.contains(taskId)) {
                selectedTasks.remove(taskId)
            } else {
                selectedTasks.add(taskId)
            }
            notifyItemChanged(adapterPosition)
            onSelectionChange(selectedTasks.size)
        }
    }

    class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem == newItem
    }
}
