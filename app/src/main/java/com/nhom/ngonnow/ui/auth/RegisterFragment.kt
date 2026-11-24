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
import com.nhom.ngonnow.databinding.FragmentRegisterBinding

class RegisterFragment : Fragment() {
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnRegister.setOnClickListener {
            viewModel.register(
                binding.etName.text.toString(),
                binding.etEmail.text.toString(),
                binding.etPassword.text.toString(),
                binding.etConfirm.text.toString(),
            )
        }
        binding.tvBack.setOnClickListener { findNavController().popBackStack() }

        viewModel.register.observe(viewLifecycleOwner) { state ->
            val loading = state is UiState.Loading
            binding.progress.isVisible = loading
            binding.btnRegister.isEnabled = !loading
            binding.tvError.isVisible = state is UiState.Error
            if (state is UiState.Error) binding.tvError.text = state.message
            if (state is UiState.Success) {
                viewModel.consumeRegister()
                findNavController().navigate(R.id.action_global_home)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
