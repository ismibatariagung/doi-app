package com.example.doi_fix

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.doi_fix.data.model.OnboardingItem
import com.example.doi_fix.ui.OnboardingAdapter

class OnboardingActivity : AppCompatActivity() {

    private lateinit var onboardingAdapter: OnboardingAdapter
    private lateinit var layoutIndicators: LinearLayout
    private lateinit var btnNext: AppCompatButton
    private lateinit var btnSkip: AppCompatButton
    private lateinit var viewPager: ViewPager2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        layoutIndicators = findViewById(R.id.layoutIndicators)
        btnNext = findViewById(R.id.btnNext)
        btnSkip = findViewById(R.id.btnSkip)
        viewPager = findViewById(R.id.viewPagerOnboarding)

        setupOnboardingItems()
        setupIndicators()
        setCurrentIndicator(0)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                setCurrentIndicator(position)

                // Ubah teks tombol Next jadi "Masuk" jika di halaman terakhir
                if (position == onboardingAdapter.itemCount - 1) {
                    btnNext.text = "Masuk"
                } else {
                    btnNext.text = "Next"
                }
            }
        })

        btnNext.setOnClickListener {
            if (viewPager.currentItem + 1 < onboardingAdapter.itemCount) {
                viewPager.currentItem += 1
            } else {
                navigateToLogin()
            }
        }

        btnSkip.setOnClickListener {
            navigateToLogin()
        }
    }

    private fun setupOnboardingItems() {
        val onboardingItems = listOf(
            OnboardingItem(
                R.drawable.onboarding_1, // Ganti dengan nama file gambar kamu
                "Catat Transaksi Lebih Cepat",
                "Cukup scan struk belanja atau bukti transaksi, data akan otomatis tercatat. Tidak perlu repot input manual."
            ),
            OnboardingItem(
                R.drawable.onboarding_2,
                "Semua Saldo dalam Satu Aplikasi",
                "Cek total saldo dari rekening bank, e-wallet, hingga cash dengan mudah. Semua terpantau dalam satu layar."
            ),
            OnboardingItem(
                R.drawable.onboarding_3,
                "Asisten Keuangan Siap Membantu",
                "Tanya saldo, lihat riwayat, atau minta tips mengatur uang. Chatbot pintar siap menemani kapan saja."
            )
        )
        onboardingAdapter = OnboardingAdapter(onboardingItems)
        viewPager.adapter = onboardingAdapter
    }

    private fun setupIndicators() {
        val indicators = arrayOfNulls<ImageView>(onboardingAdapter.itemCount)
        val layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
        layoutParams.setMargins(8, 0, 8, 0)

        for (i in indicators.indices) {
            indicators[i] = ImageView(applicationContext)
            indicators[i]?.let {
                it.setImageDrawable(ContextCompat.getDrawable(
                    applicationContext,
                    R.drawable.indicator_inactive // Kamu harus buat drawable ini
                ))
                it.layoutParams = layoutParams
                layoutIndicators.addView(it)
            }
        }
    }

    private fun setCurrentIndicator(index: Int) {
        val childCount = layoutIndicators.childCount
        for (i in 0 until childCount) {
            val imageView = layoutIndicators.getChildAt(i) as ImageView
            if (i == index) {
                imageView.setImageDrawable(
                    ContextCompat.getDrawable(applicationContext, R.drawable.indicator_active)
                )
            } else {
                imageView.setImageDrawable(
                    ContextCompat.getDrawable(applicationContext, R.drawable.indicator_inactive)
                )
            }
        }
    }

    private fun navigateToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}