package com.rajveercafe.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class OrderType(val label: String) {
  DINE_IN("Dine-in"),
  TAKEAWAY("Takeaway");

  companion object {
    fun fromRaw(raw: String?): OrderType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TAKEAWAY
  }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
  PLACED("Placed", 0),
  ACCEPTED("Accepted", 1),
  PREPARING("Preparing", 2),
  READY("Ready", 3),
  COMPLETED("Completed", 4),
  REJECTED("Rejected", -1),
  CANCELLED("Cancelled", -1);

  companion object {
    fun fromRaw(raw: String?): OrderStatus =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACED
  }
}

enum class PaymentStatus(val label: String) {
  UNPAID("Unpaid at Counter"),
  PAID("Paid");

  companion object {
    fun fromRaw(raw: String?): PaymentStatus =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNPAID
  }
}

enum class CounterPaymentMethod(val label: String) {
  CASH("Cash"),
  UPI("UPI");

  companion object {
    fun fromRaw(raw: String?): CounterPaymentMethod =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPI
  }
}

enum class StaffRole(val label: String) {
  OWNER("Owner"),
  MANAGER("Manager"),
  STAFF("Staff");

  companion object {
    fun fromRaw(raw: String?): StaffRole =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STAFF
  }
}

enum class DiscountType {
  FLAT,
  PERCENT;

  companion object {
    fun fromRaw(raw: String?): DiscountType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FLAT
  }
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

// 1. customers
@Keep
@IgnoreExtraProperties
data class CustomerProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val fullName: String = "",
  val phoneE164: String = "",
  val email: String = "",
  val phoneVerified: Boolean = false,
  val fcmToken: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "uid" to uid,
    "fullName" to fullName.trim(),
    "phoneE164" to phoneE164.trim(),
    "email" to email.trim().lowercase(),
    "phoneVerified" to phoneVerified,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun toUpdateMap(): Map<String, Any> = mapOf(
    "fullName" to fullName.trim(),
    "phoneE164" to phoneE164.trim(),
    "email" to email.trim().lowercase(),
    "updatedAt" to FieldValue.serverTimestamp()
  )
}

// 2. admins
@Keep
@IgnoreExtraProperties
data class AdminRecord(
  @DocumentId val id: String = "",
  val uid: String = "",
  val email: String = "",
  val phoneE164: String = "",
  val role: String = StaffRole.MANAGER.name,
  val active: Boolean = false,
  val createdAt: Timestamp? = null
)

// 3. staff
@Keep
@IgnoreExtraProperties
data class StaffMember(
  @DocumentId val id: String = "",
  val uid: String = "",
  val fullName: String = "",
  val email: String = "",
  val phoneE164: String = "",
  val role: String = StaffRole.STAFF.name,
  val permissions: List<String> = emptyList(),
  val active: Boolean = true,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  val roleEnum: StaffRole get() = StaffRole.fromRaw(role)

  fun hasPermission(perm: String): Boolean =
    roleEnum == StaffRole.OWNER || permissions.contains("ALL") || permissions.contains(perm)

  fun toCreateMap(): Map<String, Any> = buildMap {
    put("uid", uid)
    put("fullName", fullName.trim())
    if (email.isNotBlank()) put("email", email.trim().lowercase())
    if (phoneE164.isNotBlank()) put("phoneE164", phoneE164.trim())
    put("role", role)
    put("permissions", permissions.take(20))
    put("active", active)
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
  }
}

// 4. menu_categories
@Keep
@IgnoreExtraProperties
data class MenuCategory(
  @DocumentId val id: String = "",
  val name: String = "",
  val subtitle: String = "",
  val sortOrder: Int = 0,
  val visible: Boolean = true,
  val iconKey: String = "coffee",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "name" to name.trim(),
    "subtitle" to subtitle.trim(),
    "sortOrder" to sortOrder,
    "visible" to visible,
    "iconKey" to iconKey,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )
}

