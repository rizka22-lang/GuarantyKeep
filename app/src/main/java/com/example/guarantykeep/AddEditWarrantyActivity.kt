package com.example.guarantykeep

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import com.example.guarantykeep.databinding.ActivityAddEditWarrantyBinding
import com.google.firebase.auth.FirebaseAuth
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddEditWarrantyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditWarrantyBinding
    private lateinit var viewModel: WarrantyViewModel
    private lateinit var auth: FirebaseAuth

    private var editItemId: Int = 0
    private var savedImageUriString: String = ""
    private var tempCameraUri: Uri? = null

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(this, "Izin kamera diperlukan untuk memotret struk", Toast.LENGTH_SHORT).show()
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            savedImageUriString = tempCameraUri.toString()
            binding.ivReceiptPreview.setImageURI(tempCameraUri)
        }
    }

    private val pickGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val copiedUri = copyUriToInternalStorage(it)
            if (copiedUri != null) {
                savedImageUriString = copiedUri.toString()
                binding.ivReceiptPreview.setImageURI(copiedUri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditWarrantyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        viewModel = ViewModelProvider(this)[WarrantyViewModel::class.java]

        // Cek apakah halaman dibuka untuk Edit data yang sudah ada
        editItemId = intent.getIntExtra("EXTRA_ID", 0)
        if (editItemId != 0) {
            binding.tvFormTitle.text = "Edit Data Garansi"
            binding.btnSave.text = "Perbarui Data Garansi"
            binding.etItemName.setText(intent.getStringExtra("EXTRA_NAME"))

            val existingStore = intent.getStringExtra("EXTRA_STORE") ?: ""
            binding.etStoreName.setText(if (existingStore == "-") "" else existingStore)

            val existingPurchaseDate = intent.getStringExtra("EXTRA_PURCHASE_DATE") ?: ""
            binding.etPurchaseDate.setText(if (existingPurchaseDate == "-") "" else existingPurchaseDate)

            binding.etExpiryDate.setText(intent.getStringExtra("EXTRA_EXPIRY_DATE"))
            binding.etNotes.setText(intent.getStringExtra("EXTRA_NOTES"))

            savedImageUriString = intent.getStringExtra("EXTRA_IMAGE_URI") ?: ""
            if (savedImageUriString.isNotEmpty()) {
                try {
                    binding.ivReceiptPreview.setImageURI(Uri.parse(savedImageUriString))
                } catch (_: Exception) {}
            }
        }

        binding.etPurchaseDate.setOnClickListener {
            binding.etPurchaseDate.error = null
            showDatePicker { dateStr -> binding.etPurchaseDate.setText(dateStr) }
        }

        binding.etExpiryDate.setOnClickListener {
            binding.etExpiryDate.error = null
            showDatePicker { dateStr -> binding.etExpiryDate.setText(dateStr) }
        }

        binding.btnCamera.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                launchCamera()
            } else {
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        binding.btnGallery.setOnClickListener {
            pickGalleryLauncher.launch("image/*")
        }

        binding.btnSave.setOnClickListener {
            saveWarrantyData()
        }
    }

    private fun showDatePicker(onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val formatted = String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, month + 1, year)
                onDateSelected(formatted)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun launchCamera() {
        val receiptsDir = File(filesDir, "receipts")
        if (!receiptsDir.exists()) receiptsDir.mkdirs()

        val photoFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            photoFile
        )
        tempCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    private fun copyUriToInternalStorage(sourceUri: Uri): Uri? {
        return try {
            val receiptsDir = File(filesDir, "receipts")
            if (!receiptsDir.exists()) receiptsDir.mkdirs()

            val destFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
            contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(destFile)
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal memuat gambar dari galeri", Toast.LENGTH_SHORT).show()
            null
        }
    }

    private fun parseValidDate(dateStr: String): Date? {
        if (!Regex("""^\d{2}/\d{2}/\d{4}$""").matches(dateStr)) return null
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
                isLenient = false
            }
            sdf.parse(dateStr)
        } catch (_: Exception) {
            null
        }
    }

    private fun saveWarrantyData() {
        val userId = auth.currentUser?.uid ?: return
        val itemName = binding.etItemName.text.toString().trim()
        val storeName = binding.etStoreName.text.toString().trim()
        val purchaseDate = binding.etPurchaseDate.text.toString().trim()
        val expiryDate = binding.etExpiryDate.text.toString().trim()
        val notes = binding.etNotes.text.toString().trim()

        if (itemName.isEmpty()) {
            binding.etItemName.error = "Nama barang wajib diisi"
            return
        }

        // Validasi Tanggal Pembelian (opsional, tapi jika diisi/dipaste wajib format tanggal valid)
        var parsedPurchaseDate: Date? = null
        if (purchaseDate.isNotEmpty() && purchaseDate != "-") {
            parsedPurchaseDate = parseValidDate(purchaseDate)
            if (parsedPurchaseDate == null) {
                binding.etPurchaseDate.error = "Format tanggal pembelian tidak valid (HH/BB/TTTT)"
                Toast.makeText(this, "Pilih tanggal pembelian yang valid melalui kalender", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // Validasi Tanggal Berakhir Garansi (wajib diisi dan wajib format tanggal valid)
        if (expiryDate.isEmpty()) {
            binding.etExpiryDate.error = "Tanggal berakhir garansi wajib dipilih"
            Toast.makeText(this, "Pilih tanggal berakhir garansi terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }

        val parsedExpiryDate = parseValidDate(expiryDate)
        if (parsedExpiryDate == null) {
            binding.etExpiryDate.error = "Format tanggal berakhir tidak valid (HH/BB/TTTT)"
            Toast.makeText(this, "Pilih tanggal berakhir garansi yang valid melalui kalender", Toast.LENGTH_SHORT).show()
            return
        }

        // Validasi logika urutan tanggal jika tanggal pembelian diisi
        if (parsedPurchaseDate != null && parsedExpiryDate.before(parsedPurchaseDate)) {
            binding.etExpiryDate.error = "Tanggal berakhir tidak boleh sebelum tanggal pembelian"
            Toast.makeText(this, "Tanggal berakhir garansi tidak boleh lebih awal dari tanggal beli", Toast.LENGTH_SHORT).show()
            return
        }

        val item = WarrantyItem(
            id = editItemId,
            userId = userId,
            itemName = itemName,
            purchaseDate = purchaseDate.ifEmpty { "-" },
            expiryDate = expiryDate,
            storeName = storeName.ifEmpty { "-" },
            receiptImageUri = savedImageUriString,
            notes = notes
        )

        if (editItemId == 0) {
            viewModel.insert(item)
            Toast.makeText(this, "Data garansi berhasil disimpan!", Toast.LENGTH_SHORT).show()
        } else {
            viewModel.update(item)
            Toast.makeText(this, "Data garansi berhasil diperbarui!", Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}