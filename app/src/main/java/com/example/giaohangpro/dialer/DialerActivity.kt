package com.example.giaohangpro.dialer

import android.Manifest
import android.app.Activity
import android.widget.ImageView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import com.example.giaohangpro.MainActivity
import com.example.giaohangpro.R
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.ActivityCompat

class DialerActivity : Activity() {
    companion object {
        private const val REQUEST_ROLE_DIALER = 4001
        private const val REQUEST_CALL_PHONE = 4002
        private const val REQUEST_CONTACTS = 4003
        private const val REQUEST_PICK_CONTACT = 4004
        private const val REQUEST_CONTACTS_TAB = 4006

        private val BRAND = Color.rgb(201, 82, 25)
        private val BRAND_DARK = Color.rgb(167, 61, 14)
        private val GREEN = Color.rgb(25, 180, 83)
        private val TEXT = Color.rgb(48, 48, 48)
        private val MUTED = Color.rgb(120, 120, 120)
        private val PAGE = Color.rgb(232, 229, 224)
        private val CARD = Color.rgb(240, 237, 232)
        private val SOFT = Color.rgb(221, 217, 211)
        private val KEY = Color.rgb(214, 210, 204)
        private val STRIP = Color.rgb(216, 212, 206)
        private val BORDER = Color.rgb(175, 169, 161)
    }

    private enum class DialerTab { KEYPAD, RECENTS, CONTACTS }

    private var contactsScreen: DialerContactsView? = null
    private var showingContacts = false
    private lateinit var keypadScreen: View
    private var recentScreen: DialerRecentsView? = null
    private lateinit var number: EditText
    private class SavedNumberCard(val view: View, val name: TextView) {
        fun show(value: String?) {
            name.text = value.orEmpty()
            view.visibility = if (value == null) View.GONE else View.VISIBLE
        }
    }

    private lateinit var customerCard: SavedNumberCard
    private lateinit var androidContactCard: SavedNumberCard
    private lateinit var defaultDialerButton: TextView
    private var pendingCallNumber: String? = null
    private var openContactsAfterPermission = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        window.statusBarColor = BRAND_DARK
        window.navigationBarColor = Color.BLACK

