package com.example.doi_fix

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.SimpleResponse
import com.example.doi_fix.data.model.Wallet
import com.example.doi_fix.data.model.WalletResponse
import com.example.doi_fix.ui.WalletsAdapter
import com.example.doi_fix.data.SessionManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

class SumberDanaActivity : AppCompatActivity() {

    private lateinit var rvFunds: RecyclerView
    private lateinit var tvGrandTotal: TextView
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sumber_dana)

        // Inisialisasi Session Manager
        sessionManager = SessionManager(this)

        // Inisialisasi View
        rvFunds = findViewById(R.id.rvFunds)
        tvGrandTotal = findViewById(R.id.tvGrandTotal)
        rvFunds.layoutManager = LinearLayoutManager(this)

        // Tombol Back
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        // Tombol Tambah (MaterialButton)
        val btnAdd = findViewById<MaterialButton>(R.id.btnAddFund)
        btnAdd.setOnClickListener {
            showAddWalletDialog()
        }

        // Muat Data saat halaman dibuka
        loadData()
    }

    private fun loadData() {
        val userId = sessionManager.getUserId()

        if (userId == null) {
            Toast.makeText(this, "Sesi habis, silakan login ulang", Toast.LENGTH_SHORT).show()
            return
        }

        // Panggil API getWallets
        ApiClient.instance.getWallets(userId).enqueue(object : Callback<WalletResponse> {
            override fun onResponse(call: Call<WalletResponse>, response: Response<WalletResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    val list = response.body()?.data ?: emptyList()

                    // Pasang Adapter
                    rvFunds.adapter = WalletsAdapter(list)

                    // Hitung Total Aset
                    calculateTotal(list)
                } else {
                    Toast.makeText(this@SumberDanaActivity, "Belum ada sumber dana", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<WalletResponse>, t: Throwable) {
                Toast.makeText(this@SumberDanaActivity, "Gagal memuat data: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun calculateTotal(list: List<Wallet>) {
        var total = 0.0
        for (item in list) {
            total += item.balance.toDoubleOrNull() ?: 0.0
        }
        val localeID = Locale("id", "ID")
        val formatRp = NumberFormat.getCurrencyInstance(localeID)
        tvGrandTotal.text = formatRp.format(total)
    }

    private fun showAddWalletDialog() {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_add_fund, null)
        dialog.setContentView(view)

        val inputProvider = view.findViewById<AutoCompleteTextView>(R.id.dropdownProvider)
        val inputBalance = view.findViewById<EditText>(R.id.etInitialBalance)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnSaveFund)

        // Setup Dropdown Provider
        val providers = listOf(
            "Bank BRI", "Bank BCA", "Bank Mandiri", "Bank BNI", "Bank BTN",
            "DANA", "Gopay", "OVO", "ShopeePay", "LinkAja",
            "Dompet Tunai (Cash)"
        )
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, providers)
        inputProvider.setAdapter(adapter)

        btnSave.setOnClickListener {
            val walletName = inputProvider.text.toString().trim()
            val balance = inputBalance.text.toString().trim()

            if (walletName.isEmpty() || balance.isEmpty()) {
                Toast.makeText(this, "Mohon isi semua data", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // LOGIKA OTOMATIS MENENTUKAN TIPE WALLET
            val walletType = when {
                walletName.contains("Cash", true) || walletName.contains("Tunai", true) -> "CASH"
                listOf("DANA", "Gopay", "OVO", "ShopeePay", "LinkAja").any { walletName.contains(it, true) } -> "EWALLET"
                else -> "BANK" // Default ke Bank jika tidak ada kata kunci di atas
            }

            saveWallet(walletName, walletType, balance, dialog)
        }

        dialog.show()
    }

    private fun saveWallet(name: String, type: String, balance: String, dialog: BottomSheetDialog) {
        val userId = sessionManager.getUserId() ?: return

        ApiClient.instance.addWallet(userId, name, type, balance).enqueue(object : Callback<SimpleResponse> {
            override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(applicationContext, "Berhasil disimpan", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    loadData() // Refresh list agar data baru muncul
                } else {
                    Toast.makeText(applicationContext, response.body()?.message ?: "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                Toast.makeText(applicationContext, "Error koneksi: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}