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
import com.example.doi_fix.data.model.ScanTransferResponse
import com.example.doi_fix.data.model.ScannedNotaData
import com.example.doi_fix.data.model.ScannedTransferData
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

    // Hasil scan transfer yang dompetnya belum bisa dipilih karena daftar dompet belum termuat
    private var pendingTransferScan: ScannedTransferData? = null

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

        val selectedWallet = walletList.find { walletLabel(it) == sourceWalletName }
        if (selectedWallet == null) {
            Toast.makeText(this, "Dompet tidak valid", Toast.LENGTH_SHORT).show()
            return
        }

        // Khusus transfer antar dompet: dompet tujuan wajib dan harus berbeda
        var destWallet: Wallet? = null
        if (transactionType == "TRANSFER") {
            destWallet = walletList.find { walletLabel(it) == spDestWallet.text.toString() }
            if (destWallet == null) {
                Toast.makeText(this, "Pilih dompet tujuan transfer", Toast.LENGTH_SHORT).show()
                return
            }
            if (destWallet.id == selectedWallet.id) {
                Toast.makeText(this, "Dompet asal dan tujuan tidak boleh sama", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // Siapkan Catatan (Notes)
        val notes = when {
            transactionType == "INCOME" && sender.isNotEmpty() -> "Dari: $sender. $title"
            transactionType == "TRANSFER" && destWallet != null -> "Ke: ${destWallet.walletName}. $title"
            else -> title
        }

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
        val destWalletReq = destWallet?.id?.toRequestBody("text/plain".toMediaTypeOrNull())

        // 2. Siapkan Part Gambar (Bisa NULL jika input manual)
        var imagePart: MultipartBody.Part? = null
        photoFile?.let {
            val requestFile = it.asRequestBody("image/*".toMediaTypeOrNull())
            imagePart = MultipartBody.Part.createFormData("image", it.name, requestFile)
        }

        // 3. Panggil API Multipart
        ApiClient.instance.addTransactionWithImage(
            userIdReq, walletIdReq, amountReq, typeReq,
            categoryReq, merchantReq, notesReq, dateReq, imagePart, destWalletReq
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
                        val result = response.body()
                        if (response.isSuccessful && result?.success == true && result.data != null) {
                            fillFormFromNotaScan(result.data)
                        } else {
                            val msg = result?.message ?: "Gagal membaca struk"
                            Toast.makeText(applicationContext, "$msg. Silakan isi manual.", Toast.LENGTH_LONG).show()
                        }
                    }
                    override fun onFailure(call: Call<ScanNotaResponse>, t: Throwable) {
                        loadingOverlay.visibility = View.GONE
                        Toast.makeText(applicationContext, "Koneksi Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            } else if (mode == "SCAN_TRANSFER") {
                val userId = sessionManager.getUserId() ?: ""
                val userIdReq = userId.toRequestBody("text/plain".toMediaTypeOrNull())

                ApiClient.instance.scanTransfer(body, userIdReq).enqueue(object : Callback<ScanTransferResponse> {
                    override fun onResponse(call: Call<ScanTransferResponse>, response: Response<ScanTransferResponse>) {
                        loadingOverlay.visibility = View.GONE
                        val result = response.body()
                        if (response.isSuccessful && result?.success == true && result.data != null) {
                            fillFormFromTransferScan(result.data)
                        } else {
                            val msg = result?.message ?: "Gagal membaca bukti transfer"
                            Toast.makeText(applicationContext, "$msg. Silakan isi manual.", Toast.LENGTH_LONG).show()
                        }
                    }

                    override fun onFailure(call: Call<ScanTransferResponse>, t: Throwable) {
                        loadingOverlay.visibility = View.GONE
                        Toast.makeText(applicationContext, "Koneksi Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            } else {
                loadingOverlay.visibility = View.GONE
            }
        } catch (e: Exception) {
            loadingOverlay.visibility = View.GONE
            Toast.makeText(this, "Gambar tidak bisa dibaca: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // --- SCAN STRUK: isi form dari hasil AI ---
    private fun fillFormFromNotaScan(data: ScannedNotaData) {
        data.merchant?.trim()?.takeIf { it.isNotEmpty() }?.let { etTitle.setText(it) }
        data.date?.trim()?.takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }?.let { etDate.setText(it) }
        mapNotaCategory(data.category)?.let { spCategory.setText(it, false) }

        // Item tanpa nama dilewati agar daftar tetap rapi
        itemList.clear()
        data.items?.filter { !it.name.isNullOrBlank() }?.forEach { itemList.add(it) }
        itemAdapter.notifyDataSetChanged()

        // Total dari struk diutamakan; jika tidak terbaca, hitung dari daftar item
        val total = data.total?.takeIf { it > 0 }
        if (total != null) etAmount.setText(formatAmount(total)) else calculateTotalFromItems()

        if (data.merchant.isNullOrBlank() && total == null && itemList.isEmpty()) {
            Toast.makeText(this, "Struk kurang jelas, silakan lengkapi manual", Toast.LENGTH_LONG).show()
        }
    }

    /** Samakan kategori saran AI dengan pilihan kategori di aplikasi. */
    private fun mapNotaCategory(raw: String?): String? {
        val c = raw?.lowercase(Locale.ROOT)?.trim().orEmpty()
        if (c.isEmpty()) return null
        return when {
            listOf("makan", "minum", "food", "resto", "kuliner").any { it in c } -> "Makan & Minum"
            listOf("transport", "bensin", "bbm", "parkir", "tol").any { it in c } -> "Transportasi"
            listOf("tagihan", "listrik", "pulsa", "internet", "air").any { it in c } -> "Tagihan"
            listOf("hiburan", "film", "bioskop", "game").any { it in c } -> "Hiburan"
            listOf("belanja", "groceries", "supermarket", "minimarket").any { it in c } -> "Belanja"
            else -> "Lain-lain"
        }
    }

    // --- SCAN TRANSFER: isi form dari hasil AI ---
    private fun fillFormFromTransferScan(data: ScannedTransferData) {
        // 1. Jenis transaksi (ditentukan backend dari pencocokan nama user)
        when (data.typeSuggestion?.uppercase(Locale.ROOT)) {
            "INCOME" -> setTransactionType("INCOME")
            "EXPENSE" -> setTransactionType("EXPENSE")
            "TRANSFER" -> setTransactionType("TRANSFER")
            else -> Toast.makeText(
                this,
                "Jenis transaksi tidak terdeteksi, silakan pilih manual",
                Toast.LENGTH_LONG
            ).show()
        }

        // 2. Nominal & tanggal
        data.amount?.takeIf { it > 0 }?.let { etAmount.setText(formatAmount(it)) }
        data.date?.trim()?.takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }?.let { etDate.setText(it) }

        // 3. Keterangan
        val sender = data.senderName?.trim().orEmpty()
        val receiver = data.receiverName?.trim().orEmpty()
        when (transactionType) {
            "INCOME" -> {
                etSender.setText(sender)
                etTitle.setText(if (sender.isNotEmpty()) "Transfer dari $sender" else "Transfer masuk")
            }
            "EXPENSE" -> {
                etTitle.setText(if (receiver.isNotEmpty()) "Transfer ke $receiver" else "Transfer keluar")
                if (spCategory.text.isNullOrBlank()) spCategory.setText("Lain-lain", false)
            }
            "TRANSFER" -> {
                val from = data.senderBank?.trim().orEmpty()
                val to = data.receiverBank?.trim().orEmpty()
                etTitle.setText(if (from.isNotEmpty() && to.isNotEmpty()) "Pindah dana $from ke $to" else "Pindah dana")
            }
        }

        // 4. Pilih dompet otomatis (tunggu daftar dompet jika belum termuat)
        pendingTransferScan = data
        if (walletList.isNotEmpty()) applyTransferWallets()
    }

    private fun applyTransferWallets() {
        val data = pendingTransferScan ?: return
        pendingTransferScan = null

        val senderWallet = findWalletByBank(data.senderBank)
        val receiverWallet = findWalletByBank(data.receiverBank)

        when (transactionType) {
            // Uang masuk: dompet yang dipilih adalah bank penerima
            "INCOME" -> receiverWallet?.let { spSourceWallet.setText(walletLabel(it), false) }
            // Uang keluar: dompet yang dipilih adalah bank pengirim
            "EXPENSE" -> senderWallet?.let { spSourceWallet.setText(walletLabel(it), false) }
            else -> {
                senderWallet?.let { spSourceWallet.setText(walletLabel(it), false) }
                if (receiverWallet != null && receiverWallet.id != senderWallet?.id) {
                    spDestWallet.setText(walletLabel(receiverWallet), false)
                }
            }
        }
    }

    private fun setTransactionType(type: String) {
        when (type) {
            "EXPENSE" -> rgType.check(R.id.rbExpense)
            "INCOME" -> rgType.check(R.id.rbIncome)
            "TRANSFER" -> rgType.check(R.id.rbTransfer)
        }
        updateFormVisibility(type)
    }

    private fun walletLabel(wallet: Wallet) = "${wallet.walletName} (Rp ${wallet.balance})"

    /** Cocokkan nama bank hasil AI (mis. "Bank Central Asia", "BRI", "GoPay") dengan dompet user. */
    private fun findWalletByBank(bank: String?): Wallet? {
        val bankWords = bankKeywords(bank ?: return null)
        if (bankWords.isEmpty()) return null
        return walletList.firstOrNull { wallet ->
            bankKeywords(wallet.walletName).any { it in bankWords }
        }
    }

    private fun bankKeywords(raw: String): Set<String> {
        var s = raw.uppercase(Locale.ROOT)
        val aliases = mapOf(
            "BANK CENTRAL ASIA" to "BCA",
            "BANK RAKYAT INDONESIA" to "BRI",
            "BANK NEGARA INDONESIA" to "BNI",
            "BANK TABUNGAN NEGARA" to "BTN",
            "GO-PAY" to "GOPAY",
            "GO PAY" to "GOPAY",
            "SHOPEE PAY" to "SHOPEEPAY",
            "LINK AJA" to "LINKAJA"
        )
        aliases.forEach { (full, short) -> s = s.replace(full, short) }
        val ignored = setOf("BANK", "PT", "TBK", "PERSERO", "DOMPET", "INDONESIA", "")
        return s.split(Regex("[^A-Z0-9]+")).filter { it !in ignored }.toSet()
    }

    private fun formatAmount(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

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
                    val walletNames = walletList.map { walletLabel(it) }
                    val adapter = ArrayAdapter(this@InputTransaksiActivity, android.R.layout.simple_dropdown_item_1line, walletNames)
                    spSourceWallet.setAdapter(adapter)
                    spDestWallet.setAdapter(adapter)

                    // Hasil scan transfer datang lebih dulu? Pilih dompetnya sekarang
                    applyTransferWallets()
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
        if (total > 0) etAmount.setText(formatAmount(total))
    }

    private fun displayImage(path: String) {
        try {
            if (path.startsWith("content://")) ivPreview.setImageURI(Uri.parse(path))
            else ivPreview.setImageBitmap(BitmapFactory.decodeFile(File(path).absolutePath))
        } catch (e: Exception) { e.printStackTrace() }
    }
}