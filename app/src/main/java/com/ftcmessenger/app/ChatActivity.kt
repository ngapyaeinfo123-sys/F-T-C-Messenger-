
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import android.graphics.drawable.GradientDrawable
import com.google.firebase.firestore.Query

class ChatActivity : Activity() {

    private lateinit var chatId: String
    private lateinit var chatTitle: String
    private lateinit var messageList: LinearLayout
    private lateinit var messageInput: EditText
    private lateinit var scroll: ScrollView
    private lateinit var sendButton: Button

    private val blue = Color.rgb(35, 120, 255)
    private val bg = Color.rgb(245, 247, 250)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        chatId = intent.getStringExtra("chatId") ?: ""
        chatTitle = intent.getStringExtra("chatTitle") ?: "FTC MESSENGER"

        if (chatId.isEmpty()) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
            setBackgroundColor(bg)
        }

        val header = TextView(this).apply {
            text = chatTitle
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(blue)
            gravity = Gravity.CENTER
            setPadding(8, 14, 8, 18)
        }

        messageList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 8, 4, 8)
        }

        scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(messageList)
        }

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 10, 0, 0)
        }

        messageInput = EditText(this).apply {
            hint = "Message..."
            textSize = 16f
            setTextColor(Color.BLACK)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
            setPadding(16, 10, 16, 10)
            background = bubble(Color.WHITE, 24f)
        }

        sendButton = Button(this).apply {
            text = "SEND"
            setTextColor(Color.WHITE)
            background = bubble(blue, 24f)
        }

        bottom.addView(
            messageInput,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        bottom.addView(
            sendButton,
            LinearLayout.LayoutParams(-2, -2)
        )

        root.addView(header)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        root.addView(bottom)

        setContentView(root)

        sendButton.setOnClickListener {
            sendMessage()
        }

        loadMessages()
    }

    private fun sendMessage() {
        val message = messageInput.text.toString().trim()

        if (message.isEmpty()) return

        sendButton.isEnabled = false

        FirebaseManager.sendMessage(
            chatId,
            message,
            onSuccess = {
                messageInput.text.clear()
                sendButton.isEnabled = true
            },
            onError = {
                Toast.makeText(
                    this,
                    it,
                    Toast.LENGTH_LONG
                ).show()

                sendButton.isEnabled = true
            }
        )
    }

    private fun loadMessages() {
        FirebaseManager.db.collection("chats")
            .document(chatId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    Toast.makeText(
                        this,
                        error.message,
                        Toast.LENGTH_LONG
                    ).show()
                    return@addSnapshotListener
                }

                messageList.removeAllViews()

                snapshot?.documents?.forEach { doc ->

                    val sender = doc.getString("senderId") ?: ""
                    val message = doc.getString("text") ?: ""

                    val mine = sender == FirebaseManager.currentUid()

                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = if (mine)
                            Gravity.END
                        else Gravity.START

                        setPadding(4, 5, 4, 5)
                    }

                    val item = TextView(this).apply {
                        text = message
                        textSize = 16f
                        setTextColor(Color.BLACK)
                        setPadding(14, 10, 14, 10)

                        background = bubble(
                            if (mine)
                                Color.rgb(210, 232, 255)
                            else Color.WHITE,
                            18f
                        )
                    }

                    row.addView(
                        item,
                        LinearLayout.LayoutParams(
                            -2,
                            -2
                        ).apply {
                            width = (resources.displayMetrics.widthPixels * 0.72).toInt()
                        }
                    )

                    messageList.addView(row)
                }

                scroll.post {
                    scroll.fullScroll(ScrollView.FOCUS_DOWN)
                }
            }
    }

    private fun bubble(
        color: Int,
        radius: Float
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }
    }
}
