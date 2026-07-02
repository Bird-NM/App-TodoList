package com.example.apptodo_list.ui.task

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.apptodo_list.auth.AuthRepository
import com.example.apptodo_list.data.Task
import com.example.apptodo_list.data.TaskFilter
import com.example.apptodo_list.data.TaskFilters
import com.example.apptodo_list.data.TaskRepository
import com.example.apptodo_list.data.TaskSummary
import com.example.apptodo_list.ui.common.UiEvent
import com.google.firebase.firestore.ListenerRegistration

data class HomeUiState(
    val tasks: List<Task> = emptyList(),
    val summary: TaskSummary = TaskSummary(total = 0, completed = 0, overdue = 0),
    val isEmpty: Boolean = true,
    val userName: String = "User",
    val error: String? = null
)

sealed class HomeEvent {
    data class Message(val text: String) : HomeEvent()
    data object RequireLogin : HomeEvent()
    data class SyncReminder(val task: Task) : HomeEvent()
    data class CancelReminder(val taskId: String) : HomeEvent()
}

class HomeViewModel : ViewModel() {
    private val _uiState = MutableLiveData(HomeUiState())
    val uiState: LiveData<HomeUiState> = _uiState

    private val _event = MutableLiveData<UiEvent<HomeEvent>>()
    val event: LiveData<UiEvent<HomeEvent>> = _event
    private var tasksListener: ListenerRegistration? = null
    private var allTasks: List<Task> = emptyList()
    private var selectedPriority: String? = null
    private var selectedCustomDate: String? = null
    private var selectedFilter: TaskFilter = TaskFilter.ALL
    private var searchQuery: String = ""

    fun start(userName: String) {
        _uiState.value = _uiState.value?.copy(userName = userName)

        if (tasksListener != null) return

        val userId = AuthRepository.getCurrentUserId()
        if (userId.isEmpty()) {
            _event.value = UiEvent(HomeEvent.RequireLogin)
            return
        }

        tasksListener = TaskRepository.getTasks(userId) { tasks, error ->
            allTasks = tasks
            publishState(error)
        }
    }
    fun setFilter(filter: TaskFilter) {
        selectedFilter = filter
        if (filter != TaskFilter.PRIORITY) selectedPriority = null
        if (filter != TaskFilter.DATE) selectedCustomDate = null
        publishState()
    }
    fun setSearchQuery(query: String) {
        searchQuery = query
        publishState()
    }
    fun setPriority(priority: String) {
        selectedPriority = priority
        selectedFilter = TaskFilter.PRIORITY
        publishState()
    }
    fun setDate(date: String) {
        selectedCustomDate = date
        selectedFilter = TaskFilter.DATE
        publishState()
    }
    fun showOverdueSummary() {
        val overdue = TaskFilters.summary(allTasks).overdue
        _event.value = UiEvent(HomeEvent.Message("$overdue overdue task(s)"))
    }
    fun toggleCompletion(task: Task) {
        TaskRepository.toggleTaskCompletion(task) { success, error, updatedTask ->
            if (!success || updatedTask == null) {
                _event.value = UiEvent(HomeEvent.Message("Failed to update task: ${error ?: "Unknown error"}"))
                return@toggleTaskCompletion
            }

            _event.value = if (updatedTask.isCompleted) {
                UiEvent(HomeEvent.CancelReminder(updatedTask.id))
            } else {
                UiEvent(HomeEvent.SyncReminder(updatedTask))
            }
        }
    }
    fun deleteTask(task: Task) {
        TaskRepository.deleteTask(task.id) { success ->
            if (success) {
                _event.value = UiEvent(HomeEvent.CancelReminder(task.id))
                _event.value = UiEvent(HomeEvent.Message("Task deleted"))
            } else {
                _event.value = UiEvent(HomeEvent.Message("Delete failed"))
            }
        }
    }
    private fun publishState(error: String? = null) {
        val filteredTasks = TaskFilters.filter(
            tasks = allTasks,
            filter = selectedFilter,
            query = searchQuery,
            selectedPriority = selectedPriority,
            selectedDate = selectedCustomDate
        )
        _uiState.value = _uiState.value?.copy(
            tasks = filteredTasks,
            summary = TaskFilters.summary(allTasks),
            isEmpty = filteredTasks.isEmpty(),
            error = error
        ) ?: HomeUiState(tasks = filteredTasks, summary = TaskFilters.summary(allTasks), isEmpty = filteredTasks.isEmpty(), error = error)
    }
    override fun onCleared() {
        tasksListener?.remove()
        tasksListener = null
        super.onCleared()
    }
}
