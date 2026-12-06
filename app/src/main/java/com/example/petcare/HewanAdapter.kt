package com.example.petcare

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class HewanAdapter(
    private val daftarHewan: List<Hewan>,
    private val onKlik: (Hewan) -> Unit
) : RecyclerView.Adapter<HewanAdapter.HewanViewHolder>() {

    class HewanViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val imgFoto: ImageView =
            view.findViewById(R.id.imgFotoItemHewan)

        val tvNama: TextView =
            view.findViewById(R.id.tvNamaHewan)

        val tvInfo: TextView =
            view.findViewById(R.id.tvInfoHewan)

        val tvBerat: TextView =
            view.findViewById(R.id.tvBeratHewan)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): HewanViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_hewan, parent, false)

        return HewanViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: HewanViewHolder,
        position: Int
    ) {

        val hewan = daftarHewan[position]

        holder.tvNama.text = hewan.nama
        holder.tvInfo.text = "${hewan.jenis} • ${hewan.ras}"

        holder.tvBerat.text =
            "Berat: ${String.format("%.1f", hewan.berat)} kg"

        // Menampilkan foto hewan
        holder.imgFoto.setImageResource(
            android.R.drawable.ic_menu_gallery
        )

        if (hewan.photo.isNotBlank()) {
            try {
                holder.imgFoto.setImageURI(
                    Uri.parse(hewan.photo)
                )

                if (holder.imgFoto.drawable == null) {
                    holder.imgFoto.setImageResource(
                        android.R.drawable.ic_menu_gallery
                    )
                }
            } catch (_: Exception) {
                holder.imgFoto.setImageResource(
                    android.R.drawable.ic_menu_gallery
                )
            }
        }

        // Membuka halaman detail hewan
        holder.itemView.setOnClickListener {

            val posisi = holder.bindingAdapterPosition

            if (posisi != RecyclerView.NO_POSITION) {
                onKlik(daftarHewan[posisi])
            }
        }
    }

    override fun getItemCount(): Int {
        return daftarHewan.size
    }
}
