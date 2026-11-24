package com.nhom.ngonnow.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom.ngonnow.R
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.databinding.DialogAddressBinding
import com.nhom.ngonnow.databinding.FragmentProfileBinding

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by viewModels()
    private var formFilled = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = AddressAdapter { address ->
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xoá địa chỉ?")
                .setMessage(address.line)
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Xoá") { _, _ -> viewModel.deleteAddress(address.id) }
                .show()
        }
        binding.rvAddresses.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAddresses.adapter = adapter

        binding.btnSave.setOnClickListener {
            viewModel.saveProfile(binding.etName.text.toString(), binding.etPhone.text.toString())
        }
        binding.btnAddAddress.setOnClickListener { showAddAddressDialog() }
        binding.btnLogout.setOnClickListener {
            viewModel.logout()
            findNavController().navigate(R.id.action_global_login)
        }

        // Room -> LiveData -> UI (tự cập nhật, dùng được offline)
        viewModel.profile.observe(viewLifecycleOwner) { p ->
            if (p == null) return@observe
            binding.tvAvatar.text = p.name.firstOrNull()?.uppercase() ?: "N"
            binding.tvName.text = p.name
            binding.tvEmail.text = p.email
            if (!formFilled) { // chỉ điền form 1 lần để không ghi đè khi người dùng đang gõ
                binding.etName.setText(p.name)
                binding.etPhone.setText(p.phone)
                formFilled = true
            }
        }
        viewModel.addresses.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.tvEmptyAddresses.isVisible = list.isEmpty()
        }

        // Trạng thái đồng bộ với server: Loading / Success / Error
        viewModel.syncState.observe(viewLifecycleOwner) { state ->
            binding.progressSync.isVisible = state is UiState.Loading
            binding.tvSync.text = when (state) {
                is UiState.Loading -> "Đang đồng bộ…"
                is UiState.Success -> "Đã đồng bộ với server"
                is UiState.Error -> "Chưa đồng bộ: ${state.message}"
                else -> ""
            }
        }
        // Có mạng (lúc mở màn hình hoặc khi mạng quay lại) thì tự đồng bộ
        viewModel.isOnline.observe(viewLifecycleOwner) { online ->
            if (online) viewModel.refresh()
            else binding.tvSync.text = "Đang offline: dữ liệu hiển thị là bản đã lưu trên máy"
        }
        viewModel.message.observe(viewLifecycleOwner) { event ->
            event.getIfNotHandled()?.let { Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show() }
        }
    }

    private fun showAddAddressDialog() {
        val dialogBinding = DialogAddressBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Thêm địa chỉ")
            .setView(dialogBinding.root)
            .setNegativeButton("Huỷ", null)
            .setPositiveButton("Thêm") { _, _ ->
                viewModel.addAddress(dialogBinding.etLabel.text.toString(), dialogBinding.etLine.text.toString())
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvAddresses.adapter = null // giải phóng adapter, tránh rò rỉ
        _binding = null
        formFilled = false
    }
}
