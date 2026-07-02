package com.example.apptodo_list.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.apptodo_list.R
import com.example.apptodo_list.databinding.FragmentProfileBinding

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeViewModel()
        setupEventListeners()
//        setupDarkMode()
        viewModel.loadProfile()
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            binding.tvEmail.text = state.email
            binding.tvUserName.text = state.userName
            binding.ivAvatar.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        viewModel.event.observe(viewLifecycleOwner) { event ->
            when (event.getContentIfNotHandled()) {
                AuthEvent.NavigateLogin -> findNavController().navigate(R.id.action_profileFragment_to_loginFragment)
                AuthEvent.NavigateHome, is AuthEvent.Message, null -> Unit
            }
        }
    }

    private fun setupEventListeners() {
        binding.btnLogout.setOnClickListener {
            viewModel.logout()
        }
    }

//    private fun setupDarkMode() {
//        val sharedPrefs = requireActivity().getSharedPreferences("settings", Context.MODE_PRIVATE)
//        val isDarkMode = sharedPrefs.getBoolean("dark_mode", false)
//        binding.switchDarkMode.isChecked = isDarkMode
//
//        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
//            sharedPrefs.edit().putBoolean("dark_mode", isChecked).apply()
//            AppCompatDelegate.setDefaultNightMode(
//                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
//            )
//        }
//    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
