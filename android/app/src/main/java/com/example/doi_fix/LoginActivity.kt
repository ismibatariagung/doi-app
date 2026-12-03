package com.example.doi_fix

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.example.doi_fix.data.SessionManager
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.LoginResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Inisialisasi SessionManager & Cek Sesi
        sessionManager = SessionManager(this)
        if (sessionManager.isLoggedIn()) {
            moveToMainActivity()
        }

        setContentView(R.layout.activity_login)

        // 2. Inisialisasi View
        val etEmail = findViewById<EditText>(R.id.etEmailLogin)
        val etPassword = findViewById<EditText>(R.id.etPasswordLogin)
        val btnLogin = findViewById<AppCompatButton>(R.id.btnLogin)
        val tvRegister = findViewById<TextView>(R.id.tvGoToRegister)

        // 3. Navigasi ke Register
        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        // 4. Aksi Tombol Login
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Email dan Password wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            executeLogin(email, password)
        }
    }

    private fun executeLogin(email: String, password: String) {
        ApiClient.instance.login(email, password).enqueue(object : Callback<LoginResponse> {
            override fun onResponse(call: Call<LoginResponse>, response: Response<LoginResponse>) {
                val body = response.body()

                if (response.isSuccessful && body?.success == true) {
                    val userData = body.data

                    if (userData != null) {
                        // Ambil data dengan aman (Handle null values)
                        val userIdSafe = userData.id ?: ""
                        val nameSafe = userData.fullName ?: "Pengguna"
                        val emailSafe = userData.email ?: ""
                        val profileImageSafe = userData.profileImage // Pastikan field ini ada di model UserData

                        if (userIdSafe.isEmpty()) {
                            Toast.makeText(applicationContext, "User ID tidak valid", Toast.LENGTH_LONG).show()
                            return
                        }

                        // --- SIMPAN KE SESSION ---
                        sessionManager.saveSession(
                            userId = userIdSafe,
                            fullName = nameSafe,
                            email = emailSafe,
                            profileImage = userData.profileImage // Kirimkan foto profil dari server
                        )

                        // Simpan foto profil secara terpisah
                        sessionManager.saveProfileImage(profileImageSafe)

                        Toast.makeText(applicationContext, "Selamat datang, $nameSafe!", Toast.LENGTH_SHORT).show()
                        moveToMainActivity()
                    }
                } else {
                    val errorMsg = body?.message ?: "Login Gagal"
                    Toast.makeText(applicationContext, errorMsg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                Toast.makeText(applicationContext, "Koneksi Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun moveToMainActivity() {
        val intent = Intent(this@LoginActivity, MainActivity::class.java)
        startActivity(intent)
        finish() // Hapus Activity Login dari backstack
    }
}