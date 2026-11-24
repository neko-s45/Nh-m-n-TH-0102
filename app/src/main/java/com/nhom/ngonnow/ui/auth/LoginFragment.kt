package com.nhom.ngonnow.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.nhom.ngonnow.R
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnLogin.setOnClickListener {
            viewModel.login(binding.etEmail.text.toString(), binding.etPassword.text.toString())
        }
        binding.tvRegister.setOnClickListener { findNavController().navigate(R.id.action_login_to_register) }
        binding.tvForgot.setOnClickListener { findNavController().navigate(R.id.action_login_to_forgot) }

        viewModel.login.observe(viewLifecycleOwner) { state ->
            val loading = state is UiState.Loading
            binding.progress.isVisible = loading
            binding.btnLogin.isEnabled = !loading
            binding.tvError.isVisible = state is UiState.Error
            if (state is UiState.Error) binding.tvError.text = state.message
            if (state is UiState.Success) {
                viewModel.consumeLogin()
                findNavController().navigate(R.id.action_global_home)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null // tránh rò rỉ bộ nhớ (LeakCanary)
    }
}
