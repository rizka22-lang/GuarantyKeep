package com.example.guarantykeep

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowInsetsControllerCompat
import com.example.guarantykeep.databinding.ActivityAccountInfoBinding
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import java.io.File
import java.io.FileOutputStream

class AccountInfoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAccountInfoBinding
    private lateinit var auth: FirebaseAuth

    private val pickAvatarLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                saveLocalAvatar(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("AppThemePrefs", MODE_PRIVATE)
        val isDarkMode = prefs.getBoolean("IS_DARK_MODE", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDarkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )

        super.onCreate(savedInstanceState)
        binding = ActivityAccountInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !isDarkMode

        auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        if (user == null) {
            finish()
            return
        }

        val currentEmail = user.email.orEmpty()
        val defaultName = user.displayName?.takeIf { it.isNotBlank() }
            ?: currentEmail.substringBefore("@")

        binding.etDisplayName.setText(defaultName)
        binding.etAccountEmail.setText(currentEmail)
        loadAvatarView(user.uid, defaultName)

        binding.btnChangePhoto.setOnClickListener {
            pickAvatarLauncher.launch("image/*")
        }

        binding.btnSaveAccount.setOnClickListener {
            saveAccountChanges()
        }

        binding.btnAccountLogout.setOnClickListener {
            auth.signOut()
            Toast.makeText(this, "Berhasil logout", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun saveLocalAvatar(sourceUri: Uri) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val destFile = File(filesDir, "avatar_$uid.jpg")
            contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            val displayName = binding.etDisplayName.text.toString().trim().ifEmpty { "User" }
            loadAvatarView(uid, displayName)
            Toast.makeText(this, "Foto profil diperbarui", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal menyimpan foto profil: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadAvatarView(uid: String, displayName: String) {
        val avatarFile = File(filesDir, "avatar_$uid.jpg")
        val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
        binding.tvAccountAvatarInitial.text = initial

        if (avatarFile.exists()) {
            binding.ivAccountAvatar.setImageURI(null)
            binding.ivAccountAvatar.setImageURI(Uri.fromFile(avatarFile))
            binding.ivAccountAvatar.visibility = View.VISIBLE
            binding.tvAccountAvatarInitial.visibility = View.GONE
        } else {
            binding.ivAccountAvatar.visibility = View.GONE
            binding.tvAccountAvatarInitial.visibility = View.VISIBLE
        }
    }

    private fun saveAccountChanges() {
        val user = auth.currentUser ?: return
        val newName = binding.etDisplayName.text.toString().trim()
        val newEmail = binding.etAccountEmail.text.toString().trim()
        val newPass = binding.etNewPassword.text.toString().trim()
        val currentPass = binding.etCurrentPassword.text.toString().trim()

        if (newName.isEmpty()) {
            binding.etDisplayName.error = "Nama pengguna wajib diisi"
            return
        }
        if (newEmail.isEmpty()) {
            binding.etAccountEmail.error = "Email wajib diisi"
            return
        }
        if (newPass.isNotEmpty() && newPass.length < 6) {
            binding.etNewPassword.error = "Kata sandi baru minimal 6 karakter"
            return
        }

        val emailChanged = newEmail != user.email
        val passwordChanged = newPass.isNotEmpty()

        if ((emailChanged || passwordChanged) && currentPass.isEmpty()) {
            binding.etCurrentPassword.error = "Masukkan kata sandi saat ini untuk mengubah email/sandi"
            return
        }

        binding.btnSaveAccount.isEnabled = false

        // 1. Perbarui Nama Pengguna (Display Name)
        val profileUpdate = UserProfileChangeRequest.Builder()
            .setDisplayName(newName)
            .build()

        user.updateProfile(profileUpdate).addOnCompleteListener { nameTask ->
            if (!nameTask.isSuccessful) {
                binding.btnSaveAccount.isEnabled = true
                Toast.makeText(this, "Gagal mengubah nama: ${nameTask.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                return@addOnCompleteListener
            }

            // Jika email dan sandi tidak berubah, langsung selesai
            if (!emailChanged && !passwordChanged) {
                binding.btnSaveAccount.isEnabled = true
                loadAvatarView(user.uid, newName)
                Toast.makeText(this, "Profil akun diperbarui!", Toast.LENGTH_SHORT).show()
                return@addOnCompleteListener
            }

            // 2. Re-autentikasi sebelum ubah email atau kata sandi
            val credential = EmailAuthProvider.getCredential(user.email!!, currentPass)
            user.reauthenticate(credential).addOnCompleteListener { reauthTask ->
                if (!reauthTask.isSuccessful) {
                    binding.btnSaveAccount.isEnabled = true
                    Toast.makeText(this, "Kata sandi saat ini salah", Toast.LENGTH_LONG).show()
                    return@addOnCompleteListener
                }

                if (passwordChanged) {
                    user.updatePassword(newPass).addOnCompleteListener { passTask ->
                        if (!passTask.isSuccessful) {
                            binding.btnSaveAccount.isEnabled = true
                            Toast.makeText(this, "Gagal ubah sandi: ${passTask.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                            return@addOnCompleteListener
                        }
                        if (emailChanged) {
                            updateUserEmail(newEmail)
                        } else {
                            binding.btnSaveAccount.isEnabled = true
                            binding.etNewPassword.text?.clear()
                            binding.etCurrentPassword.text?.clear()
                            Toast.makeText(this, "Nama & kata sandi diperbarui!", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else if (emailChanged) {
                    updateUserEmail(newEmail)
                }
            }
        }
    }

    private fun updateUserEmail(newEmail: String) {
        val user = auth.currentUser ?: return
        user.verifyBeforeUpdateEmail(newEmail).addOnCompleteListener { emailTask ->
            binding.btnSaveAccount.isEnabled = true
            if (emailTask.isSuccessful) {
                binding.etCurrentPassword.text?.clear()
                Toast.makeText(
                    this,
                    "Link verifikasi email baru dikirim ke $newEmail. Silakan cek kotak masuk.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Gagal mengubah email: ${emailTask.exception?.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}