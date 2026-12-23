package com.rajveercafe.core.ui.customer

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rajveercafe.core.engine.PricingEngine
import com.rajveercafe.core.model.Addon
import com.rajveercafe.core.model.CafeOrder
import com.rajveercafe.core.model.CounterPaymentMethod
import com.rajveercafe.core.model.MenuItem
import com.rajveercafe.core.model.OrderType
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.SuccessContainer
import com.rajveercafe.core.theme.SuccessForest
import com.rajveercafe.core.theme.WarmCream
import com.rajveercafe.core.ui.components.CafeItemImage
import com.rajveercafe.core.ui.components.EmptyStateCard
import com.rajveercafe.core.ui.components.OfflineBanner
import com.rajveercafe.core.ui.components.VegIndicator
import com.rajveercafe.core.viewmodel.CustomerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemCustomizationSheet(
  item: MenuItem,
  allAddons: List<Addon>,
  onDismiss: () -> Unit,
  onAdd: (size: String, addons: List<Addon>, qty: Int, note: String) -> Unit
) {
  val sizes = item.sizeOptions.ifEmpty { listOf("Regular", "Large") }
  var selectedSize by remember { mutableStateOf(sizes.first()) }
  val selectedAddons = remember { mutableStateListOf<Addon>() }
  var quantity by remember { mutableIntStateOf(1) }
  var note by remember { mutableStateOf("") }

  val availableAddons = allAddons.filter { item.addonIds.isEmpty() || item.addonIds.contains(it.id) }
  val sizeExtra = if (selectedSize == "Large") 4000L else if (selectedSize == "Family") 9000L else 0L
  val unitTotal = item.pricePaise + sizeExtra + selectedAddons.sumOf { it.pricePaise }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 26.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        CafeItemImage(
          imageKey = item.imageKey,
          imageUrl = item.imageUrl,
          contentDescription = item.name,
          modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            VegIndicator(item.vegetarian)
            Spacer(Modifier.width(6.dp))
            Text(item.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          }
          Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }

      Spacer(Modifier.height(16.dp))
      Text("Choose Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        sizes.forEach { sz ->
          FilterChip(
            selected = selectedSize == sz,
            onClick = { selectedSize = sz },
            label = { Text(if (sz == "Large") "$sz (+₹40)" else sz) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = EspressoBrown,
              selectedLabelColor = WarmCream
            )
          )
        }
      }

      if (availableAddons.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        Text("Add-ons", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        availableAddons.forEach { addon ->
          val checked = selectedAddons.any { it.id == addon.id }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Checkbox(
              checked = checked,
              onCheckedChange = { if (it) selectedAddons.add(addon) else selectedAddons.removeAll { a -> a.id == addon.id } }
            )
            Text(addon.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("+${PricingEngine.formatRupees(addon.pricePaise)}", style = MaterialTheme.typography.labelLarge, color = EspressoBrown)
          }
        }
      }

      Spacer(Modifier.height(10.dp))
      OutlinedTextField(
        value = note,
        onValueChange = { note = it.take(150) },
        label = { Text("Special instructions (less sugar, extra hot...)") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      )

      Spacer(Modifier.height(18.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(14.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (quantity > 1) quantity-- }) {
              Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
            }
            Text("$quantity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = { if (quantity < 50) quantity++ }) {
              Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
            }
          }
        }
        Button(
          onClick = { onAdd(selectedSize, selectedAddons.toList(), quantity, note) },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = EspressoBrown, contentColor = WarmCream),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("confirm_add_to_cart_button")
        ) {
          Text("Add • ${PricingEngine.formatRupees(unitTotal * quantity)}")
        }
      }
    }
  }
}

