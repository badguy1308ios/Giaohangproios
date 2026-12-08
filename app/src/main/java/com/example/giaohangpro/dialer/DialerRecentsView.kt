package com.example.giaohangpro.dialer

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.CallLog.Calls
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import com.example.giaohangpro.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal class DialerRecentsView(private val host: Activity, onKeypad: () -> Unit) : LinearLayout(host) {
    private val orange = Color.rgb(201, 82, 25)
    private val accent = Color.rgb(255, 145, 47)
    private val page = Color.rgb(18, 18, 18)
    private val gray = Color.rgb(190, 190, 190)
    private val divider = Color.rgb(58, 58, 58)
    private val time = SimpleDateFormat("HH:mm", Locale.ROOT)
    private val date = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT)
    private val today = date.format(Date())
    private val yesterday = date.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time)
    private enum class Filter(val title: String, val type: Int?) {
        ALL("Tất cả", null), OUT("Gọi đi", Calls.OUTGOING_TYPE),
        IN("Gọi đến", Calls.INCOMING_TYPE), MISSED("Gọi nhỡ", Calls.MISSED_TYPE)
    }
    private data class Entry(val phone: String, val name: String, val date: Long, val type: Int)
    private data class Row(val header: String?, val entry: Entry)
    private var entries: List<Entry>? = null
    private var error = false
    private var filter = Filter.ALL
    private val buttons = mutableListOf<TextView>()
    private val list = ListView(host)
    private val message = label("", 15f, gray).apply { gravity = Gravity.CENTER }
    private val adapter = object : BaseAdapter() {
        var rows: List<Row> = emptyList()
        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View = buildRow(getItem(position))
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(page)
        addView(label("Gần đây", 24f, Color.WHITE, true).apply {
            setBackgroundColor(orange)
            setPadding(dp(18), 0, 0, 0)
        }, LayoutParams(-1, dp(58)))
        addView(LinearLayout(host).apply {
            orientation = HORIZONTAL
            setPadding(dp(7), dp(12), dp(7), dp(9))
            Filter.entries.forEachIndexed { index, option ->
                val button = label(option.title, 14f, Color.WHITE, true).apply {
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setOnClickListener { filter = option; render() }
                }
                buttons.add(button)
                addView(button, LayoutParams(0, dp(38), 1f).apply { if (index > 0) marginStart = dp(5) })
            }
        }, LayoutParams(-1, -2))
        addView(FrameLayout(host).apply {
            addView(list.apply {
                adapter = this@DialerRecentsView.adapter
                divider = null
                setOnItemClickListener { _, _, position, _ -> open(this@DialerRecentsView.adapter.getItem(position).entry) }
            }, FrameLayout.LayoutParams(-1, -1))
            addView(message, FrameLayout.LayoutParams(-1, -1))
        }, LayoutParams(-1, 0, 1f))
        addView(View(host).apply { setBackgroundColor(divider) }, LayoutParams(-1, dp(1)))
        addView(LinearLayout(host).apply {
            setBackgroundColor(Color.rgb(32, 32, 32))
            addView(nav("Bàn phím", R.drawable.dialer_keypad, gray).apply {
                setOnClickListener { onKeypad() }
            }, LayoutParams(0, -1, 1f))
            addView(View(host).apply { setBackgroundColor(divider) }, LayoutParams(dp(1), -1))
            addView(nav("Gần đây", R.drawable.dialer_recents, accent), LayoutParams(0, -1, 1f))
        }, LayoutParams(-1, dp(64)))
        render()
    }

    fun load() {
        Thread {
            val result = runCatching {
                val columns = arrayOf(Calls.NUMBER, Calls.CACHED_NAME, Calls.DATE, Calls.TYPE)
                host.contentResolver.query(Calls.CONTENT_URI, columns, null, null, Calls.DEFAULT_SORT_ORDER)?.use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            add(Entry(cursor.getString(0).orEmpty(), cursor.getString(1).orEmpty(), cursor.getLong(2), cursor.getInt(3)))
                        }
                    }
                } ?: emptyList()
            }
            host.runOnUiThread {
                if (!host.isFinishing && !host.isDestroyed && isAttachedToWindow) {
                    entries = result.getOrNull()
                    error = result.isFailure
                    render()
                }
            }
        }.start()
    }

    private fun render() {
        buttons.forEachIndexed { i, button ->
            val selected = i == filter.ordinal
            button.isSelected = selected
            button.background = GradientDrawable().apply {
                setColor(if (selected) orange else Color.rgb(44, 44, 44))
                cornerRadius = dp(14).toFloat()
            }
        }
        var previous: String? = null
        adapter.rows = entries.orEmpty().asSequence()
            .filter { filter.type == null || it.type == filter.type }
            .map { entry ->
                val day = date.format(Date(entry.date))
                val heading = if (day == previous) null else when (day) { today -> "Hôm nay"; yesterday -> "Hôm qua"; else -> day }
                previous = day
                Row(heading, entry)
            }.toList()
        adapter.notifyDataSetChanged()
        list.setSelection(0)
        message.text = when {
            error -> "Không đọc được lịch sử cuộc gọi"
            entries == null -> "Đang tải…"
            else -> "Không có cuộc gọi"
        }
        message.visibility = if (adapter.count == 0) View.VISIBLE else View.GONE
    }

    private fun buildRow(row: Row) = LinearLayout(host).apply {
        orientation = VERTICAL
        setPadding(dp(14), 0, dp(14), 0)
        row.header?.let { heading ->
            addView(label(heading, 20f, gray, true).apply { setPadding(0, dp(11), 0, 0) }, LayoutParams(-1, dp(45)))
        }
        val entry = row.entry
        val (kind, color, drawable) = style(entry.type)
        addView(LinearLayout(host).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(image(drawable, color), LayoutParams(dp(29), dp(29)).apply { marginStart = dp(7); marginEnd = dp(16) })
            addView(LinearLayout(host).apply {
                orientation = VERTICAL
                addView(label(entry.name.ifBlank { entry.phone.ifBlank { "Không rõ số" } }, 17f, Color.WHITE, true))
                addView(label(kind, 15f, color))
            }, LayoutParams(0, -2, 1f))
            addView(label(time.format(Date(entry.date)), 16f, gray), LayoutParams(-2, -2))
            addView(label("›", 24f, gray).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }, LayoutParams(dp(20), -1))
        }, LayoutParams(-1, dp(60)))
        addView(View(host).apply { setBackgroundColor(divider) }, LayoutParams(-1, dp(1)))
    }

    private fun open(entry: Entry) {
        if (DialerCustomerLookup.find(host, entry.phone) != null) {
            host.startActivity(Intent(host, DialerCustomerActivity::class.java).putExtra(CUSTOMER_PHONE, entry.phone))
        } else {
            val (kind) = style(entry.type)
            AlertDialog.Builder(host, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(entry.phone.ifBlank { "Không rõ số" })
                .setMessage("$kind · ${date.format(Date(entry.date))} ${time.format(Date(entry.date))}")
                .setPositiveButton("Đóng", null).show()
        }
    }

    private fun style(type: Int) = when (type) {
        Calls.OUTGOING_TYPE -> Triple("Gọi đi", Color.rgb(52, 152, 249), R.drawable.dialer_call_out)
        Calls.INCOMING_TYPE -> Triple("Gọi đến", Color.rgb(80, 209, 89), R.drawable.dialer_call_in)
        Calls.MISSED_TYPE -> Triple("Gọi nhỡ", Color.rgb(255, 83, 79), R.drawable.dialer_call_missed)
        else -> Triple("Cuộc gọi", gray, R.drawable.dialer_phone)
    }
    private fun nav(title: String, drawable: Int, color: Int) = LinearLayout(host).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        addView(image(drawable, color), LayoutParams(dp(24), dp(24)))
        addView(label(title, 14f, color, true))
    }
    private fun image(drawable: Int, color: Int) = ImageView(host).apply {
        setImageResource(drawable)
        setColorFilter(color)
    }
    private fun label(value: String, sp: Float, color: Int, bold: Boolean = false) = TextView(host).apply {
        text = value
        textSize = sp
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        gravity = Gravity.CENTER_VERTICAL
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()
}
