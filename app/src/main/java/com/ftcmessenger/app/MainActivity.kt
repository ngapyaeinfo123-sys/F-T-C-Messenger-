
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.view.Gravity
import android.widget.*
import android.view.View
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import java.io.ByteArrayOutputStream

class MainActivity : Activity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val blue = Color.rgb(35, 120, 255)
    private val bg = Color.rgb(245, 247, 250)

    private lateinit var root: LinearLayout

    private var selectedPhotoBase64: String? = null
    private var profilePhotoView: ImageView? = null

    companion object {
        private const val PICK_IMAGE = 1001
    }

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
            "ftcId" to ftcId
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

        addButton("MY PROFILE") {
            showProfile()
        }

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

    private fun showProfile() {
        setupScreen("MY PROFILE")

        val photo = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(180, 180).apply {
                gravity = Gravity.CENTER
                setMargins(0, 10, 0, 10)
            }
            setBackground(rounded(Color.LTGRAY, 90f))
            scaleType = ImageView.ScaleType.CENTER_CROP
        }

        profilePhotoView = photo
        root.addView(photo)

        val nameInput = addInput("Your name")
        val bioInput = addInput("Your bio")

        db.collection("users")
            .document(myUid())
            .get()
            .addOnSuccessListener { user ->
                nameInput.setText(user.getString("name") ?: "")
                bioInput.setText(user.getString("bio") ?: "")

                val savedPhoto = user.getString("photoBase64")
                if (!savedPhoto.isNullOrEmpty()) {
                    showPhoto(photo, savedPhoto)
                }
            }

        addButton("CHOOSE PHOTO") {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
            }
            startActivityForResult(intent, PICK_IMAGE)
        }

        addButton("SAVE PROFILE") {
            val data = hashMapOf<String, Any>(
                "name" to nameInput.text.toString().trim(),
                "bio" to bioInput.text.toString().trim()
            )

            selectedPhotoBase64?.let {
                data["photoBase64"] = it
            }

            db.collection("users")
                .document(myUid())
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    selectedPhotoBase64 = null
                    toast("Profile saved")
                    showHome()
                }
                .addOnFailureListener {
                    toast(it.message ?: "Save failed")
                }
        }

        addButton("BACK") {
            showHome()
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK) {
            val uri = data?.data ?: return

            try {
                val base64 = compressPhoto(uri)

                if (base64 == null) {
                    toast("Could not process this photo")
                    return
                }

                selectedPhotoBase64 = base64
                profilePhotoView?.let {
                    showPhoto(it, base64)
                }

                toast("Photo selected. Press SAVE PROFILE")

            } catch (e: Exception) {
                toast("Photo error: ${e.message}")
            }
        }
    }

    private fun compressPhoto(uri: Uri): String? {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: return null

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null
        }

        var sample = 1

        while (
            maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 640
        ) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
        }

        val bitmap = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val scale = minOf(
            256f / bitmap.width,
            256f / bitmap.height,
            1f
        )

        val resized = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )

        val qualities = listOf(60, 50, 40, 30, 20)

        for (quality in qualities) {
            val output = ByteArrayOutputStream()

            resized.compress(
                Bitmap.CompressFormat.JPEG,
                quality,
                output
            )

            if (output.size() <= 250_000) {
                bitmap.recycle()
                if (resized !== bitmap) resized.recycle()

                return Base64.encodeToString(
                    output.toByteArray(),
                    Base64.NO_WRAP
                )
            }
        }

        bitmap.recycle()
        if (resized !== bitmap) resized.recycle()

        return null
    }

    private fun showPhoto(
        imageView: ImageView,
        base64: String
    ) {
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size
            )

            if (bitmap != null) {
                imageView.setImageBitmap(bitmap)
            }
        } catch (_: Exception) {
            // Ignore invalid stored photo
        }
    }

    private fun addUserPhoto(
        photoBase64: String?
    ) {
        val image = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(64, 64).apply {
                setMargins(8, 5, 12, 5)
            }
            setBackground(rounded(Color.LTGRAY, 32f))
            scaleType = ImageView.ScaleType.CENTER_CROP
        }

        if (!photoBase64.isNullOrEmpty()) {
            showPhoto(image, photoBase64)
        }

        root.addView(image)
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
                        val friendName = friend.getString("name") ?: friendId

                        android.app.AlertDialog.Builder(this)
                            .setTitle("Friend found")
                            .setMessage("$friendName\n$friendId")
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
                            val name = user.getString("name") ?: ftcId
                            val photo = user.getString("photoBase64")

                            val row = LinearLayout(this).apply {
                                orientation = LinearLayout.HORIZONTAL
                                gravity = Gravity.CENTER_VERTICAL
                                setPadding(4, 8, 4, 8)
                            }

                            val image = ImageView(this).apply {
                                layoutParams = LinearLayout.LayoutParams(60, 60)
                                setBackground(rounded(Color.LTGRAY, 30f))
                                scaleType = ImageView.ScaleType.CENTER_CROP
                            }

                            if (!photo.isNullOrEmpty()) {
                                showPhoto(image, photo)
                            }

                            val details = TextView(this).apply {
                                text = "$name\n$ftcId"
                                textSize = 15f
                                setTextColor(Color.DKGRAY)
                                setPadding(12, 5, 5, 5)
                            }

                            row.addView(image)
                            row.addView(
                                details,
                                LinearLayout.LayoutParams(0, -2, 1f)
                            )

                            root.addView(row)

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
                