// 5. menu_items
@Keep
@IgnoreExtraProperties
data class MenuItem(
  @DocumentId val id: String = "",
  val categoryId: String = "",
  val name: String = "",
  val description: String = "",
  val pricePaise: Long = 0L,
  val available: Boolean = true,
  val vegetarian: Boolean = true,
  val featured: Boolean = false,
  val prepMinutes: Int = 10,
  val imageKey: String = "hero",
  val imageUrl: String = "",
  val sizeOptions: List<String> = listOf("Regular", "Large"),
  val addonIds: List<String> = emptyList(),
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  fun toCreateMap(): Map<String, Any> = buildMap {
    put("categoryId", categoryId)
    put("name", name.trim())
    put("description", description.trim())
    put("pricePaise", pricePaise)
    put("available", available)
    put("vegetarian", vegetarian)
    put("featured", featured)
    put("prepMinutes", prepMinutes.coerceIn(1, 120))
    put("imageKey", imageKey.ifBlank { "hero" })
    if (imageUrl.isNotBlank()) put("imageUrl", imageUrl.trim())
    put("sizeOptions", sizeOptions.take(6))
    put("addonIds", addonIds.take(20))
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
  }
}

// 6. addons
@Keep
@IgnoreExtraProperties
data class Addon(
  @DocumentId val id: String = "",
  val name: String = "",
  val pricePaise: Long = 0L,
  val available: Boolean = true,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "name" to name.trim(),
    "pricePaise" to pricePaise.coerceAtLeast(0L),
    "available" to available,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )
}

// 7. orders
@Keep
@IgnoreExtraProperties
data class CafeOrder(
  @DocumentId val id: String = "",
  val orderNumber: String = "",
  val userId: String = "",
  val customerName: String = "",
  val customerPhone: String = "",
  val orderType: String = OrderType.TAKEAWAY.name,
  val tableId: String = "",
  val tableCode: String = "",
  val tableTokenId: String = "",
  val status: String = OrderStatus.PLACED.name,
  val paymentStatus: String = PaymentStatus.UNPAID.name,
  val preferredCounterMethod: String = CounterPaymentMethod.UPI.name,
  val subtotalPaise: Long = 0L,
  val discountPaise: Long = 0L,
  val taxPaise: Long = 0L,
  val totalPaise: Long = 0L,
  val couponCode: String = "",
  val notes: String = "",
  val idempotencyKey: String = "",
  val itemCount: Int = 0,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  val statusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
  val typeEnum: OrderType get() = OrderType.fromRaw(orderType)
  val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
  val methodEnum: CounterPaymentMethod get() = CounterPaymentMethod.fromRaw(preferredCounterMethod)
}

// 8. order_items
@Keep
@IgnoreExtraProperties
data class OrderItemLine(
  @DocumentId val id: String = "",
  val orderId: String = "",
  val userId: String = "",
  val menuItemId: String = "",
  val itemName: String = "",
  val unitPricePaise: Long = 0L,
  val quantity: Int = 1,
  val selectedSize: String = "Regular",
  val selectedAddons: List<String> = emptyList(),
  val customizationNote: String = "",
  val lineTotalPaise: Long = 0L,
  val createdAt: Timestamp? = null
)

// 9. tables
@Keep
@IgnoreExtraProperties
data class CafeTable(
  @DocumentId val id: String = "",
  val tableCode: String = "",
  val label: String = "",
  val capacity: Int = 4,
  val active: Boolean = true,
  val occupied: Boolean = false,
  val currentTokenVersion: Int = 1,
  val currentTokenId: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  fun toCreateMap(): Map<String, Any> = buildMap {
    put("tableCode", tableCode.trim().uppercase())
    put("label", label.trim())
    put("capacity", capacity.coerceIn(1, 30))
    put("active", active)
    put("occupied", occupied)
    put("currentTokenVersion", currentTokenVersion.coerceAtLeast(1))
    if (currentTokenId.isNotBlank()) put("currentTokenId", currentTokenId)
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
  }
}

// 10. table_tokens
@Keep
@IgnoreExtraProperties
data class TableToken(
  @DocumentId val id: String = "",
  val tableId: String = "",
  val tableCode: String = "",
  val tokenVersion: Int = 1,
  val signatureHash: String = "",
  val revoked: Boolean = false,
  val expiresAt: Timestamp? = null,
  val createdByUid: String = "",
  val createdAt: Timestamp? = null
)

// 11. payments
@Keep
@IgnoreExtraProperties
data class PaymentRecord(
  @DocumentId val id: String = "",
  val orderId: String = "",
  val orderNumber: String = "",
  val amountPaise: Long = 0L,
  val method: String = CounterPaymentMethod.CASH.name,
  val referenceNote: String = "",
  val staffUid: String = "",
  val staffName: String = "",
  val recordedAt: Timestamp? = null
)

