package com.ftcmessenger.app

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        val title = TextView(this).apply {
            text = "FTC MESSENGER"
            textSize = 28f
        }

        val email = EditText(this).apply {
            hint = "Email"
        }

        val password = EditText(this).apply {
            hint = "Password"
            inputType = 129
        }

        val login = Button(this).apply {
            text = "Login"
        }

        val register = Button(this).apply {
            text = "Create Account"
        }

        layout.addView(title)
        layout.addView(email)
        layout.addView(password)
        layout.addView(login)
        layout.addView(register)

        setContentView(layout)

        login.setOnClickListener {
            Toast.makeText(this, "Firebase setup required", Toast.LENGTH_LONG).show()
        }

        register.setOnClickListener {
            Toast.makeText(this, "Firebase setup required", Toast.LENGTH_LONG).show()
        }
    }
}
