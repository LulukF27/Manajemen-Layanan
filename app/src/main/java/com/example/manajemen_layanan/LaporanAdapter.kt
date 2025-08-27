package com.example.manajemen_layanan

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class LaporanAdapter(
    private var items: List<LaporanModel>,
    private val onClick: (LaporanModel) -> Unit
) : RecyclerView.Adapter<LaporanAdapter.LaporanViewHolder>() {

    inner class LaporanViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtNoResi: TextView = itemView.findViewById(R.id.txtNoResi)
        val txtMasalah: TextView = itemView.findViewById(R.id.txtMasalah)
        val txtStatus: TextView = itemView.findViewById(R.id.txtStatus)
        val txtEstimasi: TextView = itemView.findViewById(R.id.txtEstimasi)
        val imgView: ImageView = itemView.findViewById(R.id.imgView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LaporanViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_laporan, parent, false)
        return LaporanViewHolder(view)
    }

    override fun onBindViewHolder(holder: LaporanViewHolder, position: Int) {
        val item = items[position]
        holder.txtNoResi.text = item.resi
        holder.txtMasalah.text = item.judul_masalah
        holder.txtStatus.text = item.status
        holder.txtEstimasi.text = if (item.estimasi != null) "${item.estimasi} hari" else "-"

        // contoh warna status
        if (item.status.equals("Selesai", true)) {
            holder.txtStatus.setBackgroundColor(0xFFD4EDDA.toInt()) // hijau muda
        } else if (item.status.equals("Progress", true)) {
            holder.txtStatus.setBackgroundColor(0xFFFFF3CD.toInt()) // kuning muda
        } else {
            holder.txtStatus.setBackgroundColor(0xFFF8D7DA.toInt()) // merah muda
        }


        holder.imgView.setOnClickListener {
            onClick(item)
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<LaporanModel>) {
        items = newItems
        notifyDataSetChanged()
    }
}
