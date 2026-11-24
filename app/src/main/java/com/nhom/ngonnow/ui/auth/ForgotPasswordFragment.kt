package com.nhom.ngonnow.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.nhom.ngonnow.R
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.databinding.FragmentForgotPasswordBinding

class ForgotPasswordFragment : Fragment() {
    private var _binding: FragmentForgotPasswordBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnSend.setOnClickListener { viewModel.sendReset(binding.etEmail.text.toString()) }
        binding.tvBack.setOnClickListener { findNavController().popBackStack() }

        viewModel.reset.observe(viewLifecycleOwner) { state ->
            val loading = state is UiState.Loading
            binding.progress.isVisible = loading
            binding.btnSend.isEnabled = !loading
            binding.tvStatus.isVisible = state is UiState.Error || state is UiState.Success
            when (state) {
                is UiState.Error -> {
                    binding.tvStatus.text = state.message
                    binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
                }
                is UiState.Success -> {
                    binding.tvStatus.text = "Đã gửi email đặt lại mật khẩu. Hãy kiểm tra hộp thư của bạn."
                    binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.green))
                }
                else -> Unit
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
