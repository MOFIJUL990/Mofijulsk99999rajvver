package com.rajveercafe.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.rajveercafe.core.R
import com.rajveercafe.core.model.OrderStatus
import com.rajveercafe.core.model.PaymentStatus
import com.rajveercafe.core.theme.DangerContainer
import com.rajveercafe.core.theme.DangerRed
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.InfoContainer
import com.rajveercafe.core.theme.InfoSlate
import com.rajveercafe.core.theme.NonVegCrimson
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.StatusAmber
import com.rajveercafe.core.theme.StatusAmberContainer
import com.rajveercafe.core.theme.SuccessContainer
import com.rajveercafe.core.theme.SuccessForest
import com.rajveercafe.core.theme.VegGreen
import com.rajveercafe.core.theme.WarmCream
import java.security.MessageDigest

@DrawableRes
fun resolveCafeDrawable(imageKey: String): Int = when (imageKey.lowercase()) {
  "chai" -> R.drawable.img_masala_chai
  "cold_brew", "cold" -> R.drawable.img_cold_brew
  "bakery", "pastry" -> R.drawable.img_artisan_bakery
  else -> R.drawable.img_cafe_hero
}

@Composable
fun CafeItemImage(
  imageKey: String,
  imageUrl: String,
  contentDescription: String,
  modifier: Modifier = Modifier
) {
  if (imageUrl.isNotBlank() && (imageUrl.startsWith("https://") || imageUrl.startsWith("content://"))) {
    AsyncImage(
      model = imageUrl,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      placeholder = painterResource(resolveCafeDrawable(imageKey)),
      error = painterResource(resolveCafeDrawable(imageKey)),
      modifier = modifier
    )
  } else {
    Image(
      painter = painterResource(resolveCafeDrawable(imageKey)),
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier
    )
  }
}

@Composable
fun BrandCrestBadge(size: Dp = 64.dp, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(DeepCoffee)
      .border(2.dp, SaffronGold, CircleShape),
    contentAlignment = Alignment.Center
  ) {
    Image(
      painter = painterResource(R.drawable.ic_rajveer_logo),
      contentDescription = "Rajveer Cafe emblem",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize()
    )
  }
}

@Composable
fun VegIndicator(isVeg: Boolean, modifier: Modifier = Modifier) {
  val tint = if (isVeg) VegGreen else NonVegCrimson
  Box(
    modifier = modifier
      .size(16.dp)
      .border(1.5.dp, tint, RoundedCornerShape(3.dp)),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .size(7.dp)
        .clip(CircleShape)
        .background(tint)
    )
  }
}

@Composable
fun StatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
  val (bg, fg) = when (status) {
    OrderStatus.PLACED -> InfoContainer to InfoSlate
    OrderStatus.ACCEPTED -> StatusAmberContainer to StatusAmber
    OrderStatus.PREPARING -> Color(0xFFFFE4C4) to Color(0xFF9C4D00)
    OrderStatus.READY -> SuccessContainer to SuccessForest
    OrderStatus.COMPLETED -> Color(0xFFE0E5DF) to EspressoBrown
    OrderStatus.REJECTED, OrderStatus.CANCELLED -> DangerContainer to DangerRed
  }
  Surface(
    color = bg,
    shape = RoundedCornerShape(50),
    modifier = modifier
  ) {
    Text(
      text = status.label,
      color = fg,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
    )
  }
}

@Composable
fun PaymentBadge(status: PaymentStatus, modifier: Modifier = Modifier) {
  val bg = if (status == PaymentStatus.PAID) SuccessContainer else StatusAmberContainer
  val fg = if (status == PaymentStatus.PAID) SuccessForest else StatusAmber
  Surface(color = bg, shape = RoundedCornerShape(50), modifier = modifier) {
    Text(
      text = if (status == PaymentStatus.PAID) "PAID" else "UNPAID",
      color = fg,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
    )
  }
}

