package com.rajveercafe.core.ui.admin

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rajveercafe.core.engine.PaymentGuard
import com.rajveercafe.core.engine.PricingEngine
import com.rajveercafe.core.model.CafeOrder
import com.rajveercafe.core.model.CounterPaymentMethod
import com.rajveercafe.core.model.OrderStatus
import com.rajveercafe.core.model.OrderType
import com.rajveercafe.core.model.StaffRole
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.StatusAmber
import com.rajveercafe.core.theme.SuccessContainer
import com.rajveercafe.core.theme.SuccessForest
import com.rajveercafe.core.theme.WarmCream
import com.rajveercafe.core.ui.components.EmptyStateCard
import com.rajveercafe.core.ui.components.MetricKpiCard
import com.rajveercafe.core.ui.components.PaymentBadge
import com.rajveercafe.core.ui.components.SalesBarChart
import com.rajveercafe.core.ui.components.StatusBadge
import com.rajveercafe.core.viewmodel.AdminUiState

@Composable
fun AdminDashboardScreen(
  state: AdminUiState,
  onOpenOrders: () -> Unit,
  onSeedCatalog: () -> Unit,
  modifier: Modifier = Modifier
) {
  val chartData = listOf(
    "Cash" to state.payments.filter { it.method == CounterPaymentMethod.CASH.name }.sumOf { it.amountPaise },
    "UPI" to state.payments.filter { it.method == CounterPaymentMethod.UPI.name }.sumOf { it.amountPaise },
    "Dine-in" to state.orders.filter { it.typeEnum == OrderType.DINE_IN }.sumOf { it.totalPaise },
    "Takeaway" to state.orders.filter { it.typeEnum == OrderType.TAKEAWAY }.sumOf { it.totalPaise }
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Surface(
        color = DeepCoffee,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(18.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "LIVE OPERATIONS",
              style = MaterialTheme.typography.labelSmall,
              color = SaffronGold,
              fontWeight = FontWeight.Bold
            )
            Text(
              state.settings.cafeName,
              style = MaterialTheme.typography.headlineMedium,
              color = WarmCream
            )
            Text(
              "${state.authorizedStaff?.fullName ?: "Staff"} • ${state.authorizedStaff?.roleEnum?.label ?: ""}",
              style = MaterialTheme.typography.bodySmall,
              color = WarmCream.copy(alpha = 0.78f)
            )
          }
          Surface(
            color = if (state.settings.openForOrders) SuccessContainer else MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(50)
          ) {
            Text(
              if (state.settings.openForOrders) "OPEN" else "CLOSED",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (state.settings.openForOrders) SuccessForest else MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
          }
        }
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricKpiCard(
          label = "Confirmed Sales",
          value = PricingEngine.formatRupees(state.totalRevenuePaise),
          icon = Icons.Rounded.CurrencyRupee,
          accent = SuccessForest,
          modifier = Modifier.weight(1f)
        )
        MetricKpiCard(
          label = "Active Orders",
          value = "${state.activeOrderCount}",
          icon = Icons.Rounded.ReceiptLong,
          accent = SaffronGold,
          modifier = Modifier.weight(1f)
        )
      }
      Spacer(Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricKpiCard(
          label = "Pending Counter Pay",
          value = "${state.unpaidOrderCount}",
          icon = Icons.Rounded.AccountBalanceWallet,
          accent = StatusAmber,
          modifier = Modifier.weight(1f)
        )
        MetricKpiCard(
          label = "Occupied Tables",
          value = "${state.occupiedTableCount}/${state.tables.size}",
          icon = Icons.Rounded.TableRestaurant,
          accent = EspressoBrown,
          modifier = Modifier.weight(1f)
        )
      }
    }

    if (state.menuItems.isEmpty() && state.authorizedStaff?.roleEnum == StaffRole.OWNER) {
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = DeepCoffee)
              Spacer(Modifier.width(8.dp))
              Text("Initialize Rajveer Cafe Catalog", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text(
              "Your Firestore catalog is empty. Write starter categories, signature items, add-ons, coupon RAJVEER10, and tables T01–T04 into Firestore.",
              style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            Button(
              onClick = onSeedCatalog,
              colors = ButtonDefaults.buttonColors(containerColor = DeepCoffee, contentColor = SaffronGold),
              modifier = Modifier.testTag("seed_catalog_button")
            ) { Text("Seed Starter Menu to Firestore") }
          }
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text("Sales Breakdown (Cash / UPI / Mode)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(12.dp))
          SalesBarChart(chartData)
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Recent Incoming Orders", style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = onOpenOrders) { Text("View All") }
      }
    }

    if (state.orders.isEmpty()) {
      item {
        EmptyStateCard(
          title = "Waiting for orders",
          message = "Orders placed in the Rajveer Cafe Customer App appear here immediately."
        )
      }
    } else {
      items(state.orders.take(5), key = { it.id }) { order ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text("${order.orderNumber} • ${order.customerName}", fontWeight = FontWeight.Bold)
              Text(
                "${order.typeEnum.label}${if (order.tableCode.isNotBlank()) " (${order.tableCode})" else ""} • ${PricingEngine.formatRupees(order.totalPaise)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
              StatusBadge(order.statusEnum)
              PaymentBadge(order.paymentStatusEnum)
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminOrdersScreen(
  state: AdminUiState,
  onUpdateStatus: (CafeOrder, OrderStatus) -> Unit,
  onRecordPayment: (CafeOrder, CounterPaymentMethod, String) -> Unit,
  modifier: Modifier = Modifier
) {
  var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
  var typeFilter by remember { mutableStateOf<OrderType?>(null) }
  var paymentDialogOrder by remember { mutableStateOf<CafeOrder?>(null) }

  val filtered = state.orders.filter { o ->
    (statusFilter == null || o.statusEnum == statusFilter) &&
      (typeFilter == null || o.typeEnum == typeFilter)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Text("Live Order Queue", style = MaterialTheme.typography.headlineMedium)
    }
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = statusFilter == null,
            onClick = { statusFilter = null },
            label = { Text("All (${state.orders.size})") }
          )
        }
        listOf(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.COMPLETED).forEach { st ->
          item {
            FilterChip(
              selected = statusFilter == st,
              onClick = { statusFilter = st },
              label = { Text(st.label) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EspressoBrown, selectedLabelColor = WarmCream)
            )
          }
        }
      }
      Spacer(Modifier.height(4.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All Types") })
        FilterChip(selected = typeFilter == OrderType.DINE_IN, onClick = { typeFilter = OrderType.DINE_IN }, label = { Text("Dine-in") })
        FilterChip(selected = typeFilter == OrderType.TAKEAWAY, onClick = { typeFilter = OrderType.TAKEAWAY }, label = { Text("Takeaway") })
      }
    }

    if (filtered.isEmpty()) {
      item {
        EmptyStateCard(title = "No matching orders", message = "Try clearing filters or wait for new customer orders.")
      }
    } else {
      items(filtered, key = { it.id }) { order ->
        val nextStatuses = PaymentGuard.nextAllowedStatuses(order.statusEnum)
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Column {
                Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  "${order.customerName} • ${order.customerPhone}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBadge(order.statusEnum)
                PaymentBadge(order.paymentStatusEnum)
              }
            }
            Text(
              "${order.typeEnum.label}${if (order.tableCode.isNotBlank()) " • Table ${order.tableCode}" else ""} • ${order.itemCount} item(s) • ${PricingEngine.formatRupees(order.totalPaise)}",
              style = MaterialTheme.typography.labelLarge,
              color = EspressoBrown
            )
            if (order.notes.isNotBlank()) {
              Text("Note: ${order.notes}", style = MaterialTheme.typography.bodySmall, color = SaffronGold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              nextStatuses.forEach { next ->
                if (next == OrderStatus.REJECTED) {
                  OutlinedButton(
                    onClick = { onUpdateStatus(order, next) },
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reject")
                  }
                } else {
                  Button(
                    onClick = { onUpdateStatus(order, next) },
                    colors = ButtonDefaults.buttonColors(containerColor = EspressoBrown, contentColor = WarmCream),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(next.label)
                  }
                }
              }
            }
            if (PaymentGuard.canRecordPayment(order.paymentStatusEnum, order.statusEnum)) {
              Button(
                onClick = { paymentDialogOrder = order },
                colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = DeepCoffee),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("record_payment_button_${order.id}")
              ) {
                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Confirm Counter Payment (${PricingEngine.formatRupees(order.totalPaise)})")
              }
            }
          }
        }
      }
    }
  }

  paymentDialogOrder?.let { target ->
    var method by remember { mutableStateOf(target.methodEnum) }
    var refNote by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { paymentDialogOrder = null },
      title = { Text("Record Counter Payment") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("${target.orderNumber} • Amount: ${PricingEngine.formatRupees(target.totalPaise)}", fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.settings.cashPaymentEnabled) {
              FilterChip(selected = method == CounterPaymentMethod.CASH, onClick = { method = CounterPaymentMethod.CASH }, label = { Text("Cash") })
            }
            if (state.settings.upiPaymentEnabled) {
              FilterChip(selected = method == CounterPaymentMethod.UPI, onClick = { method = CounterPaymentMethod.UPI }, label = { Text("UPI") })
            }
          }
          OutlinedTextField(
            value = refNote,
            onValueChange = { refNote = it },
            label = { Text("Reference / Receipt Note (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Text(
            "Recorded atomically with staff ID & timestamp. Duplicate payments are blocked.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          onRecordPayment(target, method, refNote)
          paymentDialogOrder = null
        }) { Text("Confirm Paid") }
      },
      dismissButton = {
        TextButton(onClick = { paymentDialogOrder = null }) { Text("Cancel") }
      }
    )
  }
}
