package com.example.miproyecto.ui.teacher

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.miproyecto.data.model.Section
import com.example.miproyecto.databinding.ItemSectionBinding

class SectionAdapter(private val onSectionClick: (Section) -> Unit) :
    ListAdapter<Section, SectionAdapter.SectionViewHolder>(SectionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SectionViewHolder {
        val binding = ItemSectionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SectionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SectionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SectionViewHolder(private val binding: ItemSectionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(section: Section) {
            binding.tvSectionName.text = section.name
            binding.tvStudentCount.text = "${section.students.size} Estudiantes"
            binding.root.setOnClickListener { onSectionClick(section) }
        }
    }

    class SectionDiffCallback : DiffUtil.ItemCallback<Section>() {
        override fun areItemsTheSame(oldItem: Section, newItem: Section): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Section, newItem: Section): Boolean = oldItem == newItem
    }
}
