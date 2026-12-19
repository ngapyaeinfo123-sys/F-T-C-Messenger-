package com.ftcmessenger.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.media.MediaRecorder
import android.media.MediaPlayer
import android.os.Build
import android.content.pm.PackageManager
import java.io.File
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.storage.FirebaseStorage
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

class ChatActivity : Activity() {
    private lateinit var chatId: String
    private lateinit var chatTitle: String
    private lateinit var messageList: LinearLayout
    private lateinit var messageInput: EditText
    private lateinit var scroll: ScrollView
    private lateinit var sendButton: TextView
    private lateinit var replyPreview: TextView
    private var isGroupChat = false
    private val senderNameCache = mutableMapOf<String, String>()
    private val senderNameLoading = mutableSetOf<String>()
    private var replyId: String? = null
    private var replyBody: String? = null
    private var messagesListener: ListenerRegistration? = null
    private val blue = Color.rgb(35, 120, 255)
    private val bubbleDark = Color.rgb(38, 38, 42)
    private val pickPhoto = 2011
    private val pickVideo = 2012
    private val requestRecordAudio = 2013
    private val MAX_AUDIO_SIZE_BYTES = 10L * 1024L * 1024L
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var isRecordingVoice = false
    private var audioPlayer: MediaPlayer? = null
    private lateinit var voiceButton: TextView
    private val MAX_VIDEO_SIZE_BYTES = 30L * 1024L * 1024L
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        chatId = intent.getStringExtra("chatId") ?: ""
        chatTitle = intent.getStringExtra("chatTitle") ?: "FTC MESSENGER"
        isGroupChat = intent.getBooleanExtra("isGroup", false)
        if (chatId.isEmpty()) { finish(); return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(8), dp(4), dp(12))
        }
        header.addView(TextView(this).apply {
            text = "‹"; textSize = 36f; setTextColor(blue)
            setPadding(dp(8), 0, dp(16), 0); setOnClickListener { finish() }
        })
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(TextView(this).apply {
            text = chatTitle; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        titleBox.addView(TextView(this).apply {
            text = "FTC Messenger"; textSize = 12f; setTextColor(Color.LTGRAY)
        })
        header.addView(titleBox, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(header)

        messageList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }
        scroll = ScrollView(this).apply { isFillViewport = true; addView(messageList) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        replyPreview = TextView(this).apply {
            setTextColor(Color.LTGRAY); textSize = 13f
            setPadding(dp(12), dp(6), dp(12), dp(6)); visibility = android.view.View.GONE
            setOnClickListener { clearReply() }
        }
        root.addView(replyPreview)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(4))
        }
        val attach = TextView(this).apply {
            text = "＋"; textSize = 30f; setTextColor(blue)
            gravity = Gravity.CENTER; setPadding(dp(4), 0, dp(8), 0)
            setOnClickListener {
                AlertDialog.Builder(this@ChatActivity).setTitle("Attach media")
                    .setItems(arrayOf("Photo", "Video")) { _, which ->
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        if (which == 0) {
                            intent.type = "image/*"
                            startActivityForResult(intent, pickPhoto)
                        } else {
                            intent.type = "video/*"
                            startActivityForResult(intent, pickVideo)
                        }
                    }.show()
            }
        }
        messageInput = EditText(this).apply {
            hint = "Message..."; textSize = 16f
            setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            setSingleLine(true)
            filters = arrayOf(android.text.InputFilter.LengthFilter(4000))
            setPadding(dp(16), dp(10), dp(16), dp(10))
            imeOptions = EditorInfo.IME_ACTION_SEND
            background = bubble(bubbleDark, 26f)
        }
        sendButton = TextView(this).apply {
            text = "➤"; textSize = 22f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = bubble(blue, 28f)
            isEnabled = false
            alpha = 0.5f
        }
        bottom.addView(attach, LinearLayout.LayoutParams(dp(42), dp(50)))
        bottom.addView(messageInput, LinearLayout.LayoutParams(0, -2, 1f))
        voiceButton = TextView(this).apply {
            text = "🎙"; textSize = 21f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = bubble(Color.rgb(70, 75, 88), 26f)
            setOnClickListener { toggleVoiceRecording() }
            contentDescription = "Record or send a voice message"
        }
        bottom.addView(voiceButton, LinearLayout.LayoutParams(dp(46), dp(50)).apply { setMargins(dp(6), 0, 0, 0) })
        bottom.addView(sendButton, LinearLayout.LayoutParams(dp(54), dp(50)).apply { setMargins(dp(8), 0, 0, 0) })
        root.addView(bottom)
        setContentView(root)
        messageInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val canSend = !s.isNullOrBlank()
                sendButton.isEnabled = canSend
                sendButton.alpha = if (canSend) 1f else 0.5f
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        messageInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { sendMessage(); true } else false
        }
        sendButton.setOnClickListener { sendMessage() }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestRecordAudio) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) startVoiceRecording()
            else toast("Voice message အတွက် Microphone permission လိုအပ်ပါတယ်")
        }
    }

    private fun toggleVoiceRecording() {
        if (isRecordingVoice) stopVoiceRecordingAndSend()
        else if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), requestRecordAudio)
        } else startVoiceRecording()
    }

    private fun startVoiceRecording() {
        try {
            val file = File(cacheDir, "ftc_voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(64000)
            recorder.setAudioSamplingRate(44100)
            recorder.setMaxDuration(120000)
            recorder.setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED && isRecordingVoice) {
                    stopVoiceRecordingAndSend()
                }
            }
            recorder.setOutputFile(file.absolutePath)
            recorder.prepare()
            recorder.start()
            recordingFile = file
            mediaRecorder = recorder
            isRecordingVoice = true
            voiceButton.text = "■"
            voiceButton.setTextColor(Color.RED)
            toast("အသံသွင်းနေပါပြီ။ ရပ်ရန် ■ ကိုနှိပ်ပါ (အများဆုံး ၂ မိနစ်)")
        } catch (error: Exception) {
            mediaRecorder?.release(); mediaRecorder = null
            recordingFile?.delete(); recordingFile = null
            isRecordingVoice = false
            voiceButton.text = "🎙"; voiceButton.setTextColor(Color.WHITE)
            toast(error.message ?: "အသံသွင်းလို့မရပါ")
        }
    }

    private fun stopVoiceRecordingAndSend() {
        val file = recordingFile
        try { mediaRecorder?.stop() } catch (_: Exception) { file?.delete() }
        mediaRecorder?.release(); mediaRecorder = null
        recordingFile = null
        isRecordingVoice = false
        voiceButton.text = "🎙"; voiceButton.setTextColor(Color.WHITE)
        if (file == null || !file.exists() || file.length() < 1000L) {
            file?.delete(); toast("အသံတိုလွန်းနေပါတယ်။ ထပ်သွင်းကြည့်ပါ"); return
        }
        if (file.length() > MAX_AUDIO_SIZE_BYTES) {
            file.delete(); toast("Voice message က 10 MB ကျော်နေပါတယ်"); return
        }
        uploadVoiceMessage(file)
    }

    private fun uploadVoiceMessage(file: File) {
        val uid = FirebaseManager.currentUid() ?: run { file.delete(); return }
        toast("Voice message ပို့နေပါတယ်...")
        val ref = FirebaseStorage.getInstance().reference
            .child("chat_media/" + chatId + "/" + uid + "/voice_" + System.currentTimeMillis() + ".m4a")
        val metadata = com.google.firebase.storage.StorageMetadata.Builder()
            .setContentType("audio/mp4").build()
        ref.putFile(Uri.fromFile(file), metadata).addOnSuccessListener {
            ref.downloadUrl.addOnSuccessListener { downloadUri ->
                val data = hashMapOf<String, Any>(
                    "senderId" to uid, "text" to "Voice message", "messageType" to "audio",
                    "audioUrl" to downloadUri.toString(), "createdAt" to FieldValue.serverTimestamp(),
                    "seenBy" to listOf(uid)
                )
                FirebaseManager.db.collection("chats").document(chatId).collection("messages")
                    .add(data).addOnSuccessListener {
                        updateChatPreview("Voice message"); toast("Voice message ပို့ပြီးပါပြီ"); file.delete()
                    }.addOnFailureListener { error ->
                        ref.delete(); file.delete(); toast(error.message ?: "Voice message save failed")
                    }
            }.addOnFailureListener { error -> ref.delete(); file.delete(); toast(error.message ?: "Audio link failed") }
        }.addOnFailureListener { error -> file.delete(); toast(error.message ?: "Voice upload failed. Storage Rules ကိုစစ်ပါ") }
    }

    private fun playVoiceMessage(url: String, button: TextView) {
        try {
            audioPlayer?.release(); audioPlayer = null
            button.text = "…"
            val player = MediaPlayer()
            audioPlayer = player
            player.setDataSource(url)
            player.setOnPreparedListener { it.start(); button.text = "⏸" }
            player.setOnCompletionListener { it.release(); if (audioPlayer === it) audioPlayer = null; button.text = "▶ Play voice" }
            player.setOnErrorListener { mp, _, _ -> mp.release(); if (audioPlayer === mp) audioPlayer = null; button.text = "▶ Play voice"; toast("အသံဖိုင်ဖွင့်မရပါ"); true }
            player.prepareAsync()
        } catch (error: Exception) {
            audioPlayer?.release(); audioPlayer = null; button.text = "▶ Play voice"
            toast(error.message ?: "အသံဖိုင်ဖွင့်မရပါ")
        }
    }

    override fun onStart() {
        super.onStart()
        if (::chatId.isInitialized && chatId.isNotEmpty()) loadMessages()
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if ((requestCode == pickPhoto || requestCode == pickVideo) && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            if (requestCode == pickPhoto) {
                val encoded = compressPhoto(uri)
                if (encoded == null) { toast("ဒီပုံကို ပို့လို့မရပါ။ အခြားပုံရွေးပါ။"); return }
                sendImage(encoded)
            } else {
                sendVideo(uri)
            }
        }
    }

    private fun compressPhoto(uri: Uri): String? {
        return try {
            val source = contentResolver.openInputStream(uri) ?: return null
            val original = source.use { BitmapFactory.decodeStream(it) } ?: return null
            val scale = minOf(640f / original.width, 640f / original.height, 1f)
            val resized = Bitmap.createScaledBitmap(original,
                (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1), true)
            val output = ByteArrayOutputStream()
            var encoded: String? = null
            for (quality in listOf(75, 60, 45, 30, 20)) {
                output.reset()
                resized.compress(Bitmap.CompressFormat.JPEG, quality, output)
                if (output.size() <= 560_000) {
                    encoded = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                    break
                }
            }
            if (resized !== original) resized.recycle()
            original.recycle()
            encoded
        } catch (_: Exception) { null }
    }

    private fun sendImage(encoded: String) {
        val uid = FirebaseManager.currentUid() ?: return
        val data = hashMapOf<String, Any>(
            "senderId" to uid, "text" to "Photo", "messageType" to "image",
            "imageBase64" to encoded, "createdAt" to FieldValue.serverTimestamp(),
            "seenBy" to listOf(uid)
        )
        FirebaseManager.db.collection("chats").document(chatId).collection("messages")
            .add(data).addOnSuccessListener { updateChatPreview("Photo") }
            .addOnFailureListener { toast(it.message ?: "Photo send failed") }
    }

    private fun sendVideo(uri: Uri) {
        val uid = FirebaseManager.currentUid() ?: return
        val mime = contentResolver.getType(uri) ?: "video/mp4"
        if (!mime.startsWith("video/")) { toast("Video file မဟုတ်ပါ"); return }

        // Some gallery/document providers do not expose a file length through
        // AssetFileDescriptor. Query OpenableColumns.SIZE first; if unavailable,
        // let Firebase Storage Rules enforce the 30 MB server-side limit.
        val videoSize = try {
            contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else -1L
                } else -1L
            } ?: -1L
        } catch (_: Exception) {
            -1L
        }
        if (videoSize == 0L) {
            toast("Video file ဗလာဖြစ်နေပါတယ်။ အခြားဖိုင်ရွေးပါ။")
            return
        }
        if (videoSize > MAX_VIDEO_SIZE_BYTES) {
            toast("Video က 30 MB ထက်ကြီးနေပါတယ်။ 30 MB အောက်ဖိုင်ရွေးပါ။")
            return
        }

        toast("Video ပို့နေပါတယ်...")
        val ref = FirebaseStorage.getInstance().reference
            .child("chat_media/" + chatId + "/" + uid + "/" + System.currentTimeMillis())
        ref.putFile(uri).addOnSuccessListener {
            ref.downloadUrl.addOnSuccessListener { downloadUri ->
                val data = hashMapOf<String, Any>(
                    "senderId" to uid,
                    "text" to "Video",
                    "messageType" to "video",
                    "videoUrl" to downloadUri.toString(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "seenBy" to listOf(uid)
                )
                FirebaseManager.db.collection("chats").document(chatId).collection("messages")
                    .add(data).addOnSuccessListener {
                        updateChatPreview("Video")
                        toast("Video ပို့ပြီးပါပြီ")
                    }.addOnFailureListener { error ->
                        ref.delete()
                        toast(error.message ?: "Video message save failed. Uploaded file cleanup started.")
                    }
            }.addOnFailureListener { error ->
                ref.delete()
                toast(error.message ?: "Video link failed. Uploaded file cleanup started.")
            }
        }.addOnFailureListener { toast(it.message ?: "Video upload failed. Storage Rules ကို စစ်ပါ") }
    }

    private fun updateChatPreview(preview: String) {
        FirebaseManager.db.collection("chats").document(chatId).update(
            mapOf("lastMessage" to preview, "lastMessageAt" to FieldValue.serverTimestamp())
        )
    }

    private fun clearReply() {
        replyId = null; replyBody = null
        replyPreview.visibility = android.view.View.GONE
    }

    private fun sendMessage() {
        val message = messageInput.text.toString().trim()
        if (message.isEmpty() || !sendButton.isEnabled) return
        sendButton.isEnabled = false
        sendButton.alpha = 0.5f
        FirebaseManager.sendMessage(chatId, message, replyId, replyBody,
            onSuccess = { messageInput.text.clear(); clearReply(); sendButton.isEnabled = false; sendButton.alpha = 0.5f },
            onError = { toast(it); sendButton.isEnabled = messageInput.text.isNotBlank(); sendButton.alpha = if (messageInput.text.isNotBlank()) 1f else 0.5f }
        )
    }

    override fun onStop() {
        if (isRecordingVoice) {
            try { mediaRecorder?.stop() } catch (_: Exception) { }
            mediaRecorder?.release(); mediaRecorder = null
            recordingFile?.delete(); recordingFile = null
            isRecordingVoice = false
            if (::voiceButton.isInitialized) voiceButton.text = "🎙"
        }
        audioPlayer?.release(); audioPlayer = null
        messagesListener?.remove()
        messagesListener = null
        super.onStop()
    }

    private fun loadMessages() {
        messagesListener?.remove()
        messagesListener = FirebaseManager.db.collection("chats").document(chatId)
            .collection("messages").orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { toast(error.message ?: "Message load failed"); return@addSnapshotListener }
                val uid = FirebaseManager.currentUid() ?: return@addSnapshotListener
                // Keep the latest messages in view, but do not pull the user down
                // when they are reading older messages.
                val shouldStickToBottom = !scroll.canScrollVertically(1)
                messageList.removeAllViews()
                if (snapshot == null || snapshot.isEmpty) {
                    messageList.addView(TextView(this).apply {
                        text = "No messages yet. Say hello!"
                        textSize = 15f
                        setTextColor(Color.LTGRAY)
                        gravity = Gravity.CENTER
                        setPadding(20, 24, 20, 24)
                    }, LinearLayout.LayoutParams(-1, -2))
                }
                var lastDayKey: String? = null
                snapshot?.documents?.forEach { doc ->
                    val sender = doc.getString("senderId") ?: ""
                    val text = doc.getString("text") ?: ""
                    val mine = sender == uid
                    val createdAt = doc.getTimestamp("createdAt")?.toDate()
                    if (createdAt != null) {
                        val dayKey = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(createdAt)
                        if (dayKey != lastDayKey) {
                            val dayLabel = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(createdAt)
                            messageList.addView(TextView(this).apply {
                                this.text = dayLabel
                                textSize = 12f
                                setTextColor(Color.LTGRAY)
                                gravity = Gravity.CENTER
                                setPadding(8, dp(12), 8, dp(8))
                            }, LinearLayout.LayoutParams(-1, -2))
                            lastDayKey = dayKey
                        }
                    }
                    val seenBy = doc.get("seenBy") as? List<*> ?: emptyList<Any>()
                    if (!mine && !seenBy.contains(uid)) doc.reference.update("seenBy", FieldValue.arrayUnion(uid))
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = if (mine) Gravity.END else Gravity.START
                        setPadding(4, 4, 4, 2)
                        setOnLongClickListener {
                            showMessageActions(doc.id, text, mine)
                            true
                        }
                    }
                    if (isGroupChat && !mine && sender.isNotBlank()) {
                        val senderLabel = TextView(this).apply {
                            this.text = senderNameCache[sender] ?: "Member"
                            textSize = 12f
                            setTextColor(Color.LTGRAY)
                            setPadding(10, 0, 10, 3)
                        }
                        row.addView(senderLabel)
                        if (!senderNameCache.containsKey(sender) && senderNameLoading.add(sender)) {
                            FirebaseManager.db.collection("users").document(sender).get()
                                .addOnSuccessListener { user ->
                                    val displayName = user.getString("name")
                                        ?.takeIf { it.isNotBlank() }
                                        ?: user.getString("ftcId")
                                        ?: "Member"
                                    senderNameCache[sender] = displayName
                                    senderNameLoading.remove(sender)
                                    senderLabel.text = displayName
                                }
                                .addOnFailureListener { senderNameLoading.remove(sender) }
                        }
                    }
                    val reply = doc.getString("replyText")
                    if (!reply.isNullOrBlank()) row.addView(TextView(this).apply {
                        this.text = "↪ $reply"; textSize = 12f; setTextColor(Color.LTGRAY)
                        setPadding(10, 2, 10, 2)
                    })
                    val imageData = doc.getString("imageBase64")
                    val videoUrl = doc.getString("videoUrl")
                    val audioUrl = doc.getString("audioUrl")
                    val deleted = doc.getBoolean("deleted") == true
                    if (deleted) {
                        row.addView(TextView(this).apply {
                            this.text = "This message was deleted"
                            textSize = 14f
                            setTextColor(Color.LTGRAY)
                            setPadding(14, 10, 14, 10)
                            background = bubble(bubbleDark, 20f)
                        }, LinearLayout.LayoutParams((resources.displayMetrics.widthPixels * 0.72).toInt(), -2))
                    } else if (!audioUrl.isNullOrBlank()) {
                        val play = TextView(this)
                        play.text = "▶ Play voice"
                        play.textSize = 15f
                        play.setTextColor(Color.WHITE)
                        play.setPadding(dp(16), dp(12), dp(16), dp(12))
                        play.background = bubble(if (mine) blue else bubbleDark, 20f)
                        play.setOnClickListener {
                            try {
                                if (audioPlayer?.isPlaying == true) {
                                    audioPlayer?.pause()
                                    play.text = "▶ Resume voice"
                                } else if (audioPlayer != null) {
                                    audioPlayer?.start()
                                    play.text = "⏸"
                                } else {
                                    playVoiceMessage(audioUrl, play)
                                }
                            } catch (_: Exception) {
                                playVoiceMessage(audioUrl, play)
                            }
                        }
                        row.addView(play, LinearLayout.LayoutParams(dp(190), -2))
                    } else if (!videoUrl.isNullOrBlank()) {
                        val video = VideoView(this).apply {
                            setVideoURI(Uri.parse(videoUrl))
                            val controller = MediaController(this@ChatActivity)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setOnPreparedListener { player -> player.isLooping = false }
                            setOnErrorListener { _, _, _ ->
                                toast("Video could not be played")
                                true
                            }
                        }
                        row.addView(video, LinearLayout.LayoutParams(
                            (resources.displayMetrics.widthPixels * 0.72).toInt(), 220))
                    } else if (!imageData.isNullOrBlank()) {
                        try {
                            val bytes = Base64.decode(imageData, Base64.DEFAULT)
                            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bitmap != null) {
                                val imageView = ImageView(this).apply {
                                    setImageBitmap(bitmap)
                                    adjustViewBounds = true
                                    scaleType = ImageView.ScaleType.CENTER_CROP
                                    background = bubble(if (mine) blue else bubbleDark, 16f)
                                    setOnClickListener { showImagePreview(bitmap) }
                                }
                                row.addView(imageView, LinearLayout.LayoutParams(
                                    (resources.displayMetrics.widthPixels * 0.68).toInt(), -2))
                            }
                        } catch (_: Exception) { }
                    } else {
                        row.addView(TextView(this).apply {
                            this.text = text; textSize = 16f; setTextColor(Color.WHITE)
                            setPadding(14, 10, 14, 10)
                            background = bubble(if (mine) blue else bubbleDark, 20f)
                            setOnLongClickListener { showMessageActions(doc.id, text, mine); true }
                        }, LinearLayout.LayoutParams((resources.displayMetrics.widthPixels * 0.72).toInt(), -2))
                    }
                    val reaction = doc.getString("reaction")
                    val status = if (mine && seenBy.size > 1) "Seen" else if (mine) "Sent" else ""
                    val timeLabel = createdAt?.let {
                        SimpleDateFormat("h:mm a", Locale.getDefault()).format(it)
                    } ?: ""
                    val metaText = listOfNotNull(
                        reaction,
                        timeLabel.takeIf { it.isNotEmpty() },
                        status.takeIf { it.isNotEmpty() }
                    ).joinToString("  ")
                    val meta = TextView(this).apply {
                        this.text = metaText
                        textSize = 11f; setTextColor(Color.LTGRAY)
                        gravity = if (mine) Gravity.END else Gravity.START
                        setPadding(8, 2, 8, 2)
                    }
                    if (meta.text.isNotEmpty()) row.addView(meta)
                    messageList.addView(row)
                }
                if (shouldStickToBottom) {
                    scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
                }
            }
    }

    private fun showMessageActions(id: String, text: String, mine: Boolean) {
        val actions = mutableListOf(
            "Reply",
            "React 👍",
            "React ❤️",
            "React 😂",
            "React 😮",
            "React 😢",
            "React 🔥",
            "React 👏"
        )
        if (text.isNotBlank() && text != "Photo" && text != "Video" &&
            text != "This message was deleted") actions.add("Copy text")
        if (mine) actions.add("Delete for everyone")
        AlertDialog.Builder(this).setItems(actions.toTypedArray()) { _, which ->
            when (actions[which]) {
                "Reply" -> {
                    replyId = id; replyBody = text
                    replyPreview.text = "Replying to: $text  (tap to cancel)"
                    replyPreview.visibility = android.view.View.VISIBLE
                    messageInput.requestFocus()
                }
                "React 👍" -> setReaction(id, "👍")
                "React ❤️" -> setReaction(id, "❤️")
                "React 😂" -> setReaction(id, "😂")
                "React 😮" -> setReaction(id, "😮")
                "React 😢" -> setReaction(id, "😢")
                "React 🔥" -> setReaction(id, "🔥")
                "React 👏" -> setReaction(id, "👏")
                "Copy text" -> {
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("FTC Messenger message", text))
                    toast("Message copied")
                }
                "Delete for everyone" -> deleteMessage(id)
            }
        }.show()
    }

    private fun setReaction(id: String, reaction: String) {
        FirebaseManager.db.collection("chats").document(chatId).collection("messages")
            .document(id).update("reaction", reaction)
            .addOnFailureListener { toast(it.message ?: "Reaction failed") }
    }

    private fun deleteMessage(id: String) {
        AlertDialog.Builder(this).setMessage("Delete this message for everyone?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                val messageRef = FirebaseManager.db.collection("chats").document(chatId)
                    .collection("messages").document(id)
                messageRef.get().addOnSuccessListener { snapshot ->
                    val videoUrl = snapshot.getString("videoUrl")
                    val audioUrl = snapshot.getString("audioUrl")
                    messageRef.update(mapOf(
                        "text" to "This message was deleted",
                        "deleted" to true,
                        "imageBase64" to FieldValue.delete(),
                        "videoUrl" to FieldValue.delete(),
                        "audioUrl" to FieldValue.delete()
                    )).addOnSuccessListener {
                        if (!videoUrl.isNullOrBlank() || !audioUrl.isNullOrBlank()) {
                            try {
                                FirebaseStorage.getInstance().getReferenceFromUrl(videoUrl?.takeIf { it.isNotBlank() } ?: audioUrl!!).delete()
                                    .addOnFailureListener { toast("Message deleted; video cleanup may need retry") }
                            } catch (_: Exception) {
                                toast("Message deleted; video cleanup could not start")
                            }
                        }
                    }.addOnFailureListener { toast(it.message ?: "Delete failed") }
                }.addOnFailureListener { toast(it.message ?: "Could not load message") }
            }.show()
    }

    private fun showImagePreview(bitmap: Bitmap) {
        try {
            val dialog = android.app.Dialog(this)
            val preview = ImageView(this).apply {
                setImageBitmap(bitmap)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(Color.BLACK)
                setOnClickListener { dialog.dismiss() }
                contentDescription = "Tap to close image preview"
            }
            dialog.setContentView(preview)
            dialog.window?.setBackgroundDrawableResource(android.R.color.black)
            dialog.show()
            dialog.window?.setLayout(-1, -1)
        } catch (_: Exception) {
            toast("Could not open image")
        }
    }

    private fun bubble(color: Int, radius: Float) =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
