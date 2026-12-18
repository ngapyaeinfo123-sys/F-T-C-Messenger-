
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 40, 40, 40)
            setBackgroundColor(Color.rgb(15, 23, 42))
        }

        val title = TextView(this).apply {
            text = "FTC MESSENGER"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Connect with your friends"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val email = EditText(this).apply {
            hint = "Email Address"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
        }

        val password = EditText(this).apply {
            hint = "Password"
            inputType = 129
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
        }

        val login = Button(this).apply {
            text = "LOGIN"
        }

        val register = Button(this).apply {
            text = "CREATE ACCOUNT"
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(email)
        layout.addView(password)
        layout.addView(login)
        layout.addView(register)

        setContentView(layout)

        login.setOnClickListener {
            Toast.makeText(
                this,
                "Login system setup is next",
                Toast.LENGTH_SHORT
            ).show()
        }

        register.setOnClickListener {
            Toast.makeText(
                this,
                "Registration system setup is next",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
