package com.example.apptodo_list.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Filter

object TaskRepository {
    private val db = FirebaseFirestore.getInstance()
    private val tasksCollection = db.collection("tasks")

    fun prepareNewTask(task: Task): Task {
        val now = System.currentTimeMillis()
        return task.copy(
            id = tasksCollection.document().id,
            createdAt = now,
            updatedAt = now
        )
    }

    fun getTasks(userId: String, onResult: (List<Task>, String?) -> Unit): ListenerRegistration {
        return tasksCollection
            .where(
                Filter.or(
                    Filter.equalTo("userId", userId),
                    Filter.arrayContains("assignedTo", userId)
                )
            )
            .addSnapshotListener { value, error ->
                if (error != null) {
                    onResult(emptyList(), error.message)
                    return@addSnapshotListener
                }

                // Dùng MutableList để tự nhặt các Task hợp lệ, bỏ qua Task lỗi
                val allTasks = mutableListOf<Task>()

                // GIẢI PHÁP CHỐNG SẬP: Duyệt từng document một thay vì ép kiểu hàng loạt
                value?.documents?.forEach { document ->
                    try {
                        val task = document.toObject(Task::class.java)
                        if (task != null) {
                            allTasks.add(task)
                        }
                    } catch (e: Exception) {
                        // Khi có 1 Task lỗi kiểu dữ liệu (ví dụ assignedToName là String), app SẼ KHÔNG SẬP nữa.
                        // Ngược lại, nó sẽ in ra màn hình Logcat chính xác cái ID bị lỗi để bạn lên Firebase xử lý.
                        android.util.Log.e(
                            "FIRESTORE_ERROR",
                            "❌ Phát hiện Task lỗi cấu trúc! ID Document là: ${document.id}. Lỗi: ${e.message}"
                        )
                    }
                }

                // Giữ nguyên logic lọc cũ của bạn
                val myTasks = allTasks.filter { task ->
                    // task cá nhân
                    val isPersonalTask = task.userId == userId && (task.groupId.isNullOrBlank() || task.groupId == "null")

                    // Kiểm tra xem userId có nằm trong List assignedTo hay không
                    val isAssignedToMe = userId in task.assignedTo

                    // giữ lại nếu thỏa 1/2 đkien trên
                    isPersonalTask || isAssignedToMe
                }

                val sortedTasks = myTasks.sortedBy { it.deadline }
                onResult(sortedTasks, null)
            }
    }
    fun addTask(task: Task, onResult: (Boolean, String?, Task?) -> Unit) {
        val newTask = if (task.id.isBlank()) prepareNewTask(task) else task

        tasksCollection.document(newTask.id).set(newTask)
            .addOnCompleteListener {
                onResult(
                    it.isSuccessful,
                    it.exception?.message,
                    if (it.isSuccessful) newTask else null
                )
            }
    }

    fun updateTask(updatedTask: Task, onResult: (Boolean, String?) -> Unit) {
        tasksCollection.document(updatedTask.id)
            .set(updatedTask.copy(updatedAt = System.currentTimeMillis()))
            .addOnCompleteListener { onResult(it.isSuccessful, it.exception?.message) }
    }

    fun updateTaskWithResult(updatedTask: Task, onResult: (Boolean, String?, Task?) -> Unit) {
        val taskToSave = updatedTask.copy(updatedAt = System.currentTimeMillis())
        tasksCollection.document(taskToSave.id)
            .set(taskToSave)
            .addOnCompleteListener {
                onResult(
                    it.isSuccessful,
                    it.exception?.message,
                    if (it.isSuccessful) taskToSave else null
                )
            }
    }

    fun deleteTask(taskId: String, onResult: (Boolean) -> Unit) {
        tasksCollection.document(taskId).delete()
            .addOnCompleteListener { onResult(it.isSuccessful) }
    }

    fun toggleTaskCompletion(task: Task, onResult: (Boolean, String?, Task?) -> Unit) {
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return

        val isGroupTask = !task.groupId.isNullOrBlank() && task.groupId != "null"
        val isAssigned = task.assignedTo.isNotEmpty()

        val updates = mutableMapOf<String, Any>()
        var updatedTask = task // Tạo bản sao để trả về ViewModel

        if (isGroupTask && isAssigned) {
            // --- LOGIC CHO TASK NHÓM ---
            val updatedCompletedBy = task.completedBy.toMutableList()

            // Lật trạng thái: Nếu đã tích thì bỏ tích, nếu chưa thì thêm ID vào
            if (updatedCompletedBy.contains(currentUserId)) {
                updatedCompletedBy.remove(currentUserId)
            } else {
                updatedCompletedBy.add(currentUserId)
            }

            // Tính toán tiến độ %
            val progress = ((updatedCompletedBy.size.toFloat() / task.assignedTo.size) * 100).toInt()

            // Cả Task chỉ xong khi TẤT CẢ mọi người được giao đều đã tích
            val isCompletedOverall = updatedCompletedBy.size >= task.assignedTo.size

            updates["completedBy"] = updatedCompletedBy
            updates["progress"] = progress
            updates["completed"] = isCompletedOverall

            // Cập nhật lại bản sao trả về
            updatedTask = task.copy(
                completedBy = updatedCompletedBy,
                progress = progress,
                isCompleted = isCompletedOverall
            )
        } else {
            // --- LOGIC CHO TASK CÁ NHÂN ---
            val newStatus = !task.isCompleted

            updates["completed"] = newStatus
            updates["progress"] = if (newStatus) 100 else 0

            // Cập nhật lại bản sao trả về
            updatedTask = task.copy(
                isCompleted = newStatus,
                progress = if (newStatus) 100 else 0
            )
        }

        // Đẩy dữ liệu lên Firebase
        db.collection("tasks").document(task.id)
            .update(updates)
            .addOnSuccessListener {
                onResult(true, null, updatedTask)
            }
            .addOnFailureListener { exception ->
                onResult(false, exception.message, null)
            }
    }
    fun getTasksByGroup(
        groupId: String,
        onResult: (List<Task>, String?) -> Unit
    ): ListenerRegistration {
        return tasksCollection
            .whereEqualTo("groupId", groupId)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    onResult(emptyList(), error.message)
                    return@addSnapshotListener
                }

                onResult(
                    value?.toObjects(Task::class.java) ?: emptyList(),
                    null
                )
            }
    }

    fun getTasksByMember(
        userId: String,
        onResult: (List<Task>, String?) -> Unit
    ): ListenerRegistration {
        // CẬP NHẬT: Thay đổi .whereEqualTo thành .whereArrayContains để query đúng cấu trúc mảng trên Firebase
        return tasksCollection
            .whereArrayContains("assignedTo", userId)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    onResult(emptyList(), error.message)
                    return@addSnapshotListener
                }

                onResult(
                    value?.toObjects(Task::class.java) ?: emptyList(),
                    null
                )
            }
    }

    fun updateProgress(
        taskId: String,
        progress: Int,
        status: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        tasksCollection.document(taskId)
            .update(
                mapOf(
                    "progress" to progress,
                    "status" to status,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnCompleteListener {
                onResult(
                    it.isSuccessful,
                    it.exception?.message
                )
            }
    }
}