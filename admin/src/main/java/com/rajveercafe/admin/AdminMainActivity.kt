package com.rajveercafe.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.rajveercafe.core.data.CafeRepository
import com.rajveercafe.core.theme.RajveerCafeTheme
import com.rajveercafe.core.ui.admin.AdminAppRoot
import com.rajveercafe.core.viewmodel.AdminViewModel

class AdminMainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      RajveerCafeTheme {
        val viewModel = remember {
          AdminViewModel(CafeRepository.create(applicationContext))
        }
        AdminAppRoot(viewModel = viewModel)
      }
    }
  }
}
