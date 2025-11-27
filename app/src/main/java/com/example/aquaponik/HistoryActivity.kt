package com.example.aquaponik

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.aquaponik.adapter.HistoryAdapter
import com.example.aquaponik.data.HistoryData
import com.google.firebase.database.*
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.io.File
import java.io.FileWriter

/**
 * Activity ini berfungsi untuk menampilkan halaman "History",
 * yang menunjukkan data riwayat pengukuran dalam bentuk daftar dan grafik.
 */
class HistoryActivity : AppCompatActivity() {

    // Referensi ke database Firebase Realtime
    private lateinit var database: DatabaseReference

    // Komponen RecyclerView dan adapter untuk menampilkan data history
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: HistoryAdapter

    // List yang akan menyimpan data history dari Firebase
    private val historyList = mutableListOf<HistoryData>()

    // Tombol kembali
    private lateinit var btnBack: ImageButton

    private lateinit var btnDownload: ImageButton

    /**
     * Fungsi utama saat activity pertama kali dijalankan.
     * Di sinilah semua tampilan dan data diatur.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history) // Mengatur layout XML yang digunakan

        // Inisialisasi RecyclerView
        recyclerView = findViewById(R.id.recyclerHistory)
        recyclerView.layoutManager = LinearLayoutManager(this) // Atur agar daftar ditampilkan vertikal
        adapter = HistoryAdapter(historyList) // Buat adapter menggunakan data kosong
        recyclerView.adapter = adapter // Sambungkan adapter ke RecyclerView

        btnDownload = findViewById(R.id.btnDownload)
        btnDownload.setOnClickListener {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 1001)
            } else {
                downloadCSV()
            }
        }

        // List waktu untuk ditampilkan di sumbu X grafik
        val waktuList = ArrayList<String>()

        // Inisialisasi tombol kembali dan buat fungsinya
        btnBack = findViewById(R.id.btnBack)
        btnBack.setOnClickListener {
            finish() // Menutup halaman saat tombol back ditekan
        }

        // Inisialisasi Firebase database pada path "history"
        database = FirebaseDatabase.getInstance().getReference("history")

        // Ambil data hanya sekali dari Firebase (untuk daftar)
        database.addListenerForSingleValueEvent(object : ValueEventListener {
            // Jika data berhasil diambil
            override fun onDataChange(snapshot: DataSnapshot) {
                historyList.clear() // Kosongkan list sebelum diisi ulang
                for (dataSnapshot in snapshot.children) {
                    // Ambil data dan ubah ke objek HistoryData
                    val data = dataSnapshot.getValue(HistoryData::class.java)

                    // Simpan key (waktu) sebagai waktu data
                    data?.waktu = dataSnapshot.key

                    // Masukkan ke list jika tidak null
                    if (data != null) {
                        historyList.add(data)
                    }
                }

                // Urutkan data berdasarkan waktu terbaru
                historyList.sortByDescending { it.waktu }

                // Beritahu adapter bahwa data berubah → agar tampilan diperbarui
                adapter.notifyDataSetChanged()
            }

            // Jika gagal mengambil data
            override fun onCancelled(error: DatabaseError) {
                Log.e("HistoryActivity", "Gagal ambil data", error.toException())
            }
        })
    }

    private fun downloadCSV() {
        val csvHeader = "Waktu, pH, Suhu, TDS\n"
        val csvBody = historyList.joinToString("\n") {
            "${it.waktu}, ${it.ph}, ${it.suhu}, ${it.tds}"
        }

        try {
            val fileName = "data_history.csv"
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, fileName)

            FileWriter(file).use { writer ->
                writer.append(csvHeader)
                writer.append(csvBody)
            }

            Toast.makeText(this, "File disimpan: ${file.absolutePath}", Toast.LENGTH_LONG).show()

            val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(Intent.createChooser(intent, "Bagikan file CSV"))
        } catch (e: Exception) {
            Log.e("HistoryActivity", "Gagal menyimpan file", e)
            Toast.makeText(this, "Gagal menyimpan file", Toast.LENGTH_SHORT).show()
        }

    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            downloadCSV()
        } else {
            Toast.makeText(this, "Izin ditolak", Toast.LENGTH_SHORT).show()
        }
    }

}
