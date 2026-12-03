package com.example.doi_fix.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doi_fix.R
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.HistoryResponse
import com.example.doi_fix.ui.adapter.HistoryAdapter
import com.example.doi_fix.data.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Calendar

class RiwayatFragment : Fragment() {

    private lateinit var rvHistory: RecyclerView
    private lateinit var adapter: HistoryAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var sessionManager: SessionManager
    private lateinit var etSearch: EditText
    private lateinit var btnPickDate: ImageView

    // [HAPUS] Variabel tombol btnMingguan, btnBulanan, btnTahunan SUDAHDIHILANGKAN

    // State
    private var currentPage = 1
    private var isLoading = false
    private var isLastPage = false

    // [UBAH] Default filter jadi "ALL" (Tampilkan semua riwayat)
    private var currentFilter = "ALL"
    private var currentDateFilter: String? = null // Format YYYY-MM-DD
    private var currentSearch = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_riwayat, container, false)
        sessionManager = SessionManager(requireContext())

        initViews(view)
        setupRecyclerView()
        setupListeners()

        // Load data pertama kali
        loadHistory(reset = true)

        return view
    }

    private fun initViews(view: View) {
        rvHistory = view.findViewById(R.id.rvHistory)
        progressBar = view.findViewById(R.id.progressBar)
        etSearch = view.findViewById(R.id.etSearch)
        btnPickDate = view.findViewById(R.id.btnPickDate)

        // [HAPUS] Bagian findViewById untuk tombol Mingguan/Bulanan/Tahunan
        // [HAPUS] updateFilterUI() karena sudah tidak ada tombol yang perlu diwarnai
    }

    private fun setupRecyclerView() {
        adapter = HistoryAdapter(arrayListOf())
        val layoutManager = LinearLayoutManager(context)
        rvHistory.layoutManager = layoutManager
        rvHistory.adapter = adapter

        // Logic Infinite Scroll (Load more saat mentok bawah)
        rvHistory.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)

                val visibleItemCount = layoutManager.childCount
                val totalItemCount = layoutManager.itemCount
                val firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition()

                if (!isLoading && !isLastPage) {
                    if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount && firstVisibleItemPosition >= 0) {
                        loadHistory(reset = false)
                    }
                }
            }
        })
    }

    private fun setupListeners() {
        // [HAPUS] Listeners untuk tombol Mingguan/Bulanan/Tahunan

        // 1. Date Picker (Filter Tanggal Spesifik)
        btnPickDate.setOnClickListener { showDatePicker() }

        // 2. Search Bar
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                currentSearch = s.toString()
                loadHistory(reset = true) // Reset dan cari ulang saat ngetik
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
            // Format ke YYYY-MM-DD
            val formattedDate = String.format("%d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)

            // Set Filter ke DATE
            currentFilter = "DATE"
            currentDateFilter = formattedDate

            Toast.makeText(context, "Filter Tanggal: $formattedDate", Toast.LENGTH_SHORT).show()
            loadHistory(reset = true)

        }, year, month, day).show()
    }

    private fun loadHistory(reset: Boolean) {
        val userId = sessionManager.getUserId() ?: return

        if (reset) {
            currentPage = 1
            isLastPage = false
            adapter.clearData()
        }

        isLoading = true
        if (currentPage > 1) progressBar.visibility = View.VISIBLE

        ApiClient.instance.getHistory(
            userId = userId,
            page = currentPage,
            limit = 10,
            filter = currentFilter, // Mengirim "ALL" atau "DATE"
            search = currentSearch,
            date = currentDateFilter
        ).enqueue(object : Callback<HistoryResponse> {
            override fun onResponse(call: Call<HistoryResponse>, response: Response<HistoryResponse>) {
                isLoading = false
                progressBar.visibility = View.GONE

                if (response.isSuccessful && response.body()?.success == true) {
                    val data = response.body()?.data ?: emptyList()

                    adapter.addData(data)

                    if (response.body()?.has_next == true) {
                        currentPage++
                    } else {
                        isLastPage = true
                    }
                }
            }

            override fun onFailure(call: Call<HistoryResponse>, t: Throwable) {
                isLoading = false
                progressBar.visibility = View.GONE
                Toast.makeText(context, "Gagal memuat: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}