package com.rajveercafe.core.ui.customer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rajveercafe.core.engine.PricingEngine
import com.rajveercafe.core.model.MenuItem
import com.rajveercafe.core.model.OrderStatus
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.SuccessForest
import com.rajveercafe.core.theme.WarmCream
import com.rajveercafe.core.ui.components.EmptyStateCard
import com.rajveercafe.core.ui.components.OrderProgressStepper
import com.rajveercafe.core.ui.components.PaymentBadge
import com.rajveercafe.core.ui.components.StatusBadge
import com.rajveercafe.core.viewmodel.CustomerAuthStep
import com.rajveercafe.core.viewmodel.CustomerUiState
import com.rajveercafe.core.viewmodel.CustomerViewModel

@Composable
fun CustomerOrdersScreen(
  state: CustomerUiState,
  onCancelOrder: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Text("Orders & Live Status", style = MaterialTheme.typography.headlineMedium)
      Text("Real-time kitchen & counter payment updates.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (state.orders.isEmpty()) {
      item {
        EmptyStateCard(
          title = "No orders placed yet",
          message = "Once you place a Dine-in or Takeaway order, track live preparation steps right here.",
          icon = Icons.Rounded.ReceiptLong
        )
      }
      return@LazyColumn
    }

    items(state.orders, key = { it.id }) { order ->
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                "${order.typeEnum.label}${if (order.tableCode.isNotBlank()) " • Table ${order.tableCode}" else ""} • ${order.itemCount} item(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            StatusBadge(order.statusEnum)
          }

          if (order.statusEnum.stepIndex >= 0) {
            Spacer(Modifier.height(14.dp))
            OrderProgressStepper(order.statusEnum)
          }

          Spacer(Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(PricingEngine.formatRupees(order.totalPaise), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EspressoBrown)
              PaymentBadge(order.paymentStatusEnum)
            }
            if (order.statusEnum == OrderStatus.PLACED && order.paymentStatusEnum.name == "UNPAID") {
              TextButton(onClick = { onCancelOrder(order.id) }) {
                Text("Cancel", color = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CustomerProfileScreen(
  state: CustomerUiState,
  onSaveProfile: (String, String) -> Unit,
  onSignOut: () -> Unit,
  onSwitchToHost: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var name by remember(state.customer?.fullName) { mutableStateOf(state.customer?.fullName.orEmpty()) }
  var email by remember(state.customer?.email) { mutableStateOf(state.customer?.email.orEmpty()) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Text("Profile & Support", style = MaterialTheme.typography.headlineMedium)
    }
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Verified, contentDescription = null, tint = SuccessForest, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              "Verified Mobile: ${state.customer?.phoneE164.orEmpty()}",
              style = MaterialTheme.typography.labelLarge,
              color = SuccessForest
            )
          }
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Full Name") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email Address (no verification required)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          Button(
            onClick = { onSaveProfile(name, email) },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EspressoBrown, contentColor = WarmCream),
            modifier = Modifier.fillMaxWidth()
          ) { Text("Update Profile") }
        }
      }
    }

    // Notifications
    if (state.notifications.isNotEmpty()) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Notifications, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Recent Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
      }
      items(state.notifications.take(6), key = { it.id }) { notif ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }

    // Help & Support
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = EspressoBrown)
            Spacer(Modifier.width(8.dp))
            Text("Help & Cafe Support", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Text(state.settings.address, style = MaterialTheme.typography.bodySmall)
          Text("Hours: ${state.settings.openingHours}", style = MaterialTheme.typography.bodySmall)
          Text("Phone: ${state.settings.phone}", style = MaterialTheme.typography.bodySmall)
          Text("Email: ${state.settings.supportEmail}", style = MaterialTheme.typography.bodySmall)
        }
      }
    }

    item {
      if (onSwitchToHost != null) {
        OutlinedButton(
          onClick = onSwitchToHost,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth()
        ) { Text("Switch Preview Mode (Customer / Admin)") }
        Spacer(Modifier.height(8.dp))
      }
      OutlinedButton(
        onClick = onSignOut,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("customer_sign_out_button")
      ) {
        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sign Out")
      }
    }
  }
}

