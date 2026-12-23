package com.rajveercafe.core.ui.customer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rajveercafe.core.R
import com.rajveercafe.core.engine.PricingEngine
import com.rajveercafe.core.model.MenuItem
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

@Composable
fun CustomerHomeScreen(
  state: CustomerUiState,
  onSearchChange: (String) -> Unit,
  onSelectCategory: (String?) -> Unit,
  onItemClick: (MenuItem) -> Unit,
  onOpenQrCart: () -> Unit,
  modifier: Modifier = Modifier
) {
  val featuredItems = state.menuItems.filter { it.featured && it.available }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 104.dp)
  ) {
    // Editorial Hero Header
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(216.dp)
          .padding(horizontal = 16.dp, vertical = 10.dp)
          .clip(RoundedCornerShape(24.dp))
      ) {
        Image(
          painter = painterResource(R.drawable.img_cafe_hero),
          contentDescription = "Rajveer Cafe artisan coffee hero",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.25f), DeepCoffee.copy(alpha = 0.90f))
              )
            )
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
          verticalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              color = if (state.settings.openForOrders) SuccessContainer else MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(50)
            ) {
              Text(
                text = if (state.settings.openForOrders) "OPEN FOR ORDERS" else "CURRENTLY CLOSED",
                color = if (state.settings.openForOrders) SuccessForest else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
            Surface(
              color = SaffronGold,
              shape = RoundedCornerShape(50),
              onClick = onOpenQrCart,
              modifier = Modifier.testTag("home_qr_shortcut")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan table QR", tint = DeepCoffee, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = state.verifiedTable?.tableCode ?: "Table QR",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = DeepCoffee
                )
              }
            }
          }

          Column {
            Text(
              text = "Welcome, ${state.customer?.fullName?.substringBefore(' ') ?: "Guest"}",
              style = MaterialTheme.typography.labelLarge,
              color = SaffronGold
            )
            Text(
              text = state.settings.cafeName,
              style = MaterialTheme.typography.headlineLarge,
              color = WarmCream
            )
            Text(
              text = state.settings.tagline,
              style = MaterialTheme.typography.bodySmall,
              color = WarmCream.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }

    if (!state.offlineDraftNotice.isNullOrBlank()) {
      item {
        OfflineBanner(
          message = state.offlineDraftNotice,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
      }
    }

    // Search Menu
    item {
      OutlinedTextField(
        value = state.searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search masala chai, cold brew, puffs...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (state.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp)
          .testTag("menu_search_input")
      )
    }

    // Categories
    item {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        item {
          FilterChip(
            selected = state.selectedCategoryId == null,
            onClick = { onSelectCategory(null) },
            label = { Text("All Menu") },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = EspressoBrown,
              selectedLabelColor = WarmCream
            )
          )
        }
        items(state.categories, key = { it.id }) { cat ->
          FilterChip(
            selected = state.selectedCategoryId == cat.id,
            onClick = { onSelectCategory(cat.id) },
            label = { Text(cat.name) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = EspressoBrown,
              selectedLabelColor = WarmCream
            )
          )
        }
      }
    }

    // Featured Carousel
    if (featuredItems.isNotEmpty() && state.searchQuery.isBlank() && state.selectedCategoryId == null) {
      item {
        Text(
          text = "Chef & Barista Signatures",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(featuredItems, key = { "feat_${it.id}" }) { item ->
            Card(
              modifier = Modifier
                .width(200.dp)
                .clickable { onItemClick(item) },
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
              Column {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                ) {
                  CafeItemImage(
                    imageKey = item.imageKey,
                    imageUrl = item.imageUrl,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize()
                  )
                  Surface(
                    color = SaffronGold,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .padding(8.dp)
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Icon(Icons.Rounded.Star, contentDescription = null, tint = DeepCoffee, modifier = Modifier.size(12.dp))
                      Spacer(Modifier.width(3.dp))
                      Text("Signature", style = MaterialTheme.typography.labelSmall, color = DeepCoffee, fontWeight = FontWeight.Bold)
                    }
                  }
                }
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Spacer(Modifier.height(4.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = PricingEngine.formatRupees(item.pricePaise),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = EspressoBrown
                    )
                    Text("${item.prepMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
            }
          }
        }
      }
    }

    // Menu Header
    item {
      Text(
        text = if (state.selectedCategoryId == null) "Full Menu" else
          state.categories.firstOrNull { it.id == state.selectedCategoryId }?.name ?: "Menu",
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
      )
    }

    if (state.filteredMenuItems.isEmpty()) {
      item {
        EmptyStateCard(
          title = "No menu items yet",
          message = "Menu updates sync live from Rajveer Cafe Admin as soon as items are published.",
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
      }
    } else {
      items(state.filteredMenuItems, key = { it.id }) { item ->
        MenuListCard(
          item = item,
          onClick = { onItemClick(item) },
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
      }
    }
  }
}

@Composable
private fun MenuListCard(
  item: MenuItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(enabled = item.available) { onClick() }
      .testTag("menu_item_card_${item.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          VegIndicator(isVeg = item.vegetarian)
          Spacer(Modifier.width(8.dp))
          Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(Modifier.width(3.dp))
          Text("${item.prepMinutes} min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(
          text = item.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = PricingEngine.formatRupees(item.pricePaise),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = EspressoBrown
          )
          if (!item.available) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(50)) {
              Text(
                "Sold Out",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }
          }
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CafeItemImage(
          imageKey = item.imageKey,
          imageUrl = item.imageUrl,
          contentDescription = item.name,
          modifier = Modifier
            .size(92.dp)
            .clip(RoundedCornerShape(16.dp))
        )
        Spacer(Modifier.height(6.dp))
        Button(
          onClick = onClick,
          enabled = item.available,
          shape = RoundedCornerShape(50),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
          colors = ButtonDefaults.buttonColors(containerColor = EspressoBrown, contentColor = WarmCream),
          modifier = Modifier.height(34.dp)
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(3.dp))
          Text("Add", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}
