package com.example.apptodo_list.ui.group

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.apptodo_list.R
import com.example.apptodo_list.data.GroupRepository
import com.example.apptodo_list.databinding.FragmentGroupBinding
import com.google.firebase.auth.FirebaseAuth


class GroupFragment : Fragment() {

    private var _binding: FragmentGroupBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: GroupAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGroupBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        adapter = GroupAdapter(
            mutableListOf()
        ) { group ->
            val bundle = Bundle()
            bundle.putSerializable(
                "group",
                group
            )
            findNavController().navigate(
                R.id.groupDetailFragment,
                bundle
            )
        }

        binding.rvGroups.layoutManager =
            LinearLayoutManager(requireContext())

        binding.rvGroups.adapter =
            adapter

        binding.btnCreateGroup.setOnClickListener {
            findNavController().navigate(
                R.id.createGroupFragment
            )
        }

        loadGroups()
    }

    private fun loadGroups() {
        val user =
            FirebaseAuth.getInstance()
                .currentUser ?: return

        GroupRepository.getGroups(
            user.uid
        ) { groups, error ->
            adapter.updateData(groups)
        }
    }

    override fun onResume() {
        super.onResume()
        loadGroups()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}