package com.example.guarantykeep

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.guarantykeep.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import java.io.File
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

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !isDarkMode

        auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser

        if (currentUser == null) {
            goToLogin()
            return
        }

        refreshUserHeader()

        // Ketuk avatar lingkaran untuk membuka halaman Info Akun
        binding.cardUserAvatar.setOnClickListener {
            startActivity(Intent(this, AccountInfoActivity::class.java))
        }

        // Ketuk ikon titik tiga untuk membuka menu opsi
        binding.btnMoreMenu.setOnClickListener { anchorView ->
            showOverflowMenu(anchorView)
        }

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
                    .setTitle(getString(R.string.delete_dialog_title))
                    .setMessage(getString(R.string.delete_dialog_message, itemToDelete.itemName))
                    .setPositiveButton(getString(R.string.delete_button)) { _, _ ->
                        viewModel.delete(itemToDelete)
                        Toast.makeText(this, getString(R.string.toast_warranty_deleted), Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton(getString(R.string.cancel_button), null)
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
    }

    override fun onResume() {
        super.onResume()
        refreshUserHeader()
    }

    private fun refreshUserHeader() {
        val user = auth.currentUser ?: return
        val email = user.email.orEmpty()
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").ifEmpty { getString(R.string.default_user_name) }

        binding.tvHeaderUserName.text = displayName
        val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
        binding.tvUserAvatarInitial.text = initial

        val avatarFile = File(filesDir, "avatar_${user.uid}.jpg")
        if (avatarFile.exists()) {
            binding.ivUserAvatar.setImageURI(null)
            binding.ivUserAvatar.setImageURI(Uri.fromFile(avatarFile))
            binding.ivUserAvatar.visibility = View.VISIBLE
            binding.tvUserAvatarInitial.visibility = View.GONE
        } else {
            binding.ivUserAvatar.visibility = View.GONE
            binding.tvUserAvatarInitial.visibility = View.VISIBLE
        }
    }

    private fun showOverflowMenu(anchor: View) {
        val prefs = getSharedPreferences("AppThemePrefs", MODE_PRIVATE)
        val currentlyDark = prefs.getBoolean("IS_DARK_MODE", false)

        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.main_top_menu, popup.menu)

        // Ubah label menu tema sesuai kondisi saat ini
        val themeItem = popup.menu.findItem(R.id.action_toggle_theme)
        themeItem.title = if (currentlyDark) {
            getString(R.string.menu_light_mode)
        } else {
            getString(R.string.menu_dark_mode)
        }

        // Warnai teks Logout menjadi merah agar tegas
        val logoutItem = popup.menu.findItem(R.id.action_logout)
        val redTitle = SpannableString(logoutItem.title)
        redTitle.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color.danger_red)),
            0,
            redTitle.length,
            0
        )
        logoutItem.title = redTitle

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_account_info -> {
                    startActivity(Intent(this, AccountInfoActivity::class.java))
                    true
                }
                R.id.action_toggle_theme -> {
                    val nextDark = !currentlyDark
                    prefs.edit().putBoolean("IS_DARK_MODE", nextDark).apply()
                    AppCompatDelegate.setDefaultNightMode(
                        if (nextDark) {
                            AppCompatDelegate.MODE_NIGHT_YES
                        } else {
                            AppCompatDelegate.MODE_NIGHT_NO
                        }
                    )
                    true
                }
                R.id.action_logout -> {
                    performLogout()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun performLogout() {
        auth.signOut()
        Toast.makeText(this, getString(R.string.toast_logout_success), Toast.LENGTH_SHORT).show()
        goToLogin()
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