package com.example.doi_fix

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val videoView = findViewById<VideoView>(R.id.videoView)

        // Mengambil video dari folder raw
        val videoPath = "android.resource://" + packageName + "/" + R.raw.splash_video
        val uri = Uri.parse(videoPath)

        videoView.setVideoURI(uri)

        // Saat video selesai, pindah ke Onboarding
        videoView.setOnCompletionListener {
            val intent = Intent(this, OnboardingActivity::class.java)
            startActivity(intent)
            finish() // Agar user tidak bisa kembali ke splash screen
        }

        videoView.start()
    }
}