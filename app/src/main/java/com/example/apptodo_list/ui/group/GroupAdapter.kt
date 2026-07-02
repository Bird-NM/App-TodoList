package com.example.apptodo_list.ui.group

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.apptodo_list.data.Group
import com.example.apptodo_list.databinding.ItemGroupBinding

class GroupAdapter(
    private val groups: MutableList<Group>,
    private val onGroupClick: (Group) -> Unit
) : RecyclerView.Adapter<GroupAdapter.GroupViewHolder>() {

    inner class GroupViewHolder(
        private val binding: ItemGroupBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(group: Group) {

            binding.tvGroupName.text = group.name
            binding.tvLeader.text = "Leader: ${group.leaderName}"

            if (group.memberNames.isNotEmpty()) {
                binding.tvMembers.text = "Thành viên: ${group.memberNames.joinToString(", ")}"
            } else {
                binding.tvMembers.text = "Chưa có thành viên"
            }

            binding.root.setOnClickListener {
                onGroupClick(group)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): GroupViewHolder {

        return GroupViewHolder(
            ItemGroupBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(
        holder: GroupViewHolder,
        position: Int
    ) {
        holder.bind(groups[position])
    }

    override fun getItemCount() =
        groups.size

    fun updateData(
        newGroups: List<Group>
    ) {

        groups.clear()
        groups.addAll(newGroups)

        notifyDataSetChanged()
    }
}