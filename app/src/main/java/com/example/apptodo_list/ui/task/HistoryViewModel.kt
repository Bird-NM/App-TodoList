package com.example.apptodo_list.ui.task

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.apptodo_list.auth.AuthRepository
import com.example.apptodo_list.data.Task
import com.example.apptodo_list.data.TaskFilters
import com.example.apptodo_list.data.TaskRepository
import com.example.apptodo_list.ui.common.UiEvent
import com.google.firebase.firestore.ListenerRegistration

data class HistoryUiState(
    val tasks: List<Task> = emptyList(),
    val isEmpty: Boolean = true,
    val error: String? = null
)

sealed class HistoryEvent {
    data class Message(val text: String) : HistoryEvent()
    data class CancelReminder(val taskId: String) : HistoryEvent()
}

class HistoryViewModel : ViewModel() {
    private val _uiState = MutableLiveData(HistoryUiState())
    val uiState: LiveData<HistoryUiState> = _uiState

    private val _event = MutableLiveData<UiEvent<HistoryEvent>>()
    val event: LiveData<UiEvent<HistoryEvent>> = _event

    private var tasksListener: ListenerRegistration? = null

    fun start() {
        if (tasksListener != null) return

        val userId = AuthRepository.getCurrentUserId()
        if (userId.isEmpty()) {
            _uiState.value = HistoryUiState(error = "Please sign in again")
            return
        }

        tasksListener = TaskRepository.getTasks(userId) { tasks, error ->
            val completedTasks = TaskFilters.completed(tasks)
            _uiState.value = HistoryUiState(
                tasks = completedTasks,
                isEmpty = completedTasks.isEmpty(),
                error = error
            )
        }
    }
    fun toggleCompletion(task: Task) {
        TaskRepository.toggleTaskCompletion(task) { success, error, _ ->
            if (!success) {
                _event.value = UiEvent(HistoryEvent.Message("Failed to update task: ${error ?: "Unknown error"}"))
            }
        }
    }
    fun deleteTask(task: Task) {
        TaskRepository.deleteTask(task.id) { success ->
            if (success) {
                _event.value = UiEvent(HistoryEvent.CancelReminder(task.id))
                _event.value = UiEvent(HistoryEvent.Message("Task deleted"))
            } else {
                _event.value = UiEvent(HistoryEvent.Message("Delete failed"))
            }
        }
    }
    override fun onCleared() {
        tasksListener?.remove()
        tasksListener = null
        super.onCleared()
    }
}
