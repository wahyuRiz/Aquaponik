package com.example.aquaponik.data

/**
 * KontrolModel adalah data class yang berfungsi untuk menyimpan status kontrol sistem aquaponik.
 * Setiap properti merepresentasikan ON/OFF (true/false) dari fitur yang dikendalikan, seperti:
 * - mengisi air,
 * - menambahkan nutrisi,
 * - menaikkan/menurunkan pH,
 * - menguras air,
 * - mendistribusikan air,
 * - memberi pakan ikan.
 *
 * Semua nilai default-nya adalah false, artinya semua kontrol dalam keadaan mati saat objek dibuat.
 */
data class KontrolModel(
    val isi_air: Boolean = false,     // true jika sedang mengisi air, false jika tidak
    val nutrisi: Boolean = false,     // true jika sedang menambahkan nutrisi, false jika tidak
    val ph_up: Boolean = false,       // true jika sedang menaikkan pH, false jika tidak
    val ph_down: Boolean = false,     // true jika sedang menurunkan pH, false jika tidak
    val kuras: Boolean = false,       // true jika sedang menguras air, false jika tidak
    val distribusi: Boolean = false,  // true jika sedang mendistribusikan air, false jika tidak
    val beriPakan: Boolean = false    // true jika sedang memberi pakan ikan, false jika tidak
)
