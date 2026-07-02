package com.example.apptodo_list.ui.task

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.apptodo_list.R
import com.example.apptodo_list.data.Priority
import com.example.apptodo_list.data.Task
import com.example.apptodo_list.data.TaskFilters
import com.example.apptodo_list.databinding.ItemTaskBinding
import com.google.firebase.auth.FirebaseAuth
import java.util.Date

class TaskAdapter(
    private val onTaskClick: (Task) -> Unit,
    private val onCompleteClick: (Task) -> Unit,
    private val onDeleteClick: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskDiffCallback()) {

    class TaskViewHolder(val binding: ItemTaskBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = getItem(position)
        holder.binding.apply {
            tvTaskTitle.text = task.title
            tvTaskDescription.text = task.description
            tvTaskDescription.visibility = if (task.description.isBlank()) View.GONE else View.VISIBLE
            tvDeadline.text = task.deadline
            tvPriority.text = task.priority

            val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val isGroupTask = !task.groupId.isNullOrBlank() && task.groupId != "null"
            val hasPrerequisite = !task.prerequisiteTaskId.isNullOrBlank() && task.prerequisiteTaskId != "null"

            // --- BƯỚC 2: SỬA LOGIC HIỂN THỊ CHECKBOX ---
            cbComplete.setOnCheckedChangeListener(null)
            if (isGroupTask && task.assignedTo.isNotEmpty()) {
                // Task nhóm: Hiện tích nếu user hiện tại đã bấm hoàn thành phần của họ, HOẶC cả task đã xong
                cbComplete.isChecked = task.isCompleted || task.completedBy.contains(currentUserId)
            } else {
                // Task cá nhân: Dựa hoàn toàn vào trạng thái isCompleted
                cbComplete.isChecked = task.isCompleted
            }

            if (isGroupTask) {
                tvAssignedTo.visibility = View.VISIBLE

                val assignee = if (task.assignedToName.isNotEmpty()) {
                    task.assignedToName.joinToString(", ")
                } else {
                    "Chưa phân công"
                }
                tvAssignedTo.text = "👤 Người làm: $assignee"

                if (!task.groupName.isNullOrBlank() && task.groupName != "null") {
                    tvTaskGroupName.visibility = View.VISIBLE
                    tvTaskGroupName.text = "👥 Nhóm: ${task.groupName}"
                } else {
                    tvTaskGroupName.visibility = View.GONE
                }

            } else {
                tvAssignedTo.visibility = View.GONE
                tvTaskGroupName.visibility = View.GONE
            }

            // Hiển thị thông tin Task tiên quyết
            if (hasPrerequisite && !task.isCompleted) {
                tvStatus.visibility = View.VISIBLE
            }

            val priorityColor = when (Priority.fromLabel(task.priority)) {
                Priority.HIGH -> R.color.priorityHigh
                Priority.MEDIUM -> R.color.priorityMedium
                Priority.LOW -> R.color.priorityLow
            }
            val resolvedPriorityColor = ContextCompat.getColor(root.context, priorityColor)
            ivPriority.imageTintList = ColorStateList.valueOf(resolvedPriorityColor)
            tvPriority.setTextColor(resolvedPriorityColor)

            val isOverdue = !task.isCompleted && (TaskFilters.parseDeadline(task)?.before(Date()) == true)

            tvStatus.text = when {
                task.isCompleted -> "Completed"
                isOverdue -> "Overdue"
                hasPrerequisite -> "Chờ làm: ${task.prerequisiteTaskName}"
                isGroupTask -> "Progress: ${task.progress}%"
                task.reminderEnabled -> "Reminder on"
                else -> "Pending"
            }

            tvStatus.setTextColor(
                ContextCompat.getColor(
                    root.context,
                    when {
                        task.isCompleted -> R.color.priorityLow
                        isOverdue -> R.color.priorityHigh
                        hasPrerequisite -> R.color.priorityMedium
                        isGroupTask -> R.color.colorSecondary
                        task.reminderEnabled -> R.color.colorSecondary
                        else -> R.color.gray_500
                    }
                )
            )

            // Chỉ gạch ngang text khi CẢ TASK đã hoàn thành (isCompleted = true)
            // Nếu 1 người tích xong (checkbox hiện tích) nhưng người khác chưa xong -> Text vẫn sáng
            if (task.isCompleted) {
                tvTaskTitle.paintFlags = tvTaskTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                tvTaskTitle.setTextColor(Color.LTGRAY)
                tvTaskDescription.setTextColor(Color.LTGRAY)
                root.alpha = 0.6f
            } else {
                tvTaskTitle.paintFlags = tvTaskTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                tvTaskTitle.setTextColor(ContextCompat.getColor(root.context, R.color.onBackgroundColor))
                tvTaskDescription.setTextColor(ContextCompat.getColor(root.context, R.color.gray_500))
                root.alpha = 1.0f
            }

            root.setOnClickListener { onTaskClick(task) }

            // XỬ LÝ CLICK CHECKBOX TỐI ƯU (KHÔNG GỌI FIREBASE)
            cbComplete.setOnClickListener {
                val isChecked = cbComplete.isChecked

                // Nếu người dùng tích CHỌN hoàn thành ĐỒNG THỜI task này có cài đặt Task tiên quyết
                if (isChecked && hasPrerequisite) {

                    // Tìm thẳng task tiên quyết trong danh sách (currentList) của Adapter
                    val prerequisiteTask = currentList.find { it.id == task.prerequisiteTaskId }

                    // Kiểm tra: Nếu Task tiên quyết CÓ TỒN TẠI và CHƯA HOÀN THÀNH
                    if (prerequisiteTask != null && !prerequisiteTask.isCompleted) {

                        // Trả UI về trạng thái chưa check để chặn "tích ảo"
                        cbComplete.isChecked = false

                        // Báo lỗi cho người dùng
                        Toast.makeText(
                            root.context,
                            "Bạn phải hoàn thành công việc \"${task.prerequisiteTaskName}\" trước!",
                            Toast.LENGTH_LONG
                        ).show()

                    } else {
                        // Hợp lệ (Task tiên quyết đã xong, hoặc task tiên quyết đã bị xóa mất) -> Cho phép hoàn thành
                        onCompleteClick(task)
                    }
                } else {
                    onCompleteClick(task)
                }
            }

            btnDeleteTask.setOnClickListener { onDeleteClick(task) }
        }
    }

    class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem == newItem
    }
}