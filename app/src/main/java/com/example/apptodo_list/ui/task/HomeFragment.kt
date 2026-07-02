package com.example.apptodo_list.ui.task

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.apptodo_list.R
import com.example.apptodo_list.data.Priority
import com.example.apptodo_list.data.Task
import com.example.apptodo_list.data.TaskFilter
import com.example.apptodo_list.databinding.FragmentHomeBinding
import com.example.apptodo_list.notification.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()
    private lateinit var taskAdapter: TaskAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupFilter()
        setupSearch()
        observeViewModel()
        viewModel.start(resolveUserName())
    }
    private fun resolveUserName(): String {
        val user = FirebaseAuth.getInstance().currentUser
        return user?.displayName ?: user?.email?.substringBefore("@") ?: "User"
    }
    private fun setupFilter() {
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) {
                binding.chipAll.isChecked = true
                return@setOnCheckedStateChangeListener
            }

            val checkedId = checkedIds.first()
            val filter = when (checkedId) {
                R.id.chipToday -> TaskFilter.TODAY
                R.id.chipUpcoming -> TaskFilter.UPCOMING
                R.id.chipOverdue -> TaskFilter.OVERDUE
                R.id.chipPriority -> TaskFilter.PRIORITY
                R.id.chipDate -> TaskFilter.DATE
                else -> TaskFilter.ALL
            }

            if (checkedId != R.id.chipPriority) binding.chipPriority.text = "Priority"
            if (checkedId != R.id.chipDate) binding.chipDate.text = "Select Date"
            viewModel.setFilter(filter)
        }

        binding.chipPriority.setOnClickListener { showPriorityMenu() }
        binding.chipDate.setOnClickListener { showDatePicker() }
        binding.btnNotification.setOnClickListener {
            findNavController().navigate(R.id.notificationFragment)
        }
    }
    private fun setupSearch() {
        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }
    private fun showPriorityMenu() {
        val popup = PopupMenu(requireContext(), binding.chipPriority)
        Priority.entries.forEach { popup.menu.add(it.label) }
        popup.setOnMenuItemClickListener { item ->
            val priority = item.title.toString()
            binding.chipPriority.text = "Priority: $priority"
            binding.chipPriority.isChecked = true
            viewModel.setPriority(priority)
            true
        }
        popup.show()
    }
    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                val selected = Calendar.getInstance()
                selected.set(year, month, dayOfMonth)
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(selected.time)
                binding.chipDate.text = date
                binding.chipDate.isChecked = true
                viewModel.setDate(date)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(
            onTaskClick = { task ->
                val bundle = Bundle().apply { putSerializable("task", task) }
                findNavController().navigate(R.id.addTaskFragment, bundle)
            },
            onCompleteClick = { task -> viewModel.toggleCompletion(task) },
            onDeleteClick = { task -> confirmDelete(task) }
        )
        binding.rvTasks.layoutManager = LinearLayoutManager(context)
        binding.rvTasks.adapter = taskAdapter
    }
    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            binding.tvUserName.text = state.userName
            binding.ivUserAvatar.setImageResource(android.R.drawable.ic_menu_gallery)
            binding.tvTaskStatus.text =
                "${state.summary.completed} of ${state.summary.total} tasks completed | ${state.summary.overdue} overdue"
            binding.progressBar.progress = state.summary.progressPercent
            taskAdapter.submitList(state.tasks)
            binding.emptyState.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
            binding.rvTasks.visibility = if (state.isEmpty) View.GONE else View.VISIBLE

            state.error?.let {
                Toast.makeText(context, "Load failed: $it", Toast.LENGTH_LONG).show()
            }
        }

        viewModel.event.observe(viewLifecycleOwner) { event ->
            when (val content = event.getContentIfNotHandled()) {
                is HomeEvent.Message -> Toast.makeText(context, content.text, Toast.LENGTH_SHORT).show()
                HomeEvent.RequireLogin -> {
                    Toast.makeText(context, "Please sign in again", Toast.LENGTH_SHORT).show()
                    findNavController().navigate(R.id.loginFragment)
                }
                is HomeEvent.SyncReminder -> NotificationHelper.scheduleNotification(requireContext(), content.task)
                is HomeEvent.CancelReminder -> NotificationHelper.cancelNotification(requireContext(), content.taskId)
                null -> Unit
            }
        }
    }
    private fun confirmDelete(task: Task) {
        // 🟢 BƯỚC PHÂN QUYỀN TỐI CAO: Check xem có phải Leader hoặc việc cá nhân không
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val isLeaderOrPersonal = task.groupId.isNullOrBlank() || task.groupId == "null" || task.createdBy == currentUserId

        if (!isLeaderOrPersonal) {
            // 👤 Nếu là thành viên: Bắn thông báo chặn ngay lập tức, không cho hiện Dialog luôn
            Toast.makeText(requireContext(), "Chỉ có trưởng nhóm mới có quyền xóa công việc này!", Toast.LENGTH_SHORT).show()
            return
        }

        // 👑 Nếu là Trưởng nhóm hoặc Việc cá nhân: Cho hiện Dialog xác nhận xóa như bình thường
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
