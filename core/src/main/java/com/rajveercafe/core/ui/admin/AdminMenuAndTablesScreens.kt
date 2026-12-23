package com.rajveercafe.core.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.rajveercafe.core.model.CafeTable
import com.rajveercafe.core.model.MenuCategory
import com.rajveercafe.core.model.MenuItem
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.WarmCream
import com.rajveercafe.core.ui.components.CafeItemImage
import com.rajveercafe.core.ui.components.QrMatrixCanvas
import com.rajveercafe.core.viewmodel.AdminUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminMenuScreen(
  state: AdminUiState,
  onSaveCategory: (MenuCategory) -> Unit,
  onSaveItem: (MenuItem) -> Unit,
  onDeleteItem: (MenuItem) -> Unit,
  onSaveAddon: (Addon) -> Unit,
  modifier: Modifier = Modifier
) {
  var editingItem by remember { mutableStateOf<MenuItem?>(null) }
  var showNewCategory by remember { mutableStateOf(false) }
  var showNewAddon by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Text("Menu & Catalog", style = MaterialTheme.typography.headlineMedium)
      Text("Live updates sync instantly to the Customer App.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = { editingItem = MenuItem(categoryId = state.categories.firstOrNull()?.id ?: "cat_signature", pricePaise = 15000L) },
          colors = ButtonDefaults.buttonColors(containerColor = EspressoBrown, contentColor = WarmCream),
          modifier = Modifier.testTag("admin_add_item_button")
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Item")
        }
        OutlinedButton(onClick = { showNewCategory = true }) { Text("+ Category") }
        OutlinedButton(onClick = { showNewAddon = true }) { Text("+ Add-on") }
      }
    }

    item {
      Text("Categories (${state.categories.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(state.categories, key = { it.id }) { cat ->
      Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column {
            Text(cat.name, fontWeight = FontWeight.Bold)
            Text(cat.subtitle.ifBlank { "Sort #${cat.sortOrder}" }, style = MaterialTheme.typography.bodySmall)
          }
          Switch(checked = cat.visible, onCheckedChange = { onSaveCategory(cat.copy(visible = it)) })
        }
      }
    }

    item {
      Spacer(Modifier.height(4.dp))
      Text("Menu Items (${state.menuItems.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(state.menuItems, key = { it.id }) { item ->
      Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
          CafeItemImage(
            imageKey = item.imageKey,
            imageUrl = item.imageUrl,
            contentDescription = item.name,
            modifier = Modifier.size(58.dp).clip(RoundedCornerShape(12.dp))
          )
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(item.name, fontWeight = FontWeight.Bold)
            Text(
              "${PricingEngine.formatRupees(item.pricePaise)} • ${if (item.available) "Available" else "Sold out"}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(checked = item.available, onCheckedChange = { onSaveItem(item.copy(available = it)) })
          IconButton(onClick = { editingItem = item }) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.name}")
          }
          IconButton(onClick = { onDeleteItem(item) }) {
            Icon(Icons.Rounded.Delete, contentDescription = "Delete ${item.name}", tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
  }

  editingItem?.let { current ->
    var name by remember { mutableStateOf(current.name) }
    var desc by remember { mutableStateOf(current.description) }
    var priceRupees by remember { mutableStateOf((current.pricePaise / 100L).toString()) }
    var imageKey by remember { mutableStateOf(current.imageKey) }
    var imageUrl by remember { mutableStateOf(current.imageUrl) }
    var catId by remember { mutableStateOf(current.categoryId) }
    var veg by remember { mutableStateOf(current.vegetarian) }
    var featured by remember { mutableStateOf(current.featured) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) imageUrl = uri.toString()
    }

    AlertDialog(
      onDismissRequest = { editingItem = null },
      title = { Text(if (current.id.isBlank()) "Add Menu Item" else "Edit Menu Item") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name") }, singleLine = true)
          OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
          OutlinedTextField(value = priceRupees, onValueChange = { priceRupees = it.filter { c -> c.isDigit() } }, label = { Text("Price (₹)") }, singleLine = true)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("hero", "chai", "cold_brew", "bakery").forEach { key ->
              FilterChip(selected = imageKey == key, onClick = { imageKey = key }, label = { Text(key) })
            }
          }
          OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (imageUrl.isNotBlank()) "Photo Selected" else "Pick Photo (Photo Picker)")
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Vegetarian")
            Switch(checked = veg, onCheckedChange = { veg = it })
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Featured Signature")
            Switch(checked = featured, onCheckedChange = { featured = it })
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          val paise = (priceRupees.toLongOrNull() ?: 100L).coerceAtLeast(1L) * 100L
          onSaveItem(
            current.copy(
              categoryId = catId.ifBlank { state.categories.firstOrNull()?.id ?: "cat_signature" },
              name = name,
              description = desc,
              pricePaise = paise,
              imageKey = imageKey,
              imageUrl = imageUrl,
              vegetarian = veg,
              featured = featured
            )
          )
          editingItem = null
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { editingItem = null }) { Text("Cancel") } }
    )
  }

  if (showNewCategory) {
    var name by remember { mutableStateOf("") }
    var sub by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showNewCategory = false },
      title = { Text("New Category") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
          OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("Subtitle") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = {
          onSaveCategory(MenuCategory(name = name, subtitle = sub, sortOrder = state.categories.size + 1))
          showNewCategory = false
        }) { Text("Create") }
      },
      dismissButton = { TextButton(onClick = { showNewCategory = false }) { Text("Cancel") } }
    )
  }

  if (showNewAddon) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("40") }
    AlertDialog(
      onDismissRequest = { showNewAddon = false },
      title = { Text("New Add-on") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Add-on Name") }, singleLine = true)
          OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() } }, label = { Text("Price (₹)") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = {
          onSaveAddon(Addon(name = name, pricePaise = (price.toLongOrNull() ?: 0L) * 100L))
          showNewAddon = false
        }) { Text("Create") }
      },
      dismissButton = { TextButton(onClick = { showNewAddon = false }) { Text("Cancel") } }
    )
  }
}