@Composable
fun CustomerCartScreen(
  state: CustomerUiState,
  onUpdateQty: (String, Int) -> Unit,
  onApplyCoupon: (String) -> Unit,
  onSetOrderType: (OrderType) -> Unit,
  onSetMethod: (CounterPaymentMethod) -> Unit,
  onNotesChange: (String) -> Unit,
  onVerifyQrPayload: (String) -> Unit,
  onVerifyTableCode: (String) -> Unit,
  onPlaceOrder: () -> Unit,
  modifier: Modifier = Modifier
) {
  var couponInput by remember { mutableStateOf(state.appliedCoupon?.code.orEmpty()) }
  var tableCodeInput by remember { mutableStateOf(state.verifiedTable?.tableCode.orEmpty()) }
  var showQrDialog by remember { mutableStateOf(false) }
  var qrText by remember { mutableStateOf("") }
  var cameraPermissionGranted by remember { mutableStateOf(false) }

  val cameraLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    cameraPermissionGranted = granted
    showQrDialog = true
  }

  val pricing = state.pricing

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Text("Your Order", style = MaterialTheme.typography.headlineMedium)
      Text("Pay conveniently at the Rajveer Cafe counter.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (!state.offlineDraftNotice.isNullOrBlank()) {
      item { OfflineBanner(state.offlineDraftNotice) }
    }

    if (state.cart.isEmpty()) {
      item {
        EmptyStateCard(
          title = "Your cart is empty",
          message = "Browse Rajveer Cafe signature coffees, masala chai, and fresh bakery items to start an order.",
          icon = Icons.Rounded.ShoppingBag
        )
      }
      return@LazyColumn
    }

    // Line items
    items(state.cart, key = { it.cartKey }) { line ->
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(line.item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text = buildString {
                append(line.selectedSize)
                if (line.selectedAddons.isNotEmpty()) append(" • ${line.selectedAddons.joinToString { it.name }}")
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (line.customizationNote.isNotBlank()) {
              Text("\"${line.customizationNote}\"", style = MaterialTheme.typography.labelSmall, color = SaffronGold)
            }
            Spacer(Modifier.height(4.dp))
            Text(PricingEngine.formatRupees(line.lineTotalPaise), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = EspressoBrown)
          }
          Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { onUpdateQty(line.cartKey, -1) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
              }
              Text("${line.quantity}", fontWeight = FontWeight.Bold)
              IconButton(onClick = { onUpdateQty(line.cartKey, 1) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase")
              }
            }
          }
        }
      }
    }

    // Order Mode + Table QR
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text("Dining Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
              selected = state.orderType == OrderType.TAKEAWAY,
              onClick = { onSetOrderType(OrderType.TAKEAWAY) },
              label = { Text("Takeaway") },
              leadingIcon = { Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp)) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EspressoBrown, selectedLabelColor = WarmCream),
              modifier = Modifier.weight(1f)
            )
            FilterChip(
              selected = state.orderType == OrderType.DINE_IN,
              onClick = { onSetOrderType(OrderType.DINE_IN) },
              label = { Text("Dine-in") },
              leadingIcon = { Icon(Icons.Rounded.TableRestaurant, contentDescription = null, modifier = Modifier.size(16.dp)) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EspressoBrown, selectedLabelColor = WarmCream),
              modifier = Modifier.weight(1f)
            )
          }

          if (state.orderType == OrderType.DINE_IN) {
            Spacer(Modifier.height(12.dp))
            if (state.verifiedTable != null && state.verifiedTableTokenId != null) {
              Surface(color = SuccessContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessForest)
                  Spacer(Modifier.width(8.dp))
                  Text(
                    "Verified ${state.verifiedTable.label} (${state.verifiedTable.tableCode})",
                    color = SuccessForest,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = tableCodeInput,
                onValueChange = { tableCodeInput = it.uppercase().take(12) },
                label = { Text("Manual Table Code (e.g. T01)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
              )
              Button(
                onClick = { onVerifyTableCode(tableCodeInput) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(50.dp)
              ) { Text("Verify") }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
              onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("scan_table_qr_button")
            ) {
              Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Scan / Enter Signed Table QR")
            }
          }
        }
      }
    }

    // Coupon
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Apply Discount Coupon", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = couponInput,
              onValueChange = { couponInput = it.uppercase().take(20) },
              placeholder = { Text("RAJVEER10") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f)
            )
            Button(
              onClick = { onApplyCoupon(couponInput) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.height(50.dp)
            ) { Text("Apply") }
          }
          if (!pricing.couponMessage.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(pricing.couponMessage, style = MaterialTheme.typography.bodySmall, color = SaffronGold)
          }
        }
      }
    }

    // Counter Payment Preference & Bill Summary
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Payments, contentDescription = null, tint = EspressoBrown, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Counter Payment Method", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.settings.upiPaymentEnabled) {
              FilterChip(
                selected = state.preferredCounterMethod == CounterPaymentMethod.UPI,
                onClick = { onSetMethod(CounterPaymentMethod.UPI) },
                label = { Text("UPI at Counter") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EspressoBrown, selectedLabelColor = WarmCream)
              )
            }
            if (state.settings.cashPaymentEnabled) {
              FilterChip(
                selected = state.preferredCounterMethod == CounterPaymentMethod.CASH,
                onClick = { onSetMethod(CounterPaymentMethod.CASH) },
                label = { Text("Cash at Counter") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EspressoBrown, selectedLabelColor = WarmCream)
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = state.orderNotes,
            onValueChange = onNotesChange,
            label = { Text("Order notes (optional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(Modifier.height(14.dp))
          HorizontalDivider()
          Spacer(Modifier.height(10.dp))
          PriceRow("Subtotal", PricingEngine.formatRupees(pricing.subtotalPaise))
          if (pricing.discountPaise > 0L) {
            PriceRow("Discount (${pricing.appliedCouponCode})", "-${PricingEngine.formatRupees(pricing.discountPaise)}")
          }
          if (state.settings.gstEnabled) {
            PriceRow("GST (${state.settings.gstPercent}%)", PricingEngine.formatRupees(pricing.taxPaise))
          }
          Spacer(Modifier.height(6.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Payable at Counter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(PricingEngine.formatRupees(pricing.totalPaise), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EspressoBrown)
          }
          Spacer(Modifier.height(14.dp))
          Button(
            onClick = onPlaceOrder,
            enabled = !state.isLoading && state.settings.openForOrders,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = DeepCoffee),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("place_order_button")
          ) {
            Text(
              "Place Order • ${PricingEngine.formatRupees(pricing.totalPaise)}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }

  if (showQrDialog) {
    AlertDialog(
      onDismissRequest = { showQrDialog = false },
      title = { Text("Verify Table QR Token") },
      text = {
        Column {
          Text(
            if (cameraPermissionGranted) {
              "Camera permission granted. Enter or paste the signed table QR payload printed on your table card:"
            } else {
              "Camera access not enabled. Paste the signed table QR string or use the manual table code fallback:"
            },
            style = MaterialTheme.typography.bodySmall
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = qrText,
            onValueChange = { qrText = it },
            placeholder = { Text("RAJVEER|T01|tbl_01|tok_...|sig") },
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          onVerifyQrPayload(qrText)
          showQrDialog = false
        }) { Text("Validate Token") }
      },
      dismissButton = {
        TextButton(onClick = { showQrDialog = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun PriceRow(label: String, value: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 3.dp),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
fun OrderConfirmationDialog(
  order: CafeOrder,
  upiId: String,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessForest, modifier = Modifier.size(36.dp)) },
    title = { Text("Order Placed!") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Order ID: ${order.orderNumber}", fontWeight = FontWeight.Bold)
        Text("Type: ${order.typeEnum.label}${if (order.tableCode.isNotBlank()) " • Table ${order.tableCode}" else ""}")
        Text("Total: ${PricingEngine.formatRupees(order.totalPaise)} (${order.paymentStatusEnum.label})")
        Spacer(Modifier.height(4.dp))
        Text(
          "Please pay ${PricingEngine.formatRupees(order.totalPaise)} via ${order.methodEnum.label} at the Rajveer Cafe counter. Payment is marked PAID only after staff confirmation.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (order.methodEnum == CounterPaymentMethod.UPI && upiId.isNotBlank()) {
          Text("Counter UPI ID: $upiId", style = MaterialTheme.typography.labelLarge, color = EspressoBrown)
        }
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) { Text("Track Order") }
    }
  )
}
