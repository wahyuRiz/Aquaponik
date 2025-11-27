package com.example.aquaponik.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.aquaponik.R // Import file R (Resource) untuk akses layout XML dan resource lainnya
import com.example.aquaponik.data.HistoryData // Import class HistoryData yang berisi data sensor aquaponik

/**
 * HistoryAdapter adalah class yang digunakan untuk mengatur dan menampilkan data dalam bentuk list
 * di RecyclerView. Setiap item list akan menampilkan data history seperti pH, TDS, suhu, dan level air.
 *
 * Adapter = penghubung antara data dan tampilan (list)
 */
class HistoryAdapter(private val historyList: List<HistoryData>) : // menerima list data history
    RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() { // mewarisi (meng-extend) Adapter RecyclerView

    /**
     * HistoryViewHolder adalah class yang digunakan untuk menyimpan dan mengatur komponen
     * tampilan (TextView) dari setiap item di dalam list RecyclerView.
     */
    class HistoryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        // Menyimpan referensi ke komponen TextView dari layout item_history.xml
        val txtWaktu: TextView = view.findViewById(R.id.txtWaktu)        // untuk menampilkan waktu pengukuran
        val txtPh: TextView = view.findViewById(R.id.txtPh)              // untuk menampilkan nilai pH
        val txtTds: TextView = view.findViewById(R.id.txtTds)            // untuk menampilkan nilai TDS
        val txtSuhu: TextView = view.findViewById(R.id.txtSuhu)          // untuk menampilkan suhu air
        val txtLevelAir: TextView = view.findViewById(R.id.txtLevelAir)  // untuk menampilkan tinggi air
    }

    /**
     * Fungsi ini akan dipanggil ketika RecyclerView membutuhkan View baru (layout item)
     * untuk ditampilkan di layar.
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        // Membuat tampilan item baru dari file item_history.xml
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false) // false artinya tidak langsung ditambahkan ke parent
        return HistoryViewHolder(view) // mengembalikan ViewHolder yang berisi tampilan baru
    }

    /**
     * Fungsi ini akan mengisi (bind) data dari list ke tampilan ViewHolder.
     * Dipanggil setiap kali sebuah item akan ditampilkan.
     */
    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        // Ambil data dari list sesuai posisi sekarang
        val item = historyList[position]

        // Set setiap nilai dari item ke tampilan TextView-nya
        holder.txtWaktu.text = "Waktu: ${item.waktu}"
        holder.txtPh.text = "pH: ${item.ph}"
        holder.txtTds.text = "TDS: ${item.tds}"
        holder.txtSuhu.text = "Suhu: ${item.suhu}°C"
        holder.txtLevelAir.text = "Level Air: ${item.level_air} cm"
    }

    /**
     * Fungsi ini memberi tahu RecyclerView berapa banyak item yang ada di dalam list.
     * Ini penting agar RecyclerView tahu seberapa panjang daftar yang harus ditampilkan.
     */
    override fun getItemCount() = historyList.size // Mengembalikan jumlah item di dalam list
}
