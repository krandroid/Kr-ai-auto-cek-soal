package com.example.ui.riwayat

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.R
import com.example.data.GradingRecord
import com.example.databinding.ItemGradingRecordBinding

class GradingListAdapter(
    private val onDeleteClicked: (GradingRecord) -> Unit,
    private val onItemClicked: (GradingRecord) -> Unit
) : ListAdapter<GradingRecord, GradingListAdapter.GradingViewHolder>(DiffCallback) {

    inner class GradingViewHolder(
        private val binding: ItemGradingRecordBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(record: GradingRecord) {
            binding.tvItemName.text = record.studentName
            binding.tvItemSubject.text = record.subjectName
            binding.tvItemDate.text = record.date
            binding.tvItemGrade.text = record.grade
            binding.tvItemScore.text = "Skor: ${record.score}"

            // Style based on grade
            val context = binding.root.context
            when (record.grade.uppercase()) {
                "A", "B" -> {
                    // Success Green theme
                    binding.cardBadge.setCardBackgroundColor(context.getColor(R.color.bg_dark))
                    binding.cardBadge.strokeWidth = 2
                    binding.cardBadge.strokeColor = context.getColor(R.color.accent_green)
                    binding.tvItemGrade.setTextColor(context.getColor(R.color.accent_green))
                }
                "C" -> {
                    // Mid Amber theme
                    binding.cardBadge.setCardBackgroundColor(context.getColor(R.color.bg_dark))
                    binding.cardBadge.strokeWidth = 2
                    binding.cardBadge.strokeColor = context.getColor(R.color.text_secondary)
                    binding.tvItemGrade.setTextColor(context.getColor(R.color.text_secondary))
                }
                else -> {
                    // Alert Red theme
                    binding.cardBadge.setCardBackgroundColor(context.getColor(R.color.bg_dark))
                    binding.cardBadge.strokeWidth = 2
                    binding.cardBadge.strokeColor = context.getColor(R.color.accent_red)
                    binding.tvItemGrade.setTextColor(context.getColor(R.color.accent_red))
                }
            }

            // Bind click detail action
            binding.root.setOnClickListener {
                onItemClicked(record)
            }

            // Bind trash click delete action
            binding.btnDeleteItem.setOnClickListener {
                onDeleteClicked(record)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GradingViewHolder {
        val binding = ItemGradingRecordBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GradingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GradingViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<GradingRecord>() {
        override fun areItemsTheSame(oldItem: GradingRecord, newItem: GradingRecord): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: GradingRecord, newItem: GradingRecord): Boolean {
            return oldItem == newItem
        }
    }
}
