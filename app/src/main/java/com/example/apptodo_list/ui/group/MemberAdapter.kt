package com.example.apptodo_list.ui.group

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.apptodo_list.databinding.ItemMemberBinding

class MemberAdapter(
    private val memberNames: MutableList<String>,
    private val memberIds: MutableList<String>
) : RecyclerView.Adapter<MemberAdapter.MemberViewHolder>() {

    // Khởi tạo map chứa tiến độ local
    private var progressMap: Map<String, Int> = emptyMap()

    inner class MemberViewHolder(private val binding: ItemMemberBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(name: String, memberId: String) {
            binding.tvMemberName.text = name

            // Tìm % tiến độ tvien
            val progress = progressMap[memberId] ?: 0

            // hiện tiến độ trong UI
            binding.memberProgressBar.progress = progress
            binding.tvMemberProgress.text = "$progress%"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        return MemberViewHolder(ItemMemberBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        holder.bind(memberNames[position], memberIds[position])
    }

    override fun getItemCount() = memberNames.size

    fun updateData(newNames: List<String>, newIds: List<String>) {
        memberNames.clear()
        memberNames.addAll(newNames)
        memberIds.clear()
        memberIds.addAll(newIds)
        notifyDataSetChanged()
    }

    // cập nhật tiến độ realtime
    fun updateProgress(newProgressMap: Map<String, Int>) {
        this.progressMap = newProgressMap
        notifyDataSetChanged()
    }
}