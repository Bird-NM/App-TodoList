package com.example.apptodo_list.data

import com.google.firebase.firestore.PropertyName
import java.io.Serializable

data class Task(
    var id: String = "",
    val title: String = "",
    val description: String = "",
    val deadline: String = "",
    val priority: String = Priority.MEDIUM.label,
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val assignedTo: List<String> = emptyList(),
    val assignedToName: List<String> = emptyList(),
    val assignedBy: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    val groupId: String = "",
    var groupName: String = "",
    val progress: Int = 0,
    val prerequisiteTaskId: String? = null,
    val prerequisiteTaskName: String = "",
    val status: String = "TODO",
    val completedBy: List<String> = emptyList(),
    

    @get:PropertyName("completed")
    @set:PropertyName("completed")
    var isCompleted: Boolean = false,

    val userId: String = ""
) : Serializable

enum class Priority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromLabel(label: String): Priority = entries.firstOrNull { it.label == label } ?: MEDIUM
    }
}
