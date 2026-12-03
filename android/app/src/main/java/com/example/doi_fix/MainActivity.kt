package com.example.doi_fix

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.doi_fix.ui.GrafikFragment
import com.example.doi_fix.ui.HomeFragment
import com.example.doi_fix.ui.ProfileFragment
import com.example.doi_fix.ui.RiwayatFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    // --- VIEW VARIABLES ---
    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var fabScanCenter: FloatingActionButton
    private lateinit var fabAddManual: FloatingActionButton
    private lateinit var layoutPemasukan: LinearLayout
    private lateinit var layoutPengeluaran: LinearLayout
    private lateinit var fabMiniPemasukan: FloatingActionButton
    private lateinit var fabMiniPengeluaran: FloatingActionButton

    // --- LOGIC VARIABLES ---
    private var isSideMenuOpen = false
    private var currentPhotoPath: String? = null
    private var photoUri: Uri? = null

    // [BARU] Menyimpan mode scan sementara (Struk / Transfer)
    private var tempScanMode: String = "SCAN_STRUK"

    // --- LAUNCHERS ---

    // 1. Launcher Izin Kamera
    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            openCamera()
        } else {
            Toast.makeText(this, "Izin kamera wajib diberikan", Toast.LENGTH_SHORT).show()
        }
    }

    // 2. Launcher Ambil Foto (KAMERA)
    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && currentPhotoPath != null) {
            // Cek tempScanMode: Kalau tadi klik Transfer, set tipe TRANSFER. Kalau Struk, set EXPENSE.
            val defaultTxType = if (tempScanMode == "SCAN_TRANSFER") "TRANSFER" else "EXPENSE"
            goToInputPage(tempScanMode, currentPhotoPath!!, defaultTxType)
        } else {
            Toast.makeText(this, "Batal mengambil foto", Toast.LENGTH_SHORT).show()
        }
    }

    // 3. Launcher Galeri (GALERI)
    private val pickGalleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            // Cek tempScanMode: Kalau tadi klik Transfer, set tipe TRANSFER. Kalau Struk, set EXPENSE.
            val defaultTxType = if (tempScanMode == "SCAN_TRANSFER") "TRANSFER" else "EXPENSE"
            goToInputPage(tempScanMode, uri.toString(), defaultTxType)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_coordinator)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        initViews()
        setupNavigation()
        setupClickListeners()
    }

    private fun initViews() {
        bottomNavigationView = findViewById(R.id.bottom_nav_view)
        fabScanCenter = findViewById(R.id.fab_scan_center)

        fabAddManual = findViewById(R.id.fab_add_manual)
        layoutPemasukan = findViewById(R.id.layoutFabPemasukan)
        layoutPengeluaran = findViewById(R.id.layoutFabPengeluaran)
        fabMiniPemasukan = findViewById(R.id.fab_mini_pemasukan)
        fabMiniPengeluaran = findViewById(R.id.fab_mini_pengeluaran)

        fabScanCenter.bringToFront()
        bottomNavigationView.menu.getItem(2).isEnabled = false

        if (supportFragmentManager.findFragmentById(R.id.fragment_container) == null) {
            loadFragment(HomeFragment())
        }
    }

    private fun setupNavigation() {
        bottomNavigationView.setOnItemSelectedListener { item ->
            if (isSideMenuOpen) toggleSideMenu()
            when (item.itemId) {
                R.id.nav_home -> { loadFragment(HomeFragment()); true }
                R.id.nav_grafik -> { loadFragment(GrafikFragment()); true }
                R.id.nav_riwayat -> { loadFragment(RiwayatFragment()); true }
                R.id.nav_profile -> { loadFragment(ProfileFragment()); true }
                else -> false
            }
        }
    }

    private fun setupClickListeners() {
        fabScanCenter.setOnClickListener {
            if (isSideMenuOpen) toggleSideMenu()
            showScanOptions()
        }

        fabAddManual.setOnClickListener { toggleSideMenu() }

        fabMiniPemasukan.setOnClickListener {
            toggleSideMenu()
            goToInputPage("MANUAL", null, "INCOME")
        }

        fabMiniPengeluaran.setOnClickListener {
            toggleSideMenu()
            goToInputPage("MANUAL", null, "EXPENSE")
        }
    }

    // --- MENU BOTTOM SHEET ---
    private fun showScanOptions() {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_scan, null)
        dialog.setContentView(view)

        // KLIK MENU 1: SCAN STRUK
        view.findViewById<View>(R.id.btnScanStruk)?.setOnClickListener {
            dialog.dismiss()
            tempScanMode = "SCAN_STRUK" // Simpan mode
            showImageSourceDialog("Scan Struk Belanja") // Tanya: Kamera/Galeri?
        }

        // KLIK MENU 2: SCAN TRANSFER
        view.findViewById<View>(R.id.btnScanTransfer)?.setOnClickListener {
            dialog.dismiss()
            tempScanMode = "SCAN_TRANSFER" // Simpan mode
            showImageSourceDialog("Scan Bukti Transfer") // Tanya: Kamera/Galeri?
        }

        dialog.show()
    }

    // --- [BARU] DIALOG PILIHAN SUMBER GAMBAR ---
    private fun showImageSourceDialog(title: String) {
        val options = arrayOf("Ambil Foto (Kamera)", "Pilih dari Galeri")

        val builder = AlertDialog.Builder(this)
        builder.setTitle(title)
        builder.setItems(options) { _, which ->
            when (which) {
                0 -> checkCameraPermissionAndOpen() // Opsi 0: Kamera
                1 -> openGallery()                  // Opsi 1: Galeri
            }
        }
        builder.show()
    }

    // --- LOGIKA IZIN KAMERA ---
    private fun checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openCamera() {
        val photoFile: File? = try {
            createImageFile()
        } catch (ex: Exception) {
            Toast.makeText(this, "Gagal membuat file foto", Toast.LENGTH_SHORT).show()
            null
        }

        photoFile?.also {
            val photoURI: Uri = FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.provider",
                it
            )
            photoUri = photoURI
            takePictureLauncher.launch(photoURI)
        }
    }

    private fun openGallery() {
        pickGalleryLauncher.launch("image/*")
    }

    private fun createImageFile(): File {
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "JPEG_${timeStamp}_",
            ".jpg",
            storageDir
        ).apply {
            currentPhotoPath = absolutePath
        }
    }

    private fun goToInputPage(mode: String, imageSource: String?, txType: String) {
        val intent = Intent(this, InputTransaksiActivity::class.java)
        intent.putExtra("MODE", mode)
        intent.putExtra("IMAGE_URI", imageSource)
        intent.putExtra("TX_TYPE", txType)
        startActivity(intent)
    }

    private fun toggleSideMenu() {
        setVisibility(isSideMenuOpen)
        isSideMenuOpen = !isSideMenuOpen
    }

    private fun setVisibility(clicked: Boolean) {
        if (!clicked) {
            layoutPemasukan.visibility = View.VISIBLE
            layoutPengeluaran.visibility = View.VISIBLE
            fabAddManual.rotation = 45f
        } else {
            layoutPemasukan.visibility = View.GONE
            layoutPengeluaran.visibility = View.GONE
            fabAddManual.rotation = 0f
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}