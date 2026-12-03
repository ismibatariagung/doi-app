package com.example.doi_fix.ui

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.doi_fix.R
import com.example.doi_fix.data.SessionManager
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.SimpleResponse
import com.google.android.material.textfield.TextInputEditText
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File

class EditProfileActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var ivProfile: ImageView
    private lateinit var loadingOverlay: FrameLayout

    private var selectedImageFile: File? = null

    // Launcher untuk pilih gambar dari galeri
    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val file = getFileFromUri(it)
            if (file != null) {
                selectedImageFile = file
                Glide.with(this).load(it).into(ivProfile) // Preview gambar lokal
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        sessionManager = SessionManager(this)
        initViews()
        loadData()
    }

    private fun initViews() {
        etFullName = findViewById(R.id.etEditFullName)
        etEmail = findViewById(R.id.etEditEmail)
        ivProfile = findViewById(R.id.ivEditProfile)
        loadingOverlay = findViewById(R.id.loadingOverlay)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        // Klik foto untuk ganti gambar
        ivProfile.setOnClickListener { getContent.launch("image/*") }

        findViewById<View>(R.id.btnSaveProfile).setOnClickListener { saveChanges() }
    }

    private fun loadData() {
        etFullName.setText(sessionManager.getFullName())
        etEmail.setText(sessionManager.getEmail())

        // Load foto profil saat ini jika ada
        val currentImage = sessionManager.getProfileImage()
        if (!currentImage.isNullOrEmpty()) {
            val baseUrl = "https://yourdomain.com/api_doi/uploads/profile/"
            Glide.with(this).load(baseUrl + currentImage).placeholder(R.drawable.ic_person).into(ivProfile)
        }
    }

    private fun saveChanges() {
        val name = etFullName.text.toString().trim()
        val userId = sessionManager.getUserId() ?: return

        if (name.isEmpty()) return

        loadingOverlay.visibility = View.VISIBLE

        // Konversi data ke RequestBody untuk Multipart
        val userIdReq = userId.toRequestBody("text/plain".toMediaTypeOrNull())
        val nameReq = name.toRequestBody("text/plain".toMediaTypeOrNull())

        var imagePart: MultipartBody.Part? = null
        selectedImageFile?.let {
            val requestFile = it.asRequestBody("image/*".toMediaTypeOrNull())
            imagePart = MultipartBody.Part.createFormData("image", it.name, requestFile)
        }

        // Panggil API Update Profile
        ApiClient.instance.updateProfile(userIdReq, nameReq, imagePart).enqueue(object : Callback<SimpleResponse> {
            override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                loadingOverlay.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val body = response.body()

                    // Simpan Nama dan Foto Baru ke Session
                    sessionManager.saveFullName(name)
                    body?.new_image?.let { sessionManager.saveProfileImage(it) }

                    Toast.makeText(this@EditProfileActivity, "Profil Berhasil Diperbarui", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }

            override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                loadingOverlay.visibility = View.GONE
                Toast.makeText(this@EditProfileActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // Fungsi pembantu ambil file dari URI
    private fun getFileFromUri(uri: Uri): File? {
        return try {
            val tempFile = File.createTempFile("profile_temp", ".jpg", cacheDir)
            contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
            tempFile
        } catch (e: Exception) { null }
    }
}