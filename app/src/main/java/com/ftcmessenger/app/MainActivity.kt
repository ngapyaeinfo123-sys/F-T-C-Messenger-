
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

class MainActivity : Activity() {

    private lateinit var auth: FirebaseAuth
    private val db = FirebaseFirestore.getInstance()

    private val blue = Color.rgb(35, 120, 255)
    private val bg = Color.rgb(10, 14, 25)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()

        if (auth.currentUser != null) {
            saveUserProfile()
        } else {
            showLogin()
        }
    }

    private fun makeRoot(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(25, 35, 25, 20)
            setBackgroundColor(bg)
        }
    }

    private fun addTitle(root: LinearLayout, text: String) {
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 25f
            setTextColor(blue)
            setPadding(0, 0, 0, 20)
        })
    }

    private fun addBack(root: LinearLayout) {
        val back = Button(this).apply { text = "BACK" }
        root.addView(back)

        back.setOnClickListener {
            val user = auth.currentUser
            if (user != null) showHome(makeFtcId(user.uid))
            else showLogin()
        }
    }

    private fun makeFtcId(uid: String): String {
        return "FTC" + uid.take(8).uppercase()
    }

    private fun showLogin() {
        val root = makeRoot()
        root.gravity = Gravity.CENTER

        addTitle(root, "FTC MESSENGER")

        val email = EditText(this).apply {
            hint = "Email address"
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
            inputType = 33
        }

        val password = EditText(this).apply {
            hint = "Password"
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
            inputType = 129
        }

        val login = Button(this).apply { text = "LOGIN" }
        val register = Button(this).apply { text = "CREATE ACCOUNT" }

        root.addView(email)
        root.addView(password)
        root.addView(login)
        root.addView(register)
        setContentView(root)

        login.setOnClickListener {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.isEmpty()) {
                toast("Enter email and password")
            } else {
                auth.signInWithEmailAndPassword(e, p)
                    .addOnSuccessListener { saveUserProfile() }
                    .addOnFailureListener {
                        toast(it.message ?: "Login failed")
                    }
            }
        }

        register.setOnClickListener {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.length < 6) {
                toast("Enter email and password (6 characters minimum)")
            } else {
                auth.createUserWithEmailAndPassword(e, p)
                    .addOnSuccessListener { saveUserProfile() }
                    .addOnFailureListener {
                        toast(it.message ?: "Register failed")
                    }
            }
        }
    }

    private fun saveUserProfile() {
        val user = auth.currentUser ?: return
        val ftcId = makeFtcId(user.uid)
        val userRef = db.collection("users").document(user.uid)

        val profile = hashMapOf<String, Any>(
            "ftcId" to ftcId,
            "createdAt" to FieldValue.serverTimestamp()
        )

        userRef.get().addOnSuccessListener { document ->
            if (document.exists()) {
                userRef.update("ftcId", ftcId)
                    .addOnSuccessListener { showHome(ftcId) }
                    .addOnFailureListener {
                        toast("Profile update failed: ${it.message}")
                    }
            } else {
                userRef.set(profile)
                    .addOnSuccessListener { showHome(ftcId) }
                    .addOnFailureListener {
                        toast("Profile save failed: ${it.message}")
                    }
            }
        }.addOnFailureListener {
            toast("Firestore error: ${it.message}")
        }
    }

    private fun showHome(ftcId: String) {
        val root = makeRoot()
        addTitle(root, "FTC MESSENGER")

        root.addView(TextView(this).apply {
            text = "Your FTC ID: $ftcId"
            textSize = 18f
            setTextColor(white)
            setPadding(0, 15, 0, 20)
        })

        val search = Button(this).apply { text = "FIND FRIENDS" }
        val requests = Button(this).apply { text = "FRIEND REQUESTS" }
        val friends = Button(this).apply { text = "MY FRIENDS" }
        val logout = Button(this).apply { text = "LOG OUT" }

        root.addView(search)
        root.addView(requests)
        root.addView(friends)
        root.addView(logout)

        search.setOnClickListener { showFriendSearch() }
        requests.setOnClickListener { showRequests() }
        friends.setOnClickListener { showFriends() }

        logout.setOnClickListener {
            auth.signOut()
            showLogin()
        }

        setContentView(root)
    }

    private fun showFriendSearch() {
        val root = makeRoot()
        addTitle(root, "FIND FRIENDS")

        val input = EditText(this).apply {
            hint = "Enter FTC ID"
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
        }

        val find = Button(this).apply { text = "SEARCH" }
        val result = TextView(this).apply {
            setTextColor(white)
            textSize = 16f
        }

        root.addView(input)
        root.addView(find)
        root.addView(result)
        addBack(root)
        setContentView(root)

        find.setOnClickListener {
            val targetId = input.text.toString().trim().uppercase()
            val myUid = auth.currentUser?.uid

            if (targetId.isEmpty()) {
                toast("Enter FTC ID")
                return@setOnClickListener
            }

            if (myUid == null) {
                toast("Please login again")
                return@setOnClickListener
            }

            result.text = "Searching..."

            db.collection("users")
                .whereEqualTo("ftcId", targetId)
                .limit(1)
                .get()
                .addOnSuccessListener { documents ->

                    if (documents.isEmpty) {
                        result.text = "User not found"
                        return@addOnSuccessListener
                    }

                    val friendUid = documents.documents[0].id

                    if (friendUid == myUid) {
                        result.text = "This is your own FTC ID"
                        return@addOnSuccessListener
                    }

                    result.text = "Found: $targetId"

                    val add = Button(this).apply {
                        text = "SEND FRIEND REQUEST"
                    }

                    root.addView(add)

                    add.setOnClickListener {
                        add.isEnabled = false

                        val requestRef = db.collection("friendRequests")
                            .document("${myUid}_$friendUid")

                        requestRef.get().addOnSuccessListener { existing ->
                            if (existing.exists()) {
                                toast("Request already exists")
                                add.isEnabled = true
                                return@addOnSuccessListener
                            }

                            val request = hashMapOf<String, Any>(
                                "fromUid" to myUid,
                                "toUid" to friendUid,
                                "status" to "pending",
                                "createdAt" to FieldValue.serverTimestamp()
                            )

                            requestRef.set(request)
                                .addOnSuccessListener {
                                    toast("Friend request sent")
                                    add.text = "REQUEST SENT"
                                }
                                .addOnFailureListener {
                                    toast("Request failed: ${it.message}")
                                    add.isEnabled = true
                                }
                        }.addOnFailureListener {
                            toast("Error: ${it.message}")
                            add.isEnabled = true
                        }
                    }
                }
                .addOnFailureListener {
                    result.text = "Search failed: ${it.message}"
                }
        }
    }

    private fun showRequests() {
        val myUid = auth.currentUser?.uid ?: return
        val root = makeRoot()

        addTitle(root, "FRIEND REQUESTS")

        val status = TextView(this).apply {
            text = "Loading requests..."
            setTextColor(white)
            tag = "request_status"
        }

        root.addView(status)
        addBack(root)
        setContentView(root)

        db.collection("friendRequests")
            .whereEqualTo("toUid", myUid)
            .whereEqualTo("status", "pending")
            .get()
            .addOnSuccessListener { documents ->

                root.findViewWithTag<TextView>("request_status")?.text =
                    if (documents.isEmpty) "No friend requests"
                    else "Incoming requests:"

                documents.forEach { doc ->
                    val fromUid = doc.getString("fromUid") ?: return@forEach
                    val requestId = doc.id

                    val item = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(0, 15, 0, 15)
                    }

                    item.addView(TextView(this).apply {
                        text = "FTC Friend: ${makeFtcId(fromUid)}"
                        textSize = 17f
                        setTextColor(white)
                    })

                    val accept = Button(this).apply { text = "ACCEPT" }
                    val reject = Button(this).apply { text = "REJECT" }

                    item.addView(accept)
                    item.addView(reject)
                    root.addView(item)

                    accept.setOnClickListener {
                        respondRequest(requestId, fromUid, true)
                    }

                    reject.setOnClickListener {
                        respondRequest(requestId, fromUid, false)
                    }
                }
            }
            .addOnFailureListener {
                toast("Load failed: ${it.message}")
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

        batch.update(
            requestRef,
            mapOf(
                "status" to if (accepted) "accepted" else "rejected",
                "respondedAt" to FieldValue.serverTimestamp()
            )
        )

        if (accepted) {
            val members = listOf(myUid, fromUid).sorted()
            val friendshipId = members.joinToString("_")

            val friendshipRef = db.collection("friendships")
                .document(friendshipId)

            val friendship = hashMapOf<String, Any>(
                "members" to members,
                "requestId" to requestId,
                "createdAt" to FieldValue.serverTimestamp()
            )

            batch.set(friendshipRef, friendship)
        }

        batch.commit()
            .addOnSuccessListener {
                toast(
                    if (accepted) "Friend request accepted"
                    else "Friend request rejected"
                )
                showRequests()
            }
            .addOnFailureListener {
                toast("Action failed: ${it.message}")
            }
    }

    private fun showFriends() {
        val myUid = auth.currentUser?.uid ?: return
        val root = makeRoot()

        addTitle(root, "MY FRIENDS")

        val status = TextView(this).apply {
            text = "Loading friends..."
            setTextColor(white)
        }

        root.addView(status)
        addBack(root)
        setContentView(root)

        db.collection("friendships")
            .whereArrayContains("members", myUid)
            .get()
            .addOnSuccessListener { documents ->

                if (documents.isEmpty) {
                    status.text = "No friends yet"
                    return@addOnSuccessListener
                }

                status.text = "Your friends:"

                documents.forEach { doc ->
                    val members = doc.get("members") as? List<*>
                    val friendUid = members
                        ?.filterIsInstance<String>()
                        ?.firstOrNull { it != myUid }
                        ?: return@forEach

                    db.collection("users")
                        .document(friendUid)
                        .get()
                        .addOnSuccessListener { profile ->

                            val friendId = profile.getString("ftcId")
                                ?: makeFtcId(friendUid)

                            val item = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(0, 12, 0, 12)
                            }

                            val name = TextView(this).apply {
                                text = friendId
                                textSize = 18f
                                setTextColor(white)
                            }

                            val chat = Button(this).apply {
                                text = "OPEN CHAT"
                            }

                            item.addView(name)
                            item.addView(chat)
                            root.addView(item)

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
        val chatId = listOf(myUid, friendUid).sorted().joinToString("_")
        val chatRef = db.collection("chats").document(chatId)

        chatRef.get()
            .addOnSuccessListener { existing ->
                if (existing.exists()) {
                    launchChat(chatId)
                } else {
                    val chatData = hashMapOf<String, Any>(
                        "members" to listOf(myUid, friendUid).sorted(),
                        "type" to "direct"
                    )

                    chatRef.set(chatData)
                        .addOnSuccessListener {
                            launchChat(chatId)
                        }
                        .addOnFailureListener {
                            toast("Chat create failed: ${it.message}")
                        }
                }
            }
            .addOnFailureListener {
                toast("Chat open failed: ${it.message}")
            }
    }

    private fun launchChat(chatId: String) {
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra("chatId", chatId)
        startActivity(intent)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
