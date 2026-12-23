package com.rajveercafe.customer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.rajveercafe.core.data.CafeRepository
import com.rajveercafe.core.theme.RajveerCafeTheme
import com.rajveercafe.core.ui.customer.CustomerAppRoot
import com.rajveercafe.core.viewmodel.CustomerViewModel

class CustomerMainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      RajveerCafeTheme {
        val viewModel = remember {
          CustomerViewModel(CafeRepository.create(applicationContext))
        }
        CustomerAppRoot(viewModel = viewModel)
      }
    }
  }
}
