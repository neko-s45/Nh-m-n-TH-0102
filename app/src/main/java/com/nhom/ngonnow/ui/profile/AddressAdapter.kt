package com.nhom.ngonnow.ui.profile

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.nhom.ngonnow.data.local.AddressEntity
import com.nhom.ngonnow.databinding.ItemAddressBinding

/** Danh sách địa chỉ: RecyclerView + MaterialCardView, cập nhật bằng DiffUtil cho mượt. */
class AddressAdapter(
    private val onDelete: (AddressEntity) -> Unit,
) : ListAdapter<AddressEntity, AddressAdapter.ViewHolder>(Diff) {

    class ViewHolder(val binding: ItemAddressBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemAddressBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            tvLabel.text = item.label
            tvLine.text = item.line
            tvPending.isVisible = item.pendingSync
            btnDelete.setOnClickListener { onDelete(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<AddressEntity>() {
        override fun areItemsTheSame(a: AddressEntity, b: AddressEntity) = a.id == b.id
        override fun areContentsTheSame(a: AddressEntity, b: AddressEntity) = a == b
    }
}
