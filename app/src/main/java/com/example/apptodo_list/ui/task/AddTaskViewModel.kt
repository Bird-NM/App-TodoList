package com.example.apptodo_list.ui.task

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import android.os.Handler
import android.os.Looper
import com.example.apptodo_list.auth.AuthRepository
import com.example.apptodo_list.data.Priority
import com.example.apptodo_list.data.Task
import com.example.apptodo_list.data.TaskRepository
import com.example.apptodo_list.ui.common.UiEvent

data class AddTaskUiState(
    val isSaving: Boolean = false,
    val titleError: String? = null,
    val isFormValid: Boolean = false
)
data class TaskForm(
    val title: String,
    val description: String,
    val deadline: String,
    val priority: String = Priority.MEDIUM.label,
    val reminderEnabled: Boolean,
    val groupId: String = "",
    val groupName: String = "",
    val assignedTo: List<String> = emptyList(),
    val assignedToName: List<String> = emptyList() ,
    val prerequisiteTaskId: String = "",
    val prerequisiteTaskName: String = ""
)

sealed class AddTaskEvent {
    data class Message(val text: String) : AddTaskEvent()
    data class Saved(val task: Task, val message: String) : AddTaskEvent()
    data class Deleted(val taskId: String) : AddTaskEvent()
}

class AddTaskViewModel : ViewModel() {
    private val handler = Handler(Looper.getMainLooper())
    private val _uiState = MutableLiveData(AddTaskUiState())
    val uiState: LiveData<AddTaskUiState> = _uiState

    private val _event = MutableLiveData<UiEvent<AddTaskEvent>>()
    val event: LiveData<UiEvent<AddTaskEvent>> = _event
    private var activeSaveToken = 0

    fun updateForm(form: TaskForm) {
        _uiState.value = currentState().copy(
            titleError = null,
            isFormValid = isValid(form)
        )
    }

    fun saveTask(existingTask: Task?, form: TaskForm) {
        // 1. Kiểm tra validation trước khi lưu
        if (!isValid(form)) {
            _uiState.value = currentState().copy(
                titleError = if (form.title.isBlank()) "Title is required" else null,
                isFormValid = false,
                isSaving = false
            )
            return
        }

        // 2. Khóa giao diện, hiện trạng thái Saving...
        _uiState.value = currentState().copy(
            isSaving = true,
            titleError = null,
            isFormValid = true
        )

        val userId = AuthRepository.getCurrentUserId()
        if (userId.isEmpty()) {
            _uiState.value = currentState().copy(isSaving = false)
            _event.value = UiEvent(AddTaskEvent.Message("User not logged in"))
            return
        }

        val saveToken = ++activeSaveToken

        // 3. Đóng gói dữ liệu chuẩn bị gửi đi
        val taskToSave = existingTask?.copy(
            title = form.title,
            description = form.description,
            deadline = form.deadline,
            priority = form.priority,
            reminderEnabled = form.reminderEnabled,
            groupId = form.groupId,
            groupName = form.groupName,
            assignedTo = form.assignedTo,
            assignedToName = form.assignedToName,
            prerequisiteTaskName = form.prerequisiteTaskName,
            prerequisiteTaskId = form.prerequisiteTaskId,


        ) ?: TaskRepository.prepareNewTask(
            Task(
                title = form.title,
                description = form.description,
                deadline = form.deadline,
                priority = form.priority,
                reminderEnabled = form.reminderEnabled,
                userId = userId,
                groupId = form.groupId,
                groupName = form.groupName,
                assignedTo = form.assignedTo,
                assignedToName = form.assignedToName,
                createdBy = userId,
                prerequisiteTaskId = form.prerequisiteTaskId,
                prerequisiteTaskName = form.prerequisiteTaskName
            )
        )

        // 4. Lịch hẹn Timeout ( set 5 giây để tránh lỗi lưu ảo)
        handler.postDelayed({
            if (activeSaveToken == saveToken && currentState().isSaving) {
                activeSaveToken++ // Chặn không cho callback của Firebase đè vào nữa
                _uiState.value = currentState().copy(isSaving = false)
                _event.value = UiEvent(
                    AddTaskEvent.Saved(
                        taskToSave,
                        if (existingTask == null) {
                            "Task saved locally. Syncing in background..."
                        } else {
                            "Task updated locally. Syncing in background..."
                        }
                    )
                )
            }
        }, SAVE_TIMEOUT_MS)

        // 5. Gửi lên Firebase thông qua Repository
        if (existingTask != null) {
            TaskRepository.updateTaskWithResult(taskToSave) { success, error, savedTask ->
                if (activeSaveToken != saveToken) return@updateTaskWithResult
                activeSaveToken++
                _uiState.value = currentState().copy(isSaving = false)

                if (success && savedTask != null) {
                    _event.value = UiEvent(AddTaskEvent.Saved(savedTask, "Task updated successfully"))
                } else {
                    _event.value = UiEvent(AddTaskEvent.Message("Update failed: ${error ?: "Unknown error"}"))
                }
            }
        } else {
            TaskRepository.addTask(taskToSave) { success, error, savedTask ->
                if (activeSaveToken != saveToken) return@addTask
                activeSaveToken++
                _uiState.value = currentState().copy(isSaving = false)

                if (success && savedTask != null) {
                    _event.value = UiEvent(AddTaskEvent.Saved(savedTask, "Task saved successfully"))
                } else {
                    _event.value = UiEvent(AddTaskEvent.Message("Save failed: ${error ?: "Unknown error"}"))
                }
            }
        }
    }

    fun deleteTask(task: Task) {
        TaskRepository.deleteTask(task.id) { success ->
            if (success) {
                _event.value = UiEvent(AddTaskEvent.Deleted(task.id))
            } else {
                _event.value = UiEvent(AddTaskEvent.Message("Delete failed. Please try again."))
            }
        }
    }

    private fun isValid(form: TaskForm): Boolean {
        return form.title.isNotBlank()
    }

    private fun currentState(): AddTaskUiState = _uiState.value ?: AddTaskUiState()

    override fun onCleared() {
        handler.removeCallbacksAndMessages(null)
        super.onCleared()
    }

    private companion object {
        const val SAVE_TIMEOUT_MS = 5000L
    }
}