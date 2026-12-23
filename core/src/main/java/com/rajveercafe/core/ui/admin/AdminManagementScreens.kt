package com.rajveercafe.core.ui.admin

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
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rajveercafe.core.engine.PricingEngine
import com.rajveercafe.core.model.CafeSettings
import com.rajveercafe.core.model.Coupon
import com.rajveercafe.core.model.DiscountType
import com.rajveercafe.core.model.StaffMember
import com.rajveercafe.core.model.StaffRole
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.WarmCream
import com.rajveercafe.core.viewmodel.AdminUiState
import com.rajveercafe.core.viewmodel.AdminViewModel

@Composable
fun AdminSettingsAndMoreScreen(
  state: AdminUiState,
  onSaveSettings: (CafeSettings) -> Unit,
  onSaveCoupon: (Coupon) -> Unit,
  onSaveStaff: (StaffMember) -> Unit,
  onSignOut: () -> Unit,
  onSwitchToHost: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var cafeName by remember(state.settings.cafeName) { mutableStateOf(state.settings.cafeName) }
  var address by remember(state.settings.address) { mutableStateOf(state.settings.address) }
  var gstPercent by remember(state.settings.gstPercent) { mutableStateOf(state.settings.gstPercent.toString()) }
  var upiId by remember(state.settings.upiId) { mutableStateOf(state.settings.upiId) }
  var qrExpiry by remember(state.settings.qrExpiryMinutes) { mutableStateOf(state.settings.qrExpiryMinutes.toString()) }
  var showCouponDialog by remember { mutableStateOf(false) }
  var showStaffDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Text("Settings, Coupons & Logs", style = MaterialTheme.typography.headlineMedium)
    }

    // Cafe & GST Settings
    item {
      Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Cafe, GST & Counter Payments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          OutlinedTextField(value = cafeName, onValueChange = { cafeName = it }, label = { Text("Cafe Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = gstPercent, onValueChange = { gstPercent = it.filter { c -> c.isDigit() } }, label = { Text("GST %") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = qrExpiry, onValueChange = { qrExpiry = it.filter { c -> c.isDigit() } }, label = { Text("QR Exp (min)") }, singleLine = true, modifier = Modifier.weight(1f))
          }
          OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("Counter UPI ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Open for Orders")
            Switch(checked = state.settings.openForOrders, onCheckedChange = { onSaveSettings(state.settings.copy(openForOrders = it)) })
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Cash Counter Payment")
            Switch(checked = state.settings.cashPaymentEnabled, onCheckedChange = { onSaveSettings(state.settings.copy(cashPaymentEnabled = it)) })
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("UPI Counter Payment")
            Switch(checked = state.settings.upiPaymentEnabled, onCheckedChange = { onSaveSettings(state.settings.copy(upiPaymentEnabled = it)) })
          }
          Button(
            onClick = {
              onSaveSettings(
                state.settings.copy(
                  cafeName = cafeName,
                  address = address,
                  gstPercent = (gstPercent.toIntOrNull() ?: 5).coerceIn(0, 28),
                  upiId = upiId,
                  qrExpiryMinutes = (qrExpiry.toIntOrNull() ?: 120).coerceIn(5, 1440)
                )
              )
            },
            colors = ButtonDefaults.buttonColors(containerColor = EspressoBrown, contentColor = WarmCream),
            modifier = Modifier.fillMaxWidth()
          ) { Text("Save Settings") }
        }
      }
    }

    // Coupons
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Discount Coupons (${state.coupons.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { showCouponDialog = true }) { Text("+ Coupon") }
      }
    }
    items(state.coupons, key = { it.id }) { coupon ->
      Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column {
            Text(coupon.code, fontWeight = FontWeight.Bold, color = EspressoBrown)
            Text(coupon.title, style = MaterialTheme.typography.bodySmall)
          }
          Switch(checked = coupon.active, onCheckedChange = { onSaveCoupon(coupon.copy(active = it)) })
        }
      }
    }

    // Staff & Permissions
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Staff & Roles (${state.staffList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (state.authorizedStaff?.roleEnum == StaffRole.OWNER) {
          OutlinedButton(onClick = { showStaffDialog = true }) { Text("+ Staff") }
        }
      }
    }
    items(state.staffList, key = { it.id }) { member ->
      Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column {
            Text("${member.fullName} (${member.roleEnum.label})", fontWeight = FontWeight.Bold)
            Text(member.email.ifBlank { member.phoneE164 }, style = MaterialTheme.typography.bodySmall)
          }
          Text(if (member.active) "Active" else "Paused", style = MaterialTheme.typography.labelSmall, color = SaffronGold)
        }
      }
    }

    // Counter Payment Records
    item {
      Text("Payment Ledger (${state.payments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(state.payments.take(6), key = { it.id }) { pay ->
      Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
          Column {
            Text("${pay.orderNumber} • ${pay.method}", fontWeight = FontWeight.Bold)
            Text("By ${pay.staffName}", style = MaterialTheme.typography.bodySmall)
          }
          Text(PricingEngine.formatRupees(pay.amountPaise), fontWeight = FontWeight.Bold, color = EspressoBrown)
        }
      }
    }

    // Audit Logs
    item {
      Text("Recent Audit Logs (${state.auditLogs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(state.auditLogs.take(6), key = { it.id }) { log ->
      Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text("${log.action} • ${log.actorRole}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          Text(log.summary, style = MaterialTheme.typography.bodySmall)
        }
      }
    }

    item {
      if (onSwitchToHost != null) {
        OutlinedButton(onClick = onSwitchToHost, modifier = Modifier.fillMaxWidth()) {
          Text("Switch Preview Mode (Customer / Admin)")
        }
        Spacer(Modifier.height(8.dp))
      }
      OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sign Out Admin")
      }
    }
  }

  if (showCouponDialog) {
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("10") }
    var minOrder by remember { mutableStateOf("250") }
    AlertDialog(
      onDismissRequest = { showCouponDialog = false },
      title = { Text("Create Discount Coupon") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Code (e.g. CHAI15)") }, singleLine = true)
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Description") }, singleLine = true)
          OutlinedTextField(value = value, onValueChange = { value = it.filter { c -> c.isDigit() } }, label = { Text("Percent Off (%)") }, singleLine = true)
          OutlinedTextField(value = minOrder, onValueChange = { minOrder = it.filter { c -> c.isDigit() } }, label = { Text("Min Order (₹)") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = {
          onSaveCoupon(
            Coupon(
              code = code,
              title = title.ifBlank { "$value% off" },
              discountType = DiscountType.PERCENT.name,
              discountValue = value.toLongOrNull() ?: 10L,
              minOrderPaise = (minOrder.toLongOrNull() ?: 0L) * 100L
            )
          )
          showCouponDialog = false
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showCouponDialog = false }) { Text("Cancel") } }
    )
  }

  if (showStaffDialog) {
    var uid by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(StaffRole.STAFF) }
    AlertDialog(
      onDismissRequest = { showStaffDialog = false },
      title = { Text("Authorize Staff Member") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = uid, onValueChange = { uid = it.trim() }, label = { Text("Firebase Auth UID") }, singleLine = true)
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
          OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StaffRole.entries.forEach { r ->
              FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          if (uid.isNotBlank()) {
            onSaveStaff(
              StaffMember(
                uid = uid,
                fullName = name.ifBlank { "Staff Member" },
                email = email,
                role = role.name,
                permissions = if (role == StaffRole.OWNER) listOf("ALL") else listOf("MANAGE_ORDERS", "MANAGE_PAYMENTS")
              )
            )
          }
          showStaffDialog = false
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showStaffDialog = false }) { Text("Cancel") } }
    )
  }
}

