package com.example.doi_fix

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.SimpleResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // 1. Inisialisasi View
        // Pastikan ID di XML sudah sesuai: etFullName, etEmailRegister, etPasswordRegister
        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etEmailRegister)
        val etPassword = findViewById<EditText>(R.id.etPasswordRegister)
        val etConfirmPass = findViewById<EditText>(R.id.etConfirmPasswordRegister)
        val btnRegister = findViewById<AppCompatButton>(R.id.btnRegister)
        val tvLogin = findViewById<TextView>(R.id.tvGoToLogin)

        // 2. Aksi Tombol Login (Pindah ke halaman Login)
        tvLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }

        // 3. Aksi Tombol Daftar
        btnRegister.setOnClickListener {
            // Ambil text dan hapus spasi berlebih dengan trim()
            val fullName = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val confirmPass = etConfirmPass.text.toString().trim()

            // VALIDASI INPUT
            if (fullName.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Semua kolom wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPass) {
                Toast.makeText(this, "Konfirmasi password tidak cocok!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // PANGGIL API REGISTER
            // Mengirim fullName, email, dan password ke server
            ApiClient.instance.register(fullName, email, password).enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(applicationContext, "Registrasi Berhasil! Silakan Login", Toast.LENGTH_LONG).show()

                        // Pindah ke Login Activity setelah sukses
                        val intent = Intent(this@RegisterActivity, LoginActivity::class.java)
                        startActivity(intent)
                        finish()
                    } else {
                        // Tampilkan pesan error dari PHP (misal: Email sudah terdaftar)
                        val msg = response.body()?.message ?: "Gagal Mendaftar"
                        Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                    Toast.makeText(applicationContext, "Koneksi Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}