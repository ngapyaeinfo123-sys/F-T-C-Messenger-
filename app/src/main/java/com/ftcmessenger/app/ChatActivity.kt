package com.ftcmessenger.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query

class ChatActivity : Activity() {
    private lateinit var chatId: String
    private lateinit var chatTitle: String
    private lateinit var messageList: LinearLayout
    private lateinit var messageInput: EditText
    private lateinit var scroll: ScrollView
    private lateinit var sendButton: Button
    private lateinit var replyPreview: TextView
    private var replyId: String? = null
    private var replyBody: String? = null
    private val blue = Color.rgb(35, 120, 255)
    private val dark = Color.BLACK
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
        header.addView(TextView(this).apply {
            text = "‹"; textSize = 36f; setTextColor(blue)
            setPadding(8, 0, 16, 0); setOnClickListener { finish() }
        })
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(TextView(this).apply {
            text = chatTitle; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        titleBox.addView(TextView(this).apply {
            text = "FTC Messenger"; textSize = 12f; setTextColor(Color.LTGRAY)
        })
        header.addView(titleBox, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(header)

        messageList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 8, 4, 8)
        }
        scroll = ScrollView(this).apply { isFillViewport = true; addView(messageList) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        replyPreview = TextView(this).apply {
            setTextColor(Color.LTGRAY); textSize = 13f
            setPadding(12, 6, 12, 6); visibility = android.view.View.GONE
            setOnClickListener { clearReply() }
        }
        root.addView(replyPreview)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 4)
        }
        messageInput = EditText(this).apply {
            hint = "Message..."; textSize = 16f
            setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            setSingleLine(true); setPadding(16, 10, 16, 10)
            background = bubble(bubbleDark, 26f)
        }
        sendButton = Button(this).apply {
            text = "➤"; textSize = 20f; setTextColor(Color.WHITE)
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

    private fun clearReply() {
        replyId = null; replyBody = null
        replyPreview.visibility = android.view.View.GONE
    }

    private fun sendMessage() {
        val message = messageInput.text.toString().trim()
        if (message.isEmpty()) return
        sendButton.isEnabled = false
        FirebaseManager.sendMessage(chatId, message, replyId, replyBody,
            onSuccess = {
                messageInput.text.clear(); clearReply(); sendButton.isEnabled = true
            },
            onError = {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                sendButton.isEnabled = true
            }
        )
    }

    private fun loadMessages() {
        FirebaseManager.db.collection("chats").document(chatId)
            .collection("messages").orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, error.message, Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                val uid = FirebaseManager.currentUid() ?: return@addSnapshotListener
                messageList.removeAllViews()
                snapshot?.documents?.forEach { doc ->
                    val sender = doc.getString("senderId") ?: ""
                    val text = doc.getString("text") ?: ""
                    val mine = sender == uid
                    val seenBy = doc.get("seenBy") as? List<*> ?: emptyList<Any>()
                    if (!mine && !seenBy.contains(uid)) {
                        doc.reference.update("seenBy", FieldValue.arrayUnion(uid))
                    }
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = if (mine) Gravity.END else Gravity.START
                        setPadding(4, 4, 4, 2)
                    }
                    val reply = doc.getString("replyText")
                    if (!reply.isNullOrBlank()) {
                        row.addView(TextView(this).apply {
                            this.text = "↪ $reply"; textSize = 12f; setTextColor(Color.LTGRAY)
                            setPadding(10, 2, 10, 2)
                        })
                    }
                    val body = TextView(this).apply {
                        this.text = text
                        textSize = 16f; setTextColor(Color.WHITE)
                        setPadding(14, 10, 14, 10)
                        background = bubble(if (mine) blue else bubbleDark, 20f)
                        setOnLongClickListener {
                            showMessageActions(doc.id, text, mine); true
                        }
                    }
                    row.addView(body, LinearLayout.LayoutParams(
                        (resources.displayMetrics.widthPixels * 0.72).toInt(), -2
                    ))
                    val reaction = doc.getString("reaction")
                    val status = if (mine && seenBy.size > 1) "Seen" else if (mine) "Sent" else ""
                    val meta = TextView(this).apply {
                        this.text = listOfNotNull(reaction, status.takeIf { it.isNotEmpty() }).joinToString("  ")
                        textSize = 11f; setTextColor(Color.LTGRAY)
                        gravity = if (mine) Gravity.END else Gravity.START
                    }
                    if (meta.text.isNotEmpty()) row.addView(meta)
                    messageList.addView(row)
                }
                scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
            }
    }

    private fun showMessageActions(id: String, text: String, mine: Boolean) {
        val actions = if (mine) arrayOf("Reply", "React 👍", "React ❤️", "Delete for everyone")
            else arrayOf("Reply", "React 👍", "React ❤️")
        AlertDialog.Builder(this).setItems(actions) { _, which ->
            when (actions[which]) {
                "Reply" -> {
                    replyId = id; replyBody = text
                    replyPreview.text = "Replying to: $text  (tap to cancel)"
                    replyPreview.visibility = android.view.View.VISIBLE
                    messageInput.requestFocus()
                }
                "React 👍" -> setReaction(id, "👍")
                "React ❤️" -> setReaction(id, "❤️")
                "Delete for everyone" -> deleteMessage(id)
            }
        }.show()
    }

    private fun setReaction(id: String, reaction: String) {
        FirebaseManager.db.collection("chats").document(chatId)
            .collection("messages").document(id)
            .update("reaction", reaction)
            .addOnFailureListener { Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
    }

    private fun deleteMessage(id: String) {
        AlertDialog.Builder(this).setMessage("Delete this message for everyone?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                FirebaseManager.db.collection("chats").document(chatId)
                    .collection("messages").document(id)
                    .update(mapOf("text" to "This message was deleted", "deleted" to true))
                    .addOnFailureListener { Toast.makeText(this, it.message, Toast.LENGTH_LONG).show() }
            }.show()
    }

    private fun bubble(color: Int, radius: Float) =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }
}
