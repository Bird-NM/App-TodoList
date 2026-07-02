package com.example.apptodo_list.ui.notification

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.apptodo_list.data.NotificationModel
import com.example.apptodo_list.databinding.FragmentNotificationBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class NotificationFragment : Fragment() {

    private var _binding: FragmentNotificationBinding? = null
    private val binding get() = _binding!!
    private lateinit var notiAdapter: NotificationAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        notiAdapter = NotificationAdapter()
        binding.rvNotifications.layoutManager = LinearLayoutManager(context)
        binding.rvNotifications.adapter = notiAdapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        loadNotificationsFromFirestore()
    }

    private fun loadNotificationsFromFirestore() {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        if (currentUserId.isBlank()) return

        // quét tbao gửi cho id=?
        FirebaseFirestore.getInstance().collection("notifications")
            .whereEqualTo("receiverId", currentUserId)
            .addSnapshotListener { value, error ->
                if (error != null || value == null) {
                    binding.tvEmptyNoti.visibility = View.VISIBLE
                    return@addSnapshotListener
                }

                val notiList = value.toObjects(NotificationModel::class.java)
                if (notiList.isEmpty()) {
                    binding.tvEmptyNoti.visibility = View.VISIBLE
                    binding.rvNotifications.visibility = View.GONE
                } else {
                    binding.tvEmptyNoti.visibility = View.GONE
                    binding.rvNotifications.visibility = View.VISIBLE
                    notiAdapter.submitList(notiList)
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}