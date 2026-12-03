package com.example.doi_fix.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doi_fix.R
import com.example.doi_fix.SumberDanaActivity
import com.example.doi_fix.data.SessionManager // Pastikan pakai utils
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.ChartData
import com.example.doi_fix.data.model.HomeDataResponse
import com.example.doi_fix.ui.adapter.HomeHistoryAdapter
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

class HomeFragment : Fragment() {

    private lateinit var tvUsername: TextView
    private lateinit var tvTotalSaldo: TextView
    private lateinit var rvRiwayat: RecyclerView
    private lateinit var historyAdapter: HomeHistoryAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var ivChatbot: ImageView

    // Variabel Grafik & Tombol
    private lateinit var barChart: BarChart
    private lateinit var btnSumberDana: LinearLayout

    // Tombol Switch Grafik
    private lateinit var btnChartPemasukan: TextView
    private lateinit var btnChartPengeluaran: TextView

    // [PENTING] Simpan data grafik dari API di sini agar bisa diakses tombol
    private var listDataGrafik: List<ChartData> = ArrayList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        sessionManager = SessionManager(requireContext())
        initViews(view)
        setupRecyclerView()
        setupChartStyle()
        setupClickListeners()

        return view
    }

    override fun onResume() {
        super.onResume()
        fetchHomeData()
    }

    private fun initViews(view: View) {
        tvUsername = view.findViewById(R.id.tvUsernameHome)
        tvTotalSaldo = view.findViewById(R.id.tvTotalSaldo)
        rvRiwayat = view.findViewById(R.id.rvRiwayat)
        ivChatbot = view.findViewById(R.id.ivChatbot)

        barChart = view.findViewById(R.id.barChart)
        btnSumberDana = view.findViewById(R.id.btnSumberDana)

        // Init Tombol Switch Grafik
        btnChartPemasukan = view.findViewById(R.id.btnChartPemasukan)
        btnChartPengeluaran = view.findViewById(R.id.btnChartPengeluaran)

        val name = sessionManager.getUserName()
        tvUsername.text = name ?: "Sobat DOI"
    }

    private fun setupClickListeners() {
        // 1. Klik Sumber Dana
        btnSumberDana.setOnClickListener {
            val intent = Intent(requireContext(), SumberDanaActivity::class.java)
            startActivity(intent)
        }

        // 2. Klik Tombol PEMASUKAN
        btnChartPemasukan.setOnClickListener {
            if (listDataGrafik.isNotEmpty()) {
                updateChartMode("INCOME")
            }
        }

        // 3. Klik Tombol PENGELUARAN
        btnChartPengeluaran.setOnClickListener {
            if (listDataGrafik.isNotEmpty()) {
                updateChartMode("EXPENSE")
            }
        }
        ivChatbot.setOnClickListener {
            val intent = Intent(requireContext(), com.example.doi_fix.ChatActivity::class.java)
            startActivity(intent)
        }
    }

    private fun setupRecyclerView() {
        historyAdapter = HomeHistoryAdapter(arrayListOf())
        rvRiwayat.layoutManager = LinearLayoutManager(context)
        rvRiwayat.adapter = historyAdapter
        rvRiwayat.isNestedScrollingEnabled = false
    }

    private fun setupChartStyle() {
        barChart.description.isEnabled = false
        barChart.setDrawGridBackground(false)
        barChart.setDrawBarShadow(false)
        barChart.legend.isEnabled = false
        barChart.axisLeft.setDrawGridLines(false)
        barChart.axisLeft.textColor = Color.DKGRAY
        barChart.axisRight.isEnabled = false
        barChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        barChart.xAxis.setDrawGridLines(false)
        barChart.xAxis.textColor = Color.DKGRAY
        barChart.xAxis.granularity = 1f
        barChart.animateY(1000)
    }

    private fun fetchHomeData() {
        val userId = sessionManager.getUserId()
        if (userId == null) {
            Toast.makeText(context, "Silakan Login ulang.", Toast.LENGTH_LONG).show()
            return
        }

        ApiClient.instance.getHomeData(userId).enqueue(object : Callback<HomeDataResponse> {
            override fun onResponse(call: Call<HomeDataResponse>, response: Response<HomeDataResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    val data = response.body()?.data

                    // 1. Update Saldo
                    val totalSaldo = data?.total_balance ?: 0.0
                    val formatRp = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
                    tvTotalSaldo.text = formatRp.format(totalSaldo).replace("Rp", "Rp ")

                    // 2. [PERUBAHAN DI SINI] Riwayat (Hanya ambil 5 teratas)
                    val fullHistory = data?.recent_transactions ?: emptyList()
                    historyAdapter.updateData(fullHistory.take(5)) // Mengambil 5 data pertama

                    // 3. Grafik
                    if (data?.chart_data != null) {
                        listDataGrafik = data.chart_data
                        updateChartMode("EXPENSE")
                    }
                }
            }
            override fun onFailure(call: Call<HomeDataResponse>, t: Throwable) {
                Log.e("HomeFragment", "Error: ${t.message}")
            }
        })
    }

    // --- LOGIKA UTAMA SWITCH GRAFIK ---
    private fun updateChartMode(mode: String) {
        // A. Ubah Tampilan Tombol (Warna Background & Text)
        if (mode == "INCOME") {
            // Aktifkan Tombol Pemasukan (Background Putih, Teks Hijau)
            btnChartPemasukan.setBackgroundResource(R.drawable.bg_white_rounded)
            btnChartPemasukan.setTextColor(ContextCompat.getColor(requireContext(), R.color.doi_green))

            // Matikan Tombol Pengeluaran (Transparan, Teks Abu)
            btnChartPengeluaran.setBackgroundColor(Color.TRANSPARENT)
            btnChartPengeluaran.setTextColor(Color.parseColor("#757575"))

            // Tampilkan Data Income
            displayChartData(listDataGrafik, isIncome = true)

        } else {
            // Aktifkan Tombol Pengeluaran (Background Putih, Teks Merah/Dark)
            btnChartPengeluaran.setBackgroundResource(R.drawable.bg_white_rounded)
            btnChartPengeluaran.setTextColor(ContextCompat.getColor(requireContext(), R.color.doi_red)) // atau warna merah

            // Matikan Tombol Pemasukan
            btnChartPemasukan.setBackgroundColor(Color.TRANSPARENT)
            btnChartPemasukan.setTextColor(Color.parseColor("#757575"))

            // Tampilkan Data Expense
            displayChartData(listDataGrafik, isIncome = false)
        }
    }

    private fun displayChartData(chartList: List<ChartData>, isIncome: Boolean) {
        val entries = ArrayList<BarEntry>()
        val labels = ArrayList<String>()

        chartList.forEachIndexed { index, data ->
            // Pilih data berdasarkan Mode
            val value = if (isIncome) data.income else data.expense

            entries.add(BarEntry(index.toFloat(), value))
            labels.add(data.date)
        }

        // Tentukan Warna Bar (Hijau utk Pemasukan, Merah utk Pengeluaran)
        val colorRes = if (isIncome) R.color.doi_green else R.color.doi_red
        val labelChart = if (isIncome) "Pemasukan" else "Pengeluaran"

        val dataSet = BarDataSet(entries, labelChart)
        dataSet.color = ContextCompat.getColor(requireContext(), colorRes)
        dataSet.valueTextColor = Color.BLACK
        dataSet.valueTextSize = 10f

        val barData = BarData(dataSet)
        barChart.data = barData
        barChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        barChart.invalidate() // Refresh Tampilan
        barChart.animateY(800) // Animasi ulang saat ganti
    }
}