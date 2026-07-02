package com.example.apptodo_list.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.apptodo_list.R
import com.example.apptodo_list.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeViewModel()

        binding.btnLogin.setOnClickListener {
            viewModel.login(
                email = binding.tilEmail.editText?.text.toString(),
                password = binding.tilPassword.editText?.text.toString()
            )
        }

        binding.tvRegister.setOnClickListener {
            findNavController().navigate(R.id.action_loginFragment_to_registerFragment)
        }
    }

    private fun observeViewModel() {
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            binding.btnLogin.isEnabled = !state.isLoading
            binding.tilEmail.error = state.emailError
            binding.tilPassword.error = state.passwordError
        }

        viewModel.event.observe(viewLifecycleOwner) { event ->
            when (val content = event.getContentIfNotHandled()) {
                AuthEvent.NavigateHome -> findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
                is AuthEvent.Message -> Toast.makeText(context, content.text, Toast.LENGTH_SHORT).show()
                AuthEvent.NavigateLogin, null -> Unit
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
