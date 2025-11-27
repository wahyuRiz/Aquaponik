package com.example.aquaponik

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import com.example.aquaponik.adapter.HistoryAdapter
import com.example.aquaponik.data.HistoryData
import com.google.firebase.database.*
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter

/**
 * HistoryChartActivity adalah halaman yang menampilkan **grafik monitoring**
 * parameter aquaponik: pH, Suhu, TDS, dan Level Air.
 */
class HistoryChartActivity : AppCompatActivity() {

    // Firebase reference untuk mengambil data history
    private lateinit var database: DatabaseReference

    // Adapter untuk daftar history (meskipun tidak digunakan di sini secara langsung)
    private lateinit var adapter: HistoryAdapter
    private val historyList = mutableListOf<HistoryData>()

    // Tombol kembali
    private lateinit var btnBack: ImageButton

    // Fungsi utama yang dijalankan saat activity ini dibuka
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history_chart) // Gunakan layout XML activity_history_chart

        // Inisialisasi adapter (untuk jaga-jaga, walaupun tidak ada RecyclerView)
        adapter = HistoryAdapter(historyList)

        // Ambil referensi komponen LineChart dari XML
        val chartPh = findViewById<LineChart>(R.id.chartPh)
        val chartSuhu = findViewById<LineChart>(R.id.chartSuhu)
        val chartTds = findViewById<LineChart>(R.id.chartTds)
        val chartLevelAir = findViewById<LineChart>(R.id.chartLevelAir)

        // List untuk label waktu di sumbu X grafik
        val waktuList = ArrayList<String>()

        // Inisialisasi tombol kembali
        btnBack = findViewById(R.id.btnBack)
        btnBack.setOnClickListener {
            finish() // Tutup halaman dan kembali
        }

        // Ambil referensi dari database Firebase di path "history"
        database = FirebaseDatabase.getInstance().getReference("history")

        // Ambil data sekali dari Firebase
        database.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                historyList.clear()
                for (dataSnapshot in snapshot.children) {
                    val data = dataSnapshot.getValue(HistoryData::class.java)
                    data?.waktu = dataSnapshot.key // gunakan key sebagai waktu
                    if (data != null) {
                        historyList.add(data)
                    }
                }
                adapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("HistoryActivity", "Gagal ambil data", error.toException())
            }
        })

        // Ambil data lagi untuk ditampilkan ke grafik
        database.get().addOnSuccessListener { snapshot ->
            // Urutkan data berdasarkan key (biasanya waktu atau tanggal)
            val sortedData = snapshot.children.sortedBy { it.key }

            // Buat list titik-titik data untuk masing-masing grafik
            val phEntries = ArrayList<Entry>()
            val suhuEntries = ArrayList<Entry>()
            val tdsEntries = ArrayList<Entry>()
            val levelAirEntries = ArrayList<Entry>()
            val waktuList = ArrayList<String>() // ulangi waktuList agar bersih

            var index = 0f // X axis index

            // Loop semua data dan masukkan ke grafik
            for (data in sortedData) {
                val waktu = data.key ?: index.toString() // ambil key (biasanya waktu)
                waktuList.add(waktu) // simpan ke list label waktu

                // Ambil nilai pH, jika ada → masukkan ke entri pH
                data.child("ph").getValue(Float::class.java)?.let {
                    phEntries.add(Entry(index, it))
                }
                // Ambil nilai suhu
                data.child("suhu").getValue(Float::class.java)?.let {
                    suhuEntries.add(Entry(index, it))
                }
                // Ambil nilai TDS
                data.child("tds").getValue(Float::class.java)?.let {
                    tdsEntries.add(Entry(index, it))
                }
                // Ambil nilai level air
                data.child("level_air").getValue(Float::class.java)?.let {
                    levelAirEntries.add(Entry(index, it))
                }

                index++ // naik ke titik berikutnya
            }

            // Formatter untuk menampilkan label waktu di sumbu X
            val formatter = IndexAxisValueFormatter(waktuList)

            // ==================== GRAFIK pH ====================
            chartPh.data = LineData(LineDataSet(phEntries, "pH").apply {
                color = Color.BLUE          // Warna garis
                setDrawCircles(true)        // Tampilkan titik di setiap data
                lineWidth = 2f              // Ketebalan garis
            })
            chartPh.description.text = "Grafik Monitoring pH"  // Menampilkan judul di bawah grafik pH
            chartPh.xAxis.valueFormatter = formatter           // Mengatur label sumbu X grafik (misalnya: waktu/hari) agar sesuai data dari waktuList
            chartPh.xAxis.granularity = 1f                     // Mengatur jarak antar label sumbu X, 1 artinya tampilkan label untuk setiap titik data
            chartPh.xAxis.position = XAxis.XAxisPosition.BOTTOM  // Menempatkan sumbu X (label waktu) di bawah grafik, bukan di atas

            chartPh.invalidate() // Perbarui grafik

            // ==================== GRAFIK SUHU ====================
            chartSuhu.data = LineData(LineDataSet(suhuEntries, "Suhu").apply {
                color = Color.RED
                setDrawCircles(true)
                lineWidth = 2f
            })
            chartSuhu.description.text = "Grafik Monitoring Suhu"
            chartSuhu.xAxis.valueFormatter = formatter
            chartSuhu.xAxis.granularity = 1f
            chartSuhu.invalidate()

            // ==================== GRAFIK TDS ====================
            chartTds.data = LineData(LineDataSet(tdsEntries, "TDS").apply {
                color = Color.GREEN
                setDrawCircles(true)
                lineWidth = 2f
            })
            chartTds.description.text = "Grafik Monitoring TDS"
            chartTds.xAxis.valueFormatter = formatter
            chartTds.xAxis.granularity = 1f
            chartTds.invalidate()

            // ==================== GRAFIK LEVEL AIR ====================
            chartLevelAir.data = LineData(LineDataSet(levelAirEntries, "Level Air").apply {
                color = Color.MAGENTA
                setDrawCircles(true)
                lineWidth = 2f
            })
            chartLevelAir.description.text = "Grafik Monitoring Level Air"
            chartLevelAir.xAxis.valueFormatter = formatter
            chartLevelAir.xAxis.granularity = 1f
            chartLevelAir.invalidate()
        }
    }
}
