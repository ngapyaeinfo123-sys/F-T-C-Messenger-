
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import com.google.firebase.firestore.Query

class ChatActivity : Activity() {

    private lateinit var chatId: String
    private lateinit var messageList: LinearLayout
    private lateinit var messageInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        chatId = intent.getStringExtra("chatId") ?: ""

        if (chatId.isEmpty()) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 20, 16, 12)
            setBackgroundColor(Color.rgb(245, 247, 250))
        }

        val title = TextView(this).apply {
            text = "FTC MESSENGER"
            textSize = 22f
            setTextColor(Color.rgb(35, 120, 255))
            gravity = Gravity.CENTER
        }

        messageList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scroll = ScrollView(this)
        scroll.addView(messageList)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        messageInput = EditText(this).apply {
            hint = "Message..."
            setTextColor(Color.BLACK)
            setHintTextColor(Color.GRAY)
        }

        val send = Button(this).apply {
            text = "SEND"
        }

        bottom.addView(messageInput,
            LinearLayout.LayoutParams(0, -2, 1f))
        bottom.addView(send)

        root.addView(title)
        root.addView(scroll,
            LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(bottom)

        setContentView(root)

        send.setOnClickListener {
            val message = messageInput.text.toString().trim()

            if (message.isEmpty()) return@setOnClickListener

            send.isEnabled = false

            FirebaseManager.sendMessage(
                chatId,
                message,
                onSuccess = {
                    messageInput.text.clear()
                    send.isEnabled = true
                },
                onError = {
                    Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                    send.isEnabled = true
                }
            )
        }

        loadMessages()
    }

    private fun loadMessages() {
        FirebaseManager.db.collection("chats")
            .document(chatId)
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
                    val text = doc.getString("text") ?: ""

                    val item = TextView(this).apply {
                        this.text = text
                        textSize = 16f
                        setTextColor(Color.BLACK)
                        setPadding(14, 10, 14, 10)
                        setBackgroundColor(
                            if (sender == FirebaseManager.currentUid())
                                Color.rgb(210, 232, 255)
                            else Color.WHITE
                        )
                    }

                    messageList.addView(item)
                }
            }
    }
}