@Composable
fun CustomerAppRoot(
  viewModel: CustomerViewModel,
  onSwitchToHost: (() -> Unit)? = null
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedMenuItem by remember { mutableStateOf<MenuItem?>(null) }
  var confirmOrderId by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(state.statusMessage, state.errorMessage) {
    val msg = state.errorMessage ?: state.statusMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessages()
    }
  }

  when (state.authStep) {
    CustomerAuthStep.SPLASH -> CustomerSplashScreen()
    CustomerAuthStep.REGISTER_OR_LOGIN -> CustomerAuthScreen(
      state = state,
      onSetLoginMode = viewModel::setLoginMode,
      onNameChange = viewModel::updateFullName,
      onMobileChange = viewModel::updateMobile,
      onEmailChange = viewModel::updateEmail,
      onSendOtp = { activity -> viewModel.requestPhoneOtp(activity, isResend = false) },
      onSwitchToHost = onSwitchToHost
    )
    CustomerAuthStep.OTP_VERIFY -> CustomerOtpScreen(
      state = state,
      onOtpChange = viewModel::updateOtp,
      onVerifyOtp = viewModel::verifyOtp,
      onResendOtp = { activity -> viewModel.requestPhoneOtp(activity, isResend = true) },
      onChangeMobile = viewModel::changeMobileNumber
    )
    CustomerAuthStep.AUTHENTICATED -> {
      val cartCount = state.cart.sumOf { it.quantity }
      Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
          ) {
            NavigationBarItem(
              selected = selectedTab == 0,
              onClick = { selectedTab = 0 },
              icon = { Icon(Icons.Rounded.Home, contentDescription = "Menu") },
              label = { Text("Menu") }
            )
            NavigationBarItem(
              selected = selectedTab == 1,
              onClick = { selectedTab = 1 },
              icon = {
                BadgedBox(
                  badge = {
                    if (cartCount > 0) {
                      Badge(containerColor = SaffronGold, contentColor = DeepCoffee) {
                        Text("$cartCount")
                      }
                    }
                  }
                ) { Icon(Icons.Rounded.ShoppingBag, contentDescription = "Cart") }
              },
              label = { Text("Cart") }
            )
            NavigationBarItem(
              selected = selectedTab == 2,
              onClick = { selectedTab = 2 },
              icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = "Orders") },
              label = { Text("Orders") }
            )
            NavigationBarItem(
              selected = selectedTab == 3,
              onClick = { selectedTab = 3 },
              icon = { Icon(Icons.Rounded.Person, contentDescription = "Profile") },
              label = { Text("Profile") }
            )
          }
        }
      ) { padding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(padding)
        ) {
          when (selectedTab) {
            0 -> CustomerHomeScreen(
              state = state,
              onSearchChange = viewModel::updateSearch,
              onSelectCategory = viewModel::selectCategory,
              onItemClick = { selectedMenuItem = it },
              onOpenQrCart = { selectedTab = 1 }
            )
            1 -> CustomerCartScreen(
              state = state,
              onUpdateQty = viewModel::updateCartQty,
              onApplyCoupon = viewModel::applyCouponCode,
              onSetOrderType = viewModel::setOrderType,
              onSetMethod = viewModel::setPreferredMethod,
              onNotesChange = viewModel::updateOrderNotes,
              onVerifyQrPayload = viewModel::verifyScannedQrPayload,
              onVerifyTableCode = viewModel::verifyManualTableCode,
              onPlaceOrder = {
                viewModel.placeOrder { placed ->
                  confirmOrderId = placed.id
                }
              }
            )
            2 -> CustomerOrdersScreen(
              state = state,
              onCancelOrder = viewModel::cancelOrder
            )
            3 -> CustomerProfileScreen(
              state = state,
              onSaveProfile = viewModel::updateProfile,
              onSignOut = viewModel::signOut,
              onSwitchToHost = onSwitchToHost
            )
          }
        }
      }

      selectedMenuItem?.let { item ->
        ItemCustomizationSheet(
          item = item,
          allAddons = state.addons,
          onDismiss = { selectedMenuItem = null },
          onAdd = { size, addons, qty, note ->
            viewModel.addToCart(item, size, addons, qty, note)
            selectedMenuItem = null
          }
        )
      }

      val lastOrder = state.lastPlacedOrder
      if (confirmOrderId != null && lastOrder != null) {
        OrderConfirmationDialog(
          order = lastOrder,
          upiId = state.settings.upiId,
          onDismiss = {
            confirmOrderId = null
            selectedTab = 2
          }
        )
      }
    }
  }
}
