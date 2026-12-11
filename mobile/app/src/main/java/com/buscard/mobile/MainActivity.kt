package com.buscard.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import com.buscard.mobile.ui.AppViewModel
import com.buscard.mobile.ui.VietBusApp
import com.buscard.mobile.ui.theme.VietBusTheme

/** Ứng dụng hành khách VietBus: xem thẻ, lịch sử, chi tiêu, tra cứu tuyến và tự báo mất (đặc tả 11). */
class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VietBusTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    VietBusApp(vm)
                }
            }
        }
    }
}