@Composable
fun AdminTablesScreen(
  state: AdminUiState,
  onSaveTable: (CafeTable) -> Unit,
  onRotateQr: (CafeTable) -> Unit,
  onDismissQr: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showAddTable by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
          Text("Tables & Expiring QR", style = MaterialTheme.typography.headlineMedium)
          Text("Regenerating a QR immediately revokes the previous token.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(
          onClick = { showAddTable = true },
          colors = ButtonDefaults.buttonColors(containerColor = EspressoBrown, contentColor = WarmCream)
        ) { Text("+ Table") }
      }
    }

    items(state.tables, key = { it.id }) { table ->
      Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
              Text("${table.label} (${table.tableCode})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                "Seats ${table.capacity} • Token v${table.currentTokenVersion} • ${if (table.occupied) "Occupied" else "Free"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Switch(checked = table.occupied, onCheckedChange = { onSaveTable(table.copy(occupied = it)) })
          }
          Button(
            onClick = { onRotateQr(table) },
            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = DeepCoffee),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("rotate_qr_button_${table.id}")
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Generate / Rotate Expiring QR")
          }
        }
      }
    }
  }

  if (showAddTable) {
    var code by remember { mutableStateOf("T0${state.tables.size + 1}") }
    var label by remember { mutableStateOf("Table ${state.tables.size + 1}") }
    var seats by remember { mutableStateOf("4") }
    AlertDialog(
      onDismissRequest = { showAddTable = false },
      title = { Text("Add Cafe Table") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Table Code (e.g. T05)") }, singleLine = true)
          OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, singleLine = true)
          OutlinedTextField(value = seats, onValueChange = { seats = it.filter { c -> c.isDigit() } }, label = { Text("Capacity") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = {
          onSaveTable(CafeTable(tableCode = code, label = label, capacity = seats.toIntOrNull() ?: 4))
          showAddTable = false
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showAddTable = false }) { Text("Cancel") } }
    )
  }

  state.activeQrPreview?.let { (token, payload) ->
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    val expiryText = token.expiresAt?.toDate()?.let { fmt.format(it) } ?: "Active"
    AlertDialog(
      onDismissRequest = onDismissQr,
      icon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = EspressoBrown) },
      title = { Text("Table ${token.tableCode} QR (v${token.tokenVersion})") },
      text = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
          QrMatrixCanvas(payload = payload, modifier = Modifier.size(200.dp))
          Text("Expires: $expiryText", style = MaterialTheme.typography.labelLarge, color = EspressoBrown)
          Text(
            payload,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            "Previous QR token has been revoked in Firestore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      },
      confirmButton = { Button(onClick = onDismissQr) { Text("Done") } }
    )
  }
}
