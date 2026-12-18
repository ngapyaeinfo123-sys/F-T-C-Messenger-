package com.example.wifichat

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.net.InetAddress
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val port = 8988
    private val io = Executors.newCachedThreadPool()
    private var server: ServerSocket? = null
    @Volatile private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private lateinit var log: TextView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var ipInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 87, 160)
        window.navigationBarColor = Color.BLACK

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 14)
            setBackgroundColor(Color.rgb(244, 247, 251))
        }
        val title = TextView(this).apply {
            text = "WIFI CHAT"
            textSize = 25f
            setTextColor(Color.rgb(18, 87, 160))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 14)
        }
        status = TextView(this).apply {
            text = "အရင်ဆုံး ဖုန်းနှစ်လုံးကို WiFi Hotspot တစ်ခုတည်း ချိတ်ပါ"
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(4, 4, 4, 10)
        }
        val hostButton = Button(this).apply { text = "ဒီဖုန်းကို Chat Room လုပ်မယ် (HOST)" }
        hostButton.setOnClickListener { startHost() }

        ipInput = EditText(this).apply {
            hint = "Host IP ဥပမာ 192.168.43.1"
            setSingleLine(true)
            setText("192.168.43.1")
            inputType =  android.text.InputType.TYPE_CLASS_TEXT
        }
        val connectButton = Button(this).apply { text = "သူငယ်ချင်းဖုန်းကို ချိတ်မယ် (CONNECT)" }
        connectButton.setOnClickListener { connectToHost(ipInput.text.toString().trim()) }

        log = TextView(this).apply {
            text = "စကားပြောမှတ်တမ်း ဒီမှာပေါ်မယ်။"
            textSize = 15f
            setTextColor(Color.BLACK)
            setPadding(10, 10, 10, 10)
        }
        val scroll = ScrollView(this).apply {
            addView(log)
            setBackgroundColor(Color.WHITE)
        }
        input = EditText(this).apply {
            hint = "စာရိုက်ပါ..."
            setSingleLine(true)
        }
        val send = Button(this).apply { text = "ပို့မယ်" }
        send.setOnClickListener { sendMessage() }

        root.addView(title)
        root.addView(status)
        root.addView(hostButton)
        root.addView(ipInput)
        root.addView(connectButton)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bottom.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        bottom.addView(send)
        root.addView(bottom)
        setContentView(root)
    }

    private fun addLine(line: String) {
        runOnUiThread {
            log.append("\n$line")
        }
    }

    private fun setStatus(message: String) {
        runOnUiThread { status.text = message }
    }

    private fun startHost() {
        io.execute {
            try {
                server?.close()
                server = ServerSocket(port, 1, InetAddress.getByName("0.0.0.0"))
                setStatus("Chat Room ဖွင့်ထားပြီ။ သူငယ်ချင်းက Host IP နဲ့ Connect လုပ်ပါ။ Port: $port")
                addLine("System: Chat Room စောင့်နေသည်...")
                val accepted = server!!.accept()
                socket = accepted
                setupConnection(accepted)
                addLine("System: သူငယ်ချင်း ချိတ်ဆက်ပြီးပါပြီ။")
            } catch (e: Exception) {
                addLine("System Error: ${e.message}")
                setStatus("Chat Room ဖွင့်မရပါ။")
            }
        }
    }

    private fun connectToHost(host: String) {
        if (host.isBlank()) {
            addLine("System: Host IP ထည့်ပါ။")
            return
        }
        io.execute {
            try {
                val s = Socket(host, port)
                socket = s
                setupConnection(s)
                addLine("System: Host နဲ့ ချိတ်ဆက်ပြီးပါပြီ။")
                setStatus("ချိတ်ဆက်ပြီးပါပြီ။ စာပို့နိုင်ပါပြီ။")
            } catch (e: Exception) {
                addLine("ချိတ်ဆက်မရပါ: ${e.message}")
                setStatus("ချိတ်ဆက်မအောင်မြင်ပါ။ IP နဲ့ Hotspot ကိုစစ်ပါ။")
            }
        }
    }

    private fun setupConnection(s: Socket) {
        writer = PrintWriter(s.getOutputStream(), true)
        io.execute {
            try {
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
                while (true) {
                    val line = reader.readLine() ?: break
                    addLine("သူငယ်ချင်း: $line")
                }
                addLine("System: ချိတ်ဆက်မှု ပြတ်သွားပါပြီ။")
            } catch (e: Exception) {
                addLine("System: Connection ပြတ်သွားပါပြီ။")
            }
        }
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        val w = writer
        if (w == null || socket?.isConnected != true) {
            addLine("System: အရင်ဆုံး ဖုန်းတစ်လုံးနဲ့ ချိတ်ဆက်ပါ။")
            return
        }
        io.execute {
            try {
                w.println(message.replace("\n", " "))
                addLine("မင်း: $message")
                runOnUiThread { input.text.clear() }
            } catch (e: Exception) {
                addLine("စာပို့မရပါ: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        try { socket?.close() } catch (_: Exception) {}
        try { server?.close() } catch (_: Exception) {}
        io.shutdownNow()
        super.onDestroy()
    }
}
