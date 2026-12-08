package com.example.giaohangpro.dialer

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.Toast
import android.view.MotionEvent
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.telecom.Call
import android.telecom.VideoProfile
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.FrameLayout

class InCallActivity : Activity() {
    private var call: Call? = null
    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (call !== this@InCallActivity.call) return
            if (state == Call.STATE_DISCONNECTED) {
                if (GhpInCallService.currentCall === call) finish()
            }
            else if (wasRinging != (state == Call.STATE_RINGING)) renderCall()
        }

        override fun onCallDestroyed(call: Call) {
            if (call === this@InCallActivity.call) finish()
        }
    }
    private var wasRinging = false

    companion object {
        private val DARK = Color.rgb(28, 31, 36)
        private val PANEL = Color.rgb(76, 79, 83)
        private val GREEN = Color.rgb(28, 190, 92)
        private val RED = Color.rgb(237, 62, 55)
        private val MUTED = Color.rgb(196, 196, 196)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        window.statusBarColor = DARK
        window.navigationBarColor = DARK
        observeCurrentCall()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        observeCurrentCall()
    }

    private fun observeCurrentCall() {
        call?.unregisterCallback(callCallback)
        call = GhpInCallService.currentCall
        val current = call
        if (current == null || current.state == Call.STATE_DISCONNECTED) {
            finish()
            return
        }
        current.registerCallback(callCallback)
        renderCall()
    }

    private fun renderCall() {
        wasRinging = call?.state == Call.STATE_RINGING
        setContentView(withSystemBars(buildCallView()))
    }

    override fun onDestroy() {
        call?.unregisterCallback(callCallback)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        if (GhpInCallService.currentCall == null) finish()
    }

    private fun buildCallView(): android.view.View {
        val phone = call?.details?.handle?.schemeSpecificPart.orEmpty()
        val customer = DialerCustomerLookup.find(this, phone)
        val root = CallLayout()
        root.setBackgroundColor(DARK)

        fun label(value: String, color: Int, size: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextColor(color)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * referenceScale())
                if (bold) setTypeface(typeface, Typeface.BOLD)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }

        root.place(label(if (wasRinging) "Cuộc gọi đến" else "Đang gọi...", MUTED, 22), 246, 23, 470, 36)
        root.place(label(phone.ifBlank { "Cuộc gọi" }, Color.WHITE, 46, true), 246, 58, 470, 65)
        if (customer != null) {
            root.place(label(customer.name.ifBlank { "Khách hàng GiaoHangPro" }, Color.WHITE, 30, true), 246, 124, 460, 40)
            if (customer.address.isNotBlank()) {
                root.place(label(customer.address, MUTED, 23).apply { maxLines = 2 }, 246, 166, 460, 42)
            }
        }

        val photo = android.widget.FrameLayout(this).apply {
            background = circle(Color.rgb(69, 73, 80))
            clipToOutline = true
            addView(phoneIcon(), android.widget.FrameLayout.LayoutParams(unit(104), unit(104), Gravity.CENTER))
            if (customer?.photoUri?.isNotBlank() == true) {
                addView(ImageView(this@InCallActivity).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    runCatching { setImageURI(Uri.parse(customer.photoUri)) }
                }, android.widget.FrameLayout.LayoutParams(-1, -1))
            }
        }
        root.place(photo, 246, 220, 178, 178)

        fun control(x: Int, y: Int, icon: Int, title: String, action: () -> Unit) {
            val tile = android.widget.FrameLayout(this).apply {
                contentDescription = title
                setOnClickListener { action() }
                addView(android.widget.FrameLayout(this@InCallActivity).apply {
                    background = circle(PANEL)
                    addView(ImageView(this@InCallActivity).apply {
                        setImageResource(icon)
                        setColorFilter(Color.WHITE)
                    }, android.widget.FrameLayout.LayoutParams(unit(40), unit(40), Gravity.CENTER))
                }, android.widget.FrameLayout.LayoutParams(unit(80), unit(80), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
                addView(label(title, Color.WHITE, 18), android.widget.FrameLayout.LayoutParams(-1, unit(26), Gravity.TOP).apply {
                    topMargin = unit(84)
                })
            }
            root.place(tile, x, y, 146, 110)
        }
        control(99, 421, com.example.giaohangpro.R.drawable.dialer_mic_off, "Tắt tiếng") { GhpInCallService.toggleMute() }
        control(246, 421, com.example.giaohangpro.R.drawable.dialer_keypad, "Bàn phím") { showDtmf() }
        control(393, 421, com.example.giaohangpro.R.drawable.dialer_speaker, "Loa") { GhpInCallService.toggleSpeaker() }
        control(99, 548, com.example.giaohangpro.R.drawable.dialer_add, "Thêm cuộc gọi") {
            val active = call
            if (active?.state == Call.STATE_ACTIVE || active?.state == Call.STATE_HOLDING) {
                startActivity(Intent(this, DialerActivity::class.java))
            }
        }
        control(246, 548, com.example.giaohangpro.R.drawable.dialer_hold, "Giữ cuộc gọi") {
            if (call?.state == Call.STATE_HOLDING) call?.unhold() else call?.hold()
        }
        control(393, 548, com.example.giaohangpro.R.drawable.dialer_note, "Ghi chú") { showNote(phone) }

        if (wasRinging) {
            root.place(bigCallButton(GREEN, "Trả lời") {
                call?.answer(VideoProfile.STATE_AUDIO_ONLY)
            }, 153, 688, 146, 125)
            root.place(bigCallButton(RED, "Từ chối") {
                call?.reject(false, null)
                finish()
            }, 339, 688, 146, 125)
        } else {
            root.place(bigCallButton(RED, "Kết thúc") {
                call?.disconnect()
                finish()
            }, 246, 688, 146, 125)
        }
        return root
    }

    private fun showDtmf() {
        val active = call?.takeIf { it.state == Call.STATE_ACTIVE } ?: run {
            Toast.makeText(this, "Chờ cuộc gọi kết nối để dùng bàn phím", Toast.LENGTH_SHORT).show()
            return
        }
        val keys = GridLayout(this).apply {
            columnCount = 3
            for (digit in "123456789*0#") {
                addView(Button(this@InCallActivity).apply {
                    text = digit.toString()
                    setOnClickListener {
                        active.playDtmfTone(digit)
                        postDelayed({ active.stopDtmfTone() }, 160)
                    }
                    setOnTouchListener { _, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> { active.playDtmfTone(digit); true }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { active.stopDtmfTone(); true }
                            else -> false
                        }
                    }
                }, GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                })
            }
        }
        AlertDialog.Builder(this).setTitle("Bàn phím").setView(keys)
            .setPositiveButton("Đóng", null)
            .setOnDismissListener { active.stopDtmfTone() }
            .show()
    }

    private fun showNote(phone: String) {
        val key = DialerCustomerLookup.normalize(phone)
        if (key.isBlank()) return
        val prefs = getSharedPreferences("dialer_notes", MODE_PRIVATE)
        val field = EditText(this).apply {
            hint = "Nhập ghi chú cho số này"
            setText(prefs.getString(key, ""))
            setSelection(text.length)
        }
        AlertDialog.Builder(this).setTitle("Ghi chú").setView(field)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu") { _, _ ->
                val note = field.text.toString().trim()
                prefs.edit().apply {
                    if (note.isEmpty()) remove(key) else putString(key, note)
                }.apply()
            }.show()
    }

    // Coordinates are from the approved 492 × 856 content area, excluding system bars.
    private inner class CallLayout : FrameLayout(this@InCallActivity) {
        private val positions = mutableListOf<IntArray>()

        fun place(view: android.view.View, centerX: Int, top: Int, width: Int, height: Int) {
            positions.add(intArrayOf(centerX, top, width, height))
            addView(view, LayoutParams(0, 0))
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val width = android.view.View.MeasureSpec.getSize(widthMeasureSpec)
            val height = android.view.View.MeasureSpec.getSize(heightMeasureSpec)
            val sx = width / 492f
            val sy = height / 856f
            val scale = minOf(sx, sy)
            for (i in positions.indices) {
                val (x, y, w, h) = positions[i]
                (getChildAt(i).layoutParams as LayoutParams).apply {
                    this.width = (w * scale).toInt()
                    this.height = (h * scale).toInt()
                    leftMargin = (x * sx - this.width / 2f).toInt()
                    topMargin = (y * sy).toInt()
                }
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }

    private fun referenceScale(): Float {
        val metrics = resources.displayMetrics
        return minOf(metrics.widthPixels / 492f,
            resources.configuration.screenHeightDp * metrics.density / 856f)
    }

    private fun unit(value: Int) = (value * referenceScale()).toInt()

    private fun bigCallButton(color: Int, label: String, action: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setOnClickListener { action() }
            addView(android.widget.FrameLayout(this@InCallActivity).apply {
                background = circle(color)
                addView(phoneIcon().apply {
                    rotation = if (label == "Kết thúc" || label == "Từ chối") 135f else 0f
                }, android.widget.FrameLayout.LayoutParams(unit(55), unit(55), Gravity.CENTER))
            }, LinearLayout.LayoutParams(unit(90), unit(90)))
            addView(TextView(this@InCallActivity).apply {
                text = label
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 19 * referenceScale())
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setPadding(0, unit(5), 0, 0)
            })
        }

    private fun phoneIcon() = ImageView(this).apply {
        setImageResource(com.example.giaohangpro.R.drawable.dialer_phone)
        setColorFilter(Color.WHITE)
        scaleType = ImageView.ScaleType.FIT_CENTER
    }

    private fun circle(color: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }

    private fun withSystemBars(content: android.view.View): android.view.View =
        android.widget.FrameLayout(this).apply {
            setBackgroundColor(DARK)
            addView(content, android.widget.FrameLayout.LayoutParams(-1, -1))
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                content.layoutParams = (content.layoutParams as android.widget.FrameLayout.LayoutParams).apply {
                    setMargins(bars.left, bars.top, bars.right, bars.bottom)
                }
                insets
            }
        }

}
