package com.example.apptodo_list.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.apptodo_list.data.NotificationRepository
import com.example.apptodo_list.ui.MainActivity

class TaskNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("taskId") ?: ""
        val title = intent.getStringExtra("title") ?: "Task Reminder"
        val description = intent.getStringExtra("description") ?: "You have a task to complete."
        val groupId = intent.getStringExtra("groupId") ?: ""
        val groupName = intent.getStringExtra("groupName") ?: ""

        // 🟢 ĐÃ SỬA: Hứng assigneeId bằng ArrayList thay vì String
        val assigneeId = intent.getStringArrayListExtra("assigneeId")?.toList() ?: emptyList()

        val leaderId = intent.getStringExtra("leaderId") ?: ""
        val originTaskTitle = intent.getStringExtra("originTaskTitle") ?: title
        val assignedToName = intent.getStringArrayListExtra("assignedToName")?.toList() ?: emptyList()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "task_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Task Notifications", NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        val mainIntent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(context, 0, mainIntent, PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(description)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)

        // 🟢 ĐÃ SỬA: Loại bỏ if(groupId.isNotBlank()) để lưu được cả lịch sử Task Cá Nhân
        val finalGroupId = if (groupId.isNotBlank()) groupId else "personal_task"
        val finalGroupName = if (groupName.isNotBlank()) groupName else "Cá nhân"

        NotificationRepository.sendAndSaveNotification(
            groupId = finalGroupId,
            groupName = finalGroupName,
            taskId = taskId,
            taskTitle = originTaskTitle,
            assigneeId = assigneeId, // Truyền List sang Repo
            leaderId = leaderId,
            assignedToName = assignedToName
        )
    }
}