package com.example.aquaponik

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * RegisterActivity: Activity untuk proses registrasi pengguna baru.
 * Deskripsi: Menangani pendaftaran pengguna baru dengan menyimpan data ke:
 * - Firebase Authentication (email & password)
 * - Firestore (data profil tambahan)
 *
 * Fungsi Utama:
 * - Validasi input registrasi
 * - Membuat akun baru di Firebase Auth
 * - Menyimpan data profil ke Firestore
 * - Navigasi ke LoginActivity setelah registrasi berhasil
 */
class RegisterActivity : AppCompatActivity() {

    // Deklarasi Firebase services
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    /**
     * Lifecycle method saat Activity dibuat.
     * @param savedInstanceState State sebelumnya yang disimpan (jika ada)
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Inisialisasi Firebase Auth dan Firestore
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Inisialisasi komponen UI
        val nameEditText = findViewById<EditText>(R.id.nameEditText)
        val emailEditText = findViewById<EditText>(R.id.emailEditText)
        val passwordEditText = findViewById<EditText>(R.id.passwordEditText)
        val registerButton = findViewById<Button>(R.id.registerButton)
        val loginTextView = findViewById<TextView>(R.id.loginTextView)

        // Listener untuk tombol registrasi
        registerButton.setOnClickListener {
            // Validasi input
            val name = nameEditText.text.toString().trim()
            val email = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()

            // Validasi nama tidak kosong
            if (name.isEmpty()) {
                nameEditText.error = "Nama tidak boleh kosong"
                nameEditText.requestFocus()
                return@setOnClickListener
            }

            // Validasi format email
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailEditText.error = "Format email tidak valid"
                emailEditText.requestFocus()
                return@setOnClickListener
            }

            // Validasi panjang password
            if (password.length < 6) {
                passwordEditText.error = "Password minimal 6 karakter"
                passwordEditText.requestFocus()
                return@setOnClickListener
            }

            // Membuat user baru di Firebase Auth
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    // Jika registrasi Auth berhasil, simpan data tambahan ke Firestore
                    val uid = authResult.user?.uid
                    if (uid != null) {
                        val userMap = hashMapOf(
                            "uid" to uid,
                            "nama" to name,
                            "email" to email,
                            "createdAt" to System.currentTimeMillis()
                        )

                        // Menyimpan data ke Firestore
                        firestore.collection("user")
                            .document(uid)
                            .set(userMap)
                            .addOnSuccessListener {
                                // Feedback dan navigasi ke login jika semua berhasil
                                Toast.makeText(
                                    this,
                                    "Registrasi berhasil! Silakan login",
                                    Toast.LENGTH_SHORT
                                ).show()

                                startActivity(Intent(this, LoginActivity::class.java))
                                finish() // Tutup activity registrasi
                            }
                            .addOnFailureListener { e ->
                                showError("Gagal menyimpan data profil: ${e.message}")
                            }
                    }
                }
                .addOnFailureListener { e ->
                    showError("Registrasi gagal: ${e.message}")
                }
        }

        // Listener untuk text login (sudah punya akun)
        loginTextView.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish() // Tutup activity registrasi
        }
    }

    /**
     * Menampilkan pesan error kepada user.
     * @param message Pesan error yang akan ditampilkan
     */
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}