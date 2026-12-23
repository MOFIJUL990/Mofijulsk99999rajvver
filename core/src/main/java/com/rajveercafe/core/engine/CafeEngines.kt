package com.rajveercafe.core.engine

import com.rajveercafe.core.model.CafeSettings
import com.rajveercafe.core.model.CartLineItem
import com.rajveercafe.core.model.Coupon
import com.rajveercafe.core.model.DiscountType
import com.rajveercafe.core.model.OrderPricingBreakdown
import com.rajveercafe.core.model.OrderStatus
import com.rajveercafe.core.model.PaymentStatus
import com.rajveercafe.core.model.TableToken
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToLong

object ValidationEngine {
  private val INDIAN_MOBILE_REGEX = Regex("^\\+91[6-9][0-9]{9}$")
  private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
  private val COUPON_REGEX = Regex("^[A-Z0-9]{3,20}$")
  private val TABLE_CODE_REGEX = Regex("^[A-Z0-9\\-]{2,20}$")

  fun normalizeIndianMobile(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
      digits.length == 10 -> "+91$digits"
      digits.length == 12 && digits.startsWith("91") -> "+$digits"
      else -> if (raw.trim().startsWith("+")) raw.trim() else "+91$digits"
    }
  }

  fun isValidIndianMobile(phoneE164: String): Boolean =
    INDIAN_MOBILE_REGEX.matches(phoneE164.trim())

  fun isValidEmail(email: String): Boolean =
    email.trim().length in 5..120 && EMAIL_REGEX.matches(email.trim())

  fun isValidFullName(name: String): Boolean =
    name.trim().length in 2..80

  fun isValidOtp(code: String): Boolean =
    code.length == 6 && code.all { it.isDigit() }

  fun isValidCouponCode(code: String): Boolean =
    COUPON_REGEX.matches(code.trim().uppercase(Locale.US))

  fun isValidTableCode(code: String): Boolean =
    TABLE_CODE_REGEX.matches(code.trim().uppercase(Locale.US))

  fun validateCustomerRegistration(fullName: String, rawPhone: String, email: String): String? {
    if (!isValidFullName(fullName)) return "Enter your full name (2–80 characters)."
    val e164 = normalizeIndianMobile(rawPhone)
    if (!isValidIndianMobile(e164)) return "Enter a valid 10-digit Indian mobile number (+91)."
    if (!isValidEmail(email)) return "Enter a valid email address for your receipt profile."
    return null
  }
}

object PricingEngine {
  fun formatRupees(paise: Long): String {
    val rupees = paise / 100.0
    return if (paise % 100L == 0L) {
      "₹${paise / 100L}"
    } else {
      String.format(Locale.US, "₹%.2f", rupees)
    }
  }

  fun calculate(
    cart: List<CartLineItem>,
    coupon: Coupon?,
    settings: CafeSettings,
    nowEpochMs: Long = System.currentTimeMillis()
  ): OrderPricingBreakdown {
    val subtotal = cart.sumOf { it.lineTotalPaise }
    var discount = 0L
    var appliedCode: String? = null
    var message: String? = null

    if (coupon != null) {
      val notExpired = coupon.expiresAt == null || coupon.expiresAt.toDate().time > nowEpochMs
      when {
        !coupon.active -> message = "Coupon ${coupon.code} is inactive."
        !notExpired -> message = "Coupon ${coupon.code} has expired."
        subtotal < coupon.minOrderPaise ->
          message = "Minimum order ${formatRupees(coupon.minOrderPaise)} required for ${coupon.code}."
        else -> {
          val rawDiscount = when (coupon.discountTypeEnum) {
            DiscountType.PERCENT -> (subtotal * coupon.discountValue) / 100L
            DiscountType.FLAT -> coupon.discountValue
          }
          val capped = if (coupon.maxDiscountPaise > 0L) {
            minOf(rawDiscount, coupon.maxDiscountPaise)
          } else {
            rawDiscount
          }
          discount = capped.coerceIn(0L, subtotal)
          appliedCode = coupon.code
          message = "${coupon.code} applied (-${formatRupees(discount)})"
        }
      }
    }

    val taxable = (subtotal - discount).coerceAtLeast(0L)
    val tax = if (settings.gstEnabled && settings.gstPercent > 0) {
      ((taxable * settings.gstPercent) / 100.0).roundToLong()
    } else {
      0L
    }
    return OrderPricingBreakdown(
      subtotalPaise = subtotal,
      discountPaise = discount,
      taxPaise = tax,
      totalPaise = taxable + tax,
      appliedCouponCode = appliedCode,
      couponMessage = message
    )
  }
}

data class ParsedTableQr(
  val tableCode: String,
  val tableId: String,
  val tokenId: String,
  val signaturePrefix: String
)

object QrTokenEngine {
  private const val PREFIX = "RAJVEER"

  fun generateSignatureHash(tableId: String, tokenVersion: Int, expiresAtMs: Long): String {
    val seed = "$PREFIX|$tableId|$tokenVersion|$expiresAtMs"
    val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun buildQrPayload(
    tableCode: String,
    tableId: String,
    tokenId: String,
    signatureHash: String
  ): String = "$PREFIX|${tableCode.uppercase(Locale.US)}|$tableId|$tokenId|${signatureHash.take(16)}"

  fun parseQrPayload(raw: String): ParsedTableQr? {
    val parts = raw.trim().split("|")
    if (parts.size != 5 || parts[0] != PREFIX) return null
    if (parts[1].isBlank() || parts[2].isBlank() || parts[3].isBlank() || parts[4].length < 8) return null
    return ParsedTableQr(
      tableCode = parts[1].uppercase(Locale.US),
      tableId = parts[2],
      tokenId = parts[3],
      signaturePrefix = parts[4]
    )
  }

  fun isTokenValid(
    token: TableToken?,
    expectedTableId: String? = null,
    expectedSignaturePrefix: String? = null,
    nowEpochMs: Long = System.currentTimeMillis()
  ): Pair<Boolean, String> {
    if (token == null) return false to "Table QR token not found."
    if (token.revoked) return false to "This QR code was revoked. Scan the latest table QR."
    if (expectedTableId != null && token.tableId != expectedTableId) {
      return false to "QR token does not match the selected table."
    }
    val expiresMs = token.expiresAt?.toDate()?.time ?: 0L
    if (expiresMs <= nowEpochMs) {
      return false to "This QR code has expired. Please ask counter staff to refresh it."
    }
    if (expectedSignaturePrefix != null && !token.signatureHash.startsWith(expectedSignaturePrefix)) {
      return false to "QR signature check failed."
    }
    return true to "Verified Table ${token.tableCode}"
  }
}

object PaymentGuard {
  fun canRecordPayment(currentStatus: PaymentStatus, orderStatus: OrderStatus): Boolean =
    currentStatus == PaymentStatus.UNPAID &&
      orderStatus != OrderStatus.REJECTED &&
      orderStatus != OrderStatus.CANCELLED

  fun nextAllowedStatuses(current: OrderStatus): List<OrderStatus> = when (current) {
    OrderStatus.PLACED -> listOf(OrderStatus.ACCEPTED, OrderStatus.REJECTED)
    OrderStatus.ACCEPTED -> listOf(OrderStatus.PREPARING, OrderStatus.REJECTED)
    OrderStatus.PREPARING -> listOf(OrderStatus.READY)
    OrderStatus.READY -> listOf(OrderStatus.COMPLETED)
    OrderStatus.COMPLETED, OrderStatus.REJECTED, OrderStatus.CANCELLED -> emptyList()
  }
}
