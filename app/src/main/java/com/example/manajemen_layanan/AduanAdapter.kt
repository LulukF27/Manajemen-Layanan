import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.manajemen_layanan.LaporanDashboard
import com.example.manajemen_layanan.R
import java.text.SimpleDateFormat
import java.util.Locale

class AduanAdapter(
    private val aduanList: List<LaporanDashboard>,
    private val onDetailClick: (LaporanDashboard) -> Unit
) : RecyclerView.Adapter<AduanAdapter.AduanViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AduanViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_aduan, parent, false)
        return AduanViewHolder(view)
    }

    override fun onBindViewHolder(holder: AduanViewHolder, position: Int) {
        val aduan = aduanList[position]

        holder.tvMasalah.text = aduan.masalah ?: "-"
        // ===== Ubah format tanggal =====
        holder.tvTanggalAduan.text = aduan.tanggal_pengajuan?.let { tanggal ->
            try {
                // parsing tanggal dari API
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val date = parser.parse(tanggal)

                // format baru
                val formatter = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
                formatter.format(date)
            } catch (e: Exception) {
                // fallback jika gagal parsing
                tanggal
            }
        } ?: "-"

        holder.tvStatus.text = aduan.status ?: "-"

        // Set warna status
        holder.tvStatus.setBackgroundColor(
            when {
                aduan.status.contains("Selesai", true) -> Color.parseColor("#4CAF50") // Hijau
                aduan.status.contains("Progress", true) -> Color.parseColor("#FFC107") // Kuning
                else -> Color.GRAY
            }
        )

        // Load gambar lampiran
        if (!aduan.lampiran_url.isNullOrEmpty()) {
            // Encode URL biar spasi dan tanda kurung kebaca
            val safeUrl = aduan.lampiran_url
                .replace(" ", "%20")
                .replace("(", "%28")
                .replace(")", "%29")

            // (Opsional) cek di log
            android.util.Log.d("AduanAdapter", "Load image: $safeUrl")

            Glide.with(holder.itemView.context)
                .load(safeUrl)
                .placeholder(android.R.drawable.ic_menu_report_image)
                .error(android.R.drawable.stat_notify_error)
                .into(holder.ivLampiran)
        } else {
            holder.ivLampiran.setImageResource(android.R.drawable.ic_menu_report_image)
        }


        // Tombol detail
        holder.btnDetail.setOnClickListener {
            onDetailClick(aduan)
        }
    }

    override fun getItemCount(): Int = aduanList.size

    class AduanViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvMasalah: TextView = itemView.findViewById(R.id.tvMasalah)
        val tvTanggalAduan: TextView = itemView.findViewById(R.id.tvTanggalAduan)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        val ivLampiran: ImageView = itemView.findViewById(R.id.ivLampiran)
        val btnDetail: Button = itemView.findViewById(R.id.btnDetail)
    }
}
