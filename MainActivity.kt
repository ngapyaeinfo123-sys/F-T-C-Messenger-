း
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

class MainActivity : Activity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val blue = Color.rgb(35, 120, 255)
    private val bg = Color.rgb(245, 247, 250)
    private val dark = Color.rgb(25, 35, 50)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) showLogin()
        else saveUserProfile()
    }

    private fun root(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 25, 20, 15)
            setBackgroundColor(bg)
        }
    }

    private fun title(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 25f
            setTextColor(blue)
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 20)
        }
    }

    private fun button(text: String): Button {
        return Button(this).apply { this.text = text }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun makeFtcId(uid: String): String {
        return "FTC" + uid.take(8).uppercase()
    }

    private fun showLogin() {
        val r = root()
        r.gravity = Gravity.CENTER
        r.addView(title("FTC MESSENGER"))

        val email = EditText(this).apply {
            hint = "Gmail / Email"
            inputType = 33
        }

        val password = EditText(this).apply {
            hint = "Password (6 characters minimum)"
            inputType = 129
        }

        val login = button("LOGIN")
        val register = button("CREATE ACCOUNT")

        r.addView(email)
        r.addView(password)
        r.addView(login)
        r.addView(register)
        setContentView(r)

        login.setOnClickListener {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.isEmpty()) {
                toast("Email နဲ့ Password ဖြည့်ပါ")
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(e, p)
                .addOnSuccessListener { saveUserProfile() }
                .addOnFailureListener { toast(it.message ?: "Login failed") }
        }

        register.setOnClickListener {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.length < 6) {
                toast("Email နဲ့ Password မှန်အောင်ဖြည့်ပါ")
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(e, p)
                .addOnSuccessListener { saveUserProfile() }
                .addOnFailureListener { toast(it.message ?: "Register failed") }
        }
    }

    private fun saveUserProfile() {
        val user = auth.currentUser ?: return
        val id = makeFtcId(user.uid)
        val ref = db.collection("users").document(user.uid)

        ref.get().addOnSuccessListener { doc ->
            val data = hashMapOf<String, Any>(
                "ftcId" to id,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (!doc.exists()) {
                data["createdAt"] = FieldValue.serverTimestamp()
            }

            ref.set(data, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener { showHome(id) }
                .addOnFailureListener {
                    toast("Profile error: ${it.message}")
                }
        }.addOnFailureListener {
            toast("Firestore error: ${it.message}")
        }
    }

    private fun showHome(ftcId: String) {
        val r = root()
        r.addView(title("FTC MESSENGER"))

        r.addView(TextView(this).apply {
            text = "Your FTC ID: $ftcId"
            textSize = 18f
            setTextColor(dark)
            setPadding(0, 10, 0, 20)
        })

        val chats = button("CHATS")
        val search = button("FIND FRIENDS")
        val requests = button("FRIEND REQUESTS")
        val friends = button("MY FRIENDS")
        val logout = button("LOG OUT")

        r.addView(chats)
        r.addView(search)
        r.addView(requests)
        r.addView(friends)
        r.addView(logout)

        chats.setOnClickListener { showFriends() }
        search.setOnClickListener { showFriendSearch() }
        requests.setOnClickListener { showRequests() }
        friends.setOnClickListener { showFriends() }

        logout.setOnClickListener {
            auth.signOut()
            showLogin()
        }

        setContentView(r)
    }

    private fun backButton(r: LinearLayout) {
        val b = button("BACK")
        r.addView(b)
        b.setOnClickListener {
            auth.currentUser?.uid?.let { showHome(makeFtcId(it)) }
                ?: showLogin()
        }
    }

    private fun showFriendSearch() {
        val r = root()
        r.addView(title("FIND FRIENDS"))

        val input = EditText(this).apply {
            hint = "Enter FTC ID"
        }

        val result = TextView(this).apply {
            setTextColor(dark)
            textSize = 16f
        }

        val search = button("SEARCH")
        r.addView(input)
        r.addView(search)
        r.addView(result)
        backButton(r)
        setContentView(r)

        search.setOnClickListener {
            val target = input.text.toString().trim().uppercase()
            val myUid = auth.currentUser?.uid ?: return@setOnClickListener

            if (target.isEmpty()) {
                toast("FTC ID ထည့်ပါ")
                return@setOnClickListener
            }

            db.collection("users")
                .whereEqualTo("ftcId", target)
                .limit(1)
                .get()
                .addOnSuccessListener { docs ->
                    if (docs.isEmpty) {
                        result.text = "User not found"
                        return@addOnSuccessListener
                    }

                    val friendUid = docs.documents[0].id

                    if (friendUid == myUid) {
                        result.text = "ဒါက ကိုယ့် FTC ID ပါ"
                        return@addOnSuccessListener
                    }

                    result.text = "Found: $target"

                    val add = button("SEND FRIEND REQUEST")
                    r.addView(add)

                    add.setOnClickListener {
                        val requestId = "${myUid}_$friendUid"
                        val ref = db.collection("friendRequests")
                            .document(requestId)

                        ref.get().addOnSuccessListener { old ->
                            if (old.exists()) {
                                toast("Request already exists")
                                return@addOnSuccessListener
                            }

                            val data = hashMapOf<String, Any>(
                                "fromUid" to myUid,
                                "toUid" to friendUid,
                                "status" to "pending",
                                "createdAt" to FieldValue.serverTimestamp()
                            )

                            ref.set(data)
                                .addOnSuccessListener {
                                    toast("Friend request sent")
                                    add.isEnabled = false
                                    add.text = "REQUEST SENT"
                                }
                                .addOnFailureListener {
                                    toast("Failed: ${it.message}")
                                }
                        }
                    }
                }
                .addOnFailureListener {
                    result.text = "Search error: ${it.message}"
                }
        }
    }

    private fun showRequests() {
        val myUid = auth.currentUser?.uid ?: return
        val r = root()
        r.addView(title("FRIEND REQUESTS"))

        val status = TextView(this).apply {
            text = "Loading..."
            setTextColor(dark)
        }

        r.addView(status)
        backButton(r)
        setContentView(r)

        db.collection("friendRequests")
            .whereEqualTo("toUid", myUid)
            .whereEqualTo("status", "pending")
            .get()
            .addOnSuccessListener { docs ->
                status.text = if (docs.isEmpty) "No requests" else "Incoming requests"

                docs.forEach { doc ->
                    val fromUid = doc.getString("fromUid") ?: return@forEach

                    val item = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(0, 12, 0, 12)
                    }

                    item.addView(TextView(this).apply {
                        text = makeFtcId(fromUid)
                        textSize = 18f
                        setTextColor(dark)
                    })

                    val accept = button("ACCEPT")
                    val reject = button("REJECT")

                    item.addView(accept)
                    item.addView(reject)
                    r.addView(item)

                    accept.setOnClickListener {
                        respondRequest(doc.id, fromUid, true)
                    }

                    reject.setOnClickListener {
                        respondRequest(doc.id, fromUid, false)
                    }
                }
            }
            .addOnFailureListener {
                status.text = "Error: ${it.message}"
            }
    }

    private fun respondRequest(
        requestId: String,
        fromUid: String,
        accepted: Boolean
    ) {
        val myUid = auth.currentUser?.uid ?: return
        val requestRef = db.collection("friendRequests").document(requestId)
        val batch = db.batch()

        batch.update(requestRef, mapOf(
            "status" to if (accepted) "accepted" else "rejected",
            "respondedAt" to FieldValue.serverTimestamp()
        ))

        if (accepted) {
            val members = listOf(myUid, fromUid).sorted()
            val friendshipId = members.joinToString("_")

            batch.set(
                db.collection("friendships").document(friendshipId),
                mapOf(
                    "members" to members,
                    "requestId" to requestId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.commit()
            .addOnSuccessListener {
                toast(if (accepted) "Friend added" else "Request rejected")
                showRequests()
            }
            .addOnFailureListener {
                toast("Error: ${it.message}")
            }
    }

    private fun showFriends() {
        val myUid = auth.currentUser?.uid ?: return
        val r = root()
        r.addView(title("MY FRIENDS"))

        val status = TextView(this).apply {
            text = "Loading friends..."
            setTextColor(dark)
        }

        r.addView(status)
        backButton(r)
        setContentView(r)

        db.collection("friendships")
            .whereArrayContains("members", myUid)
            .get()
            .addOnSuccessListener { docs ->
                if (docs.isEmpty) {
                    status.text = "No friends yet"
                    return@addOnSuccessListener
                }

                status.text = "Your friends"

                docs.forEach { doc ->
                    val members = doc.get("members") as? List<*>
                    val friendUid = members
                        ?.filterIsInstance<String>()
                        ?.firstOrNull { it != myUid }
                        ?: return@forEach

                    db.collection("users").document(friendUid)
                        .get()
                        .addOnSuccessListener { profile ->
                            val friendId = profile.getString("ftcId")
                                ?: makeFtcId(friendUid)

                            val chat = button("CHAT  $friendId")
                            r.addView(chat)

                            chat.setOnClickListener {
                                openDirectChat(myUid, friendUid)
                            }
                        }
                }
            }
            .addOnFailureListener {
                status.text = "Load failed: ${it.message}"
            }
    }

    private fun openDirectChat(myUid: String, friendUid: String) {
        val members = listOf(myUid, friendUid).sorted()
        val chatId = members.joinToString("_")
        val ref = db.collection("chats").document(chatId)

        ref.get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                launchChat(chatId)
            } else {
                val data = hashMapOf<String, Any>(
                    "members" to members,
                    "type" to "direct",
                    "createdAt" to FieldValue.serverTimestamp()
                )

                ref.set(data)
                    .addOnSuccessListener { launchChat(chatId) }
                    .addOnFailureListener {
                        toast("Chat create failed: ${it.message}")
                    }
            }
        }.addOnFailureListener {
            toast("Chat error: ${it.message}")
        }
    }

    private fun launchChat(chatId: String) {
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra("chatId", chatId)
        startActivity(intent)
    }
}
