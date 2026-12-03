package com.example.doi_fix.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.doi_fix.R
import com.example.doi_fix.data.SessionManager
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.StatsResponse
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

class GrafikFragment : Fragment() {

    // Views
    private lateinit var tvTotalSaldo: TextView
    private lateinit var btnMingguan: Button
    private lateinit var btnBulanan: Button
    private lateinit var btnTahunan: Button

    private lateinit var btnTypePemasukan: TextView
    private lateinit var btnTypePengeluaran: TextView

    private lateinit var lineChart: LineChart
    private lateinit var pieIncome: PieChart
    private lateinit var pieExpense: PieChart

    private lateinit var sessionManager: SessionManager

    // Data Holder
    private var currentFilter = "WEEK" // Default Mingguan
    private var currentLineType = "INCOME" // Default grafik garis Pemasukan
    private var statsData: com.example.doi_fix.data.model.StatsData? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_grafik, container, false)
        sessionManager = SessionManager(requireContext())
        initViews(view)

        // Setup Desain Chart
        setupLineChartConfig()
        setupPieChartConfig(pieIncome)
        setupPieChartConfig(pieExpense)

        setupListeners()
        fetchData() // Ambil data saat halaman dibuka

        return view
    }

    private fun initViews(view: View) {
        tvTotalSaldo = view.findViewById(R.id.tvTotalSaldo)
        btnMingguan = view.findViewById(R.id.btnMingguan)
        btnBulanan = view.findViewById(R.id.btnBulanan)
        btnTahunan = view.findViewById(R.id.btnTahunan)
        btnTypePemasukan = view.findViewById(R.id.btnTypePemasukan)
        btnTypePengeluaran = view.findViewById(R.id.btnTypePengeluaran)

        lineChart = view.findViewById(R.id.lineChart)
        pieIncome = view.findViewById(R.id.pieIncome)
        pieExpense = view.findViewById(R.id.pieExpense)

        val name = sessionManager.getUserName()
        view.findViewById<TextView>(R.id.tvUsername).text = name ?: "User"

        updateTimeFilterUI()
    }

    private fun setupListeners() {
        // Klik Filter Waktu -> Request Data Baru ke Server
        btnMingguan.setOnClickListener { currentFilter = "WEEK"; updateTimeFilterUI(); fetchData() }
        btnBulanan.setOnClickListener { currentFilter = "MONTH"; updateTimeFilterUI(); fetchData() }
        btnTahunan.setOnClickListener { currentFilter = "YEAR"; updateTimeFilterUI(); fetchData() }

        // Klik Switch Grafik Garis (Pemasukan/Pengeluaran) -> Update Tampilan Lokal
        btnTypePemasukan.setOnClickListener {
            currentLineType = "INCOME"
            updateLineTypeUI()
            displayLineChart()
        }

        btnTypePengeluaran.setOnClickListener {
            currentLineType = "EXPENSE"
            updateLineTypeUI()
            displayLineChart()
        }
    }

    private fun fetchData() {
        val userId = sessionManager.getUserId() ?: return

        // Panggil API dengan filter waktu yang dipilih (WEEK/MONTH/YEAR)
        ApiClient.instance.getStatistics(userId, currentFilter).enqueue(object : Callback<StatsResponse> {
            override fun onResponse(call: Call<StatsResponse>, response: Response<StatsResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    statsData = response.body()?.data

                    // 1. Update Saldo
                    val localeID = Locale("in", "ID")
                    val formatRp = NumberFormat.getCurrencyInstance(localeID)
                    tvTotalSaldo.text = formatRp.format(statsData?.total_balance ?: 0.0).replace("Rp", "Rp ")

                    // 2. Refresh Semua Grafik
                    displayLineChart()
                    displayPieCharts()
                }
            }
            override fun onFailure(call: Call<StatsResponse>, t: Throwable) {
                Toast.makeText(context, "Gagal memuat data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun displayLineChart() {
        if (statsData == null) return

        val listData = if (currentLineType == "INCOME") statsData!!.line_income else statsData!!.line_expense
        val colorRes = if (currentLineType == "INCOME") R.color.doi_green else R.color.doi_red

        val entries = ArrayList<Entry>()
        val labels = ArrayList<String>()

        listData.forEachIndexed { index, point ->
            entries.add(Entry(index.toFloat(), point.value))
            labels.add(point.label.takeLast(5))
        }

        val dataSet = LineDataSet(entries, if(currentLineType=="INCOME") "Pemasukan" else "Pengeluaran")
        dataSet.color = ContextCompat.getColor(requireContext(), colorRes)
        dataSet.lineWidth = 2f
        dataSet.setCircleColor(ContextCompat.getColor(requireContext(), colorRes))
        dataSet.circleRadius = 4f
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER
        dataSet.setDrawValues(false)
        dataSet.setDrawFilled(true)
        dataSet.fillColor = ContextCompat.getColor(requireContext(), colorRes)
        dataSet.fillAlpha = 50

        lineChart.data = LineData(dataSet)
        lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        lineChart.invalidate()
        lineChart.animateX(1000)
    }

    private fun displayPieCharts() {
        if (statsData == null) return

        // Gabungan Warna agar cukup untuk banyak kategori
        val colors = ArrayList<Int>()
        colors.addAll(ColorTemplate.MATERIAL_COLORS.toList())
        colors.addAll(ColorTemplate.JOYFUL_COLORS.toList())
        colors.addAll(ColorTemplate.COLORFUL_COLORS.toList())
        colors.addAll(ColorTemplate.LIBERTY_COLORS.toList())
        colors.addAll(ColorTemplate.PASTEL_COLORS.toList())

        // --- 1. SETTING DATA PIE PEMASUKAN ---
        val entriesInc = ArrayList<PieEntry>()
        statsData!!.pie_income.forEach {
            entriesInc.add(PieEntry(it.value, it.category))
        }

        val setInc = PieDataSet(entriesInc, "")
        setInc.colors = colors // Gunakan palet warna yang banyak
        setInc.valueTextColor = Color.WHITE
        setInc.valueTextSize = 12f

        val dataInc = PieData(setInc)
        dataInc.setValueFormatter(PercentFormatter(pieIncome))
        pieIncome.data = dataInc
        pieIncome.invalidate()

        // --- 2. SETTING DATA PIE PENGELUARAN ---
        val entriesExp = ArrayList<PieEntry>()
        statsData!!.pie_expense.forEach {
            entriesExp.add(PieEntry(it.value, it.category))
        }

        val setExp = PieDataSet(entriesExp, "")
        setExp.colors = colors // Gunakan palet warna yang sama (atau balik urutannya jika mau beda)
        setExp.valueTextColor = Color.WHITE
        setExp.valueTextSize = 12f

        val dataExp = PieData(setExp)
        dataExp.setValueFormatter(PercentFormatter(pieExpense))
        pieExpense.data = dataExp
        pieExpense.invalidate()
    }

    // --- KONFIGURASI TAMPILAN PIE CHART (Sesuai Request) ---
    private fun setupPieChartConfig(chart: PieChart) {
        chart.setUsePercentValues(true) // Wajib agar muncul %
        chart.description.isEnabled = false
        chart.setExtraOffsets(5f, 10f, 5f, 5f)

        chart.dragDecelerationFrictionCoef = 0.95f

        // Lubang di tengah (Donut Style)
        chart.isDrawHoleEnabled = true
        chart.setHoleColor(Color.WHITE)
        chart.transparentCircleRadius = 61f

        // Hapus Label Kategori dari dalam chart
        chart.setDrawEntryLabels(false)

        // --- KONFIGURASI LEGENDA (Tulisan di bawah chart) ---
        val l = chart.legend
        l.isEnabled = true
        l.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM // Taruh di Bawah
        l.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER // Di Tengah
        l.orientation = Legend.LegendOrientation.HORIZONTAL // Memanjang ke samping
        l.setDrawInside(false)
        l.xEntrySpace = 7f
        l.yEntrySpace = 0f
        l.yOffset = 0f

        // Bentuk indikator warna (Titik Kecil)
        l.form = Legend.LegendForm.CIRCLE
        l.textSize = 10f
    }

    // --- UI Helper ---
    private fun updateTimeFilterUI() {
        val green = ContextCompat.getColor(requireContext(), R.color.doi_green)
        val gray = Color.parseColor("#757575")

        btnMingguan.setTextColor(if(currentFilter=="WEEK") green else gray)
        btnBulanan.setTextColor(if(currentFilter=="MONTH") green else gray)
        btnTahunan.setTextColor(if(currentFilter=="YEAR") green else gray)
    }

    private fun updateLineTypeUI() {
        if(currentLineType == "INCOME") {
            btnTypePemasukan.setBackgroundResource(R.drawable.bg_white_rounded)
            btnTypePemasukan.setTextColor(ContextCompat.getColor(requireContext(), R.color.doi_green))
            btnTypePengeluaran.setBackgroundColor(Color.TRANSPARENT)
        } else {
            btnTypePengeluaran.setBackgroundResource(R.drawable.bg_white_rounded)
            btnTypePengeluaran.setTextColor(ContextCompat.getColor(requireContext(), R.color.doi_red))
            btnTypePemasukan.setBackgroundColor(Color.TRANSPARENT)
        }
    }

    private fun setupLineChartConfig() {
        lineChart.description.isEnabled = false
        lineChart.legend.isEnabled = false
        lineChart.axisRight.isEnabled = false
        lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        lineChart.xAxis.setDrawGridLines(false)
        lineChart.axisLeft.setDrawGridLines(false)
    }
}