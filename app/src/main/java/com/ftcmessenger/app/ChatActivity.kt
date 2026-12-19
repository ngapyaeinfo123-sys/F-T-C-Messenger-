package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import com.google.firebase.firestore.Query

class ChatActivity : Activity() {
    private lateinit var chatId: String
    private lateinit var chatTitle: String
    private lateinit var messageList: LinearLayout
    private lateinit var messageInput: EditText
    private lateinit var scroll: ScrollView
    private lateinit var sendButton: Button

    private val blue = Color.rgb(35, 120, 255)
    private val dark = Color.rgb(0, 0, 0)
    private val bubbleDark = Color.rgb(42, 42, 42)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        chatId = intent.getStringExtra("chatId") ?: ""
        chatTitle = intent.getStringExtra("chatTitle") ?: "FTC MESSENGER"
        if (chatId.isEmpty()) { finish(); return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(dark)
            setPadding(10, 8, 10, 8)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 8, 4, 12)
        }
        val back = TextView(this).apply {
            text = "‹"
            textSize = 36f
            setTextColor(blue)
            setPadding(8, 0, 16, 0)
            setOnClickListener { finish() }
        }
        header.addView(back)
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(TextView(this).apply {
            text = chatTitle
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        titleBox.addView(TextView(this).apply {
            text = "FTC Messenger"
            textSize = 12f
            setTextColor(Color.LTGRAY)
        })
        header.addView(titleBox, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(TextView(this).apply {
            text = "⋮"; textSize = 28f; setTextColor(Color.WHITE)
            setPadding(12, 0, 8, 0)
        })
        root.addView(header)

        messageList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 8, 4, 8)
        }
        scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(messageList)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 4)
        }
        messageInput = EditText(this).apply {
            hint = "Message..."
            textSize = 16f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setSingleLine(true)
            setPadding(16, 10, 16, 10)
            background = bubble(bubbleDark, 26f)
        }
        sendButton = Button(this).apply {
            text = "➤"
            textSize = 20f
            setTextColor(Color.WHITE)
            background = bubble(blue, 28f)
        }
        bottom.addView(messageInput, LinearLayout.LayoutParams(0, -2, 1f))
        bottom.addView(sendButton, LinearLayout.LayoutParams(54, 50).apply {
            setMargins(8, 0, 0, 0)
        })
        root.addView(bottom)
        setContentView(root)

        sendButton.setOnClickListener { sendMessage() }
        loadMessages()
    }

    private fun sendMessage() {
        val message = messageInput.text.toString().trim()
        if (message.isEmpty()) return
        sendButton.isEnabled = false
        FirebaseManager.sendMessage(chatId, message,
            onSuccess = {
                messageInput.text.clear()
                sendButton.isEnabled = true
            },
            onError = {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                sendButton.isEnabled = true
            }
        )
    }

    private fun loadMessages() {
        FirebaseManager.db.collection("chats").document(chatId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, error.message, Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                messageList.removeAllViews()
                snapshot?.documents?.forEach { doc ->
                    val sender = doc.getString("senderId") ?: ""
                    val message = doc.getString("text") ?: ""
                    val mine = sender == FirebaseManager.currentUid()
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = if (mine) Gravity.END else Gravity.START
                        setPadding(4, 4, 4, 4)
                    }
                    val item = TextView(this).apply {
                        text = message
                        textSize = 16f
                        setTextColor(Color.WHITE)
                        setPadding(14, 10, 14, 10)
                        background = bubble(if (mine) blue else bubbleDark, 20f)
                    }
                    row.addView(item, LinearLayout.LayoutParams(
                        (resources.displayMetrics.widthPixels * 0.72).toInt(), -2
                    ))
                    messageList.addView(row)
                }
                scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
            }
    }

    private fun bubble(color: Int, radius: Float) =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }
}
