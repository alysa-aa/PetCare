package com.example.petcare

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PengingatAdapter(
    private val daftarPengingat: List<Pengingat>,
    private val onEdit: (Pengingat) -> Unit,
    private val onHapus: (Pengingat) -> Unit
) : RecyclerView.Adapter<PengingatAdapter.PengingatViewHolder>() {

    class PengingatViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val tvJenis: TextView =
            view.findViewById(R.id.tvJenisPengingat)

        val tvTanggal: TextView =
            view.findViewById(R.id.tvTanggalPengingat)

        val tvWaktu: TextView =
            view.findViewById(R.id.tvWaktuPengingat)

        val tvStatus: TextView =
            view.findViewById(R.id.tvStatusPengingat)

        val btnEdit: Button =
            view.findViewById(R.id.btnEditPengingat)

        val btnHapus: Button =
            view.findViewById(R.id.btnHapusPengingat)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): PengingatViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_pengingat,
                parent,
                false
            )

        return PengingatViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: PengingatViewHolder,
        position: Int
    ) {

        val pengingat = daftarPengingat[position]

        holder.tvJenis.text = pengingat.jenisAktivitas
        holder.tvTanggal.text = "Tanggal: ${pengingat.tanggal}"
        holder.tvWaktu.text = "Waktu: ${pengingat.waktu}"
        holder.tvStatus.text = "Status: ${pengingat.status}"

        // Warna status pengingat
        if (pengingat.status == "Aktif") {
            holder.tvStatus.setTextColor(
                Color.parseColor("#588157")
            )
        } else {
            holder.tvStatus.setTextColor(
                Color.parseColor("#999999")
            )
        }

        // Tombol edit
        holder.btnEdit.setOnClickListener {
            val posisi = holder.bindingAdapterPosition

            if (posisi != RecyclerView.NO_POSITION) {
                onEdit(daftarPengingat[posisi])
            }
        }

        // Tombol hapus
        holder.btnHapus.setOnClickListener {
            val posisi = holder.bindingAdapterPosition

            if (posisi != RecyclerView.NO_POSITION) {
                onHapus(daftarPengingat[posisi])
            }
        }
    }

    override fun getItemCount(): Int {
        return daftarPengingat.size
    }
}
