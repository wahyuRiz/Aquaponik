package com.example.aquaponik.data

/**
 * MonitoringData adalah class model (template data) yang digunakan untuk menyimpan
 * data pengukuran dari sistem monitoring aquaponik secara real-time.
 *
 * Class ini biasanya digunakan saat mengambil data dari Firebase dan menampilkannya
 * ke aplikasi (misalnya ke grafik, text, atau log).
 */
class MonitoringData {

    // Nilai pH air, contoh: 6.5. Tipe Double karena bisa ada koma. Boleh null (kosong)
    var ph: Double? = null

    // Nilai TDS (Total Dissolved Solids), satuan ppm. Tipe Int (bilangan bulat). Boleh null
    var tds: Int? = null

    // Suhu air dalam derajat Celsius. Tipe Double (karena bisa desimal), boleh null
    var suhu: Double? = null

    // Level air (tinggi permukaan air) dalam satuan cm. Tipe Int. Boleh null
    var level_air: Int? = null

    // Waktu pengambilan data, biasanya berupa string seperti "2025-07-08 09:00"
    var waktu: String? = null

    // Konstruktor kosong (tanpa parameter)
    // Firebase membutuhkan konstruktor ini agar bisa membuat objek MonitoringData
    constructor()
}
