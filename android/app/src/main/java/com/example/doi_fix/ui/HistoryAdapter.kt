package com.example.doi_fix.ui.adapter

import android.content.Intent
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.doi_fix.R
import com.example.doi_fix.data.model.Transaction
import com.example.doi_fix.ui.DetailTransactionActivity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

class HistoryAdapter(private var list: ArrayList<Transaction>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
        val tvWallet: TextView = view.findViewById(R.id.tvCategory)
        val ivIcon: ImageView = view.findViewById(R.id.ivIconType)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction_home, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]

        holder.tvTitle.text = item.category
        holder.tvWallet.text = item.wallet_name ?: "Dompet"
        holder.tvDate.text = formatDate(item.transaction_date)

        val localeID = Locale("in", "ID")
        val numberFormat = NumberFormat.getCurrencyInstance(localeID)
        val formattedPrice = numberFormat.format(item.amount).replace("Rp", "Rp ")

        if (item.type == "INCOME") {
            holder.tvAmount.text = "+ $formattedPrice"
            holder.tvAmount.setTextColor(Color.parseColor("#4CAF50"))
            holder.ivIcon.setColorFilter(Color.parseColor("#4CAF50"))
        } else {
            holder.tvAmount.text = "- $formattedPrice"
            holder.tvAmount.setTextColor(Color.parseColor("#F44336"))
            holder.ivIcon.setColorFilter(Color.parseColor("#F44336"))
        }

        // --- LOGIKA KLIK UNTUK DETAIL ---
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, DetailTransactionActivity::class.java).apply {
                putExtra("type", item.type)
                putExtra("amount", item.amount)
                putExtra("category", item.category)
                putExtra("date", item.transaction_date)
                putExtra("wallet", item.wallet_name)
                putExtra("merchant", item.merchant_name)
                putExtra("notes", item.description) // Sesuaikan jika di model Anda namanya 'notes'
                putExtra("image_path", item.image_path) // Kirim path gambar untuk detail scan
            }
            context.startActivity(intent)
        }
    }

    override fun getItemCount() = list.size

    fun addData(newList: List<Transaction>) {
        val startPos = list.size
        list.addAll(newList)
        notifyItemRangeInserted(startPos, newList.size)
    }

    fun clearData() {
        list.clear()
        notifyDataSetChanged()
    }

    private fun formatDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
            val date = inputFormat.parse(dateString)
            outputFormat.format(date!!)
        } catch (e: Exception) { dateString }
    }
}