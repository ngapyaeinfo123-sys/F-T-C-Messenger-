
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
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

    private fun showLogin() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(30, 30, 30, 30)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "FTC MESSENGER"
            textSize = 28f
            setTextColor(blue)
            gravity = Gravity.CENTER
        }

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

        root.addView(title)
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
                    .addOnFailureListener { toast(it.message ?: "Login failed") }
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
                    .addOnFailureListener { toast(it.message ?: "Register failed") }
            }
        }
    }

    private fun saveUserProfile() {
        val user = auth.currentUser ?: return
        val ftcId = "FTC" + user.uid.take(8).uppercase()
        val userRef = db.collection("users").document(user.uid)

        userRef.get().addOnSuccessListener { document ->
            if (document.exists()) {
                showHome(ftcId)
            } else {
                val profile = hashMapOf<String, Any>(
                    "email" to (user.email ?: ""),
                    "ftcId" to ftcId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profile)
                    .addOnSuccessListener { showHome(ftcId) }
                    .addOnFailureListener { toast("Profile save failed: ${it.message}") }
            }
        }.addOnFailureListener {
            toast("Firestore error: ${it.message}")
        }
    }

    private fun showHome(ftcId: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(25, 40, 25, 20)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "FTC MESSENGER"
            textSize = 26f
            setTextColor(blue)
        }

        val idText = TextView(this).apply {
            text = "Your FTC ID: $ftcId"
            textSize = 18f
            setTextColor(white)
            setPadding(0, 30, 0, 20)
        }

        val search = Button(this).apply { text = "FIND FRIENDS" }
        val logout = Button(this).apply { text = "LOG OUT" }

        root.addView(title)
        root.addView(idText)
        root.addView(search)
        root.addView(logout)

        search.setOnClickListener { showFriendSearch() }

        logout.setOnClickListener {
            auth.signOut()
            showLogin()
        }

        setContentView(root)
    }

    private fun showFriendSearch() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(25, 40, 25, 20)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "FIND FRIENDS"
            textSize = 24f
            setTextColor(blue)
        }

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
        val back = Button(this).apply { text = "BACK" }

        root.addView(title)
        root.addView(input)
        root.addView(find)
        root.addView(result)
        root.addView(back)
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

            db.collection("users")
                .whereEqualTo("ftcId", targetId)
                .limit(1)
                .get()
                .addOnSuccessListener { documents ->
                    if (documents.isEmpty) {
                        result.text = "User not found"
                    } else {
                        val found = documents.documents[0]
                        val friendUid = found.id

                        if (friendUid == myUid) {
                            result.text = "This is your own FTC ID"
                        } else {
                            result.text = "Found: $targetId"

                            val add = Button(this).apply {
                                text = "SEND FRIEND REQUEST"
                            }
                            root.addView(add)

                            add.setOnClickListener {
                                val request = hashMapOf(
                                    "fromUid" to myUid,
                                    "toUid" to friendUid,
                                    "status" to "pending",
                                    "createdAt" to FieldValue.serverTimestamp()
                                )

                                db.collection("friendRequests")
                                    .document("${myUid}_$friendUid")
                                    .set(request)
                                    .addOnSuccessListener {
                                        toast("Friend request sent")
                                        add.isEnabled = false
                                    }
                                    .addOnFailureListener {
                                        toast("Request failed: ${it.message}")
                                    }
                            }
                        }
                    }
                }
                .addOnFailureListener {
                    result.text = "Search failed: ${it.message}"
                }
        }

        back.setOnClickListener {
            val user = auth.currentUser
            if (user != null) {
                val id = "FTC" + user.uid.take(8).uppercase()
                showHome(id)
            } else {
                showLogin()
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
