package com.example.petcare

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class RiwayatPerawatanAdapter(
    private val daftarRiwayat: List<RiwayatPerawatan>,
    private val onEdit: (RiwayatPerawatan) -> Unit,
    private val onHapus: (RiwayatPerawatan) -> Unit
) : RecyclerView.Adapter<RiwayatPerawatanAdapter.RiwayatViewHolder>() {

    class RiwayatViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val tvJenis: TextView =
            view.findViewById(R.id.tvJenisRiwayat)

        val tvTanggal: TextView =
            view.findViewById(R.id.tvTanggalRiwayat)

        val tvCatatan: TextView =
            view.findViewById(R.id.tvCatatanRiwayat)

        val btnEdit: Button =
            view.findViewById(R.id.btnEditRiwayat)

        val btnHapus: Button =
            view.findViewById(R.id.btnHapusRiwayat)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RiwayatViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_riwayat_perawatan,
                parent,
                false
            )

        return RiwayatViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: RiwayatViewHolder,
        position: Int
    ) {
        val riwayat = daftarRiwayat[position]

        holder.tvJenis.text = riwayat.jenisPerawatan
        holder.tvTanggal.text = "Tanggal: ${riwayat.tanggal}"
        holder.tvCatatan.text = riwayat.catatan

        holder.btnEdit.setOnClickListener {
            onEdit(riwayat)
        }

        holder.btnHapus.setOnClickListener {
            onHapus(riwayat)
        }
    }

    override fun getItemCount(): Int {
        return daftarRiwayat.size
    }
}