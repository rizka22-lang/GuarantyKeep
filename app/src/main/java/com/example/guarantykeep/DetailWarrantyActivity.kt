package com.example.guarantykeep

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.guarantykeep.databinding.ActivityDetailWarrantyBinding
import com.google.firebase.auth.FirebaseAuth
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailWarrantyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailWarrantyBinding
    private lateinit var viewModel: WarrantyViewModel

    private var itemId: Int = 0
    private var itemName: String = ""
    private var storeName: String = ""
    private var purchaseDate: String = ""
    private var expiryDate: String = ""
    private var imageUri: String = ""
    private var notes: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailWarrantyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[WarrantyViewModel::class.java]

        itemId = intent.getIntExtra("EXTRA_ID", 0)
        itemName = intent.getStringExtra("EXTRA_NAME") ?: "-"
        storeName = intent.getStringExtra("EXTRA_STORE") ?: "-"
        purchaseDate = intent.getStringExtra("EXTRA_PURCHASE_DATE") ?: "-"
        expiryDate = intent.getStringExtra("EXTRA_EXPIRY_DATE") ?: "-"
        imageUri = intent.getStringExtra("EXTRA_IMAGE_URI") ?: ""
        notes = intent.getStringExtra("EXTRA_NOTES") ?: ""

        binding.tvDetailItemName.text = itemName
        binding.tvDetailStore.text = "Toko / Marketplace: $storeName"
        binding.tvDetailPurchaseDate.text = "Tanggal Pembelian: $purchaseDate"
        binding.tvDetailExpiryDate.text = "Berlaku Sampai: $expiryDate"
        binding.tvDetailNotes.text = if (notes.isNotEmpty()) {
            "Catatan:\n$notes"
        } else {
            "Catatan: Tidak ada catatan tambahan"
        }

        // Cek status garansi aktif vs habis
        if (isWarrantyActive(expiryDate)) {
            binding.tvDetailStatusBadge.text = "STATUS: GARANSI AKTIF"
            binding.tvDetailStatusBadge.setTextColor(Color.parseColor("#15803D"))
            binding.tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"))
        } else {
            binding.tvDetailStatusBadge.text = "STATUS: MASA GARANSI HABIS"
            binding.tvDetailStatusBadge.setTextColor(Color.parseColor("#B91C1C"))
            binding.tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#FEE2E2"))
        }

        // Tampilkan foto struk dengan fallback placeholder jika file hilang/rusak
        loadReceiptImage(imageUri)

        binding.btnDetailEdit.setOnClickListener {
            val editIntent = Intent(this, AddEditWarrantyActivity::class.java).apply {
                putExtra("EXTRA_ID", itemId)
                putExtra("EXTRA_NAME", itemName)
                putExtra("EXTRA_PURCHASE_DATE", purchaseDate)
                putExtra("EXTRA_EXPIRY_DATE", expiryDate)
                putExtra("EXTRA_STORE", storeName)
                putExtra("EXTRA_IMAGE_URI", imageUri)
                putExtra("EXTRA_NOTES", notes)
            }
            startActivity(editIntent)
            finish()
        }

        binding.btnDetailDelete.setOnClickListener {
            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return@setOnClickListener
            AlertDialog.Builder(this)
                .setTitle("Hapus Data Garansi")
                .setMessage("Yakin ingin menghapus garansi untuk \"$itemName\"?")
                .setPositiveButton("Hapus") { _, _ ->
                    val itemToDelete = WarrantyItem(
                        id = itemId,
                        userId = userId,
                        itemName = itemName,
                        purchaseDate = purchaseDate,
                        expiryDate = expiryDate,
                        storeName = storeName,
                        receiptImageUri = imageUri,
                        notes = notes
                    )
                    viewModel.delete(itemToDelete)
                    Toast.makeText(this, "Data garansi dihapus", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun loadReceiptImage(uriString: String) {
        if (uriString.isBlank()) {
            binding.ivDetailReceipt.setImageResource(android.R.drawable.ic_menu_gallery)
            return
        }

        try {
            val parsedUri = Uri.parse(uriString)
            val isFileValid = when {
                parsedUri.scheme == "file" && parsedUri.path != null -> {
                    File(parsedUri.path!!).exists()
                }
                parsedUri.scheme == null -> {
                    File(uriString).exists()
                }
                else -> {
                    contentResolver.openInputStream(parsedUri)?.use { true } ?: false
                }
            }

            if (isFileValid) {
                binding.ivDetailReceipt.setImageURI(parsedUri)
            } else {
                binding.ivDetailReceipt.setImageResource(android.R.drawable.ic_menu_gallery)
            }
        } catch (_: Exception) {
            binding.ivDetailReceipt.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }

    private fun isWarrantyActive(expiryStr: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val expiry = sdf.parse(expiryStr) ?: return true
            val today = sdf.parse(sdf.format(Date())) ?: Date()
            !expiry.before(today)
        } catch (_: Exception) {
            true
        }
    }
}