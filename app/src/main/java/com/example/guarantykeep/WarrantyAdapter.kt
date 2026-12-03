package com.example.guarantykeep

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.guarantykeep.databinding.ItemWarrantyBinding

class WarrantyAdapter(
    private val onItemClick: (WarrantyItem) -> Unit,
    private val onDeleteClick: (WarrantyItem) -> Unit
) : RecyclerView.Adapter<WarrantyAdapter.WarrantyViewHolder>() {

    private var items: List<WarrantyItem> = emptyList()

    fun submitList(newItems: List<WarrantyItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class WarrantyViewHolder(val binding: ItemWarrantyBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WarrantyViewHolder {
        val binding = ItemWarrantyBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return WarrantyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WarrantyViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvItemName.text = item.itemName
            tvStoreName.text = "Toko: ${item.storeName}"
            tvExpiryDate.text = "Habis Garansi: ${item.expiryDate}"

            if (item.receiptImageUri.isNotEmpty()) {
                try {
                    ivReceiptThumb.setImageURI(Uri.parse(item.receiptImageUri))
                } catch (e: Exception) {
                    ivReceiptThumb.setImageResource(android.R.drawable.ic_menu_gallery)
                }
            } else {
                ivReceiptThumb.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            root.setOnClickListener { onItemClick(item) }
            btnDelete.setOnClickListener { onDeleteClick(item) }
        }
    }

    override fun getItemCount(): Int = items.size
}