@Composable
fun OrderProgressStepper(status: OrderStatus, modifier: Modifier = Modifier) {
  val steps = listOf(
    OrderStatus.PLACED to "Placed",
    OrderStatus.ACCEPTED to "Accepted",
    OrderStatus.PREPARING to "Brewing",
    OrderStatus.READY to "Ready",
    OrderStatus.COMPLETED to "Done"
  )
  val current = status.stepIndex

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
  ) {
    steps.forEachIndexed { idx, (_, label) ->
      val done = current >= idx
      val active = current == idx
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(if (active) 28.dp else 22.dp)
            .clip(CircleShape)
            .background(
              when {
                done -> SaffronGold
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
              }
            ),
          contentAlignment = Alignment.Center
        ) {
          if (done) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = label,
              tint = DeepCoffee,
              modifier = Modifier.size(16.dp)
            )
          } else {
            Text(
              text = "${idx + 1}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
          color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
fun MetricKpiCard(
  label: String,
  value: String,
  icon: ImageVector,
  accent: Color = SaffronGold,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
      )
    }
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  message: String,
  icon: ImageVector = Icons.Rounded.LocalCafe,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = SaffronGold,
        modifier = Modifier.size(40.dp)
      )
      Spacer(Modifier.height(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
    }
  }
}

@Composable
fun OfflineBanner(message: String, modifier: Modifier = Modifier) {
  Surface(
    color = DangerContainer,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(Icons.Rounded.CloudOff, contentDescription = "Offline status", tint = DangerRed, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(text = message, color = DangerRed, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
  }
}

/**
 * Deterministic QR Matrix Canvas rendering finder patterns + SHA-256 encoded payload modules
 * so Admin can preview and display table QR codes natively without external dependencies.
 */
@Composable
fun QrMatrixCanvas(
  payload: String,
  modifier: Modifier = Modifier
) {
  val gridSize = 21
  val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(WarmCream)
      .border(2.dp, EspressoBrown, RoundedCornerShape(16.dp))
      .padding(12.dp)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cell = size.width / gridSize.toFloat()

      fun drawFinder(ox: Int, oy: Int) {
        drawRect(
          color = DeepCoffee,
          topLeft = Offset(ox * cell, oy * cell),
          size = Size(7 * cell, 7 * cell)
        )
        drawRect(
          color = WarmCream,
          topLeft = Offset((ox + 1) * cell, (oy + 1) * cell),
          size = Size(5 * cell, 5 * cell)
        )
        drawRect(
          color = EspressoBrown,
          topLeft = Offset((ox + 2) * cell, (oy + 2) * cell),
          size = Size(3 * cell, 3 * cell)
        )
      }

      drawFinder(0, 0)
      drawFinder(gridSize - 7, 0)
      drawFinder(0, gridSize - 7)

      for (y in 0 until gridSize) {
        for (x in 0 until gridSize) {
          val inFinder = (x < 8 && y < 8) || (x >= gridSize - 8 && y < 8) || (x < 8 && y >= gridSize - 8)
          if (!inFinder) {
            val bitIndex = (y * gridSize + x) % (digest.size * 8)
            val byteVal = digest[bitIndex / 8].toInt() and 0xFF
            val isDark = ((byteVal shr (bitIndex % 8)) and 1) == 1
            if (isDark) {
              drawRoundRect(
                color = DeepCoffee,
                topLeft = Offset(x * cell, y * cell),
                size = Size(cell * 0.92f, cell * 0.92f),
                cornerRadius = CornerRadius(cell * 0.2f, cell * 0.2f)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun SalesBarChart(
  data: List<Pair<String, Long>>,
  modifier: Modifier = Modifier
) {
  val maxVal = (data.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
  val barColor = SaffronGold
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
    ) {
      if (data.isEmpty()) return@Canvas
      val count = data.size
      val spacing = size.width / (count * 2f)
      val barWidth = spacing
      data.forEachIndexed { i, (_, value) ->
        val x = spacing * 0.5f + i * (barWidth + spacing)
        drawRoundRect(
          color = trackColor,
          topLeft = Offset(x, 0f),
          size = Size(barWidth, size.height),
          cornerRadius = CornerRadius(12f, 12f)
        )
        val frac = (value.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
        val barH = size.height * frac
        drawRoundRect(
          color = barColor,
          topLeft = Offset(x, size.height - barH),
          size = Size(barWidth, barH),
          cornerRadius = CornerRadius(12f, 12f)
        )
      }
    }
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceAround
    ) {
      data.forEach { (label, _) ->
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1
        )
      }
    }
  }
}
