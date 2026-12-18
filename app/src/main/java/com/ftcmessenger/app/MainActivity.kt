
package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private val bg = Color.rgb(10, 14, 25)
    private val blue = Color.rgb(35, 120, 255)
    private val white = Color.WHITE
    private val gray = Color.rgb(155, 165, 185)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 35, 22, 20)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "FTC MESSENGER"
            textSize = 25f
            setTextColor(blue)
            gravity = Gravity.CENTER_VERTICAL
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "Stay connected."
            textSize = 14f
            setTextColor(gray)
        }
        root.addView(subtitle)

        val search = EditText(this).apply {
            hint = "Search friends..."
            setHintTextColor(gray)
            setTextColor(white)
            setSingleLine()
            setPadding(20, 12, 20, 12)
            setBackgroundColor(Color.rgb(27, 35, 52))
        }

        val searchParams = LinearLayout.LayoutParams(
            -1, 55
        ).apply {
            topMargin = 25
            bottomMargin = 20
        }
        root.addView(search, searchParams)

        val heading = TextView(this).apply {
            text = "Messages"
            textSize = 21f
            setTextColor(white)
        }
        root.addView(heading)

        val names = listOf(
            "FTC Welcome" to "Welcome to FTC Messenger",
            "My Friends" to "Your conversations appear here",
            "FTC Support" to "How can we help you?"
        )

        for ((name, message) in names) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 17, 16, 17)
                setBackgroundColor(Color.rgb(20, 29, 45))
            }

            val nameView = TextView(this).apply {
                text = name
                textSize = 17f
                setTextColor(white)
            }

            val messageView = TextView(this).apply {
                text = message
                textSize = 13f
                setTextColor(gray)
            }

            item.addView(nameView)
            item.addView(messageView)

            val params = LinearLayout.LayoutParams(-1, -2)
            params.topMargin = 12
            root.addView(item, params)
        }

        val spacer = android.view.View(this)
        root.addView(spacer, LinearLayout.LayoutParams(1, 0, 1f))

        val footer = TextView(this).apply {
            text = "HOME        FRIENDS        PROFILE"
            textSize = 14f
            setTextColor(blue)
            gravity = Gravity.CENTER
            setPadding(5, 20, 5, 15)
        }
        root.addView(footer)

        setContentView(root)
    }
}
