package com.example.giaohangpro.dialer

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.ContactsContract
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.doOnNextLayout
import androidx.core.widget.doAfterTextChanged
import java.text.Collator
import java.util.Locale

internal class DialerContactsView(
    private val activity: Activity,
    bottomNav: View,
    private val brand: Int,
    private val onContactsChanged: () -> Unit,
    onRequestPermission: () -> Unit
) : LinearLayout(activity) {
    private data class Contact(val id: Long, val key: String, val name: String, val numbers: List<String>)
    private data class Row(val section: String, val contact: Contact? = null)

    private val locale = Locale.forLanguageTag("vi")
    private var contacts = emptyList<Contact>()
    private var rows = emptyList<Row>()
    private var focusedId: Long? = null
    private var pendingFocus: String? = null
    private var loaded = false
    private var reading = false
    private var dirty = false
    private var observing = false
    private var disposed = false
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = Runnable { load() }
    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            if (disposed) return
            dirty = true
            handler.removeCallbacks(refresh)
            handler.postDelayed(refresh, 80L)
        }
    }
    private val list = ListView(activity)
    private val search = EditText(activity)
    private val empty = label("Cho phép đọc danh bạ", 15f, brand)
    private val adapter = object : BaseAdapter() {
        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun areAllItemsEnabled() = false
        override fun isEnabled(position: Int) = rows[position].contact != null
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = getItem(position)
            val contact = row.contact
            if (contact == null) return label(row.section, 14f, 0xFF303030.toInt(), true).apply {
                setPadding(dp(16), 0, dp(16), 0)
                setBackgroundColor(0xFFF0F0F0.toInt())
                minHeight = dp(28)
            }
            return LinearLayout(activity).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(57)
                val highlighted = contact.id == focusedId
                setBackgroundColor(if (highlighted) 0xFFFFF0E3.toInt() else Color.WHITE)
                addView(View(activity).apply {
                    setBackgroundColor(if (highlighted) brand else Color.TRANSPARENT)
                }, LayoutParams(dp(4), -1))
                addView(label(initials(contact.name), 14f, 0xFF404040.toInt(), true).apply {
                    gravity = Gravity.CENTER
                    background = rounded(0xFFE8E8E8.toInt(), 40)
                }, LayoutParams(dp(38), dp(38)).apply { marginStart = dp(12) })
                addView(label(contact.name, 17f, 0xFF161616.toInt(), true).apply {
                    setSingleLine(true)
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(12), 0, dp(12), 0)
                }, LayoutParams(0, -1, 1f))
            }
        }
    }

    init {
        orientation = VERTICAL
        isFocusableInTouchMode = true
        setBackgroundColor(Color.WHITE)
        addView(LinearLayout(activity).apply {
            orientation = VERTICAL
            setBackgroundColor(brand)
            setPadding(dp(16), dp(10), dp(16), dp(12))
            addView(label("GiaoHangPro", 15f, Color.WHITE, true))
            addView(label("Danh bạ", 25f, Color.WHITE, true))
        })
        search.apply {
            hint = "Tìm tên hoặc số điện thoại"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT
            textSize = 15f
            background = rounded(0xFFF0F0F0.toInt(), 10)
            setPadding(dp(12), 0, dp(12), 0)
            setCompoundDrawablesRelativeWithIntrinsicBounds(com.example.giaohangpro.R.drawable.dialer_search, 0, 0, 0)
            compoundDrawablePadding = dp(9)
            doAfterTextChanged { render() }
        }
        addView(search, LayoutParams(-1, dp(42)).apply { setMargins(dp(12), dp(10), dp(12), dp(10)) })
        addView(list.apply {
            divider = null
            adapter = this@DialerContactsView.adapter
            setOnItemClickListener { _, _, position, _ ->
                rows.getOrNull(position)?.contact?.let(::openContact)
            }
        }, LayoutParams(-1, 0, 1f))
        addView(empty.apply {
            gravity = Gravity.CENTER
            setOnClickListener { onRequestPermission() }
        }, LayoutParams(-1, 0, 1f))
        addView(bottomNav)
        render()
        requestFocus()
    }

    fun focusPhone(phone: String) {
        pendingFocus = DialerCustomerLookup.normalize(phone)
        if (loaded) applyFocus()
    }

    private fun applyFocus() {
        val number = pendingFocus ?: return
        pendingFocus = null
        focusedId = contacts.firstOrNull { number in it.numbers }?.id
        if (search.text.isNotEmpty()) search.text.clear()
        else render()
        val targetId = focusedId ?: return
        // Let ListView lay out the newly published rows before positioning the match.
        list.doOnNextLayout {
            list.post {
                if (!disposed && focusedId == targetId && search.text.isEmpty()) {
                    val index = rows.indexOfFirst { it.contact?.id == targetId }
                    if (index >= 0) list.setSelectionFromTop(index, dp(8))
                }
            }
        }
        list.requestLayout()
    }

    fun load() {
        if (disposed || reading || (loaded && !dirty)) return
        if (!observing) {
            activity.contentResolver.registerContentObserver(ContactsContract.AUTHORITY_URI, true, observer)
            observing = true
        }
        reading = true
        dirty = false
        if (!loaded) {
            empty.text = "Đang tải danh bạ…"
            empty.isClickable = false
        }
        Thread {
            val result = runCatching { readContacts() }
            activity.runOnUiThread {
                if (disposed || activity.isDestroyed) return@runOnUiThread
                reading = false
                if (dirty) {
                    handler.removeCallbacks(refresh)
                    load()
                    return@runOnUiThread
                }
                result.onSuccess { contacts = it }
                loaded = result.isSuccess
                if (contacts.none { it.id == focusedId }) focusedId = null
                empty.text = if (loaded) "Không có liên hệ" else "Không đọc được danh bạ"
                if (loaded && pendingFocus != null) applyFocus() else render()
                if (loaded) onContactsChanged()
            }
        }.start()
    }

    fun dispose() {
        disposed = true
        handler.removeCallbacks(refresh)
        if (observing) activity.contentResolver.unregisterContentObserver(observer)
    }

    private fun readContacts(): List<Contact> {
        val numbers = mutableMapOf<Long, MutableList<String>>()
        activity.contentResolver.query(Phone.CONTENT_URI, arrayOf(Phone.CONTACT_ID, Phone.NUMBER), null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val number = DialerCustomerLookup.normalize(cursor.getString(1).orEmpty())
                if (number.isNotEmpty()) numbers.getOrPut(cursor.getLong(0)) { mutableListOf() }.add(number)
            }
        }
        val result = mutableListOf<Contact>()
        activity.contentResolver.query(
            Contacts.CONTENT_URI, arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY), null, null, null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val key = cursor.getString(1) ?: continue
                result += Contact(id, key, cursor.getString(2).orEmpty().ifBlank { "Không tên" }, numbers[id].orEmpty())
            }
        }
        val collator = Collator.getInstance(locale)
        return result.sortedWith { a, b -> collator.compare(a.name, b.name) }
    }

    private fun render() {
        val query = search.text.toString().trim()
        val digits = DialerCustomerLookup.normalize(query)
        rows = buildList {
            var lastSection: String? = null
            for (contact in contacts) {
                if (query.isNotEmpty() && !contact.name.contains(query, ignoreCase = true) &&
                    !(digits.isNotEmpty() && contact.numbers.any { it.contains(digits) })) continue
                val first = contact.name.first().uppercase(locale)
                val section = if (first.first().isLetter()) first else "#"
                if (section != lastSection) {
                    add(Row(section))
                    lastSection = section
                }
                add(Row(section, contact))
            }
        }
        adapter.notifyDataSetChanged()
        list.visibility = if (rows.isEmpty()) GONE else VISIBLE
        empty.visibility = if (rows.isEmpty()) VISIBLE else GONE
    }

    private fun openContact(contact: Contact) {
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Contacts.getLookupUri(contact.id, contact.key)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(activity, "Không mở được chi tiết liên hệ", Toast.LENGTH_SHORT).show()
        }
    }

    private fun initials(name: String) = name.split(Regex("\\s+")).filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercase(locale) }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(activity).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER_VERTICAL
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
}
