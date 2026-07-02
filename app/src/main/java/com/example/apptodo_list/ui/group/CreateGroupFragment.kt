package com.example.apptodo_list.ui.group

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
// Nếu bạn dùng Navigation Component, hãy mở comment dòng dưới:
// import androidx.navigation.fragment.findNavController
import com.example.apptodo_list.data.Group
import com.example.apptodo_list.data.GroupRepository
import com.example.apptodo_list.databinding.FragmentCreateGroupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CreateGroupFragment : Fragment() {

    private var _binding: FragmentCreateGroupBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateGroupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnCreateGroup.setOnClickListener {
            createGroup()
        }
    }

    private fun createGroup() {
        val groupName = binding.etGroupName.text.toString().trim()

        if (groupName.isEmpty()) {
            Toast.makeText(requireContext(), "Nhập tên nhóm", Toast.LENGTH_SHORT).show()
            return
        }

        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            Toast.makeText(requireContext(), "USER NULL", Toast.LENGTH_SHORT).show()
            return
        }

        val db = FirebaseFirestore.getInstance()

        // Lấy tên của user
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { document ->
                val userName = document.getString("name") ?: user.displayName ?: user.email ?: "Leader"
                val groupId = db.collection("groups").document().id

                // Khởi tạo group
                val group = Group(
                    id = groupId,
                    name = groupName,
                    leaderId = user.uid,
                    leaderName = userName,
                    createdBy = user.uid,
                    members = listOf(user.uid),
                    memberEmails = listOf(user.email ?: ""),
                    memberNames = listOf(userName)
                )

                // Lưu vào fbase
                GroupRepository.createGroup(group) { success, error ->
                    if (success) {
                        Toast.makeText(requireContext(), "Tạo nhóm thành công", Toast.LENGTH_SHORT).show()

                        parentFragmentManager.popBackStack()

                    } else {
                        Toast.makeText(requireContext(), "Lỗi: $error", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Không lấy được thông tin User", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}