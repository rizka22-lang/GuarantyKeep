package com.example.guarantykeep

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.guarantykeep.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var viewModel: WarrantyViewModel
    private lateinit var adapter: WarrantyAdapter

    private var allItems: List<WarrantyItem> = emptyList()
    private var currentQuery: String = ""
    private var showOnlyActive: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("AppThemePrefs", MODE_PRIVATE)
        val isDarkMode = prefs.getBoolean("IS_DARK_MODE", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDarkMode) {
                AppCompatDelegate.MODE_NIGHT_YES
            } else {
                AppCompatDelegate.MODE_NIGHT_NO
            }
        )

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnToggleTheme.text = if (isDarkMode) "Light" else "Dark"
        binding.btnToggleTheme.setOnClickListener {
            val nextDark = !prefs.getBoolean("IS_DARK_MODE", false)
            prefs.edit().putBoolean("IS_DARK_MODE", nextDark).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (nextDark) {
                    AppCompatDelegate.MODE_NIGHT_YES
                } else {
                    AppCompatDelegate.MODE_NIGHT_NO
                }
            )
        }

        auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser

        if (currentUser == null) {
            goToLogin()
            return
        }

        binding.tvUserEmail.text = currentUser.email ?: "Pengguna"

        viewModel = ViewModelProvider(this)[WarrantyViewModel::class.java]

        adapter = WarrantyAdapter(
            onItemClick = { selectedItem ->
                val intent = Intent(this, DetailWarrantyActivity::class.java).apply {
                    putExtra("EXTRA_ID", selectedItem.id)
                    putExtra("EXTRA_NAME", selectedItem.itemName)
                    putExtra("EXTRA_PURCHASE_DATE", selectedItem.purchaseDate)
                    putExtra("EXTRA_EXPIRY_DATE", selectedItem.expiryDate)
                    putExtra("EXTRA_STORE", selectedItem.storeName)
                    putExtra("EXTRA_IMAGE_URI", selectedItem.receiptImageUri)
                    putExtra("EXTRA_NOTES", selectedItem.notes)
                }
                startActivity(intent)
            },
            onDeleteClick = { itemToDelete ->
                AlertDialog.Builder(this)
                    .setTitle("Hapus Data Garansi")
                    .setMessage("Yakin ingin menghapus garansi untuk \"${itemToDelete.itemName}\"?")
                    .setPositiveButton("Hapus") { _, _ ->
                        viewModel.delete(itemToDelete)
                        Toast.makeText(this, "Data garansi dihapus", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        )

        binding.rvWarranties.layoutManager = LinearLayoutManager(this)
        binding.rvWarranties.adapter = adapter

        // Pencarian real-time
        binding.searchViewWarranty.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                currentQuery = query.orEmpty().trim()
                applyFilterAndSearch()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                currentQuery = newText.orEmpty().trim()
                applyFilterAndSearch()
                return true
            }
        })

        // Navigasi bawah: Semua Garansi vs Masih Berlaku
        binding.bottomNavigation.setOnItemSelectedListener { menuItem ->
            showOnlyActive = (menuItem.itemId == R.id.menu_active)
            applyFilterAndSearch()
            true
        }

        // Pantau data Room Database
        viewModel.getWarrantiesByUser(currentUser.uid).observe(this) { list ->
            binding.progressBarMain.visibility = View.GONE
            allItems = list
            applyFilterAndSearch()
        }

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, AddEditWarrantyActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            Toast.makeText(this, "Berhasil logout", Toast.LENGTH_SHORT).show()
            goToLogin()
        }
    }

    private fun applyFilterAndSearch() {
        val filteredList = allItems.filter { item ->
            val matchesTab = if (showOnlyActive) isWarrantyActive(item.expiryDate) else true
            val matchesQuery = if (currentQuery.isEmpty()) {
                true
            } else {
                item.itemName.contains(currentQuery, ignoreCase = true) ||
                        item.storeName.contains(currentQuery, ignoreCase = true)
            }
            matchesTab && matchesQuery
        }

        if (filteredList.isEmpty()) {
            binding.rvWarranties.visibility = View.GONE
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = if (allItems.isEmpty()) {
                getString(R.string.empty_warranty_list)
            } else {
                getString(R.string.empty_search_result)
            }
        } else {
            binding.tvEmptyState.visibility = View.GONE
            binding.rvWarranties.visibility = View.VISIBLE
            adapter.submitList(filteredList)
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

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}