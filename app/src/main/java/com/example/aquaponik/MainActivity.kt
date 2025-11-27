package com.example.aquaponik

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.aquaponik.data.MonitoringData
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    // Deklarasi variabel untuk koneksi ke Firebase Realtime Database
    private lateinit var database: DatabaseReference  // Untuk data monitoring
    private lateinit var dbRef: DatabaseReference    // Untuk kontrol relay

    // Deklarasi komponen UI yang akan diisi dengan data
    private lateinit var txtPh: TextView         // Menampilkan nilai pH
    private lateinit var txtTds: TextView        // Menampilkan nilai TDS
    private lateinit var txtSuhu: TextView       // Menampilkan suhu
    private lateinit var txtLevelAir: TextView   // Menampilkan level air
    private lateinit var txtWaktu: TextView      // Menampilkan waktu terakhir update
    private lateinit var txtQwater: TextView     // Menampilkan status kualitas air

    // Handler untuk mengatur tombol back ditekan dua kali
    private val handler = Handler(Looper.getMainLooper())
    private var backPressedOnce = false

    // Variabel untuk menandai notifikasi sudah ditampilkan atau belum
    private var sudahNotifikasiPh = false    // Notifikasi pH
    private var sudahNotifikasiTds = false   // Notifikasi TDS
    private var sudahNotifikasiSuhu = false  // Notifikasi suhu
    private var sudahNotifikasiAir = false   // Notifikasi level air

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()  // Aktifkan edge-to-edge display
        setContentView(R.layout.activity_main)  // Set layout dari XML

        // Minta izin notifikasi untuk Android versi 13 (Tiramisu) ke atas
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }

        // Setup grafik kecil pH yang bisa diklik
        val chartPreviewPh = findViewById<LineChart>(R.id.chartPreviewPh)
        chartPreviewPh.setOnClickListener {
            // Animasi ketika grafik diklik
            chartPreviewPh.animate().scaleX(0.98f).scaleY(0.98f).setDuration(100).withEndAction {
                chartPreviewPh.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                // Buka halaman grafik lengkap
                startActivity(Intent(this, HistoryChartActivity::class.java))
                // Animasi transisi halaman
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            }.start()
        }

        // Inisialisasi database untuk kontrol relay
        dbRef = FirebaseDatabase.getInstance().getReference("akuaponik/control")

        // Setup toolbar (action bar di bagian atas)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        // Ambil referensi tombol-tombol kontrol
        val btnPhUp = findViewById<CardView>(R.id.btnRelayPhUp)      // Tombol naikkan pH
        val btnPhDown = findViewById<CardView>(R.id.btnRelayPhDown)  // Tombol turunkan pH
        val btnNutrisi = findViewById<CardView>(R.id.btnRelayNutrisi) // Tombol nutrisi
        val btnFeed = findViewById<CardView>(R.id.btnBeriPakan)      // Tombol beri pakan
        val tvPhUpStatus = findViewById<TextView>(R.id.textViewPhUpStatus)     // Status pH up
        val tvPhDownStatus = findViewById<TextView>(R.id.textViewPhDownStatus) // Status pH down
        val tvNutrisiStatus = findViewById<TextView>(R.id.textViewNutrisiStatus) // Status nutrisi

        // Saat tombol relay diklik → Aktifkan dan matikan otomatis setelah 5 detik
        btnPhUp.setOnClickListener { toggleRelayWithAnimation(btnPhUp, "ph_up", tvPhUpStatus, "") }
        btnPhDown.setOnClickListener { toggleRelayWithAnimation(btnPhDown, "ph_down", tvPhDownStatus, "") }
        btnNutrisi.setOnClickListener { toggleRelayWithAnimation(btnNutrisi, "nutrisi", tvNutrisiStatus, "") }

        // Tombol beri pakan
        btnFeed.setOnClickListener {
            animateButtonClick(btnFeed) {
                // Kirim perintah ke Firebase untuk memberi pakan
                dbRef.child("beriPakan").setValue(true)
                Toast.makeText(this, "Pakan diberikan", Toast.LENGTH_SHORT).show()
                // Matikan otomatis setelah 5 detik
                handler.postDelayed({ dbRef.child("beriPakan").setValue(false) }, 2000)
            }
        }

        // Inisialisasi TextView untuk menampilkan data
        txtPh = findViewById(R.id.txtPh)
        txtTds = findViewById(R.id.txtTds)
        txtSuhu = findViewById(R.id.txtSuhu)
        txtLevelAir = findViewById(R.id.txtLevelAir)
        txtWaktu = findViewById(R.id.txtWaktu)
        txtQwater = findViewById(R.id.txtQwater)

        // Setup tampilan grafik kecil
        setupModernChart(chartPreviewPh)

        // Mulai pantau data dari Firebase
        setupMonitoringListener()

        // Tampilkan salam selamat datang dengan nama user
        setupUserGreeting()

        // Tombol navigasi ke halaman profil dan riwayat
        findViewById<ImageButton>(R.id.btnProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        findViewById<ImageButton>(R.id.btnHistory).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
    }

    /**
     * Fungsi untuk memantau data monitoring dari Firebase
     *
     * Fungsi ini akan terus mendengarkan perubahan data di Firebase dan
     * memperbarui tampilan secara otomatis ketika ada data baru.
     */
    private fun setupMonitoringListener() {
        database = FirebaseDatabase.getInstance().getReference("monitoring")

        // Batas normal untuk parameter aquaponik
        val batasPhMin = 5.0f    // Batas minimum pH
        val batasPhMax = 8.0f    // Batas maksimum pH
        val batasTdsMin = 500f   // Batas minimum TDS
        val batasTdsMax = 900f   // Batas maksimum TDS
        val batasSuhuMin = 20f   // Batas minimum suhu
        val batasSuhuMax = 32f   // Batas maksimum suhu
        val batasAirMin = 50f    // Batas minimum level air
        val batasAirMax = 150f   // Batas maksimum level air

        // Listener untuk perubahan data di Firebase
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                // Ambil data dari Firebase dan konversi ke objek MonitoringData
                val data = snapshot.getValue(MonitoringData::class.java)
                data?.let {
                    // Konversi nilai ke float (angka desimal)
                    val ph = (it.ph as? Number)?.toFloat() ?: 0f
                    val tds = (it.tds as? Number)?.toFloat() ?: 0f
                    val suhu = (it.suhu as? Number)?.toFloat() ?: 0f
                    val levelAir = (it.level_air as? Number)?.toFloat() ?: 0f

                    // Update tampilan dengan data baru
                    txtPh.text = "pH: $ph"
                    txtTds.text = "TDS: $tds"
                    txtSuhu.text = "Suhu: ${suhu}°C"
                    txtLevelAir.text = "Level Air: ${levelAir}L"
                    txtWaktu.text = "Terakhir diperbarui: ${it.waktu}"

                    // Cek kualitas air berdasarkan parameter
                    if ((ph in batasPhMin..batasPhMax) && tds in batasTdsMin..batasTdsMax) {
                        txtQwater.text = "Kualitas Air : Bagus"
                    } else {
                        txtQwater.text = "Kualitas Air : Kurang Bagus"
                    }

                    // Perbarui grafik dengan data terbaru
                    updateChartData()

                    // Cek parameter dan tampilkan notifikasi jika tidak normal
                    if ((ph < batasPhMin || ph > batasPhMax) && !sudahNotifikasiPh) {
                        showNotification("Peringatan", "⚠️ pH tidak normal!")
                        sudahNotifikasiPh = true
                    } else if (ph in batasPhMin..batasPhMax) {
                        sudahNotifikasiPh = false
                    }

                    if ((tds < batasTdsMin || tds > batasTdsMax) && !sudahNotifikasiTds) {
                        showNotification("Peringatan", "⚠️ TDS tidak normal!")
                        sudahNotifikasiTds = true
                    } else if (tds in batasTdsMin..batasTdsMax) sudahNotifikasiTds = false

                    if ((suhu < batasSuhuMin || suhu > batasSuhuMax) && !sudahNotifikasiSuhu) {
                        showNotification("Peringatan", "⚠️ Suhu tidak normal!")
                        sudahNotifikasiSuhu = true
                    } else if (suhu in batasSuhuMin..batasSuhuMax) sudahNotifikasiSuhu = false

                    if ((levelAir < batasAirMin || levelAir > batasAirMax) && !sudahNotifikasiAir) {
                        showNotification("Peringatan", "⚠️ Level air tidak normal!")
                        sudahNotifikasiAir = true
                    } else if (levelAir in batasAirMin..batasAirMax) sudahNotifikasiAir = false
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FIREBASE", "Error database: ${error.message}")
            }
        })
    }

    /**
     * Fungsi untuk menampilkan notifikasi
     * @param title Judul notifikasi
     * @param message Pesan notifikasi
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showNotification(title: String, message: String) {
        // Buat channel notifikasi (wajib untuk Android 8+)
        val channelId = "alarm_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Alarm Akuaponik",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        // Bangun notifikasi
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Icon kecil
            .setContentTitle(title)      // Judul
            .setContentText(message)    // Pesan
            .setPriority(NotificationCompat.PRIORITY_HIGH) // Prioritas tinggi
            .setAutoCancel(true)       // Hilang saat diklik

        // Tampilkan notifikasi
        NotificationManagerCompat.from(this).notify(
            System.currentTimeMillis().toInt(),
            builder.build()
        )
    }

    /**
     * Fungsi untuk memperbarui data grafik kecil (10 data pH terakhir)
     *
     * Fungsi ini mengambil 10 data terakhir dari Firebase dan menampilkannya
     * dalam bentuk grafik garis di bagian bawah layar utama.
     */
    private fun updateChartData() {
        val chartPreviewPh = findViewById<LineChart>(R.id.chartPreviewPh)

        // Ambil 10 data terakhir dari Firebase
        FirebaseDatabase.getInstance().getReference("history")
            .limitToLast(10)  // Batasi hanya 10 data terakhir
            .get()  // Ambil data sekali
            .addOnSuccessListener { snapshot ->
                val entries = mutableListOf<Entry>()  // Tempat menyimpan titik-titik grafik
                var index = 0f  // Penanda posisi X pada grafik

                // Loop melalui setiap data yang didapat
                snapshot.children.forEach { data ->
                    val ph = data.child("ph").getValue(Float::class.java)
                    ph?.let {
                        // Tambahkan titik baru ke grafik
                        entries.add(Entry(index, it))
                        index++  // Geser ke posisi X berikutnya
                    }
                }

                // Jika ada data, buat grafiknya
                if (entries.isNotEmpty()) {
                    val dataSet = LineDataSet(entries, "pH").apply {
                        color = Color.WHITE         // Warna garis grafik
                        valueTextColor = Color.WHITE // Warna teks nilai
                        lineWidth = 2f              // Ketebalan garis
                        setDrawCircles(true)        // Tampilkan lingkaran di tiap titik
                        setCircleColor(Color.WHITE) // Warna lingkaran
                        mode = LineDataSet.Mode.CUBIC_BEZIER  // Garis melengkung halus
                    }

                    // Set data ke grafik dan refresh tampilan
                    chartPreviewPh.data = LineData(dataSet)
                    chartPreviewPh.invalidate()
                }
            }
    }

    /**
     * Fungsi untuk menampilkan salam pengguna dengan nama dari Firebase
     *
     * Fungsi ini mengambil nama user dari Firestore (database lain di Firebase)
     * dan menampilkannya di bagian atas layar.
     */
    private fun setupUserGreeting() {
        val db = FirebaseFirestore.getInstance()  // Akses Firestore
        val uid = FirebaseAuth.getInstance().currentUser?.uid  // Ambil ID user yang login

        uid?.let { userId ->
            // Ambil data user dari koleksi 'user' di Firestore
            db.collection("user").document(userId).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        // Ambil nama user atau gunakan 'Pengguna' jika tidak ada
                        val name = document.getString("nama") ?: "Pengguna"
                        findViewById<TextView>(R.id.greetingTextView).text =
                            "Selamat datang, $name"
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("FIRESTORE", "Gagal ambil data user", e)
                }
        }
    }

    /**
     * Fungsi untuk mengatur tampilan grafik modern
     * @param chart Grafik yang akan diatur tampilannya
     */
    private fun setupModernChart(chart: LineChart) {
        with(chart) {
            setTouchEnabled(true)     // Bisa disentuh untuk interaksi
            setPinchZoom(true)       // Bisa zoom dengan dua jari
            description.isEnabled = false  // Sembunyikan deskripsi
            legend.isEnabled = false      // Sembunyikan legenda

            // Atur sumbu X (bawah)
            xAxis.apply {
                textColor = Color.BLACK    // Warna teks
                setDrawGridLines(false)    // Sembunyikan garis grid
                position = XAxis.XAxisPosition.BOTTOM  // Posisi di bawah
            }

            // Atur sumbu Y (kiri)
            axisLeft.apply {
                textColor = Color.BLACK    // Warna teks
                axisLineColor = Color.BLACK  // Warna garis sumbu
                gridColor = Color.parseColor("#30FFFFFF")  // Warna grid (transparan)
            }

            // Atur tampilan dasar
            setDrawBorders(false)       // Sembunyikan border
            setDrawGridBackground(false) // Sembunyikan latar grid
            setBackgroundColor(Color.TRANSPARENT)  // Latar transparan
        }
    }

    /**
     * Fungsi untuk mengontrol relay dengan animasi
     * @param button Tombol yang diklik
     * @param path Path di Firebase untuk kontrol relay
     * @param statusView TextView untuk menampilkan status
     * @param label Nama kontrol yang ditampilkan ke user
     */
    private fun toggleRelayWithAnimation(
        button: CardView,
        path: String,
        statusView: TextView,
        label: String
    ) {
        // Jalankan animasi tombol
        animateButtonClick(button) {
            // Nyalakan relay di Firebase
            dbRef.child(path).setValue(true)
            updateButtonStatus(statusView, true, label)

            // Matikan relay setelah 5 detik
            handler.postDelayed({
                dbRef.child(path).setValue(false)
                updateButtonStatus(statusView, false, label)
            }, 2000)
        }
    }

    /**
     * Fungsi animasi ketika tombol diklik
     * @param button Tombol yang dianimasi
     * @param action Aksi yang dijalankan setelah animasi
     */
    private fun animateButtonClick(button: View, action: () -> Unit) {
        button.animate()
            .scaleX(0.95f)  // Mengecil horizontal
            .scaleY(0.95f)  // Mengecil vertikal
            .setDuration(100)  // Durasi 100ms
            .withEndAction {
                // Kembalikan ke ukuran normal
                button.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .withEndAction(action)  // Jalankan aksi setelah animasi
                    .start()
            }.start()
    }

    /**
     * Fungsi untuk memperbarui tampilan status tombol
     * @param textView TextView yang menampilkan status
     * @param isActive Status aktif/tidak
     * @param label Nama kontrol
     */
    private fun updateButtonStatus(
        textView: TextView,
        isActive: Boolean,
        label: String
    ) {
        val status = if (isActive) "ON" else "OFF"  // Teks status
        val color = if (isActive) "#4CAF50" else "#757575"  // Warna (hijau/abu)

        textView.text = "$label $status"  // Set teks
        textView.setTextColor(Color.parseColor(color))  // Set warna
    }

    /**
     * Fungsi ketika tombol back ditekan
     *
     * Aplikasi akan keluar hanya jika tombol back ditekan dua kali
     * dalam waktu 2 detik untuk menghindari keluar tidak sengaja.
     */
    override fun onBackPressed() {
        if (backPressedOnce) {
            // Jika sudah pernah ditekan, keluar dari aplikasi
            finishAffinity()
            return
        }

        // Set status dan tampilkan pesan
        backPressedOnce = true
        Toast.makeText(this, "Tekan sekali lagi untuk keluar", Toast.LENGTH_SHORT).show()

        // Reset status setelah 2 detik
        handler.postDelayed({ backPressedOnce = false }, 2000)
    }

    /**
     * Fungsi ketika Activity dihancurkan
     *
     * Membersihkan semua pending task handler untuk menghindari memory leak
     */
    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)  // Hapus semua pending task
    }
}
