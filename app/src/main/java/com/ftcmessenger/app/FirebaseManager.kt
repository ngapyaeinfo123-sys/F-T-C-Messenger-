package com.ftcmessenger.app

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

object FirebaseManager {
    val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    fun currentUid(): String? = auth.currentUser?.uid
    fun makeFtcId(uid: String): String = "FTC" + uid.take(8).uppercase()

    fun sendMessage(
        chatId: String,
        message: String,
        replyTo: String? = null,
        replyText: String? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = currentUid()
        if (uid == null) {
            onError("Please login first")
            return
        }
        val data = hashMapOf<String, Any>(
            "senderId" to uid,
            "text" to message,
            "createdAt" to FieldValue.serverTimestamp(),
            "seenBy" to listOf(uid)
        )
        if (!replyTo.isNullOrBlank()) data["replyTo"] = replyTo
        if (!replyText.isNullOrBlank()) data["replyText"] = replyText.take(300)
        db.collection("chats").document(chatId).collection("messages").add(data)
            .addOnSuccessListener {
                db.collection("chats").document(chatId).update(
                    mapOf("lastMessage" to message.take(100), "lastMessageAt" to FieldValue.serverTimestamp())
                ).addOnCompleteListener { onSuccess() }
            }
            .addOnFailureListener { onError(it.message ?: "Message failed") }
    }
}
