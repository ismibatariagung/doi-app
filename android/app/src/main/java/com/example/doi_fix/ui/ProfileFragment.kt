package com.example.doi_fix.ui

import android.R.attr.name
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.doi_fix.LoginActivity
import com.example.doi_fix.R
import com.example.doi_fix.data.SessionManager

class ProfileFragment : Fragment() {

    private lateinit var sessionManager: SessionManager
    private lateinit var ivProfile: ImageView
    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        // Inflate layout berdasarkan XML yang Anda berikan
        val view = inflater.inflate(R.layout.fragment_profile, container, false)
        sessionManager = SessionManager(requireContext())

        // Inisialisasi View sesuai ID di XML Anda
        ivProfile = view.findViewById(R.id.ivProfileMain)
        tvName = view.findViewById(R.id.tvProfileName)
        tvEmail = view.findViewById(R.id.tvProfileEmail)

        // Setup Klik Listener
        setupListeners(view)

        return view
    }

    override fun onResume() {
        super.onResume()
        // Memastikan data selalu terbaru saat user kembali ke fragment ini
        updateUI()
    }

    private fun updateUI() {
        tvName.text = sessionManager.getFullName() ?: "Sobat DOI"
        tvEmail.text = sessionManager.getEmail() ?: "-"

        // Load foto profil dari server menggunakan Glide
        val imageName = sessionManager.getProfileImage()
        android.util.Log.d("CEK_SESI", "Nama: $name, Foto: $imageName")
        if (!imageName.isNullOrEmpty()) {
            val baseUrl = "https://begaldetector.com/api_doi/uploads/profile/"
            Glide.with(this)
                .load(baseUrl + imageName)
                .placeholder(R.drawable.ic_person)
                .error(R.drawable.ic_person)
                .circleCrop()
                .into(ivProfile)
        } else {
            ivProfile.setImageResource(R.drawable.ic_person)
        }
    }

    private fun setupListeners(view: View) {
        // Tombol Edit Profil
        view.findViewById<View>(R.id.btnEditProfil).setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }

        // Tombol Keluar (Button di XML Anda)
        view.findViewById<View>(R.id.btnKeluar).setOnClickListener {
            showLogoutDialog()
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Keluar")
            .setMessage("Apakah Anda yakin ingin keluar?")
            .setPositiveButton("Ya") { _, _ ->
                sessionManager.clearSession()
                val intent = Intent(requireContext(), LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            .setNegativeButton("Tidak", null)
            .show()
    }
}