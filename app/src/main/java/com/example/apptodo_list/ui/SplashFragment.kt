package com.example.apptodo_list.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.apptodo_list.R
import com.example.apptodo_list.databinding.FragmentSplashBinding

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeViewModel()

        Handler(Looper.getMainLooper()).postDelayed({
            if (_binding != null) viewModel.checkSession()
        }, 1200)
    }

    private fun observeViewModel() {
        viewModel.event.observe(viewLifecycleOwner) { event ->
            when (event.getContentIfNotHandled()) {
                AuthEvent.NavigateHome -> findNavController().navigate(R.id.action_splashFragment_to_homeFragment)
                AuthEvent.NavigateLogin -> findNavController().navigate(R.id.action_splashFragment_to_loginFragment)
                is AuthEvent.Message, null -> Unit
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
