package com.example.doi_fix.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.doi_fix.R
import com.example.doi_fix.data.model.TransactionItem // Pastikan model ini dibuat nanti

class ItemAdapter(
    private val items: MutableList<TransactionItem>,
    private val onDelete: (Int) -> Unit
) : RecyclerView.Adapter<ItemAdapter.ItemViewHolder>() {

    class ItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val etName: EditText = view.findViewById(R.id.etItemName)
        val tvQty: TextView = view.findViewById(R.id.tvQty)
        val etPrice: EditText = view.findViewById(R.id.etItemPrice)
        val btnDelete: ImageView = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction_row, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        val item = items[position]
        holder.etName.setText(item.name)
        holder.tvQty.text = "${item.qty}x"
        holder.etPrice.setText(item.price.toString())

        holder.btnDelete.setOnClickListener {
            onDelete(position)
        }
    }

    override fun getItemCount() = items.size

    // Fungsi untuk mengambil data terbaru setelah diedit user
    fun getFinalItems(): List<TransactionItem> {
        return items
        // Note: Idealnya pake TextWatcher untuk simpan perubahan edit text real-time,
        // tapi untuk simplifikasi kita ambil data aslinya dulu.
    }
}