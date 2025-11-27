package com.example.aquaponik

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.airbnb.lottie.LottieAnimationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * LoginActivity adalah halaman tempat user login menggunakan email dan password.
 * Proses login dilakukan menggunakan Firebase Authentication.
 */
class LoginActivity : AppCompatActivity() {

    // Firebase Auth untuk login, Firestore jika ingin ambil data user
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    // Komponen loading dan tombol login
    private lateinit var loadingAnimation: LottieAnimationView
    private lateinit var loginButton: Button

    /**
     * Fungsi yang dijalankan pertama kali saat activity dibuat.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login) // Layout XML yang digunakan

        // Inisialisasi Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Ambil referensi komponen tampilan dari layout
        loadingAnimation = findViewById(R.id.loadingAnimation)
        loginButton = findViewById(R.id.loginButton)
        val emailEditText = findViewById<EditText>(R.id.emailEditText)
        val passwordEditText = findViewById<EditText>(R.id.passwordEditText)
        val registerTextView = findViewById<TextView>(R.id.registerTextView)

        // Saat tombol login ditekan
        loginButton.setOnClickListener {
            val email = emailEditText.text.toString().trim()       // Ambil teks email
            val password = passwordEditText.text.toString().trim() // Ambil teks password

            // Validasi email menggunakan pola standar email
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailEditText.error = "Format email tidak valid"
                return@setOnClickListener // Stop proses kalau email salah
            }

            // Validasi panjang password (minimal 6 karakter)
            if (password.length < 6) {
                passwordEditText.error = "Password minimal 6 karakter"
                return@setOnClickListener
            }

            // Tampilkan animasi loading
            showLoading(true)

            // Mulai proses login menggunakan Firebase Authentication
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    // Jika login berhasil
                    showLoading(false)
                    Toast.makeText(this, "Login Berhasil", Toast.LENGTH_SHORT).show()

                    // Pindah ke halaman utama (MainActivity)
                    startActivity(Intent(this, MainActivity::class.java))
                    finish() // Tutup halaman login agar tidak bisa kembali dengan tombol back
                }
                .addOnFailureListener {
                    // Jika login gagal
                    showLoading(false)
                    Toast.makeText(this, "Login Gagal: ${it.message}", Toast.LENGTH_LONG).show()
                    Log.e("LoginActivity", "Login error: ${it.message}")
                }
        }

        // Jika user klik teks "Belum punya akun?" → Arahkan ke halaman register
        registerTextView.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    /**
     * Fungsi untuk mengatur apakah animasi loading ditampilkan atau tidak.
     * @param isLoading true = tampilkan animasi, false = sembunyikan
     */
    private fun showLoading(isLoading: Boolean) {
        if (isLoading) {
            loadingAnimation.visibility = View.VISIBLE // Tampilkan animasi
            loadingAnimation.playAnimation()
            loginButton.isEnabled = false // Nonaktifkan tombol
            loginButton.alpha = 0.5f      // Buat tombol terlihat tidak aktif
        } else {
            loadingAnimation.visibility = View.GONE // Sembunyikan animasi
            loadingAnimation.cancelAnimation()
            loginButton.isEnabled = true
            loginButton.alpha = 1f       // Kembalikan ke tampilan aktif
        }
    }
}
