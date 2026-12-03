package com.example.doi_fix

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doi_fix.data.SessionManager
import com.example.doi_fix.data.api.ApiClient
import com.example.doi_fix.data.model.ChatMessage
import com.example.doi_fix.data.model.ChatResponse
import com.example.doi_fix.ui.ChatAdapter
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ChatActivity : AppCompatActivity() {

    private lateinit var rvChat: RecyclerView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var progressBar: ProgressBar

    private lateinit var chatAdapter: ChatAdapter
    private val messageList = ArrayList<ChatMessage>()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat) // Pastikan layout XML ada
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        sessionManager = SessionManager(this)

        initViews()
        setupRecyclerView()


        // Pesan pembuka
        addBotMessage("Halo! Aku Doi. Ada yang bisa dibantu soal keuanganmu hari ini?")
    }

    private fun initViews() {
        rvChat = findViewById(R.id.rvChat)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        progressBar = findViewById(R.id.progressBarChat)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        btnSend.setOnClickListener {
            val msg = etMessage.text.toString().trim()
            if (msg.isNotEmpty()) {
                sendMessage(msg)
            }
        }
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(messageList)
        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true
        rvChat.layoutManager = layoutManager
        rvChat.adapter = chatAdapter

        // Biarkan di sini saja
        rvChat.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
            if (bottom < oldBottom) {
                rvChat.postDelayed({
                    if (chatAdapter.itemCount > 0) {
                        rvChat.smoothScrollToPosition(chatAdapter.itemCount - 1)
                    }
                }, 100)
            }
        }
    }

    private fun sendMessage(message: String) {
        // Tampilkan pesan user
        val userMsg = ChatMessage(message, true)
        chatAdapter.addMessage(userMsg)
        scrollToBottom()
        etMessage.text.clear()

        // Kirim ke API
        progressBar.visibility = View.VISIBLE
        val userId = sessionManager.getUserId() ?: "0"

        ApiClient.instance.chatConsultant(userId, message).enqueue(object : Callback<ChatResponse> {
            override fun onResponse(call: Call<ChatResponse>, response: Response<ChatResponse>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val reply = response.body()?.reply ?: "Doi tidak menjawab."
                    addBotMessage(reply)
                } else {
                    val error = response.body()?.reply ?: response.body()?.message ?: "Server Error"
                    addBotMessage("Gagal: $error")
                }
            }

            override fun onFailure(call: Call<ChatResponse>, t: Throwable) {
                progressBar.visibility = View.GONE
                addBotMessage("Koneksi bermasalah: ${t.message}")
            }
        })
    }

    private fun addBotMessage(message: String) {
        val botMsg = ChatMessage(message, false)
        chatAdapter.addMessage(botMsg)
        scrollToBottom()
    }

    private fun scrollToBottom() {
        if (chatAdapter.itemCount > 0) {
            rvChat.smoothScrollToPosition(chatAdapter.itemCount - 1)
        }
    }
}