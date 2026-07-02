package com.example.apptodo_list.ui.task

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.apptodo_list.R
import com.example.apptodo_list.data.Group
import com.example.apptodo_list.data.Priority
import com.example.apptodo_list.data.Task
import com.example.apptodo_list.data.TaskFilters
import com.example.apptodo_list.databinding.FragmentAddTaskBinding
import com.example.apptodo_list.notification.NotificationHelper
import com.google.android.material.chip.Chip
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTaskFragment : Fragment() {

    private var _binding: FragmentAddTaskBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AddTaskViewModel by viewModels()
    private var existingTask: Task? = null
    private var group: Group? = null
    private val calendar = Calendar.getInstance()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    // lưu dsach ng dc chọn
    private val selectedAssigneeIds = mutableListOf<String>()
    private val selectedAssigneeNames = mutableListOf<String>()

    //lưu task tiên quyết
    private var selectedPrerequisiteTaskId: String = ""
    private var selectedPrerequisiteTaskName: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddTaskBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        @Suppress("DEPRECATION")
        existingTask = arguments?.getSerializable("task") as? Task
        @Suppress("DEPRECATION")
        group = arguments?.getSerializable("group") as? Group

        // Khởi tạo UI ban đầu
        if (existingTask != null) {
            setupEditMode(requireNotNull(existingTask))
        } else {
            binding.btnDatePicker.text = dateFormat.format(calendar.time)
            binding.btnTimePicker.text = timeFormat.format(calendar.time)
            binding.chipMedium.isChecked = true
        }

        // Hiển thị danh sách thành viên
        if (group != null) {
            setupGroupMode(group!!, isEditMode = existingTask != null)
        } else if (existingTask == null) {
            binding.layoutAssignee.visibility = View.GONE
            binding.layoutPrerequisite.visibility = View.GONE
        }

        observeViewModel()
        setupFormValidation()

        binding.btnSaveTask.setOnClickListener {
            val task = existingTask
            if (task != null) {
                if (!checkHasPermission(task)) {
                    Toast.makeText(requireContext(), "Bạn không có quyền chỉnh sửa công việc này!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }
            val form = collectForm()
            viewModel.updateForm(form)
            if (form.title.isBlank()) return@setOnClickListener
            viewModel.saveTask(existingTask, form)
        }
        binding.btnDelete.setOnClickListener {
            val task = existingTask
            if (task != null) {
                if (checkHasPermission(task)) {
                    confirmDelete(task)
                } else {
                    Toast.makeText(requireContext(), "Chỉ có trưởng nhóm hoặc người tạo mới có quyền xóa!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnDatePicker.setOnClickListener { showDatePicker() }
        binding.btnTimePicker.setOnClickListener { showTimePicker() }
    }

    // Kiểm tra quyền
    private fun checkHasPermission(task: Task): Boolean {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        val isPersonalTask = task.groupId.isNullOrBlank() || task.groupId == "null"
        val isTaskCreator = (task.createdBy == currentUserId) || (task.createdBy.isBlank() && task.userId == currentUserId)
        val isGroupLeader = group != null && group!!.createdBy == currentUserId

        return isPersonalTask || isTaskCreator || isGroupLeader
    }

    // giao việc cho nhóm và cài task tiên quyết
    private fun setupGroupMode(group: Group, isEditMode: Boolean) {
        if (!isEditMode) {
            binding.tvTitle.text = "Giao Việc Cho Nhóm"
        }
        binding.layoutAssignee.visibility = View.VISIBLE
        binding.layoutPrerequisite.visibility = View.VISIBLE // Hiển thị layout chọn task tiên quyết

        binding.btnSelectAssignees.setOnClickListener {
            showAssigneeSelectionDialog(group)
        }

        binding.btnSelectPrerequisite.setOnClickListener {
            showPrerequisiteSelectionDialog(group)
        }
    }

    // hiển thị dialog chọn nhiều ng
    private fun showAssigneeSelectionDialog(group: Group) {
        val memberNamesArray = group.memberNames.toTypedArray()

        val checkedItems = BooleanArray(group.members.size) { index ->
            selectedAssigneeIds.contains(group.members[index])
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Chọn thành viên giao việc")
            .setMultiChoiceItems(memberNamesArray, checkedItems) { _, which, isChecked ->
                checkedItems[which] = isChecked
            }
            .setPositiveButton("Xác nhận") { _, _ ->
                selectedAssigneeIds.clear()
                selectedAssigneeNames.clear()

                for (i in checkedItems.indices) {
                    if (checkedItems[i]) {
                        selectedAssigneeIds.add(group.members[i])
                        selectedAssigneeNames.add(group.memberNames[i])
                    }
                }
                updateAssigneeChips()
                viewModel.updateForm(collectForm())
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    // hiển thị chip danh sách ng đc chọn
    private fun updateAssigneeChips() {
        binding.cgSelectedAssignees.removeAllViews()
        val hasPermission = existingTask?.let { checkHasPermission(it) } ?: true

        for (i in selectedAssigneeNames.indices) {
            val name = selectedAssigneeNames[i]
            val id = selectedAssigneeIds[i]

            val chip = Chip(requireContext()).apply {
                text = name
                isCloseIconVisible = hasPermission
                setOnCloseIconClickListener {
                    selectedAssigneeIds.remove(id)
                    selectedAssigneeNames.remove(name)
                    binding.cgSelectedAssignees.removeView(this)
                    viewModel.updateForm(collectForm())
                }
            }
            binding.cgSelectedAssignees.addView(chip)
        }
    }

    // hiển thị dialog chọn task tiên quyết
    private fun showPrerequisiteSelectionDialog(group: Group) {
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

        db.collection("tasks")
            .whereEqualTo("groupId", group.id)
            .get()
            .addOnSuccessListener { documents ->
                val taskList = mutableListOf<Task>()
                for (doc in documents) {
                    val task = doc.toObject(Task::class.java).copy(id = doc.id)
                    // Không cho phép chọn chính nó làm task tiên quyết
                    if (existingTask == null || task.id != existingTask?.id) {
                        taskList.add(task)
                    }
                }

                if (taskList.isEmpty()) {
                    Toast.makeText(requireContext(), "Nhóm chưa có công việc nào khác!", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val taskNamesArray = taskList.map { it.title }.toTypedArray()
                val checkedItem = taskList.indexOfFirst { it.id == selectedPrerequisiteTaskId }

                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Chọn công việc tiên quyết")
                    .setSingleChoiceItems(taskNamesArray, checkedItem) { dialog, which ->
                        selectedPrerequisiteTaskId = taskList[which].id
                        selectedPrerequisiteTaskName = taskList[which].title
                        updatePrerequisiteChip()
                        viewModel.updateForm(collectForm())
                        dialog.dismiss()
                    }
                    .setNegativeButton("Hủy", null)
                    .setNeutralButton("Bỏ chọn") { _, _ ->
                        selectedPrerequisiteTaskId = ""
                        selectedPrerequisiteTaskName = ""
                        updatePrerequisiteChip()
                        viewModel.updateForm(collectForm())
                    }
                    .show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Lỗi tải danh sách công việc", Toast.LENGTH_SHORT).show()
            }
    }

    // HIỂN THỊ CHIP TASK TIÊN QUYẾT
    private fun updatePrerequisiteChip() {
        binding.cgPrerequisite.removeAllViews()
        if (selectedPrerequisiteTaskId.isNotEmpty()) {
            val hasPermission = existingTask?.let { checkHasPermission(it) } ?: true

            val chip = Chip(requireContext()).apply {
                text = "Làm sau: $selectedPrerequisiteTaskName"
                isCloseIconVisible = hasPermission
                chipBackgroundColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFF3E0"))
                setOnCloseIconClickListener {
                    selectedPrerequisiteTaskId = ""
                    selectedPrerequisiteTaskName = ""
                    binding.cgPrerequisite.removeView(this)
                    viewModel.updateForm(collectForm())
                }
            }
            binding.cgPrerequisite.addView(chip)
        }
    }

    private fun setupEditMode(task: Task) {
        binding.tilTaskTitle.editText?.setText(task.title)
        binding.tilDescription.editText?.setText(task.description)
        binding.switchReminder.isChecked = task.reminderEnabled

        val parsedDeadline = TaskFilters.parseDeadline(task)
        if (parsedDeadline != null) calendar.time = parsedDeadline
        binding.btnDatePicker.text = task.deadline.substringBefore(" ", dateFormat.format(calendar.time))
        binding.btnTimePicker.text = task.deadline.substringAfter(" ", timeFormat.format(calendar.time))

        when (Priority.fromLabel(task.priority)) {
            Priority.HIGH -> binding.chipHigh.isChecked = true
            Priority.MEDIUM -> binding.chipMedium.isChecked = true
            Priority.LOW -> binding.chipLow.isChecked = true
        }

        val hasPermission = checkHasPermission(task)

        if (hasPermission) {
            binding.tvTitle.text = "Chỉnh sửa công việc"
            binding.btnDelete.visibility = View.VISIBLE
            binding.btnSaveTask.visibility = View.VISIBLE
            binding.btnSaveTask.text = "Update Task"

            binding.tilTaskTitle.isEnabled = true
            binding.tilDescription.isEnabled = true
            binding.btnDatePicker.isEnabled = true
            binding.btnTimePicker.isEnabled = true
            binding.cgPriority.isEnabled = true
            binding.switchReminder.isEnabled = true
            binding.btnSelectAssignees.isEnabled = true
            binding.btnSelectPrerequisite.isEnabled = true // Mở nút chọn task tiên quyết
        } else {
            binding.tvTitle.text = "Chi tiết công việc nhóm"
            binding.btnDelete.visibility = View.GONE
            binding.btnSaveTask.visibility = View.GONE

            binding.tilTaskTitle.isEnabled = false
            binding.tilDescription.isEnabled = false
            binding.btnDatePicker.isEnabled = false
            binding.btnTimePicker.isEnabled = false
            binding.switchReminder.isEnabled = false
            binding.chipHigh.isEnabled = false
            binding.chipMedium.isEnabled = false
            binding.chipLow.isEnabled = false
            binding.btnSelectAssignees.isEnabled = false
            binding.btnSelectPrerequisite.isEnabled = false // Khóa nút
        }

        // Load dữ liệu người được giao việc nếu là task nhóm
        if (!task.groupId.isNullOrBlank() && task.groupId != "null") {
            binding.layoutAssignee.visibility = View.VISIBLE
            binding.layoutPrerequisite.visibility = View.VISIBLE

            selectedAssigneeIds.clear()
            selectedAssigneeNames.clear()
            selectedAssigneeIds.addAll(task.assignedTo)
            selectedAssigneeNames.addAll(task.assignedToName)
            updateAssigneeChips()

            if (group == null) {
                binding.btnSelectAssignees.isEnabled = false
            } else {
                binding.btnSelectAssignees.isEnabled = hasPermission
            }
        }

        // LOAD DỮ LIỆU TASK TIÊN QUYẾT (NẾU CÓ)
        if (!task.prerequisiteTaskId.isNullOrEmpty()) {
            selectedPrerequisiteTaskId = task.prerequisiteTaskId
            selectedPrerequisiteTaskName = task.prerequisiteTaskName
            updatePrerequisiteChip()
        }

        if (!hasPermission) {
            binding.btnSelectPrerequisite.isEnabled = false
        }
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            val canSave = state.isFormValid && !state.isSaving
            binding.btnSaveTask.isEnabled = canSave
            binding.btnSaveTask.alpha = if (canSave) 1f else 0.45f
            binding.btnSaveTask.text = when {
                state.isSaving -> "Saving..."
                !state.isFormValid -> "Enter title to save"
                existingTask == null -> "Save task"
                else -> "Update task"
            }
            binding.tilTaskTitle.error = state.titleError
        }

        viewModel.event.observe(viewLifecycleOwner) { event ->
            when (val content = event.getContentIfNotHandled()) {
                is AddTaskEvent.Message -> Toast.makeText(context, content.text, Toast.LENGTH_LONG).show()
                is AddTaskEvent.Saved -> {
                    syncReminder(content.task)
                    Toast.makeText(requireContext().applicationContext, content.message, Toast.LENGTH_SHORT).show()
                    if (!findNavController().navigateUp()) {
                        findNavController().navigate(R.id.homeFragment)
                    }
                }
                is AddTaskEvent.Deleted -> {
                    NotificationHelper.cancelNotification(requireContext(), content.taskId)
                    Toast.makeText(context, "Task deleted", Toast.LENGTH_SHORT).show()
                    findNavController().navigateUp()
                }
                null -> Unit
            }
        }
    }

    private fun showDatePicker() {
        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                binding.btnDatePicker.text = dateFormat.format(calendar.time)
                viewModel.updateForm(collectForm())
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showTimePicker() {
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                calendar.set(Calendar.MINUTE, minute)
                binding.btnTimePicker.text = timeFormat.format(calendar.time)
                viewModel.updateForm(collectForm())
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun setupFormValidation() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.updateForm(collectForm())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        }

        binding.tilTaskTitle.editText?.addTextChangedListener(watcher)
        binding.tilDescription.editText?.addTextChangedListener(watcher)
        binding.cgPriority.setOnCheckedStateChangeListener { _, _ -> viewModel.updateForm(collectForm()) }
        binding.switchReminder.setOnCheckedChangeListener { _, _ -> viewModel.updateForm(collectForm()) }

        binding.root.post {
            viewModel.updateForm(collectForm())
        }
    }

    private fun collectForm(): TaskForm {
        val title = binding.tilTaskTitle.editText?.text.toString().trim()
        val description = binding.tilDescription.editText?.text.toString().trim()
        val date = binding.btnDatePicker.text.toString()
        val time = binding.btnTimePicker.text.toString()

        var groupId = existingTask?.groupId ?: ""
        var groupName = existingTask?.groupName ?: ""

        if (group != null) {
            groupId = group!!.id
            groupName = group!!.name
        }

        return TaskForm(
            title = title,
            description = description,
            deadline = "$date $time",
            priority = selectedPriority(),
            reminderEnabled = binding.switchReminder.isChecked,
            groupId = groupId,
            groupName = groupName,
            assignedTo = selectedAssigneeIds.toList(),
            assignedToName = selectedAssigneeNames.toList(),
            // TRUYỀN DỮ LIỆU TASK TIÊN QUYẾT VÀO FORM
            prerequisiteTaskId = selectedPrerequisiteTaskId,
            prerequisiteTaskName = selectedPrerequisiteTaskName
        )
    }

    private fun selectedPriority(): String {
        val selectedChipId = binding.cgPriority.checkedChipId
        return if (selectedChipId != View.NO_ID) {
            binding.root.findViewById<Chip>(selectedChipId).text.toString()
        } else {
            Priority.MEDIUM.label
        }
    }

    private fun syncReminder(task: Task) {
        if (task.reminderEnabled) {
            NotificationHelper.scheduleNotification(requireContext(), task)
        } else {
            NotificationHelper.cancelNotification(requireContext(), task.id)
        }
    }

    private fun confirmDelete(task: Task) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete task?")
            .setMessage("This will remove \"${task.title}\" from your list.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ -> viewModel.deleteTask(task) }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}