// 12. coupons
@Keep
@IgnoreExtraProperties
data class Coupon(
  @DocumentId val id: String = "",
  val code: String = "",
  val title: String = "",
  val discountType: String = DiscountType.PERCENT.name,
  val discountValue: Long = 0L,
  val minOrderPaise: Long = 0L,
  val maxDiscountPaise: Long = 0L,
  val active: Boolean = true,
  val expiresAt: Timestamp? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null
) {
  val discountTypeEnum: DiscountType get() = DiscountType.fromRaw(discountType)

  fun toCreateMap(): Map<String, Any> = buildMap {
    put("code", code.trim().uppercase())
    put("title", title.trim())
    put("discountType", discountType)
    put("discountValue", discountValue.coerceAtLeast(1L))
    put("minOrderPaise", minOrderPaise.coerceAtLeast(0L))
    if (maxDiscountPaise > 0L) put("maxDiscountPaise", maxDiscountPaise)
    put("active", active)
    if (expiresAt != null) put("expiresAt", expiresAt)
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
  }
}

// 13. notifications
@Keep
@IgnoreExtraProperties
data class NotificationRecord(
  @DocumentId val id: String = "",
  val recipientUid: String = "",
  val audience: String = "CUSTOMER",
  val orderId: String = "",
  val title: String = "",
  val body: String = "",
  val read: Boolean = false,
  val createdAt: Timestamp? = null
)

// 14. cafe_settings
@Keep
@IgnoreExtraProperties
data class CafeSettings(
  @DocumentId val id: String = "primary",
  val cafeName: String = "Rajveer Cafe",
  val tagline: String = "Royal artisanal brews & freshly baked comfort",
  val address: String = "Heritage Courtyard, MG Road, Jaipur",
  val phone: String = "+91 98290 00000",
  val supportEmail: String = "care@rajveercafe.in",
  val openingHours: String = "8:00 AM – 11:00 PM Daily",
  val openForOrders: Boolean = true,
  val gstEnabled: Boolean = true,
  val gstPercent: Int = 5,
  val cashPaymentEnabled: Boolean = true,
  val upiPaymentEnabled: Boolean = true,
  val upiId: String = "rajveercafe@upi",
  val qrExpiryMinutes: Int = 120,
  val updatedAt: Timestamp? = null
) {
  fun toUpdateMap(): Map<String, Any> = mapOf(
    "cafeName" to cafeName.trim(),
    "tagline" to tagline.trim(),
    "address" to address.trim(),
    "phone" to phone.trim(),
    "supportEmail" to supportEmail.trim(),
    "openingHours" to openingHours.trim(),
    "openForOrders" to openForOrders,
    "gstEnabled" to gstEnabled,
    "gstPercent" to gstPercent.coerceIn(0, 28),
    "cashPaymentEnabled" to cashPaymentEnabled,
    "upiPaymentEnabled" to upiPaymentEnabled,
    "upiId" to upiId.trim(),
    "qrExpiryMinutes" to qrExpiryMinutes.coerceIn(5, 1440),
    "updatedAt" to FieldValue.serverTimestamp()
  )
}

// 15. audit_logs
@Keep
@IgnoreExtraProperties
data class AuditLog(
  @DocumentId val id: String = "",
  val actorUid: String = "",
  val actorRole: String = "",
  val action: String = "",
  val entityType: String = "",
  val entityId: String = "",
  val summary: String = "",
  val createdAt: Timestamp? = null
)

// Client-only cart line item
data class CartLineItem(
  val cartKey: String,
  val item: MenuItem,
  val quantity: Int,
  val selectedSize: String,
  val selectedAddons: List<Addon>,
  val customizationNote: String
) {
  val sizeExtraPaise: Long
    get() = when (selectedSize) {
      "Large" -> 4000L
      "Family" -> 9000L
      else -> 0L
    }

  val unitPricePaise: Long
    get() = item.pricePaise + sizeExtraPaise + selectedAddons.sumOf { it.pricePaise }

  val lineTotalPaise: Long
    get() = unitPricePaise * quantity
}

data class OrderPricingBreakdown(
  val subtotalPaise: Long,
  val discountPaise: Long,
  val taxPaise: Long,
  val totalPaise: Long,
  val appliedCouponCode: String?,
  val couponMessage: String? = null
)