@Composable
fun AdminAppRoot(
  viewModel: AdminViewModel,
  onSwitchToHost: (() -> Unit)? = null
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var selectedTab by remember { mutableIntStateOf(0) }

  LaunchedEffect(state.statusMessage, state.errorMessage) {
    val msg = state.errorMessage ?: state.statusMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessages()
    }
  }

  if (state.authorizedStaff == null) {
    AdminAuthScreen(
      state = state,
      onSetMethod = viewModel::setAuthMethod,
      onEmailChange = viewModel::updateEmail,
      onPasswordChange = viewModel::updatePassword,
      onMobileChange = viewModel::updateMobile,
      onOtpChange = viewModel::updateOtp,
      onEmailLogin = viewModel::signInWithEmailPassword,
      onResetPassword = viewModel::sendPasswordReset,
      onSendOtp = viewModel::sendAdminOtp,
      onVerifyOtp = viewModel::verifyAdminOtp,
      onSignOutUnauthorized = viewModel::signOut,
      onSwitchToHost = onSwitchToHost
    )
  } else {
    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      bottomBar = {
        NavigationBar(
          containerColor = DeepCoffee,
          contentColor = WarmCream,
          modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
        ) {
          val items = listOf(
            Triple(0, "Home", Icons.Rounded.Dashboard),
            Triple(1, "Orders", Icons.Rounded.ReceiptLong),
            Triple(2, "Menu", Icons.Rounded.RestaurantMenu),
            Triple(3, "Tables", Icons.Rounded.TableRestaurant),
            Triple(4, "More", Icons.Rounded.Settings)
          )
          items.forEach { (idx, label, icon) ->
            NavigationBarItem(
              selected = selectedTab == idx,
              onClick = { selectedTab = idx },
              icon = {
                Icon(
                  icon,
                  contentDescription = label,
                  tint = if (selectedTab == idx) SaffronGold else WarmCream.copy(alpha = 0.7f)
                )
              },
              label = {
                Text(
                  label,
                  color = if (selectedTab == idx) SaffronGold else WarmCream.copy(alpha = 0.7f)
                )
              }
            )
          }
        }
      }
    ) { padding ->
      Box(modifier = Modifier.fillMaxSize().padding(padding)) {
        when (selectedTab) {
          0 -> AdminDashboardScreen(
            state = state,
            onOpenOrders = { selectedTab = 1 },
            onSeedCatalog = viewModel::seedCatalog
          )
          1 -> AdminOrdersScreen(
            state = state,
            onUpdateStatus = viewModel::updateOrderStatus,
            onRecordPayment = viewModel::recordCounterPayment
          )
          2 -> AdminMenuScreen(
            state = state,
            onSaveCategory = viewModel::saveCategory,
            onSaveItem = viewModel::saveMenuItem,
            onDeleteItem = viewModel::deleteMenuItem,
            onSaveAddon = viewModel::saveAddon
          )
          3 -> AdminTablesScreen(
            state = state,
            onSaveTable = viewModel::saveTable,
            onRotateQr = viewModel::rotateTableQr,
            onDismissQr = viewModel::dismissQrPreview
          )
          4 -> AdminSettingsAndMoreScreen(
            state = state,
            onSaveSettings = viewModel::saveSettings,
            onSaveCoupon = viewModel::saveCoupon,
            onSaveStaff = viewModel::saveStaff,
            onSignOut = viewModel::signOut,
            onSwitchToHost = onSwitchToHost
          )
        }
      }
    }
  }
}
