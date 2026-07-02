package com.example.apptodo_list.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.apptodo_list.data.Task
import com.example.apptodo_list.data.TaskFilters
import java.util.Date

object NotificationHelper {
    fun scheduleNotification(context: Context, task: Task) {
        if (!task.reminderEnabled || task.isCompleted) {
            cancelNotification(context, task.id)
            return
        }

        val reminderTime = TaskFilters.parseDeadline(task)
        if (reminderTime == null || !reminderTime.after(Date())) {
            cancelNotification(context, task.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TaskNotificationReceiver::class.java).apply {
            putExtra("taskId", task.id)

            // 🟢 KIỂM TRA: Đây là task cá nhân hay task nhóm?
            val isPersonalTask = task.groupId.isNullOrBlank() || task.groupId == "null"

            val titleText: String
            val descriptionText: String

            if (isPersonalTask) {
                // 🟢 Cấu hình câu chữ riêng cho Task Cá Nhân
                titleText = "[Cá nhân] Nhắc hẹn công việc"
                descriptionText = "Công việc \"${task.title}\" của bạn đã đến hạn hoàn thành!"
            } else {
                // 🟢 Cấu hình câu chữ chuẩn cho Task Nhóm
                val displayGroupName = if (task.groupName.isNotBlank()) task.groupName else "Nhóm chung"
                val displayAssignee = if (task.assignedToName.isNotEmpty()) task.assignedToName.joinToString(", ") else "Thành viên"

                titleText = "[$displayGroupName] Nhắc hẹn công việc"
                descriptionText = "Task \"${task.title}\" giao cho $displayAssignee đã đến hạn!"
            }

            putExtra("title", titleText)
            putExtra("description", descriptionText)

            // Giữ nguyên các dòng putExtra dữ liệu gốc ở dưới để làm trung gian truyền lên Firebase
            putExtra("groupId", task.groupId)
            putExtra("groupName", task.groupName)
            putStringArrayListExtra("assigneeId", ArrayList(task.assignedTo))
            putStringArrayListExtra("assignedToName", ArrayList(task.assignedToName))
            putExtra("leaderId", task.createdBy)
            putExtra("originTaskTitle", task.title)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminderTime.time,
            pendingIntent
        )
    }

    fun cancelNotification(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TaskNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}