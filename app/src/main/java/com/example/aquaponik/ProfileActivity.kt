package com.example.aquaponik

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * ProfileActivity: Halaman untuk mengelola profil pengguna
 *
 * Activity ini bertugas menampilkan dan mengubah data profil pengguna seperti:
 * - Nama lengkap
 * - Alamat email
 * - Password
 *
 * Data disimpan di dua tempat:
 * 1. Firebase Authentication (email dan password)
 * 2. Cloud Firestore (data tambahan seperti nama)
 */
class ProfileActivity : AppCompatActivity() {

    // Deklarasi komponen UI
    private lateinit var editName: EditText      // Input nama pengguna
    private lateinit var editEmail: EditText    // Input email
    private lateinit var editPassword: EditText // Input password baru
    private lateinit var btnUpdate: Button      // Tombol simpan perubahan
    private lateinit var editConfirmPassword: EditText // Konfirmasi password baru
    private lateinit var btnBack: ImageButton   // Tombol kembali

    // Deklarasi layanan Firebase
    private val auth = FirebaseAuth.getInstance()  // Untuk autentikasi
    private val db = FirebaseFirestore.getInstance() // Untuk database

    /**
     * Fungsi yang dipanggil saat Activity pertama dibuat
     * @param savedInstanceState State sebelumnya (jika ada)
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()  // Aktifkan edge-to-edge display
        setContentView(R.layout.activity_profile) // Set layout XML

        // Inisialisasi komponen UI dengan findViewById
        editName = findViewById(R.id.editName)
        editEmail = findViewById(R.id.editEmail)
        editPassword = findViewById(R.id.editPassword)
        editConfirmPassword = findViewById(R.id.editConfirmPassword)
        btnUpdate = findViewById(R.id.btnUpdate)
        btnBack = findViewById(R.id.btnBack)

        // Tombol kembali - tutup halaman ini
        btnBack.setOnClickListener {
            finish()  // Akhiri activity
        }

        // Dapatkan user yang sedang login
        val user = auth.currentUser ?: return // Jika tidak ada user, keluar

        // Ambil data user dari Firestore
        db.collection("user").document(user.uid).get()
            .addOnSuccessListener { doc ->
                // Isi form dengan data yang ada
                editName.setText(doc.getString("nama")) // Set nama
                editEmail.setText(user.email)           // Set email
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal memuat data profil", Toast.LENGTH_SHORT).show()
            }

        // Tombol update/simpan perubahan
        btnUpdate.setOnClickListener {
            // Ambil nilai dari inputan user
            val newName = editName.text.toString().trim()  // Nama tanpa spasi di awal/akhir
            val newEmail = editEmail.text.toString().trim()
            val newPassword = editPassword.text.toString().trim()
            val confirmPassword = editConfirmPassword.text.toString().trim()

            // VALIDASI INPUT
            // 1. Cek kelengkapan data
            if (newName.isEmpty() || newEmail.isEmpty()) {
                Toast.makeText(this, "Nama dan email tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Cek format email valid
            if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                Toast.makeText(this, "Format email tidak valid", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 3. Validasi password jika diisi
            if (newPassword.isNotEmpty()) {
                // Password minimal 6 karakter
                if (newPassword.length < 6) {
                    Toast.makeText(this, "Password minimal 6 karakter", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // Password harus sama dengan konfirmasi
                if (newPassword != confirmPassword) {
                    Toast.makeText(this, "Password tidak cocok", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }

            // PROSES UPDATE DATA
            // 1. Update email di Firebase Auth
            user.updateEmail(newEmail)
                .addOnSuccessListener {
                    // Jika password diisi, update password juga
                    if (newPassword.isNotEmpty()) {
                        user.updatePassword(newPassword)
                            .addOnSuccessListener {
                                // Update data tambahan di Firestore
                                updateFirestoreData(user.uid, newName, newEmail, newPassword)
                            }
                            .addOnFailureListener {
                                Toast.makeText(this, "Gagal update password", Toast.LENGTH_SHORT).show()
                            }
                    } else {
                        // Jika password tidak diubah
                        updateFirestoreData(user.uid, newName, newEmail, newPassword)
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Gagal update email", Toast.LENGTH_SHORT).show()
                }
        }
    }

    /**
     * Fungsi untuk memperbarui data di Firestore
     * @param uid ID unik pengguna
     * @param name Nama baru
     * @param email Email baru
     * @param password Password baru (bisa kosong jika tidak diubah)
     */
    private fun updateFirestoreData(
        uid: String,
        name: String,
        email: String,
        password: String
    ) {
        // Siapkan data yang akan diupdate
        val updates = hashMapOf<String, Any>(
            "nama" to name,   // Update nama
            "email" to email   // Update email
        )

        // Jika password diisi, tambahkan ke data yang diupdate
        if (password.isNotEmpty()) {
            updates["password"] = password
        }

        // Proses update ke Firestore
        db.collection("user").document(uid)
            .update(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "Profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
                finish()  // Tutup halaman setelah berhasil update
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal menyimpan data profil", Toast.LENGTH_SHORT).show()
            }
    }
}