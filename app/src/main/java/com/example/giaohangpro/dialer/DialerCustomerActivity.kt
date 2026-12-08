package com.example.giaohangpro.dialer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.example.giaohangpro.CustomerDetailScreen
import com.example.giaohangpro.CustomerFormScreen
import com.example.giaohangpro.GiaoHangProTheme
import com.example.giaohangpro.MainViewModel

internal const val CUSTOMER_PHONE = "dialer_customer_phone"

class DialerCustomerActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initial = vm.findCustomerByPhone(intent.getStringExtra(CUSTOMER_PHONE).orEmpty())
        if (initial == null) {
            finish()
            return
        }
        setContent {
            var editing by rememberSaveable { mutableStateOf(false) }
            val customer = vm.findCustomer(initial.id) ?: return@setContent
            BackHandler(editing) { editing = false }
            GiaoHangProTheme {
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    if (editing) CustomerFormScreen(
                        customer, vm.streetNames, vm::addStreetName,
                        onBack = { editing = false },
                        onSave = { edited, original ->
                            if (original != null && vm.updateCustomer(edited, original)) editing = false
                            else android.widget.Toast.makeText(this@DialerCustomerActivity, "Khách đã thay đổi. Hãy mở lại để sửa.", android.widget.Toast.LENGTH_LONG).show()
                        }
                    ) else CustomerDetailScreen(
                        customer,
                        onBack = ::finish,
                        onEdit = { editing = true },
                        onPhotoChanged = { vm.updateCustomerPhoto(customer.id, it) },
                        onDelete = { vm.deleteCustomer(customer.id); finish() }
                    )
                }
            }
        }
    }
}
