package com.example.aquaponik.data

/**
 * HistoryData adalah class model (template data) untuk menyimpan data history pengukuran aquaponik.
 * Class ini digunakan untuk mempermudah proses mengambil, menyimpan, dan menampilkan data
 * dari Firebase atau sumber data lainnya dalam bentuk objek.
 */
class HistoryData {
    // Variabel untuk menyimpan nilai level air (dalam satuan cm), nilainya bisa kosong (null)
    var level_air: Int? = null

    // Variabel untuk menyimpan nilai pH air, tipe data Double (angka dengan koma), bisa null
    var ph: Double? = null

    // Variabel untuk menyimpan suhu air dalam Celsius, tipe Double, bisa null
    var suhu: Double? = null

    // Variabel untuk menyimpan nilai TDS (Total Dissolved Solids), tipe Int (bilangan bulat), bisa null
    var tds: Int? = null

    // Variabel untuk menyimpan waktu pencatatan data (biasanya dalam format string seperti "2025-07-08 08:30")
    // Ini diambil dari key Firebase, bukan dari field database
    var waktu: String? = null

    // Konstruktor kosong (default constructor)
    // Diperlukan oleh Firebase agar bisa membuat objek ini secara otomatis saat mengambil data
    constructor()
}
