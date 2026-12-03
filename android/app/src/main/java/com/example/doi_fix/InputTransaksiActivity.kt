package com.example.doi_fix

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doi_fix.data.SessionManager
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.ScanNotaResponse
import com.example.doi_fix.data.model.SimpleResponse
import com.example.doi_fix.data.model.TransactionItem
import com.example.doi_fix.data.model.Wallet
import com.example.doi_fix.data.model.WalletResponse
import com.example.doi_fix.ui.adapter.ItemAdapter
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class InputTransaksiActivity : AppCompatActivity() {

    // --- UI VARIABLES ---
    private lateinit var sessionManager: SessionManager
    private lateinit var cvImagePreview: CardView
    private lateinit var ivPreview: ImageView
    private lateinit var rgType: RadioGroup

    private lateinit var layoutSender: TextInputLayout
    private lateinit var layoutTitleWrapper: TextInputLayout
    private lateinit var layoutSourceWalletWrapper: TextInputLayout
    private lateinit var layoutDestination: TextInputLayout
    private lateinit var layoutItems: android.widget.LinearLayout

    private lateinit var etSender: TextInputEditText
    private lateinit var spSourceWallet: AutoCompleteTextView
    private lateinit var spDestWallet: AutoCompleteTextView
    private lateinit var spCategory: AutoCompleteTextView
    private lateinit var etDate: TextInputEditText
    private lateinit var etAmount: TextInputEditText
    private lateinit var etTitle: TextInputEditText
    private lateinit var btnSave: MaterialButton
    private lateinit var loadingOverlay: android.widget.FrameLayout

    private lateinit var rvItems: RecyclerView
    private lateinit var itemAdapter: ItemAdapter
    private var itemList = mutableListOf<TransactionItem>()

    // --- DATA VARIABLES ---
    private var transactionType: String = "EXPENSE"
    private var walletList: List<Wallet> = ArrayList()
    private var photoFile: File? = null // Untuk menyimpan file gambar yang akan diupload

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_input_transaksi)

        sessionManager = SessionManager(this)
        initViews()

        val mode = intent.getStringExtra("MODE")
        val imageUriString = intent.getStringExtra("IMAGE_URI")
        val defaultType = intent.getStringExtra("TX_TYPE") ?: "EXPENSE"

        setupInitialState(mode, imageUriString, defaultType)
        loadWallets()
        setupListeners()
    }

    private fun initViews() {
        cvImagePreview = findViewById(R.id.cvImagePreview)
        ivPreview = findViewById(R.id.ivPreview)
        rgType = findViewById(R.id.rgType)
        layoutSender = findViewById(R.id.layoutSender)
        layoutTitleWrapper = findViewById(R.id.textInputLayoutTitle)
        layoutSourceWalletWrapper = findViewById(R.id.layoutSourceWallet)
        layoutDestination = findViewById(R.id.layoutDestination)
        layoutItems = findViewById(R.id.layoutItems)
        etSender = findViewById(R.id.etSender)
        spSourceWallet = findViewById(R.id.spSourceWallet)
        spDestWallet = findViewById(R.id.spDestWallet)
        spCategory = findViewById(R.id.spCategory)
        etDate = findViewById(R.id.etDate)
        etAmount = findViewById(R.id.etAmount)
        etTitle = findViewById(R.id.etTitle)
        btnSave = findViewById(R.id.btnSaveTransaction)
        loadingOverlay = findViewById(R.id.loadingOverlay)
        rvItems = findViewById(R.id.rvTransactionItems)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val categories = listOf("Makan & Minum", "Transportasi", "Belanja", "Tagihan", "Hiburan", "Gaji", "Lain-lain")
        val adapterCat = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        spCategory.setAdapter(adapterCat)

        rvItems.layoutManager = LinearLayoutManager(this)
        itemAdapter = ItemAdapter(itemList) { position ->
            itemList.removeAt(position)
            itemAdapter.notifyItemRemoved(position)
            calculateTotalFromItems()
        }
        rvItems.adapter = itemAdapter
    }

    private fun setupInitialState(mode: String?, imageUriString: String?, type: String) {
        when (type) {
            "EXPENSE" -> rgType.check(R.id.rbExpense)
            "INCOME" -> rgType.check(R.id.rbIncome)
            "TRANSFER" -> rgType.check(R.id.rbTransfer)
        }
        updateFormVisibility(type)

        if (mode?.contains("SCAN") == true && imageUriString != null) {
            cvImagePreview.visibility = View.VISIBLE
            displayImage(imageUriString)

            // Simpan path gambar ke variabel File agar bisa diupload nanti
            photoFile = if (imageUriString.startsWith("content://")) {
                getFileFromUri(Uri.parse(imageUriString))
            } else {
                File(imageUriString)
            }

            uploadImageToAI(imageUriString, mode)
        } else {
            cvImagePreview.visibility = View.GONE
            photoFile = null // Reset jika input manual tanpa scan
        }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        etDate.setText(today)
    }

    // --- FUNGSI SIMPAN TERBARU (MULTIPART) ---
    private fun saveTransaction() {
        val amountStr = etAmount.text.toString().trim()
        val title = etTitle.text.toString().trim()
        val sender = etSender.text.toString().trim()
        val date = etDate.text.toString().trim()
        val category = spCategory.text.toString()
        val sourceWalletName = spSourceWallet.text.toString()

        if (amountStr.isEmpty() || date.isEmpty() || sourceWalletName.isEmpty()) {
            Toast.makeText(this, "Data belum lengkap!", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedWallet = walletList.find { "${it.walletName} (Rp ${it.balance})" == sourceWalletName }
        if (selectedWallet == null) {
            Toast.makeText(this, "Dompet tidak valid", Toast.LENGTH_SHORT).show()
            return
        }

        // Siapkan Catatan (Notes)
        val notes = if (transactionType == "INCOME" && sender.isNotEmpty()) "Dari: $sender. $title" else title

        val userId = sessionManager.getUserId() ?: return
        loadingOverlay.visibility = View.VISIBLE

        // 1. Konversi Teks ke RequestBody
        val userIdReq = userId.toRequestBody("text/plain".toMediaTypeOrNull())
        val walletIdReq = selectedWallet.id.toRequestBody("text/plain".toMediaTypeOrNull())
        val amountReq = amountStr.toRequestBody("text/plain".toMediaTypeOrNull())
        val typeReq = transactionType.toRequestBody("text/plain".toMediaTypeOrNull())
        val categoryReq = category.toRequestBody("text/plain".toMediaTypeOrNull())
        val merchantReq = title.toRequestBody("text/plain".toMediaTypeOrNull())
        val notesReq = notes.toRequestBody("text/plain".toMediaTypeOrNull())
        val dateReq = date.toRequestBody("text/plain".toMediaTypeOrNull())

        // 2. Siapkan Part Gambar (Bisa NULL jika input manual)
        var imagePart: MultipartBody.Part? = null
        photoFile?.let {
            val requestFile = it.asRequestBody("image/*".toMediaTypeOrNull())
            imagePart = MultipartBody.Part.createFormData("image", it.name, requestFile)
        }

        // 3. Panggil API Multipart
        ApiClient.instance.addTransactionWithImage(
            userIdReq, walletIdReq, amountReq, typeReq,
            categoryReq, merchantReq, notesReq, dateReq, imagePart
        ).enqueue(object : Callback<SimpleResponse> {
            override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                loadingOverlay.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(applicationContext, "Transaksi Berhasil Disimpan!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    val errorMsg = response.body()?.message ?: "Gagal menyimpan"
                    Toast.makeText(applicationContext, errorMsg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                loadingOverlay.visibility = View.GONE
                Toast.makeText(applicationContext, "Koneksi Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // --- KODE LAINNYA (TETAP SAMA) ---

    private fun updateFormVisibility(type: String) {
        transactionType = type
        layoutDestination.visibility = View.GONE
        layoutSender.visibility = View.GONE
        layoutItems.visibility = View.GONE
        spCategory.isEnabled = true

        when (type) {
            "EXPENSE" -> {
                btnSave.text = "Simpan Pengeluaran"
                btnSave.setBackgroundColor(ContextCompat.getColor(this, R.color.doi_red))
                layoutTitleWrapper.hint = "Nama Toko / Merchant"
                layoutSourceWalletWrapper.hint = "Bayar Pakai Dompet?"
                layoutItems.visibility = View.VISIBLE
            }
            "INCOME" -> {
                btnSave.text = "Simpan Pemasukan"
                btnSave.setBackgroundColor(ContextCompat.getColor(this, R.color.doi_green))
                layoutTitleWrapper.hint = "Keterangan Pemasukan"
                layoutSourceWalletWrapper.hint = "Masuk ke Dompet"
                layoutSender.visibility = View.VISIBLE
            }
            "TRANSFER" -> {
                btnSave.text = "Simpan Transfer"
                btnSave.setBackgroundColor(ContextCompat.getColor(this, R.color.doi_blue))
                layoutTitleWrapper.hint = "Catatan Transfer"
                layoutSourceWalletWrapper.hint = "Dari Dompet"
                layoutDestination.visibility = View.VISIBLE
                spCategory.setText("Transfer", false)
                spCategory.isEnabled = false
            }
        }
    }

    private fun uploadImageToAI(imageUriString: String, mode: String) {
        loadingOverlay.visibility = View.VISIBLE
        try {
            val file = photoFile ?: throw Exception("File tidak ditemukan")
            val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("image", file.name, requestFile)

            if (mode == "SCAN_STRUK") {
                ApiClient.instance.scanNota(body).enqueue(object : Callback<ScanNotaResponse> {
                    override fun onResponse(call: Call<ScanNotaResponse>, response: Response<ScanNotaResponse>) {
                        loadingOverlay.visibility = View.GONE
                        if (response.isSuccessful && response.body()?.success == true) {
                            val data = response.body()?.data
                            etTitle.setText(data?.merchant ?: "")
                            etAmount.setText(data?.total?.toString() ?: "0")
                            etDate.setText(data?.date ?: "")
                            itemList.clear()
                            data?.items?.forEach { itemList.add(it) }
                            itemAdapter.notifyDataSetChanged()
                        }
                    }
                    override fun onFailure(call: Call<ScanNotaResponse>, t: Throwable) { loadingOverlay.visibility = View.GONE }
                })
            }
            // ... (logika SCAN_TRANSFER sama seperti sebelumnya)
        } catch (e: Exception) { loadingOverlay.visibility = View.GONE }
    }

    private fun getFileFromUri(uri: Uri): File? {
        return try {
            val tempFile = File.createTempFile("temp_image", ".jpg", cacheDir)
            contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
            tempFile
        } catch (e: Exception) { null }
    }

    private fun loadWallets() {
        val userId = sessionManager.getUserId() ?: return
        ApiClient.instance.getWallets(userId).enqueue(object : Callback<WalletResponse> {
            override fun onResponse(call: Call<WalletResponse>, response: Response<WalletResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    walletList = response.body()?.data ?: emptyList()
                    val walletNames = walletList.map { "${it.walletName} (Rp ${it.balance})" }
                    val adapter = ArrayAdapter(this@InputTransaksiActivity, android.R.layout.simple_dropdown_item_1line, walletNames)
                    spSourceWallet.setAdapter(adapter)
                    spDestWallet.setAdapter(adapter)
                }
            }
            override fun onFailure(call: Call<WalletResponse>, t: Throwable) { }
        })
    }

    private fun setupListeners() {
        rgType.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbExpense -> updateFormVisibility("EXPENSE")
                R.id.rbIncome -> updateFormVisibility("INCOME")
                R.id.rbTransfer -> updateFormVisibility("TRANSFER")
            }
        }
        etDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                etDate.setText(String.format("%d-%02d-%02d", y, m + 1, d))
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }
        btnSave.setOnClickListener { saveTransaction() }
    }

    private fun calculateTotalFromItems() {
        var total = 0.0
        for (item in itemList) total += item.price
        if (total > 0) etAmount.setText(total.toString())
    }

    private fun displayImage(path: String) {
        try {
            if (path.startsWith("content://")) ivPreview.setImageURI(Uri.parse(path))
            else ivPreview.setImageBitmap(BitmapFactory.decodeFile(File(path).absolutePath))
        } catch (e: Exception) { e.printStackTrace() }
    }
}