        val incomingPhone = intent?.data?.schemeSpecificPart.orEmpty()
        keypadScreen = buildDialerView(incomingPhone)
        setContentView(withSystemBars(keypadScreen))
        maybeRequestDefaultDialerOnFirstOpen()
        refreshDefaultDialerState()
        refreshCustomer()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        number.setText(intent.data?.schemeSpecificPart.orEmpty())
        number.setSelection(number.text.length)
        showKeypad()
    }

    override fun onResume() {
        super.onResume()
        if (::defaultDialerButton.isInitialized) refreshDefaultDialerState()
    }

    override fun onDestroy() {
        contactsScreen?.dispose()
        super.onDestroy()
    }

    private fun buildDialerView(incomingPhone: String): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PAGE)
        }

        root.addView(buildHeader())

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(16), dp(16), dp(8))
        }
        root.addView(ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            addView(content, android.widget.FrameLayout.LayoutParams(-1, -2))
        }, LinearLayout.LayoutParams(-1, 0, 1f))

        customerCard = savedNumberCard("Khách hàng Giao Hàng Pro", 0xFFFFD0A8.toInt(), BRAND_DARK) {
            openSavedCustomer()
        }
        androidContactCard = savedNumberCard("Danh bạ Android", 0xFFCAD5E2.toInt(), 0xFF305A82.toInt()) {
            val phone = number.text.toString().trim()
            if (phone.isNotEmpty()) showContacts(phone)
        }
        for (card in listOf(customerCard, androidContactCard)) {
            content.addView(card.view, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(7)
            })
        }

        number = EditText(this).apply {
            textSize = 28f
            gravity = Gravity.CENTER
            hint = "Nhập số điện thoại"
            setHintTextColor(Color.rgb(170, 170, 170))
            setTextColor(TEXT)
            inputType = InputType.TYPE_CLASS_PHONE
            setSingleLine(true)
            setText(incomingPhone)
            setSelection(text.length)
            showSoftInputOnFocus = false
            background = rounded(SOFT, dp(18).toFloat(), BORDER, dp(1))
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        content.addView(number, LinearLayout.LayoutParams(-1, dp(64)))

        number.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = refreshCustomer()
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })

        val keypadWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(14), 0, dp(4))
        }
        val keys = listOf(
            listOf("1" to "", "2" to "ABC", "3" to "DEF"),
            listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
            listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
            listOf("*" to "", "0" to "+", "#" to "")
        )
        keys.forEach { row ->
            val rowView = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            row.forEachIndexed { index, (digit, letters) ->
                val key = TextView(this).apply {
                    gravity = Gravity.CENTER
                    text = if (letters.isBlank()) digit else "$digit\n$letters"
                    textSize = 23f
                    setTypeface(typeface, Typeface.BOLD)
                    if (letters.isNotBlank()) text = android.text.SpannableString("$digit\n$letters").apply {
                        setSpan(android.text.style.RelativeSizeSpan(0.62f), 2, length, 0)
                    }
                    setTextColor(TEXT)
                    setLineSpacing(-dp(2).toFloat(), 0.94f)
                    background = rounded(KEY, dp(12).toFloat())
                    setOnClickListener { appendDigit(digit) }
                    setOnLongClickListener {
                        if (digit == "0") {
                            number.append("+")
                            true
                        } else false
                    }
                }
                rowView.addView(key, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                    if (index > 0) marginStart = dp(12)
                })
            }
            keypadWrap.addView(rowView, LinearLayout.LayoutParams(-1, dp(63)))
        }
        content.addView(keypadWrap, LinearLayout.LayoutParams(-1, -2))

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(4))
        }

        val addContact = actionTile(R.drawable.dialer_contact_add, "Thêm liên hệ") { openContacts() }
        actions.addView(addContact, LinearLayout.LayoutParams(0, dp(68), 1f))

        val callButton = ImageView(this).apply {
            setImageResource(com.example.giaohangpro.R.drawable.dialer_phone)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(18), dp(18), dp(18), dp(18))
            contentDescription = "Gọi"
            background = rounded(GREEN, dp(38).toFloat())
            setOnClickListener { placeCall() }
        }
        actions.addView(callButton, LinearLayout.LayoutParams(dp(68), dp(68)).apply {
            marginStart = dp(18)
            marginEnd = dp(18)
        })

        val delete = actionTile(R.drawable.dialer_erase, "Xóa số") {
            val editable = number.text
            if (editable.isNotEmpty()) editable.delete(editable.length - 1, editable.length)
        }.apply {
            setOnLongClickListener {
                number.setText("")
                true
            }
        }
        actions.addView(delete, LinearLayout.LayoutParams(0, dp(68), 1f))
        content.addView(actions, LinearLayout.LayoutParams(-1, -2))

        defaultDialerButton = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 13f
            setSingleLine(true)
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                setAutoSizeTextTypeUniformWithConfiguration(8, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            } else {
                textSize = 9f
            }
            setTextColor(TEXT)
            setPadding(dp(8), dp(5), dp(8), dp(5))
            background = rounded(STRIP, dp(12).toFloat())
            setOnClickListener { requestDialerRole() }
        }
        content.addView(defaultDialerButton, LinearLayout.LayoutParams(-1, dp(34)).apply {
            topMargin = dp(8)
        })

        root.addView(buildBottomNav())
        return root
    }

    private fun buildHeader(caption: String = "◈  GiaoHangPro"): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(14), dp(10))
            background = rounded(BRAND, 0f)
        }

        val title = TextView(this).apply {
            text = caption
            textSize = 21f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
        }
        bar.addView(title, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            gravity = Gravity.CENTER_VERTICAL
        })

        return bar
    }

    private fun buildBottomNav(tab: DialerTab = DialerTab.KEYPAD): View {
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(5), dp(4), dp(6))
            background = rounded(if (tab == DialerTab.CONTACTS) Color.WHITE else PAGE, 0f, BORDER, dp(1))
        }
        fun add(icon: Int, label: String, item: DialerTab, action: () -> Unit) {
            nav.addView(navItem(icon, label, tab == item).apply {
                if (tab != item) setOnClickListener { action() }
            }, LinearLayout.LayoutParams(0, dp(54), 1f))
        }
        add(R.drawable.dialer_keypad, "Bàn phím", DialerTab.KEYPAD, ::showKeypad)
        add(R.drawable.dialer_recents, "Gần đây", DialerTab.RECENTS, ::openRecents)
        add(R.drawable.dialer_person, "Danh bạ", DialerTab.CONTACTS) { showContacts() }
        return nav
    }

    private fun icon(resource: Int, color: Int) = ImageView(this).apply {
        setImageResource(resource)
        setColorFilter(color)
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun navItem(icon: Int, label: String, active: Boolean): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(icon(icon, if (active) BRAND else MUTED), LinearLayout.LayoutParams(dp(22), dp(22)))
            addView(TextView(this@DialerActivity).apply {
                text = label
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(if (active) BRAND else MUTED)
                if (active) setTypeface(typeface, Typeface.BOLD)
            })
        }

    private fun actionTile(icon: Int, label: String, action: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setOnClickListener { action() }
            addView(icon(icon, TEXT), LinearLayout.LayoutParams(dp(29), dp(29)))
            addView(TextView(this@DialerActivity).apply {
                text = label
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(TEXT)
            })
        }

    private fun appendDigit(digit: String) {
        val start = number.selectionStart.coerceAtLeast(0)
        number.text.insert(start, digit)
    }

    private fun savedNumberCard(source: String, labelFill: Int, labelText: Int, onClick: () -> Unit): SavedNumberCard {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(7), dp(12), dp(7))
            background = rounded(0xFFF6EEE0.toInt(), dp(12).toFloat(), BORDER, dp(1))
            visibility = View.GONE
        }
        row.addView(icon(R.drawable.dialer_person, Color.WHITE).apply {
            val inset = dp(8)
            setPadding(inset, inset, inset, inset)
            background = rounded(0xFF2176D7.toInt(), dp(24).toFloat())
        }, LinearLayout.LayoutParams(dp(42), dp(42)))

        val name = TextView(this).apply {
            textSize = 17f
            setTextColor(TEXT)
            setTypeface(typeface, Typeface.BOLD)
            setSingleLine(true)
            ellipsize = TextUtils.TruncateAt.END
            setOnClickListener { onClick() }
        }
        row.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
            addView(name, LinearLayout.LayoutParams(-1, -2))
            addView(TextView(this@DialerActivity).apply {
                text = source
                textSize = 12f
                setTextColor(labelText)
                setTypeface(typeface, Typeface.BOLD)
                background = rounded(labelFill, dp(6).toFloat())
                setPadding(dp(6), dp(1), dp(6), dp(1))
            }, LinearLayout.LayoutParams(-2, -2))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        return SavedNumberCard(row, name)
    }

    private fun openSavedCustomer() {
        val phone = number.text.toString().trim()
        if (phone.isEmpty()) return
        val originalPhone = intent?.data?.schemeSpecificPart.orEmpty()
        val orderCode = intent?.getStringExtra(MainActivity.EXTRA_RETURN_ORDER_CODE)
            ?.takeIf { DialerCustomerLookup.normalize(phone) == DialerCustomerLookup.normalize(originalPhone) }
        startActivity(Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_FOCUS_CUSTOMER_PHONE, phone)
            .putExtra(MainActivity.EXTRA_RETURN_ORDER_CODE, orderCode)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }

    private fun refreshCustomer() {
        if (!::customerCard.isInitialized || !::number.isInitialized) return
        val phone = number.text?.toString().orEmpty()
        val customer = DialerCustomerLookup.find(this, phone)
        val contact = if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
            SystemContactLookup.findByPhone(this, phone)
        else null

        customerCard.show(customer?.name?.ifBlank { "Khách hàng Giao Hàng Pro" })
        androidContactCard.show(contact?.name?.ifBlank { "Liên hệ" })
    }

    private fun maybeRequestDefaultDialerOnFirstOpen() {
        val prefs = getSharedPreferences("giaohangpro_dialer", MODE_PRIVATE)
        if (prefs.getBoolean("asked_default_dialer", false)) return

        val telecom = getSystemService(TelecomManager::class.java)
        if (telecom.defaultDialerPackage == packageName) {
            prefs.edit().putBoolean("asked_default_dialer", true).apply()
            return
        }

        prefs.edit().putBoolean("asked_default_dialer", true).apply()
        requestDialerRole()
    }

    private fun refreshDefaultDialerState() {
        if (!::defaultDialerButton.isInitialized) return
        val telecom = getSystemService(TelecomManager::class.java)
        val isDefault = telecom.defaultDialerPackage == packageName
        defaultDialerButton.visibility = if (isDefault) View.GONE else View.VISIBLE
        defaultDialerButton.text = "Đặt GiaoHangPro làm ứng dụng gọi điện mặc định"
        defaultDialerButton.setTextColor(BRAND)
    }

    private fun requestDialerRole() {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (!roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                startActivityForResult(
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER),
                    REQUEST_ROLE_DIALER
                )
            }
        } else {
            startActivity(
                Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                    .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
            )
        }
    }

    private fun placeCall() {
        val phone = number.text.toString().trim()
        if (phone.isBlank()) return

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            pendingCallNumber = phone
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CALL_PHONE),
                REQUEST_CALL_PHONE
            )
            return
        }

        getSystemService(TelecomManager::class.java)
            .placeCall(Uri.parse("tel:" + Uri.encode(phone)), Bundle())
    }

    private fun openRecents() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_CALL_LOG), 4005)
            return
        }
        if (recentScreen != null) return
        val screen = DialerRecentsView(this, buildHeader("Gần đây"), buildBottomNav(DialerTab.RECENTS), PAGE, KEY, TEXT, MUTED, BORDER, BRAND)
        showingContacts = false
        recentScreen = screen
        setContentView(withSystemBars(screen))
        screen.load()
    }

    private fun showContacts(focusPhone: String? = null) {
        recentScreen = null
        showingContacts = true
        val screen = contactsScreen ?: DialerContactsView(
            this, buildBottomNav(DialerTab.CONTACTS), BRAND,
            onContactsChanged = ::refreshCustomer
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_CONTACTS), REQUEST_CONTACTS_TAB)
        }.also { contactsScreen = it }
        (screen.parent as? android.view.ViewGroup)?.removeView(screen)
        setContentView(withSystemBars(screen))
        if (focusPhone != null) screen.focusPhone(focusPhone)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            screen.load()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_CONTACTS), REQUEST_CONTACTS_TAB)
        }
    }

    private fun showKeypad() {
        showingContacts = false
        recentScreen = null
        (keypadScreen.parent as? android.view.ViewGroup)?.removeView(keypadScreen)
        setContentView(withSystemBars(keypadScreen))
    }

    @Deprecated("Back from recent calls returns to the keypad")
    override fun onBackPressed() {
        if (recentScreen != null || showingContacts) showKeypad() else super.onBackPressed()
    }

    private fun openContacts() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            openContactsAfterPermission = true
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_CONTACTS),
                REQUEST_CONTACTS
            )
            return
        }
        launchContactPicker()
    }

    private fun launchContactPicker() {
        startActivityForResult(
            Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI),
            REQUEST_PICK_CONTACT
        )
    }

    @Deprecated("Deprecated in Android API, kept for minSdk-compatible contact picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_ROLE_DIALER) {
            refreshDefaultDialerState()
            return
        }

        if (requestCode != REQUEST_PICK_CONTACT || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        )
        contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use
            val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            if (numberIndex < 0) return@use
            val selectedPhone = cursor.getString(numberIndex).orEmpty()
            number.setText(selectedPhone)
            number.setSelection(number.text.length)
            refreshCustomer()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED

        when (requestCode) {
            4005 -> if (granted) openRecents()
            REQUEST_CONTACTS_TAB -> if (granted) contactsScreen?.load()
            REQUEST_CALL_PHONE -> {
                if (granted) {
                    pendingCallNumber?.let {
                        number.setText(it)
                        number.setSelection(number.text.length)
                    }
                    pendingCallNumber = null
                    placeCall()
                } else {
                    pendingCallNumber = null
                }
            }

            REQUEST_CONTACTS -> {
                if (granted) {
                    refreshCustomer()
                    if (openContactsAfterPermission) launchContactPicker()
                }
                openContactsAfterPermission = false
            }
        }
    }

    private fun rounded(fill: Int, radius: Float, stroke: Int? = null, strokeWidth: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fill)
            cornerRadius = radius
            if (stroke != null && strokeWidth > 0) setStroke(strokeWidth, stroke)
        }

    private fun withSystemBars(content: android.view.View): android.view.View =
        android.widget.FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(content, android.widget.FrameLayout.LayoutParams(-1, -1))
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                content.layoutParams = (content.layoutParams as android.widget.FrameLayout.LayoutParams).apply {
                    setMargins(bars.left, bars.top, bars.right, bars.bottom)
                }
                insets
            }
        }

    private fun dp(value: Int): Int {
        val metrics = resources.displayMetrics
        val scale = minOf(1f, metrics.widthPixels / (382f * metrics.density),
            resources.configuration.screenHeightDp / 720f)
        return (value * metrics.density * scale).toInt()
    }

}
