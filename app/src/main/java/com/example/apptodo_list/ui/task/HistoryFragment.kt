package com.example.apptodo_list.ui.task

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.apptodo_list.R
import com.example.apptodo_list.data.Task
import com.example.apptodo_list.databinding.FragmentHistoryBinding
import com.example.apptodo_list.notification.NotificationHelper

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HistoryViewModel by viewModels()
    private lateinit var taskAdapter: TaskAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeViewModel()
        viewModel.start()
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
        binding.rvHistory.layoutManager = LinearLayoutManager(context)
        binding.rvHistory.adapter = taskAdapter
    }
    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            taskAdapter.submitList(state.tasks)
            binding.emptyState.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
            binding.rvHistory.visibility = if (state.isEmpty) View.GONE else View.VISIBLE

            state.error?.let {
                Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            }
        }

        viewModel.event.observe(viewLifecycleOwner) { event ->
            when (val content = event.getContentIfNotHandled()) {
                is HistoryEvent.Message -> Toast.makeText(context, content.text, Toast.LENGTH_SHORT).show()
                is HistoryEvent.CancelReminder -> NotificationHelper.cancelNotification(requireContext(), content.taskId)
                null -> Unit
            }
        }
    }
    private fun confirmDelete(task: Task) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete task?")
            .setMessage("This will remove \"${task.title}\" from history.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ -> viewModel.deleteTask(task) }
            .show()
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
