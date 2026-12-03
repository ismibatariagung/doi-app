package com.example.doi_fix.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.doi_fix.R
import com.example.doi_fix.data.model.Wallet
import java.text.NumberFormat
import java.util.Locale

class WalletsAdapter(private val list: List<Wallet>) : RecyclerView.Adapter<WalletsAdapter.ViewHolder>() {

    // 1. ViewHolder: Menghubungkan variabel dengan ID di Layout XML (item_fund.xml)
    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgLogo: ImageView = view.findViewById(R.id.ivFundLogo)
        val tvName: TextView = view.findViewById(R.id.tvFundName)
        val tvBalance: TextView = view.findViewById(R.id.tvFundBalance)
    }

    // 2. Create Layout: Memanggil layout item_fund.xml
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_fund, parent, false)
        return ViewHolder(view)
    }

    // 3. Bind Data: Mengisi data ke dalam View
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]

        // A. Set Nama Wallet
        holder.tvName.text = item.walletName

        // B. Format Saldo ke Rupiah (Rp)
        val balanceVal = item.balance.toDoubleOrNull() ?: 0.0
        val localeID = Locale("id", "ID") // Set Locale ke Indonesia
        val formatRp = NumberFormat.getCurrencyInstance(localeID)
        holder.tvBalance.text = formatRp.format(balanceVal)

        // C. Logika Otomatis Menentukan Logo
        val type = item.walletType.uppercase() // BANK, EWALLET, atau CASH
        val name = item.walletName.uppercase() // Nama (misal: "Bank BRI")

        when (type) {
            "CASH" -> {
                // Gunakan icon dompet/uang tunai
                // Pastikan Anda punya drawable: logo_cash atau ic_wallet
                holder.imgLogo.setImageResource(R.drawable.ic_wallet)
            }
            "EWALLET" -> {
                // Cek nama e-wallet
                when {
                    name.contains("DANA") -> holder.imgLogo.setImageResource(R.drawable.logo_dana)
                    else -> holder.imgLogo.setImageResource(R.drawable.ic_launcher_foreground) // Icon Default E-Wallet
                }
            }
            "BANK" -> {
                // Cek nama bank
                when {
                    name.contains("BRI") -> holder.imgLogo.setImageResource(R.drawable.logo_bri)
                    name.contains("BCA") -> holder.imgLogo.setImageResource(R.drawable.logo_bca)
                    else -> holder.imgLogo.setImageResource(R.drawable.ic_launcher_foreground) // Icon Default Bank
                }
            }
            else -> {
                // Default jika tipe tidak dikenali
                holder.imgLogo.setImageResource(R.drawable.ic_launcher_foreground)
            }
        }
    }

    override fun getItemCount(): Int {
        return list.size
    }
}