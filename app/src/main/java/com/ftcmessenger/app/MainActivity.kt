
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import com.google.firebase.auth.FirebaseAuth

class MainActivity : Activity() {

    private lateinit var auth: FirebaseAuth
    private val blue = Color.rgb(35, 120, 255)
    private val bg = Color.rgb(10, 14, 25)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        showLogin()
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

        val login = Button(this).apply {
            text = "LOGIN"
            setBackgroundColor(blue)
            setTextColor(white)
        }

        val register = Button(this).apply {
            text = "CREATE ACCOUNT"
        }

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
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            toast("Login successful")
                            showHome()
                        } else {
                            toast(task.exception?.message ?: "Login failed")
                        }
                    }
            }
        }

        register.setOnClickListener {
            val e = email.text.toString().trim()
            val p = password.text.toString()

            if (e.isEmpty() || p.isEmpty()) {
                toast("Enter email and password")
            } else {
                auth.createUserWithEmailAndPassword(e, p)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            toast("Account created")
                            showHome()
                        } else {
                            toast(task.exception?.message ?: "Register failed")
                        }
                    }
            }
        }
    }

    private fun showHome() {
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

        val subtitle = TextView(this).apply {
            text = "Chats"
            textSize = 22f
            setTextColor(white)
            setPadding(0, 30, 0, 20)
        }

        val info = TextView(this).apply {
            text = "Welcome to FTC Messenger!"
            textSize = 16f
            setTextColor(white)
        }

        val logout = Button(this).apply {
            text = "LOG OUT"
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(info)
        root.addView(logout)

        logout.setOnClickListener {
            auth.signOut()
            showLogin()
        }

        setContentView(root)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
