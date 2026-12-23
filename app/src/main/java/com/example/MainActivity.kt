package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rajveercafe.core.data.CafeRepository
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.RajveerCafeTheme
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.WarmCream
import com.rajveercafe.core.ui.admin.AdminAppRoot
import com.rajveercafe.core.ui.components.BrandCrestBadge
import com.rajveercafe.core.ui.customer.CustomerAppRoot
import com.rajveercafe.core.viewmodel.AdminViewModel
import com.rajveercafe.core.viewmodel.CustomerViewModel

private enum class PreviewMode { SELECTOR, CUSTOMER, ADMIN }

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      RajveerCafeTheme {
        var mode by remember { mutableStateOf(PreviewMode.SELECTOR) }
        val repo = remember { CafeRepository.create(applicationContext) }
        val customerVm = remember { CustomerViewModel(repo) }
        val adminVm = remember { AdminViewModel(repo) }

        when (mode) {
          PreviewMode.SELECTOR -> HostModeSelectorScreen(
            onOpenCustomer = { mode = PreviewMode.CUSTOMER },
            onOpenAdmin = { mode = PreviewMode.ADMIN }
          )
          PreviewMode.CUSTOMER -> {
            BackHandler { mode = PreviewMode.SELECTOR }
            CustomerAppRoot(
              viewModel = customerVm,
              onSwitchToHost = { mode = PreviewMode.SELECTOR }
            )
          }
          PreviewMode.ADMIN -> {
            BackHandler { mode = PreviewMode.SELECTOR }
            AdminAppRoot(
              viewModel = adminVm,
              onSwitchToHost = { mode = PreviewMode.SELECTOR }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HostModeSelectorScreen(
  onOpenCustomer: () -> Unit,
  onOpenAdmin: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(DeepCoffee, EspressoBrown, DeepCoffee)))
      .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      BrandCrestBadge(size = 96.dp)
      Spacer(Modifier.height(18.dp))
      Text(
        text = "RAJVEER CAFE",
        style = MaterialTheme.typography.displayMedium,
        color = WarmCream,
        textAlign = TextAlign.Center
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Unified Preview Host • Live Firebase Backend",
        style = MaterialTheme.typography.bodyMedium,
        color = SaffronGold,
        textAlign = TextAlign.Center
      )
      Spacer(Modifier.height(30.dp))

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 500.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        ModeCard(
          title = "Rajveer Cafe Customer",
          subtitle = "Mobile SMS OTP only • Live menu, customization, dine-in QR & counter pay orders",
          badge = "com.rajveercafe.customer",
          icon = Icons.Rounded.LocalCafe,
          containerColor = WarmCream,
          contentColor = DeepCoffee,
          accent = EspressoBrown,
          tag = "open_customer_mode",
          onClick = onOpenCustomer
        )

        ModeCard(
          title = "Rajveer Cafe Admin",
          subtitle = "Email/Password + Mobile OTP • Live orders, menu CRUD, QR rotation, payments & staff RBAC",
          badge = "com.rajveercafe.admin",
          icon = Icons.Rounded.AdminPanelSettings,
          containerColor = Color(0xFF3A241C),
          contentColor = WarmCream,
          accent = SaffronGold,
          tag = "open_admin_mode",
          onClick = onOpenAdmin
        )
      }

      Spacer(Modifier.height(22.dp))
      Surface(
        color = SaffronGold.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 500.dp)
      ) {
        Text(
          text = "Both experiences share the exact :core module and Firestore backend. Standalone APKs are built from :customer and :admin.",
          style = MaterialTheme.typography.bodySmall,
          color = WarmCream.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(14.dp)
        )
      }
    }
  }
}

@Composable
private fun ModeCard(
  title: String,
  subtitle: String,
  badge: String,
  icon: ImageVector,
  containerColor: Color,
  contentColor: Color,
  accent: Color,
  tag: String,
  onClick: () -> Unit
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(tag)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        color = accent.copy(alpha = 0.18f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.size(54.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(28.dp))
        }
      }
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = contentColor, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.78f))
        Spacer(Modifier.height(6.dp))
        Text(badge, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
      }
      Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = accent)
    }
  }
}
