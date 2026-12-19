
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import android.view.View
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions

class MainActivity : Activity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val blue = Color.rgb(35, 120, 255)
    private val bg = Color.rgb(245, 247, 250)

    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            showLogin()
        } else {
            saveUserProfile()
            showHome()
        }
    }

    private fun setupScreen(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(bg)
        }

        val heading = TextView(this).apply {
            text = title
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(blue)
            gravity = Gravity.CENTER
            setPadding(5, 15, 5, 20)
        }

        root.addView(heading)
        setContentView(root)
    }

    private fun addButton(
        text: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(Color.WHITE)
            background = rounded(blue, 20f)
            setOnClickListener { action() }
        }

        root.addView(
            button,
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(0, 6, 0, 6)
            }
        )
    }

    private fun addText(text: String) {
        val view = TextView(this).apply {
            this.text = text
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(8, 12, 8, 12)
        }
        root.addView(view)
    }

    private fun addInput(hintText: String): EditText {
        val input = EditText(this).apply {
            hint = hintText
            textSize = 16f
            setTextColor(Color.BLACK)
            setPadding(14, 10, 14, 10)
            background = rounded(Color.WHITE, 16f)
        }

        root.addView(
            input,
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(0, 6, 0, 6)
            }
        )

        return input
    }

    private fun rounded(color: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }
    }

    private fun showLogin() {
        setupScreen("FTC MESSENGER")

        val email = addInput("Email")
        val password = addInput("Password")
        password.inputType = 129

        addButton("LOGIN") {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.isEmpty()) {
                toast("Enter email and password")
                return@addButton
            }

            auth.signInWithEmailAndPassword(e, p)
                .addOnSuccessListener {
                    saveUserProfile()
                    showHome()
                }
                .addOnFailureListener {
                    toast(it.message ?: "Login failed")
                }
        }

        addButton("CREATE ACCOUNT") {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.length < 6) {
                toast("Enter email and password (at least 6 characters)")
                return@addButton
            }

            auth.createUserWithEmailAndPassword(e, p)
                .addOnSuccessListener {
                    saveUserProfile()
                    showHome()
                }
                .addOnFailureListener {
                    toast(it.message ?: "Registration failed")
                }
        }
    }

    private fun saveUserProfile() {
        val user = auth.currentUser ?: return
        val ftcId = makeFtcId(user.uid)

        val data = hashMapOf<String, Any>(
            "ftcId" to ftcId,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("users")
            .document(user.uid)
            .set(data, SetOptions.merge())
    }

    private fun makeFtcId(uid: String): String {
        return "FTC" + uid.take(8).uppercase()
    }

    private fun myUid(): String {
        return auth.currentUser?.uid ?: ""
    }

    private fun showHome() {
        setupScreen("FTC MESSENGER")

        addText("My FTC ID: ${makeFtcId(myUid())}")

        addButton("FIND FRIENDS") {
            showFindFriends()
        }

        addButton("FRIEND REQUESTS") {
            showRequests()
        }

        addButton("MY FRIENDS") {
            showFriends()
        }

        addButton("CREATE GROUP CHAT") {
            showCreateGroup()
        }

        addButton("MY GROUP CHATS") {
            showGroupChats()
        }

        addButton("LOG OUT") {
            auth.signOut()
            showLogin()
        }
    }

    private fun showFindFriends() {
        setupScreen("FIND FRIENDS")

        val input = addInput("Enter FTC ID")

        addButton("SEARCH") {
            val id = input.text.toString().trim().uppercase()

            if (id.isEmpty()) {
                toast("Enter FTC ID")
                return@addButton
            }

            db.collection("users")
                .whereEqualTo("ftcId", id)
                .get()
                .addOnSuccessListener { result ->
                    val friend = result.documents.firstOrNull {
                        it.id != myUid()
                    }

                    if (friend == null) {
                        toast("User not found")
                    } else {
                        val friendUid = friend.id
                        val friendId = friend.getString("ftcId") ?: id

                        android.app.AlertDialog.Builder(this)
                            .setTitle("Friend found")
                            .setMessage(friendId)
                            .setPositiveButton("SEND REQUEST") { _, _ ->
                                sendFriendRequest(friendUid)
                            }
                            .setNegativeButton("CANCEL", null)
                            .show()
                    }
                }
                .addOnFailureListener {
                    toast(it.message ?: "Search failed")
                }
        }

        addButton("BACK") {
            showHome()
        }
    }

    private fun sendFriendRequest(friendUid: String) {
        val uid = myUid()

        if (uid.isEmpty() || friendUid == uid) return

        val requestId = "${uid}_${friendUid}"

        val data = hashMapOf<String, Any>(
            "fromUid" to uid,
            "toUid" to friendUid,
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("friendRequests")
            .document(requestId)
            .get()
            .addOnSuccessListener { existing ->
                if (existing.exists()) {
                    toast("Request already exists")
                } else {
                    db.collection("friendRequests")
                        .document(requestId)
                        .set(data)
                        .addOnSuccessListener {
                            toast("Friend request sent")
                        }
                        .addOnFailureListener {
                            toast(it.message ?: "Request failed")
                        }
                }
            }
    }

    private fun showRequests() {
        setupScreen("FRIEND REQUESTS")

        val uid = myUid()

        db.collection("friendRequests")
            .whereEqualTo("toUid", uid)
            .whereEqualTo("status", "pending")
            .get()
            .addOnSuccessListener { result ->

                if (result.isEmpty) {
                    addText("No pending requests")
                }

                result.documents.forEach { doc ->
                    val fromUid = doc.getString("fromUid") ?: ""

                    db.collection("users")
                        .document(fromUid)
                        .get()
                        .addOnSuccessListener { user ->
                            val ftcId = user.getString("ftcId") ?: "Unknown"

                            addText(ftcId)

                            addButton("ACCEPT $ftcId") {
                                acceptRequest(doc.id, fromUid)
                            }

                            addButton("REJECT $ftcId") {
                                doc.reference.update("status", "rejected")
                                    .addOnSuccessListener {
                                        toast("Request rejected")
                                        showRequests()
                                    }
                            }
                        }
                }
            }
            .addOnFailureListener {
                toast(it.message ?: "Could not load requests")
            }

        addButton("BACK") {
            showHome()
        }
    }

    private fun acceptRequest(requestId: String, fromUid: String) {
        val uid = myUid()

        val members = listOf(uid, fromUid).sorted()
        val friendshipId = members.joinToString("_")

        val batch = db.batch()

        val requestRef = db.collection("friendRequests")
            .document(requestId)

        val friendshipRef = db.collection("friendships")
            .document(friendshipId)

        batch.update(
            requestRef,
            mapOf(
                "status" to "accepted",
                "respondedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.set(
            friendshipRef,
            mapOf(
                "members" to members,
                "requestId" to requestId,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit()
            .addOnSuccessListener {
                toast("Friend added")
                showRequests()
            }
            .addOnFailureListener {
                toast(it.message ?: "Could not accept request")
            }
    }

    private fun showFriends() {
        setupScreen("MY FRIENDS")

        db.collection("friendships")
            .whereArrayContains("members", myUid())
            .get()
            .addOnSuccessListener { result ->

                if (result.isEmpty) {
                    addText("No friends yet")
                }

                result.documents.forEach { doc ->
                    val members = doc.get("members") as? List<*>
                    val friendUid = members
                        ?.filterIsInstance<String>()
                        ?.firstOrNull { it != myUid() }
                        ?: return@forEach

                    db.collection("users")
                        .document(friendUid)
                        .get()
                        .addOnSuccessListener { user ->
                            val ftcId = user.getString("ftcId") ?: "Friend"

                            addText(ftcId)

                            addButton("OPEN CHAT") {
                                openDirectChat(friendUid)
                            }
                        }
                }
            }
            .addOnFailureListener {
                toast(it.message ?: "Could not load friends")
            }

        addButton("BACK") {
            showHome()
        }
    }

    private fun openDirectChat(friendUid: String) {
        val members = listOf(myUid(), friendUid).sorted()
        val chatId = members.joinToString("_")

        val ref = db.collection("chats").document(chatId)

        ref.get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    launchChat(chatId, "FTC MESSENGER")
                } else {
                    ref.set(
                        mapOf(
                            "members" to members,
                            "type" to "direct",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).addOnSuccessListener {
                        launchChat(chatId, "FTC MESSENGER")
                    }.addOnFailureListener {
                        toast(it.message ?: "Could not open chat")
                    }
                }
            }
            .addOnFailureListener {
                toast(it.message ?: "Could not open chat")
            }
    }

    private fun showCreateGroup() {
        setupScreen("CREATE GROUP")

        val groupName = addInput("Group name")

        val friendList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(friendList)

        val selectedFriends = mutableSetOf<String>()

        db.collection("friendships")
            .whereArrayContains("members", myUid())
            .get()
            .addOnSuccessListener { result ->

                if (result.isEmpty) {
                    friendList.addView(TextView(this).apply {
                        text = "Add friends before creating a group"
                        setTextColor(Color.DKGRAY)
                        textSize = 15f
                    })
                }

                result.documents.forEach { doc ->
                    val members = doc.get("members") as? List<*>
                    val friendUid = members
                        ?.filterIsInstance<String>()
                        ?.firstOrNull { it != myUid() }
                        ?: return@forEach

                    db.collection("users")
                        .document(friendUid)
                        .get()
                        .addOnSuccessListener { user ->
                            val ftcId = user.getString("ftcId") ?: "Friend"

                            val check = CheckBox(this).apply {
                                text = ftcId
                                textSize = 16f
                                setTextColor(Color.BLACK)

                                setOnCheckedChangeListener { _, checked ->
                                    if (checked) {
                                        selectedFriends.add(friendUid)
                                    } else {
                                        selectedFriends.remove(friendUid)
                                    }
                                }
                            }

                            friendList.addView(check)
                        }
                }
            }
            .addOnFailureListener {
                toast(it.message ?: "Could not load friends")
            }

        addButton("CREATE GROUP") {
            val name = groupName.text.toString().trim()

            if (name.isEmpty()) {
                toast("Enter group name")
                return@addButton
            }

            if (name.length > 40) {
                toast("Group name must be 40 characters or less")
                return@addButton
            }

            if (selectedFriends.isEmpty()) {
                toast("Select at least one friend")
                return@addButton
            }

            createGroup(name, selectedFriends.toList())
        }

        addButton("BACK") {
            showHome()
        }
    }

    private fun createGroup(
        name: String,
        friendUids: List<String>
    ) {
        val uid = myUid()
        val members = (friendUids + uid).distinct()

        if (members.size > 50) {
            toast("A group can have up to 50 members")
            return
        }

        val groupRef = db.collection("chats").document()

        val data = hashMapOf<String, Any>(
            "members" to members,
            "type" to "group",
            "groupName" to name,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        groupRef.set(data)
            .addOnSuccessListener {
                toast("Group created")
                launchChat(groupRef.id, name)
            }
            .addOnFailureListener {
                toast(it.message ?: "Group creation failed")
            }
    }

    private fun showGroupChats() {
        setupScreen("MY GROUP CHATS")

        db.collection("chats")
            .whereArrayContains("members", myUid())
            .get()
            .addOnSuccessListener { result ->

                val groups = result.documents.filter {
                    it.getString("type") == "group"
                }

                if (groups.isEmpty()) {
                    addText("No group chats yet")
                }

                groups.forEach { doc ->
                    val name = doc.getString("groupName") ?: "Group"

                    addButton(name) {
                        launchChat(doc.id, name)
                    }
                }
            }
            .addOnFailureListener {
                toast(it.message ?: "Could not load groups")
            }

        addButton("BACK") {
            showHome()
        }
    }

    private fun launchChat(chatId: String, title: String) {
        val intent = android.content.Intent(
            this,
            ChatActivity::class.java
        )

        intent.putExtra("chatId", chatId)
        intent.putExtra("chatTitle", title)

        startActivity(intent)
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
