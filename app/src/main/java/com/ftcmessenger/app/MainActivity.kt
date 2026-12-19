package com.ftcmessenger.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.view.Gravity
import android.widget.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import java.io.ByteArrayOutputStream

class MainActivity : Activity() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val blue = Color.rgb(35, 120, 255)
    private val bg = Color.rgb(0, 0, 0)
    private val panel = Color.rgb(32, 32, 32)
    private val secondary = Color.rgb(180, 180, 180)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private lateinit var root: LinearLayout
    private var selectedPhotoBase64: String? = null
    private var profilePhotoView: ImageView? = null

    private val screenHistory = mutableListOf<String>()
    private var currentScreen = ""
    private var restoringScreen = false

    private fun enterScreen(screen: String, homeRoot: Boolean = false) {
        if (!restoringScreen) {
            if (homeRoot) {
                screenHistory.clear()
            } else if (currentScreen.isNotBlank() && currentScreen != screen) {
                screenHistory.add(currentScreen)
            }
        }
        currentScreen = screen
    }

    override fun onBackPressed() {
        if (screenHistory.isEmpty()) {
            if (currentScreen != "HOME" && currentScreen != "LOGIN") {
                restoringScreen = true
                showHome()
                restoringScreen = false
            } else {
                super.onBackPressed()
            }
            return
        }
        val previous = screenHistory.removeAt(screenHistory.lastIndex)
        restoringScreen = true
        when (previous) {
            "HOME" -> showHome()
            "MENU" -> showMenu()
            "PROFILE" -> showProfile()
            "SETTINGS" -> showSettings()
            "FIND_FRIENDS" -> showFindFriends()
            "FRIENDS" -> showFriends()
            "REQUESTS" -> showRequests()
            "CREATE_GROUP" -> showCreateGroup()
            "GROUP_CHATS" -> showGroupChats()
            "LOGIN" -> showLogin()
            else -> showHome()
        }
        restoringScreen = false
    }

    companion object { private const val PICK_IMAGE = 1001; private const val PICK_STORY = 1002 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (auth.currentUser == null) showLogin() else { saveUserProfile(); showHome() }
    }

    private fun setupScreen(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(16))
            setBackgroundColor(bg)
        }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(12))
        }
        val back = TextView(this).apply {
            text = "‹"
            textSize = 38f
            typeface = Typeface.DEFAULT
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(38, 38, 38), 50f)
            isClickable = true
            isFocusable = true
            contentDescription = "Back"
            setOnClickListener { onBackPressed() }
        }
        toolbar.addView(back, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            marginEnd = dp(12)
        })
        val heading = TextView(this).apply {
            text = title; textSize = 23f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(blue); gravity = Gravity.CENTER_VERTICAL
            maxLines = 1
        }
        toolbar.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(toolbar)
        setContentView(root)
    }

    private fun addButton(text: String, action: () -> Unit) {
        val button = Button(this).apply {
            this.text = text; textSize = 17f; setTextColor(Color.WHITE)
            background = rounded(blue, 20f); setOnClickListener { action() }
        }
        root.addView(button, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 6, 0, 6) })
    }

    private fun addText(text: String) {
        root.addView(TextView(this).apply {
            this.text = text; textSize = 18f; setTextColor(Color.WHITE)
            setPadding(8, 12, 8, 12)
        })
    }

    private fun addInput(hintText: String): EditText {
        val input = EditText(this).apply {
            hint = hintText; textSize = 16f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            setPadding(14, 10, 14, 10); background = rounded(panel, 24f)
        }
        root.addView(input, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 6, 0, 6) })
        return input
    }

    private fun rounded(color: Int, radius: Float) =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun showLogin() {
        enterScreen("LOGIN", homeRoot = true)
        val screen = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(4, 10, 28))
        }

        // Large, subtle FTC watermark behind the login panel.
        val watermark = ImageView(this).apply {
            setImageResource(R.drawable.ic_ftc_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
            alpha = 0.13f
            contentDescription = null
        }
        screen.addView(watermark, FrameLayout.LayoutParams(dp(300), dp(300), Gravity.CENTER))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = ScrollView.OVER_SCROLL_NEVER
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(26), dp(24), dp(26))
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_ftc_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "FTC Messenger logo"
        }
        content.addView(logo, LinearLayout.LayoutParams(dp(104), dp(104)).apply {
            gravity = Gravity.CENTER
            bottomMargin = dp(8)
        })

        val brand = TextView(this).apply {
            text = "FTC MESSENGER"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.07f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setShadowLayer(12f, 0f, 0f, Color.rgb(0, 110, 255))
        }
        content.addView(brand, LinearLayout.LayoutParams(-1, -2))

        val tagline = TextView(this).apply {
            text = "Connect • Chat • Share"
            textSize = 14f
            setTextColor(Color.rgb(150, 190, 240))
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(20))
        }
        content.addView(tagline)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(17, 34, 72), Color.rgb(12, 24, 52))
            ).apply {
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.rgb(45, 125, 245))
            }
            elevation = dp(8).toFloat()
        }

        val welcome = TextView(this).apply {
            text = "Welcome Back!"
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        card.addView(welcome)

        val subtitle = TextView(this).apply {
            text = "Login to your account"
            textSize = 14f
            setTextColor(Color.rgb(175, 195, 225))
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(16))
        }
        card.addView(subtitle)

        fun loginField(hintText: String, fieldType: Int): EditText {
            val field = EditText(this).apply {
                hint = hintText
                textSize = 16f
                setTextColor(Color.WHITE)
                setHintTextColor(Color.rgb(165, 180, 210))
                setSingleLine(true)
                inputType = fieldType
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(24, 43, 82))
                    cornerRadius = dp(15).toFloat()
                    setStroke(dp(1), Color.rgb(65, 100, 170))
                }
            }
            card.addView(field, LinearLayout.LayoutParams(-1, dp(56)).apply {
                bottomMargin = dp(12)
            })
            return field
        }

        val email = loginField(
            "Email",
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )
        val password = loginField(
            "Password",
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        )
        var passwordVisible = false
        val passwordToggle = TextView(this).apply {
            text = "Show password"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(80, 180, 255))
            gravity = Gravity.END
            setPadding(0, 0, dp(4), dp(12))
            contentDescription = "Show or hide password"
            setOnClickListener {
                passwordVisible = !passwordVisible
                val cursor = password.selectionStart.coerceAtLeast(0)
                password.transformationMethod = if (passwordVisible) {
                    null
                } else {
                    android.text.method.PasswordTransformationMethod.getInstance()
                }
                password.setSelection(cursor.coerceAtMost(password.text.length))
                text = if (passwordVisible) "Hide password" else "Show password"
            }
        }
        card.addView(passwordToggle, LinearLayout.LayoutParams(-1, -2))

        val forgot = TextView(this).apply {
            text = "Forgot Password?"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(65, 180, 255))
            gravity = Gravity.END
            setPadding(0, dp(2), dp(2), dp(14))
        }
        card.addView(forgot)

        fun actionButton(label: String, primary: Boolean, action: () -> Unit) {
            val button = Button(this).apply {
                text = label
                textSize = 16f
                isAllCaps = false
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                background = if (primary) {
                    GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(Color.rgb(25, 105, 245), Color.rgb(25, 170, 255))
                    ).apply { cornerRadius = dp(28).toFloat() }
                } else {
                    GradientDrawable().apply {
                        setColor(Color.TRANSPARENT)
                        cornerRadius = dp(28).toFloat()
                        setStroke(dp(1), Color.rgb(115, 155, 220))
                    }
                }
                setOnClickListener { action() }
            }
            card.addView(button, LinearLayout.LayoutParams(-1, dp(54)).apply {
                bottomMargin = dp(10)
            })
        }

        actionButton("Login", true) {
            val e = email.text.toString().trim()
            val p = password.text.toString()
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches() || p.isEmpty()) {
                toast("Enter a valid email and password")
                return@actionButton
            }
            auth.signInWithEmailAndPassword(e, p)
                .addOnSuccessListener { saveUserProfile(); showHome() }
                .addOnFailureListener { toast(it.message ?: "Login failed") }
        }

        actionButton("Create Account", false) {
            val e = email.text.toString().trim()
            val p = password.text.toString()
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches() || p.length < 6) {
                toast("Enter a valid email and password (at least 6 characters)")
                return@actionButton
            }
            auth.createUserWithEmailAndPassword(e, p)
                .addOnSuccessListener { saveUserProfile(); showHome() }
                .addOnFailureListener { toast(it.message ?: "Registration failed") }
        }

        forgot.setOnClickListener {
            val e = email.text.toString().trim()
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                toast("အရင် Email မှန်မှန်ထည့်ပါ")
                return@setOnClickListener
            }
            auth.sendPasswordResetEmail(e)
                .addOnSuccessListener { toast("Password reset link ကို Email ပို့ပြီးပါပြီ") }
                .addOnFailureListener { toast(it.message ?: "Password reset email မပို့နိုင်ပါ") }
        }

        content.addView(card, LinearLayout.LayoutParams(-1, -2))
        scroll.addView(content)
        screen.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        setContentView(screen)
    }

    private fun saveUserProfile() {
        val user = auth.currentUser ?: return
        db.collection("users").document(user.uid)
            .set(mapOf("ftcId" to makeFtcId(user.uid)), SetOptions.merge())
    }

    private fun makeFtcId(uid: String) = "FTC" + uid.take(8).uppercase()
    private fun myUid() = auth.currentUser?.uid ?: ""

    private fun showHome() {
        enterScreen("HOME", homeRoot = true)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(18, 18, 18))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(10))
        }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(TextView(this).apply {
            text = "Chats"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        heading.addView(TextView(this).apply {
            text = "FTC MESSENGER"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.16f
            setTextColor(Color.rgb(105, 170, 255))
        })
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        val compose = TextView(this).apply {
            text = "✎"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(48, 48, 48), 50f)
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                marginEnd = dp(10)
            }
            setOnClickListener { showFindFriends() }
        }
        header.addView(compose)
        val myProfile = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            background = rounded(blue, 50f)
            clipToOutline = true
            isClickable = true
            isFocusable = true
            setOnClickListener { showProfile() }
        }
        val myProfilePhoto = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        myProfile.addView(myProfilePhoto, FrameLayout.LayoutParams(-1, -1))
        val myProfileInitial = TextView(this).apply {
            text = "?"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        myProfile.addView(myProfileInitial, FrameLayout.LayoutParams(-1, -1))
        db.collection("users").document(myUid()).get().addOnSuccessListener { me ->
            val displayName = me.getString("name")?.trim().orEmpty()
            myProfileInitial.text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            me.getString("photoBase64")?.takeIf { it.isNotBlank() }?.let {
                showPhoto(myProfilePhoto, it)
                myProfileInitial.visibility = android.view.View.GONE
            }
        }
        header.addView(myProfile)
        root.addView(header)

        val search = EditText(this).apply {
            hint = "⌕  Search Messenger"
            textSize = 19f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setSingleLine(true)
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = rounded(Color.rgb(42, 42, 42), 28f)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(56)).apply {
            setMargins(dp(18), dp(8), dp(18), dp(14))
        })

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(12))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(TextView(this).apply {
            text = "Stories"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(18), dp(8), dp(8), dp(8))
        })

        val storyScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val stories = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(4), dp(12), dp(12))
        }
        storyScroll.addView(stories)
        content.addView(storyScroll)

        val createStory = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), 0, dp(4), 0)
        }
        val ownAvatar = FrameLayout(this).apply {
            background = rounded(Color.rgb(70, 70, 70), 100f)
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
        }
        val ownAvatarPhoto = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(Color.rgb(45, 65, 95), 100f)
            clipToOutline = true
        }
        ownAvatar.addView(ownAvatarPhoto, FrameLayout.LayoutParams(-1, -1))
        val ownAvatarInitial = TextView(this).apply {
            text = "?"
            textSize = 23f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        ownAvatar.addView(ownAvatarInitial, FrameLayout.LayoutParams(-1, -1))
        db.collection("users").document(myUid()).get().addOnSuccessListener { me ->
            val displayName = me.getString("name")?.trim().orEmpty()
            ownAvatarInitial.text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            me.getString("photoBase64")?.takeIf { it.isNotBlank() }?.let {
                showPhoto(ownAvatarPhoto, it)
                ownAvatarInitial.visibility = android.view.View.GONE
            }
        }
        val addStoryBadge = TextView(this).apply {
            text = "+"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(blue, 100f)
            elevation = dp(3).toFloat()
        }
        ownAvatar.addView(addStoryBadge, FrameLayout.LayoutParams(dp(23), dp(23),
            Gravity.BOTTOM or Gravity.END))
        createStory.addView(ownAvatar, LinearLayout.LayoutParams(dp(68), dp(68)))
        createStory.addView(TextView(this).apply {
            text = "Your story"
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 1
            setPadding(0, dp(5), 0, 0)
        }, LinearLayout.LayoutParams(dp(76), -2))
        createStory.setOnClickListener {
            startActivityForResult(
                Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),
                PICK_STORY
            )
        }
        stories.addView(createStory)
        val storyLoading = TextView(this).apply {
            text = "Loading..."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        storyLoading.isClickable = true
        storyLoading.isFocusable = true
        storyLoading.setOnClickListener { showHome() }
        stories.addView(storyLoading, LinearLayout.LayoutParams(dp(76), dp(68)))

        db.collection("stories").whereGreaterThan("expiresAt", java.util.Date()).get()
            .addOnSuccessListener { result ->
                stories.removeView(storyLoading)
                // Show one latest active story per person instead of repeating a circle
                // when the same person has posted more than one story.
                val latestStories = result.documents
                    .filter { !it.getString("ownerUid").isNullOrBlank() }
                    .groupBy { it.getString("ownerUid")!! }
                    .values
                    .mapNotNull { ownerStories ->
                        ownerStories.maxByOrNull { it.getTimestamp("createdAt")?.seconds ?: 0L }
                    }
                    .sortedByDescending { it.getTimestamp("createdAt")?.seconds ?: 0L }

                latestStories.forEach { storyDoc ->
                    val ownerUid = storyDoc.getString("ownerUid") ?: return@forEach
                    db.collection("users").document(ownerUid).get().addOnSuccessListener { user ->
                        val name = user.getString("name") ?: user.getString("ftcId") ?: "Friend"
                        val story = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            gravity = Gravity.CENTER
                            setPadding(dp(4), 0, dp(4), 0)
                        }
                        val avatar = FrameLayout(this).apply {
                            background = rounded(Color.rgb(35, 125, 255), 100f)
                            setPadding(dp(3), dp(3), dp(3), dp(3))
                            clipToOutline = true
                        }
                        val avatarPhoto = ImageView(this).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            background = rounded(Color.rgb(45, 65, 95), 100f)
                            clipToOutline = true
                        }
                        avatar.addView(avatarPhoto, FrameLayout.LayoutParams(-1, -1))
                        val avatarInitial = TextView(this).apply {
                            text = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                            textSize = 23f
                            typeface = Typeface.DEFAULT_BOLD
                            gravity = Gravity.CENTER
                            setTextColor(Color.WHITE)
                        }
                        avatar.addView(avatarInitial, FrameLayout.LayoutParams(-1, -1))
                        storyDoc.getString("photoBase64")?.takeIf { it.isNotBlank() }?.let {
                            showPhoto(avatarPhoto, it)
                            avatarInitial.visibility = android.view.View.GONE
                        }
                        story.addView(avatar, LinearLayout.LayoutParams(dp(68), dp(68)))
                        story.addView(TextView(this).apply {
                            text = name.take(11)
                            textSize = 12f
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                            maxLines = 1
                            setPadding(0, dp(5), 0, 0)
                        }, LinearLayout.LayoutParams(dp(76), -2))
                        story.setOnClickListener {
                            val photo = storyDoc.getString("photoBase64")
                            if (photo.isNullOrBlank()) toast("Story unavailable")
                            else showStory(photo, name)
                        }
                        stories.addView(story)
                    }
                }
            }.addOnFailureListener {
                storyLoading.text = "Stories unavailable · Tap to retry"
                storyLoading.isClickable = true
                storyLoading.isFocusable = true
                storyLoading.setOnClickListener { showHome() }
                toast(it.message ?: "Could not load stories")
            }

        content.addView(TextView(this).apply {
            text = "Messages"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(18), dp(12), dp(8), dp(8))
        })

        val chatLoading = TextView(this).apply {
            text = "Loading chats..."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }
        content.addView(chatLoading)
        val chatList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(chatList)
        val noSearchResults = TextView(this).apply {
            text = "No chats match your search."
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(22), dp(20), dp(22))
            visibility = android.view.View.GONE
        }
        content.addView(noSearchResults)

        fun filterChatRows() {
            val query = search.text.toString().trim().lowercase()
            var visibleRows = 0
            for (i in 0 until chatList.childCount) {
                val row = chatList.getChildAt(i)
                val label = row.tag?.toString()?.lowercase() ?: ""
                val matches = query.isEmpty() || label.contains(query)
                row.visibility = if (matches) android.view.View.VISIBLE else android.view.View.GONE
                if (matches && row.tag != null) visibleRows++
            }
            noSearchResults.visibility = if (query.isNotEmpty() && visibleRows == 0)
                android.view.View.VISIBLE else android.view.View.GONE
        }
        db.collection("chats").whereArrayContains("members", myUid()).get()
            .addOnSuccessListener { result ->
                chatLoading.visibility = android.view.View.GONE
                val chats = result.documents.sortedByDescending {
                    it.getTimestamp("lastMessageAt")?.seconds ?: it.getTimestamp("createdAt")?.seconds ?: 0L
                }
                if (chats.isEmpty()) {
                    chatList.addView(TextView(this).apply {
                        text = "No conversations yet. Find friends to start chatting."
                        textSize = 15f; setTextColor(Color.LTGRAY); setPadding(20, 18, 20, 18)
                    })
                }
                chats.forEach { chat ->
                    val members = chat.get("members") as? List<*>
                    val isGroup = chat.getString("type") == "group"
                    val otherUid = members?.filterIsInstance<String>()?.firstOrNull { it != myUid() }
                    val title = if (isGroup) chat.getString("groupName") ?: "Group" else "Loading..."
                    if (isGroup) {
                        addChatRow(chatList, title, chat.getString("lastMessage") ?: "Group conversation", null) {
                            launchChat(chat.id, title, true)
                        }
                        filterChatRows()
                    } else if (otherUid != null) {
                        db.collection("users").document(otherUid).get().addOnSuccessListener { user ->
                            val name = user.getString("name") ?: user.getString("ftcId") ?: "Friend"
                            addChatRow(chatList, name, chat.getString("lastMessage") ?: "Tap to open conversation", user.getString("photoBase64")) {
                                launchChat(chat.id, name)
                            }
                            filterChatRows()
                        }
                    }
                }
            }.addOnFailureListener {
                chatLoading.text = "Could not load chats · Tap to retry"
                chatLoading.isClickable = true
                chatLoading.isFocusable = true
                chatLoading.setOnClickListener { showHome() }
                toast(it.message ?: "Could not load chats")
            }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterChatRows()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(4, 8, 4, 12)
            setBackgroundColor(Color.rgb(18, 18, 18))
        }
        fun navItem(label: String, action: () -> Unit) {
            nav.addView(TextView(this).apply {
                text = label
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(190, 190, 190))
                setPadding(4, 10, 4, 10)
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        navItem("Chats") { showHome() }
        navItem("Friends") { showFriends() }
        navItem("Requests") { showRequests() }
        navItem("Menu") { showMenu() }
        root.addView(nav)
        setContentView(root)
    }

    private fun addChatRow(parent: LinearLayout, name: String, preview: String, photo: String?, action: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            minimumHeight = dp(82)
            isClickable = true
            isFocusable = true
            contentDescription = "Open chat with $name. $preview"
            tag = "$name $preview"
            setOnClickListener { action() }
        }
        val avatarWrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(64))
            background = rounded(Color.rgb(35, 75, 135), 100f)
            clipToOutline = true
        }
        val avatar = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(Color.rgb(45, 65, 95), 100f)
            clipToOutline = true
        }
        avatarWrap.addView(avatar, FrameLayout.LayoutParams(-1, -1))
        val initials = TextView(this).apply {
            text = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        avatarWrap.addView(initials, FrameLayout.LayoutParams(-1, -1))
        if (!photo.isNullOrBlank()) {
            showPhoto(avatar, photo)
            initials.visibility = android.view.View.GONE
        }
        row.addView(avatarWrap)
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        labels.addView(TextView(this).apply {
            text = name
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        labels.addView(TextView(this).apply {
            text = preview
            textSize = 14f
            setTextColor(Color.rgb(175, 175, 175))
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        parent.addView(row)
    }

    private fun addMenuSection(title: String) {
        root.addView(TextView(this).apply {
            text = title.uppercase()
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setTextColor(Color.rgb(145, 145, 145))
            setPadding(dp(8), dp(18), dp(8), dp(8))
        })
    }

    private fun addMenuRow(icon: String, title: String, subtitle: String, action: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = rounded(Color.rgb(27, 27, 27), 16f)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val iconView = TextView(this).apply {
            text = icon
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(43, 65, 95), 50f)
        }
        row.addView(iconView, LinearLayout.LayoutParams(dp(46), dp(46)).apply {
            marginEnd = dp(12)
        })
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(TextView(this).apply {
            text = title
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            maxLines = 1
        })
        labels.addView(TextView(this).apply {
            text = subtitle
            textSize = 12f
            setTextColor(Color.rgb(165, 165, 165))
            maxLines = 2
        })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(this).apply {
            text = "›"
            textSize = 28f
            setTextColor(Color.rgb(145, 145, 145))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(24), -2))
        root.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(0, dp(4), 0, dp(4))
        })
    }

    private fun showMenu() {
        enterScreen("MENU")
        setupScreen("Menu")
        addMenuSection("Your account")
        addMenuRow("👤", "Profile", "Your photo, name and FTC ID") { showProfile() }
        addMenuSection("Connect")
        addMenuRow("🔎", "Find friends", "Search people using their FTC ID") { showFindFriends() }
        addMenuRow("👥", "Friend requests", "View and respond to requests") { showRequests() }
        addMenuRow("💬", "Group chats", "Open your group conversations") { showGroupChats() }
        addMenuRow("＋", "Create group", "Start a group conversation") { showCreateGroup() }
        addMenuSection("Preferences")
        addMenuRow("⚙", "Settings & privacy", "Account and app information") { showSettings() }
        addMenuRow("↪", "Log out", "Sign out of this account") {
            android.app.AlertDialog.Builder(this)
                .setTitle("Log out?")
                .setMessage("Are you sure you want to log out of FTC Messenger?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out") { _, _ ->
                    auth.signOut()
                    screenHistory.clear()
                    showLogin()
                }.show()
        }
    }

    private fun showSettings() {
        enterScreen("SETTINGS")
        setupScreen("Settings & privacy")
        addMenuSection("Account")
        addMenuRow("👤", "Profile", "Edit your name, photo and bio") { showProfile() }
        addMenuSection("Privacy and safety")
        val privacyInfo = TextView(this).apply {
            text = "Blocked-user controls are not available yet in this version."
            textSize = 14f
            setTextColor(Color.rgb(190, 190, 190))
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(Color.rgb(27, 27, 27), 16f)
        }
        root.addView(privacyInfo, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(0, dp(4), 0, dp(4))
        })
        addMenuSection("About")
        root.addView(TextView(this).apply {
            text = "FTC Messenger  ·  Version 1.0"
            textSize = 14f
            setTextColor(Color.rgb(170, 170, 170))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        })
    }

    private fun showProfile() {
        enterScreen("PROFILE")
        setupScreen("MY PROFILE")
        val photo = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(180), dp(180)).apply {
                gravity = Gravity.CENTER; setMargins(0, dp(10), 0, dp(10))
            }
            setBackground(rounded(Color.LTGRAY, 90f)); scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
        }
        profilePhotoView = photo
        root.addView(photo)

        val ftcIdRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(8), dp(8))
            background = rounded(Color.rgb(28, 42, 66), 18f)
        }
        val ftcIdLabel = TextView(this).apply {
            text = "FTC ID  •  Loading..."
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(6), dp(8), dp(6), dp(8))
        }
        ftcIdRow.addView(ftcIdLabel, LinearLayout.LayoutParams(0, -2, 1f))
        val copyIdButton = TextView(this).apply {
            text = "COPY"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = rounded(blue, 18f)
            setOnClickListener {
                val id = ftcIdLabel.tag?.toString().orEmpty()
                if (id.isNotBlank()) {
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("FTC ID", id))
                    toast("FTC ID copied")
                } else toast("FTC ID မရသေးပါ")
            }
        }
        ftcIdRow.addView(copyIdButton)
        root.addView(ftcIdRow, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(0, dp(8), 0, dp(14))
        })

        val nameInput = addInput("Your name")
        val bioInput = addInput("Your bio")
        bioInput.filters = arrayOf(android.text.InputFilter.LengthFilter(160))

        db.collection("users").document(myUid()).get().addOnSuccessListener { user ->
            val ftcId = user.getString("ftcId")?.takeIf { it.isNotBlank() } ?: makeFtcId(myUid())
            ftcIdLabel.text = "FTC ID  •  $ftcId"
            ftcIdLabel.tag = ftcId
            nameInput.setText(user.getString("name") ?: "")
            bioInput.setText(user.getString("bio") ?: "")
            user.getString("photoBase64")?.takeIf { it.isNotEmpty() }?.let { showPhoto(photo, it) }
        }.addOnFailureListener { toast(it.message ?: "Could not load profile") }

        addButton("CHOOSE PHOTO") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), PICK_IMAGE)
        }
        addButton("SAVE PROFILE") {
            val name = nameInput.text.toString().trim()
            val bio = bioInput.text.toString().trim()
            if (name.isEmpty()) { toast("နာမည်ထည့်ပေးပါ"); nameInput.requestFocus(); return@addButton }
            if (name.length > 40) { toast("နာမည်ကို စာလုံး ၄၀ ထက်မပိုစေရပါ"); return@addButton }
            if (bio.length > 160) { toast("Bio ကို စာလုံး ၁၆၀ ထက်မပိုစေရပါ"); return@addButton }
            val data = hashMapOf<String, Any>("name" to name, "bio" to bio)
            selectedPhotoBase64?.let { data["photoBase64"] = it }
            db.collection("users").document(myUid()).set(data, SetOptions.merge())
                .addOnSuccessListener { selectedPhotoBase64 = null; toast("Profile saved"); showHome() }
                .addOnFailureListener { toast(it.message ?: "Save failed") }
        }
        addButton("BACK") { showHome() }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if ((requestCode == PICK_IMAGE || requestCode == PICK_STORY) && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                val encoded = if (requestCode == PICK_STORY) compressPhoto(uri, 480) else compressPhoto(uri)
                if (encoded == null) { toast("Photo cannot be read"); return }
                if (requestCode == PICK_STORY) {
                    if (encoded.length > 140000) {
                        toast("ပုံအရွယ်အစားကြီးနေပါတယ်။ အခြားပုံတစ်ပုံရွေးပါ။")
                        return
                    }
                    toast("Story တင်နေပါတယ်...")
                    db.collection("stories").add(mapOf(
                        "ownerUid" to myUid(),
                        "photoBase64" to encoded,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "expiresAt" to java.util.Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L)
                    )).addOnSuccessListener {
                        toast("Story ကို ၂၄ နာရီအတွက် တင်ပြီးပါပြီ")
                        showHome()
                    }.addOnFailureListener { error ->
                        val message = error.message ?: "Story upload failed"
                        if (message.contains("PERMISSION_DENIED", ignoreCase = true) ||
                            message.contains("permission", ignoreCase = true)) {
                            toast("Firebase Console ထဲက Firestore Rules ကို Publish လုပ်ဖို့လိုပါတယ်")
                        } else {
                            toast("Story မတင်နိုင်ပါ: $message")
                        }
                    }
                } else {
                    selectedPhotoBase64 = encoded
                    profilePhotoView?.let { showPhoto(it, encoded) }
                    toast("Photo selected. Press SAVE PROFILE")
                }
            } catch (e: Exception) { toast("Photo error: ${e.message}") }
        }
    }

    private fun compressPhoto(uri: Uri, targetSide: Int = 160): String? {
        // Decode using ImageDecoder on Android 9+ (supports more gallery formats),
        // with BitmapFactory as a fallback for older Android versions.
        val bitmap = try {
            if (Build.VERSION.SDK_INT >= 28) {
                val source = ImageDecoder.createSource(contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxSide = maxOf(info.size.width, info.size.height)
                    if (maxSide > 1024) {
                        val ratio = 1024f / maxSide
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.isMutableRequired = true
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                } ?: return null
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
                var sample = 1
                while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 1024) {
                    sample *= 2
                }
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                } ?: return null
            }
        } catch (_: Exception) {
            return null
        } ?: return null

        try {
            val scale = minOf(targetSide.toFloat() / bitmap.width, targetSide.toFloat() / bitmap.height, 1f)
            val resized = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
            try {
                for (quality in listOf(35, 25, 15, 10, 5)) {
                    val output = ByteArrayOutputStream()
                    resized.compress(Bitmap.CompressFormat.JPEG, quality, output)
                    if (output.size() <= 100_000) {
                        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                    }
                }
                return null
            } finally {
                if (resized !== bitmap) resized.recycle()
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun showStory(base64: String, ownerName: String) {
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: run {
                toast("Could not open story"); return
            }
            val dialog = android.app.Dialog(this)
            val storyRoot = android.widget.FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
            }
            val image = ImageView(this).apply {
                setImageBitmap(bitmap)
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = false
                contentDescription = "$ownerName story"
            }
            storyRoot.addView(image, android.widget.FrameLayout.LayoutParams(-1, -1))
            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(22), dp(14), dp(12))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.argb(150, 0, 0, 0), Color.TRANSPARENT)
                )
            }
            val avatar = TextView(this).apply {
                text = ownerName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = rounded(Color.rgb(35, 105, 210), 50f)
            }
            header.addView(avatar, LinearLayout.LayoutParams(dp(42), dp(42)))
            val owner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), 0, 0, 0)
            }
            owner.addView(TextView(this).apply {
                text = ownerName
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setShadowLayer(5f, 1f, 1f, Color.BLACK)
                maxLines = 1
            })
            owner.addView(TextView(this).apply {
                text = "FTC MESSENGER STORY"
                textSize = 10f
                letterSpacing = 0.08f
                setTextColor(Color.rgb(205, 215, 230))
            })
            header.addView(owner, LinearLayout.LayoutParams(0, -2, 1f))
            val close = TextView(this).apply {
                text = "✕"
                textSize = 23f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = rounded(Color.rgb(75, 75, 75), 50f)
                elevation = dp(3).toFloat()
                setOnClickListener { dialog.dismiss() }
            }
            header.addView(close, LinearLayout.LayoutParams(dp(42), dp(42)))
            storyRoot.addView(header, android.widget.FrameLayout.LayoutParams(-1, dp(82),
                Gravity.TOP or Gravity.START))
            dialog.setContentView(storyRoot)
            dialog.window?.setBackgroundDrawableResource(android.R.color.black)
            dialog.window?.setLayout(-1, -1)
            dialog.show()
            dialog.window?.setLayout(-1, -1)
        } catch (_: Exception) { toast("Could not open story") }
    }

    private fun showPhoto(view: ImageView, base64: String) {
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { view.setImageBitmap(it) }
        } catch (_: Exception) { }
    }

    private fun showFindFriends() {
        enterScreen("FIND_FRIENDS")
        setupScreen("FIND FRIENDS")
        val input = addInput("Enter FTC ID")
        addButton("SEARCH") {
            val id = input.text.toString().trim().uppercase()
            if (id.isEmpty()) { toast("Enter FTC ID"); return@addButton }
            db.collection("users").whereEqualTo("ftcId", id).get()
                .addOnSuccessListener { result ->
                    val friend = result.documents.firstOrNull { it.id != myUid() }
                    if (friend == null) toast("User not found") else {
                        val friendUid = friend.id
                        val friendId = friend.getString("ftcId") ?: id
                        val friendName = friend.getString("name") ?: friendId
                        android.app.AlertDialog.Builder(this).setTitle("Friend found")
                            .setMessage("$friendName\n$friendId")
                            .setPositiveButton("SEND REQUEST") { _, _ -> sendFriendRequest(friendUid) }
                            .setNegativeButton("CANCEL", null).show()
                    }
                }.addOnFailureListener { toast(it.message ?: "Search failed") }
        }
        addButton("BACK") { showHome() }
    }

    private fun sendFriendRequest(friendUid: String) {
        val uid = myUid()
        if (uid.isEmpty() || friendUid == uid) return
        val requestId = "${uid}_${friendUid}"
        val data = mapOf("fromUid" to uid, "toUid" to friendUid, "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp())
        val requestRef = db.collection("friendRequests").document(requestId)
        val friendshipId = listOf(uid, friendUid).sorted().joinToString("_")
        db.collection("friendships").document(friendshipId).get()
            .addOnSuccessListener { friendship ->
                if (friendship.exists()) {
                    toast("You are already friends")
                    return@addOnSuccessListener
                }
                val incomingRef = db.collection("friendRequests").document("${friendUid}_${uid}")
                incomingRef.get().addOnSuccessListener { incoming ->
                    if (incoming.exists() && incoming.getString("status") == "pending") {
                        toast("This person has already sent you a request. Check Requests.")
                        return@addOnSuccessListener
                    }
                    requestRef.get().addOnSuccessListener { existing ->
                        if (!existing.exists()) {
                            requestRef.set(data)
                                .addOnSuccessListener { toast("Friend request sent") }
                                .addOnFailureListener { toast(it.message ?: "Request failed") }
                        } else {
                            when (existing.getString("status")) {
                                "rejected" -> {
                                    // The original sender may retry after the recipient rejected
                                    // the previous request. Rules allow the sender to delete it.
                                    requestRef.delete().addOnSuccessListener {
                                        requestRef.set(data)
                                            .addOnSuccessListener { toast("Friend request sent again") }
                                            .addOnFailureListener { toast(it.message ?: "Request failed") }
                                    }.addOnFailureListener { toast(it.message ?: "Could not retry request") }
                                }
                                "accepted" -> toast("You are already friends")
                                else -> toast("Friend request already pending")
                            }
                        }
                    }.addOnFailureListener { toast(it.message ?: "Request failed") }
                }.addOnFailureListener { toast(it.message ?: "Could not check incoming request") }
            }.addOnFailureListener { toast(it.message ?: "Could not check friendship") }
    }

    private fun showRequests() {
        enterScreen("REQUESTS")
        setupScreen("FRIEND REQUESTS")
        addText("People who want to connect with you")
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val loading = TextView(this).apply {
            text = "Loading requests..."
            textSize = 14f; setTextColor(secondary)
            setPadding(dp(12), dp(18), dp(12), dp(18))
        }
        list.addView(loading)
        db.collection("friendRequests").whereEqualTo("toUid", myUid())
            .whereEqualTo("status", "pending").get().addOnSuccessListener { result ->
                list.removeAllViews()
                if (result.isEmpty) {
                    list.addView(TextView(this).apply {
                        text = "No pending requests"
                        textSize = 15f; setTextColor(Color.LTGRAY)
                        setPadding(dp(12), dp(18), dp(12), dp(18))
                    })
                }
                result.documents.forEach { doc ->
                    val fromUid = doc.getString("fromUid") ?: return@forEach
                    db.collection("users").document(fromUid).get().addOnSuccessListener { user ->
                        val ftcId = user.getString("ftcId") ?: "Unknown"
                        val name = user.getString("name") ?: ftcId
                        val card = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(14), dp(12), dp(14), dp(12))
                            background = rounded(Color.rgb(38, 38, 38), 14f)
                        }
                        card.addView(TextView(this).apply {
                            text = "$name\n$ftcId"
                            textSize = 16f; setTextColor(Color.WHITE)
                        })
                        val actions = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                        }
                        val accept = TextView(this).apply {
                            text = "ACCEPT"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.WHITE); gravity = Gravity.CENTER
                            setPadding(dp(16), dp(10), dp(16), dp(10))
                            background = rounded(blue, 22f)
                            setOnClickListener { acceptRequest(doc.id, fromUid) }
                        }
                        val reject = TextView(this).apply {
                            text = "REJECT"; textSize = 14f; typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.LTGRAY); gravity = Gravity.CENTER
                            setPadding(dp(16), dp(10), dp(16), dp(10))
                            setOnClickListener {
                                doc.reference.update("status", "rejected").addOnSuccessListener {
                                    toast("Request rejected"); showRequests()
                                }.addOnFailureListener { toast(it.message ?: "Reject failed") }
                            }
                        }
                        actions.addView(accept)
                        actions.addView(reject, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) })
                        card.addView(actions)
                        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                            setMargins(dp(8), dp(6), dp(8), dp(6))
                        })
                    }.addOnFailureListener { toast(it.message ?: "Could not load user") }
                }
            }.addOnFailureListener { toast(it.message ?: "Could not load requests") }
        addButton("BACK") { showHome() }
    }

    private fun acceptRequest(requestId: String, fromUid: String) {
        val uid = myUid()
        val members = listOf(uid, fromUid).sorted()
        val friendshipId = members.joinToString("_")
        val batch = db.batch()
        batch.update(db.collection("friendRequests").document(requestId),
            mapOf("status" to "accepted", "respondedAt" to FieldValue.serverTimestamp()))
        batch.set(db.collection("friendships").document(friendshipId),
            mapOf("members" to members, "requestId" to requestId, "createdAt" to FieldValue.serverTimestamp()))
        batch.commit().addOnSuccessListener { toast("Friend added"); showRequests() }
            .addOnFailureListener { toast(it.message ?: "Could not accept request") }
    }

    private fun showFriends() {
        enterScreen("FRIENDS")
        setupScreen("MY FRIENDS")
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val loading = TextView(this).apply {
            text = "Loading friends..."
            textSize = 14f; setTextColor(secondary)
            setPadding(dp(12), dp(18), dp(12), dp(18))
        }
        list.addView(loading)
        db.collection("friendships").whereArrayContains("members", myUid()).get()
            .addOnSuccessListener { result ->
                list.removeAllViews()
                if (result.isEmpty) {
                    list.addView(TextView(this).apply {
                        text = "No friends yet. Find people using their FTC ID."
                        textSize = 15f; setTextColor(Color.LTGRAY)
                        setPadding(dp(12), dp(18), dp(12), dp(18))
                    })
                }
                result.documents.forEach { doc ->
                    val members = doc.get("members") as? List<*>
                    val friendUid = members?.filterIsInstance<String>()?.firstOrNull { it != myUid() } ?: return@forEach
                    db.collection("users").document(friendUid).get().addOnSuccessListener { user ->
                        val id = user.getString("ftcId") ?: "Friend"
                        val name = user.getString("name") ?: id
                        val card = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            setPadding(dp(12), dp(10), dp(12), dp(10))
                            background = rounded(Color.rgb(38, 38, 38), 14f)
                        }
                        val avatar = FrameLayout(this).apply {
                            background = rounded(Color.rgb(55, 75, 105), 28f)
                            clipToOutline = true
                        }
                        val image = ImageView(this).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                        }
                        avatar.addView(image, FrameLayout.LayoutParams(-1, -1))
                        val initials = TextView(this).apply {
                            text = name.trim().firstOrNull()?.uppercase() ?: "?"
                            textSize = 22f
                            typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                        }
                        avatar.addView(initials, FrameLayout.LayoutParams(-1, -1))
                        user.getString("photoBase64")?.takeIf { it.isNotEmpty() }?.let {
                            showPhoto(image, it)
                            initials.visibility = android.view.View.GONE
                        }
                        card.addView(avatar, LinearLayout.LayoutParams(dp(56), dp(56)))
                        card.addView(TextView(this).apply {
                            text = "$name\n$id"; textSize = 15f
                            setTextColor(Color.WHITE); setPadding(dp(12), 0, dp(8), 0)
                        }, LinearLayout.LayoutParams(0, -2, 1f))
                        val open = TextView(this).apply {
                            text = "CHAT"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD
                            setTextColor(Color.WHITE); gravity = Gravity.CENTER
                            setPadding(dp(14), dp(10), dp(14), dp(10))
                            background = rounded(blue, 22f)
                            setOnClickListener { openDirectChat(friendUid, name) }
                        }
                        card.addView(open)
                        list.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                            setMargins(dp(8), dp(6), dp(8), dp(6))
                        })
                    }.addOnFailureListener { toast(it.message ?: "Could not load friend") }
                }
            }.addOnFailureListener { toast(it.message ?: "Could not load friends") }
        addButton("BACK") { showHome() }
    }

    private fun openDirectChat(friendUid: String, friendName: String) {
        val members = listOf(myUid(), friendUid).sorted()
        val chatId = members.joinToString("_")
        val ref = db.collection("chats").document(chatId)
        ref.get().addOnSuccessListener { doc ->
            if (doc.exists()) launchChat(chatId, friendName) else
                ref.set(mapOf("members" to members, "type" to "direct",
                    "createdAt" to FieldValue.serverTimestamp()))
                    .addOnSuccessListener { launchChat(chatId, friendName) }
                    .addOnFailureListener { toast(it.message ?: "Could not open chat") }
        }.addOnFailureListener { toast(it.message ?: "Could not open chat") }
    }

    private fun showCreateGroup() {
        enterScreen("CREATE_GROUP")
        setupScreen("CREATE GROUP")
        val groupName = addInput("Group name")
        groupName.filters = arrayOf(android.text.InputFilter.LengthFilter(40))

        val selectedFriends = mutableSetOf<String>()
        val selectedCount = TextView(this).apply {
            text = "Selected: 0"
            textSize = 14f
            setTextColor(blue)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        root.addView(selectedCount)

        val loading = TextView(this).apply {
            text = "Loading friends..."
            textSize = 14f
            setTextColor(secondary)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        root.addView(loading)

        val friendList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        val friendScroll = ScrollView(this).apply {
            isFillViewport = true
            addView(friendList)
        }
        root.addView(friendScroll, LinearLayout.LayoutParams(-1, 0, 1f))

        db.collection("friendships").whereArrayContains("members", myUid()).get()
            .addOnSuccessListener { result ->
                val friendUids = result.documents.mapNotNull { doc ->
                    (doc.get("members") as? List<*>)?.filterIsInstance<String>()
                        ?.firstOrNull { it != myUid() }
                }.distinct()

                if (friendUids.isEmpty()) {
                    loading.text = "No friends yet. Add friends before creating a group."
                    return@addOnSuccessListener
                }

                loading.text = "Choose friends to add"
                var loadedCount = 0
                friendUids.forEach { friendUid ->
                    db.collection("users").document(friendUid).get()
                        .addOnSuccessListener { user ->
                            val displayName = user.getString("name")
                                ?.takeIf { it.isNotBlank() }
                                ?: user.getString("ftcId")
                                ?: "Friend"

                            val card = LinearLayout(this).apply {
                                orientation = LinearLayout.HORIZONTAL
                                gravity = Gravity.CENTER_VERTICAL
                                setPadding(dp(12), dp(8), dp(12), dp(8))
                                background = rounded(panel, 16f)
                            }
                            val checkBox = CheckBox(this).apply {
                                text = displayName
                                textSize = 16f
                                setTextColor(Color.WHITE)
                                buttonTintList = android.content.res.ColorStateList.valueOf(blue)
                                setOnCheckedChangeListener { _, checked ->
                                    if (checked) selectedFriends.add(friendUid)
                                    else selectedFriends.remove(friendUid)
                                    selectedCount.text = "Selected: ${selectedFriends.size}"
                                }
                            }
                            card.addView(checkBox, LinearLayout.LayoutParams(-1, -2))
                            friendList.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                                setMargins(0, dp(4), 0, dp(4))
                            })
                        }
                        .addOnFailureListener { /* Skip unavailable friend profile; continue loading others. */ }
                        .addOnCompleteListener {
                            loadedCount++
                            if (loadedCount == friendUids.size && friendList.childCount == 0) {
                                loading.text = "Could not load friend profiles. Try again."
                            } else if (loadedCount == friendUids.size) {
                                loading.text = "Select one or more friends"
                            }
                        }
                }
            }
            .addOnFailureListener {
                loading.text = "Could not load friends. Check your connection and try again."
                toast(it.message ?: "Could not load friends")
            }

        addButton("CREATE GROUP") {
            val name = groupName.text.toString().trim()
            if (name.isEmpty()) { toast("Enter group name"); return@addButton }
            if (selectedFriends.isEmpty()) { toast("Select at least one friend"); return@addButton }
            createGroup(name, selectedFriends.toList())
        }
        addButton("BACK") { showHome() }
    }

    private fun createGroup(name: String, friendUids: List<String>) {
        val uid = myUid()
        val members = (friendUids + uid).distinct()
        if (members.size > 50) { toast("A group can have up to 50 members"); return }
        val groupRef = db.collection("chats").document()
        val data = mapOf("members" to members, "type" to "group", "groupName" to name,
            "createdBy" to uid, "createdAt" to FieldValue.serverTimestamp())
        groupRef.set(data).addOnSuccessListener { toast("Group created"); launchChat(groupRef.id, name, true) }
            .addOnFailureListener { toast(it.message ?: "Group creation failed") }
    }

    private fun showGroupChats() {
        enterScreen("GROUP_CHATS")
        setupScreen("MY GROUP CHATS")
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(list)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val loading = TextView(this).apply {
            text = "Loading group chats..."
            textSize = 14f
            setTextColor(secondary)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        list.addView(loading)

        db.collection("chats").whereArrayContains("members", myUid()).get()
            .addOnSuccessListener { result ->
                val groups = result.documents
                    .filter { it.getString("type") == "group" }
                    .sortedByDescending { it.getTimestamp("lastMessageAt")?.toDate()?.time ?: it.getTimestamp("createdAt")?.toDate()?.time ?: 0L }

                list.removeAllViews()
                if (groups.isEmpty()) {
                    list.addView(TextView(this).apply {
                        text = "No group chats yet. Create a group to start chatting."
                        textSize = 15f
                        setTextColor(Color.LTGRAY)
                        setPadding(dp(12), dp(20), dp(12), dp(20))
                    })
                }

                groups.forEach { doc ->
                    val name = doc.getString("groupName")?.takeIf { it.isNotBlank() } ?: "Group"
                    val preview = doc.getString("lastMessage")?.takeIf { it.isNotBlank() } ?: "Tap to start chatting"
                    val memberCount = (doc.get("members") as? List<*>)?.size ?: 0
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(14), dp(12), dp(14), dp(12))
                        background = rounded(panel, 16f)
                        isClickable = true
                        isFocusable = true
                        setOnClickListener { launchChat(doc.id, name, true) }
                    }
                    val avatar = TextView(this).apply {
                        text = "👥"
                        textSize = 25f
                        gravity = Gravity.CENTER
                        setBackground(rounded(Color.rgb(55, 75, 105), 30f))
                    }
                    card.addView(avatar, LinearLayout.LayoutParams(dp(54), dp(54)))
                    val details = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), 0, dp(8), 0)
                    }
                    details.addView(TextView(this).apply {
                        text = name
                        textSize = 16f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        maxLines = 1
                    })
                    details.addView(TextView(this).apply {
                        text = preview
                        textSize = 13f
                        setTextColor(secondary)
                        maxLines = 1
                    })
                    details.addView(TextView(this).apply {
                        text = "$memberCount members"
                        textSize = 11f
                        setTextColor(Color.GRAY)
                    })
                    card.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
                    list.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                        setMargins(dp(6), dp(5), dp(6), dp(5))
                    })
                }
            }.addOnFailureListener {
                loading.text = "Could not load group chats. Check your connection and try again."
                toast(it.message ?: "Could not load groups")
            }
        addButton("CREATE GROUP") { showCreateGroup() }
        addButton("BACK") { showHome() }
    }

    private fun launchChat(chatId: String, title: String, isGroup: Boolean = false) {
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra("chatId", chatId)
        intent.putExtra("chatTitle", title)
        intent.putExtra("isGroup", isGroup)
        startActivity(intent)
    }
}
