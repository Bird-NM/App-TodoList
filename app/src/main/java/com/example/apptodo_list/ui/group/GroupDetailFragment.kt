package com.example.apptodo_list.ui.group

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.apptodo_list.R
import com.example.apptodo_list.data.Group
import com.example.apptodo_list.data.GroupRepository
import com.example.apptodo_list.data.TaskRepository
import com.example.apptodo_list.databinding.FragmentGroupDetailBinding
import com.example.apptodo_list.ui.task.TaskAdapter
import com.google.firebase.auth.FirebaseAuth

class GroupDetailFragment : Fragment() {

    private var taskListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var _binding: FragmentGroupDetailBinding? = null
    private val binding get() = _binding!!
    private lateinit var memberAdapter: MemberAdapter
    private lateinit var taskAdapter: TaskAdapter
    private var group: Group? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGroupDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        @Suppress("DEPRECATION")
        group = arguments?.getSerializable("group") as? Group

        // 1. Khởi tạo adapter tviên
        memberAdapter = MemberAdapter(mutableListOf(), mutableListOf())
        binding.rvMembers.adapter = memberAdapter
        binding.rvMembers.layoutManager = LinearLayoutManager(requireContext())

        // 2. Khởi tạo adapter cviec nhóm
        taskAdapter = TaskAdapter(
            onTaskClick = { task ->
                val currentGroup = group
                if (currentGroup != null) {
                    val bundle = Bundle().apply {
                        putSerializable("task", task)
                        putSerializable("group", currentGroup)
                    }
                    findNavController().navigate(R.id.addTaskFragment, bundle)
                } else {
                    Toast.makeText(requireContext(), "Không tìm thấy thông tin nhóm!", Toast.LENGTH_SHORT).show()
                }
            },
            onCompleteClick = { task ->
                val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

                // ĐÃ SỬA DÒNG 67: Kiểm tra xem ID người dùng hiện tại có nằm trong danh sách assignedTo hay không
                if (currentUserId != null && currentUserId in task.assignedTo) {
                    TaskRepository.toggleTaskCompletion(task) { success, error, _ ->
                        if (!success) {
                            Toast.makeText(requireContext(), "Lỗi: $error", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), "Chỉ người được giao việc mới được hoàn thành!", Toast.LENGTH_SHORT).show()
                    val currentList = taskAdapter.currentList.toList()
                    taskAdapter.submitList(null)
                    taskAdapter.submitList(currentList)
                }
            },
            onDeleteClick = { task ->
                val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
                val isLeader = currentUserId == group?.createdBy || currentUserId == group?.leaderId

                if (isLeader) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Xóa công việc")
                        .setMessage("Bạn có chắc chắn muốn xóa công việc này không?")
                        .setPositiveButton("Xóa") { _, _ ->
                            TaskRepository.deleteTask(task.id) { success ->
                                if (success) {
                                    Toast.makeText(requireContext(), "Đã xóa công việc", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .setNegativeButton("Hủy", null)
                        .show()
                } else {
                    Toast.makeText(requireContext(), "Chỉ Trưởng nhóm mới có quyền xóa công việc!", Toast.LENGTH_SHORT).show()
                }
            }
        )
        binding.rvGroupTasks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvGroupTasks.adapter = taskAdapter

        group?.let { currentGroup ->
            binding.tvGroupName.text = currentGroup.name
            binding.tvLeader.text = "Leader: ${currentGroup.leaderName}"
            memberAdapter.updateData(currentGroup.memberNames, currentGroup.members)

            if (currentGroup.id.isNotBlank()) {
                listenToGroupProgress(currentGroup.id, currentGroup.members)
            }
        }

        // Menu qly nhóm (sửa/xóa)
        setupOptionsMenu()

        binding.fabAddMember.setOnClickListener {
            val context = requireContext()
            val inputEmail = EditText(context).apply {
                hint = "Ví dụ: abc@gmail.com"
                inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                setPadding(50, 40, 50, 40)
            }

            AlertDialog.Builder(context)
                .setTitle("Thêm thành viên mới")
                .setMessage("Nhập chính xác email của thành viên muốn mời vào nhóm:")
                .setView(inputEmail)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Thêm") { dialog, _ ->
                    val email = inputEmail.text.toString().trim()
                    if (email.isEmpty()) {
                        Toast.makeText(context, "Email không được để trống!", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

                    val currentGroup = group ?: return@setPositiveButton

                    GroupRepository.addMember(currentGroup.id, email) { success, error ->
                        if (success) {
                            Toast.makeText(context, "Thêm thành viên thành công!", Toast.LENGTH_SHORT).show()

                            // lấy dữ liệu new từ fbase cho UI hiển thị
                            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                .collection("groups")
                                .document(currentGroup.id)
                                .get()
                                .addOnSuccessListener { document ->
                                    val updatedGroup = document.toObject(Group::class.java)
                                    if (updatedGroup != null) {
                                        group = updatedGroup
                                        memberAdapter.updateData(updatedGroup.memberNames, updatedGroup.members)

                                        // hủy listener task cũ và gọi lại
                                        taskListener?.remove()
                                        listenToGroupProgress(updatedGroup.id, updatedGroup.members)
                                    }
                                }
                                .addOnFailureListener {
                                    Toast.makeText(context, "Lỗi khi làm mới dữ liệu nhóm", Toast.LENGTH_SHORT).show()
                                }
                        } else {
                            Toast.makeText(context, error ?: "Có lỗi xảy ra", Toast.LENGTH_LONG).show()
                        }
                    }
                    dialog.dismiss()
                }
                .show()
        }
        binding.btnAddTaskGroup.setOnClickListener {
            val currentGroup = group
            if (currentGroup != null) {
                val bundle = Bundle().apply {
                    putSerializable("group", currentGroup)
                }
                findNavController().navigate(R.id.addTaskFragment, bundle)
            } else {
                Toast.makeText(requireContext(), "Không tìm thấy thông tin nhóm!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupOptionsMenu() {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val dbCreatedBy = group?.createdBy ?: ""
        val dbLeaderId = group?.leaderId ?: ""

        // check trưởg nhóm
        val isLeader = (currentUserId == dbCreatedBy && dbCreatedBy.isNotBlank()) ||
                (currentUserId == dbLeaderId && dbLeaderId.isNotBlank())

        if (!isLeader) {
            binding.btnGroupMenu.visibility = View.GONE
            return
        }

        // Hợp lệ
        binding.btnGroupMenu.visibility = View.VISIBLE
        binding.btnGroupMenu.setOnClickListener { view ->
            val popup = androidx.appcompat.widget.PopupMenu(requireContext(), view)
            popup.menuInflater.inflate(R.menu.group_detail_menu, popup.menu)

            popup.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.action_edit_group -> {
                        showEditGroupNameDialog()
                        true
                    }
                    R.id.action_delete_group -> {
                        showDeleteGroupConfirmDialog()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }

    private fun showEditGroupNameDialog() {
        val context = requireContext()
        val currentGroup = group ?: return

        val inputName = EditText(context).apply {
            setText(currentGroup.name)
            setPadding(50, 40, 50, 40)
            setSelection(text.length)
        }

        AlertDialog.Builder(context)
            .setTitle("Đổi tên nhóm")
            .setView(inputName)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Cập nhật") { dialog, _ ->
                val newName = inputName.text.toString().trim()
                if (newName.isEmpty()) {
                    Toast.makeText(context, "Tên nhóm không được để trống!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                GroupRepository.updateGroupName(currentGroup.id, newName) { success, error ->
                    if (success) {
                        Toast.makeText(context, "Đổi tên nhóm thành công!", Toast.LENGTH_SHORT).show()
                        binding.tvGroupName.text = newName
                        group = currentGroup.copy(name = newName)
                    } else {
                        Toast.makeText(context, error ?: "Lỗi đổi tên nhóm", Toast.LENGTH_SHORT).show()
                    }
                }
                dialog.dismiss()
            }
            .show()
    }

    private fun showDeleteGroupConfirmDialog() {
        val currentGroup = group ?: return

        AlertDialog.Builder(requireContext())
            .setTitle("Xóa nhóm hoàn toàn?")
            .setMessage("Hành động này sẽ xóa nhóm \"${currentGroup.name}\" và tất cả công việc liên quan. Không thể hoàn tác!")
            .setIcon(android.R.drawable.ic_dialog_alert)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xóa vĩnh viễn") { _, _ ->
                GroupRepository.deleteGroup(currentGroup.id) { success, error ->
                    if (success) {
                        Toast.makeText(requireContext(), "Đã xóa nhóm thành công!", Toast.LENGTH_SHORT).show()
                        findNavController().navigateUp()
                    } else {
                        Toast.makeText(requireContext(), error ?: "Lỗi khi xóa nhóm", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun listenToGroupProgress(groupId: String, memberIds: List<String>) {
        taskListener = TaskRepository.getTasksByGroup(groupId) { tasks, error ->
            if (error != null) return@getTasksByGroup

            val sortedTasks = tasks.sortedBy { it.isCompleted }
            taskAdapter.submitList(sortedTasks)

            val groupProgress = if (tasks.isNotEmpty()) {
                val completedCount = tasks.count { it.isCompleted }
                (completedCount * 100) / tasks.size
            } else 0

            binding.groupProgressBar.progress = groupProgress
            binding.tvGroupProgressPercentage.text = "$groupProgress%"

            val memberProgressMap = memberIds.associateWith { memberId ->
                // ĐÃ SỬA: Sửa phép so sánh lọc Task của từng thành viên sang dùng toán tử 'in'
                val memberTasks = tasks.filter { memberId in it.assignedTo }
                if (memberTasks.isNotEmpty()) {
                    val completedCount = memberTasks.count { it.isCompleted }
                    (completedCount * 100) / memberTasks.size
                } else 0
            }

            memberAdapter.updateProgress(memberProgressMap)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        taskListener?.remove()
        _binding = null
    }
}