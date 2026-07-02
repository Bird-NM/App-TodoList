package com.example.apptodo_list.data

import java.io.Serializable

data class NotificationModel(
    val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val receiverId: String = "", // id ng nhận tbao
    val role: String = "" ,
    val assignedToName: List<String> = emptyList(),
    val assigneId: List<String> = emptyList()
) : Serializable