package com.example

import com.google.firebase.Timestamp
import com.rajveercafe.core.engine.PaymentGuard
import com.rajveercafe.core.engine.PricingEngine
import com.rajveercafe.core.engine.QrTokenEngine
import com.rajveercafe.core.engine.ValidationEngine
import com.rajveercafe.core.model.Addon
import com.rajveercafe.core.model.CafeSettings
import com.rajveercafe.core.model.CartLineItem
import com.rajveercafe.core.model.Coupon
import com.rajveercafe.core.model.DiscountType
import com.rajveercafe.core.model.MenuItem
import com.rajveercafe.core.model.OrderStatus
import com.rajveercafe.core.model.PaymentStatus
import com.rajveercafe.core.model.TableToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class RajveerCafeUnitTest {

  @Test
  fun customerRegistration_validatesIndianMobileAndNameAndEmail() {
    assertNull(
      ValidationEngine.validateCustomerRegistration(
        fullName = "Aarav Mehta",
        rawPhone = "9876543210",
        email = "aarav@example.com"
      )
    )
    assertEquals("+919876543210", ValidationEngine.normalizeIndianMobile("9876543210"))
    assertNotNull(ValidationEngine.validateCustomerRegistration("A", "9876543210", "a@b.com"))
    assertNotNull(ValidationEngine.validateCustomerRegistration("Aarav", "12345", "a@b.com"))
    assertNotNull(ValidationEngine.validateCustomerRegistration("Aarav", "9876543210", "bad-email"))
  }

  @Test
  fun pricingEngine_calculatesSizeAddonsCouponAndGstInPaise() {
    val latte = MenuItem(id = "i1", name = "Gold Latte", pricePaise = 20000L)
    val shot = Addon(id = "a1", name = "Extra Shot", pricePaise = 5000L)
    val cart = listOf(
      CartLineItem(
        cartKey = "k1",
        item = latte,
        quantity = 2,
        selectedSize = "Large", // +4000 each
        selectedAddons = listOf(shot),
        customizationNote = ""
      )
    )
    // Unit = 20000 + 4000 + 5000 = 29000; x2 = 58000 subtotal
    val coupon = Coupon(
      code = "RAJVEER10",
      title = "10% off",
      discountType = DiscountType.PERCENT.name,
      discountValue = 10L,
      minOrderPaise = 30000L,
      maxDiscountPaise = 5000L,
      active = true
    )
    val settings = CafeSettings(gstEnabled = true, gstPercent = 5)
    val breakdown = PricingEngine.calculate(cart, coupon, settings)

    assertEquals(58000L, breakdown.subtotalPaise)
    assertEquals(5000L, breakdown.discountPaise) // capped at 5000
    assertEquals(2650L, breakdown.taxPaise) // 5% of 53000
    assertEquals(55650L, breakdown.totalPaise)
    assertEquals("RAJVEER10", breakdown.appliedCouponCode)
  }

  @Test
  fun qrTokenEngine_buildsParsesAndBlocksExpiredOrRevokedTokens() {
    val futureMs = System.currentTimeMillis() + 600_000L
    val hash = QrTokenEngine.generateSignatureHash("tbl_01", 2, futureMs)
    val payload = QrTokenEngine.buildQrPayload("T01", "tbl_01", "tok_2", hash)
    val parsed = QrTokenEngine.parseQrPayload(payload)

    assertNotNull(parsed)
    assertEquals("T01", parsed?.tableCode)

    val validToken = TableToken(
      id = "tok_2",
      tableId = "tbl_01",
      tableCode = "T01",
      tokenVersion = 2,
      signatureHash = hash,
      revoked = false,
      expiresAt = Timestamp(Date(futureMs))
    )
    assertTrue(QrTokenEngine.isTokenValid(validToken, "tbl_01", parsed?.signaturePrefix).first)

    val revokedToken = validToken.copy(revoked = true)
    assertFalse(QrTokenEngine.isTokenValid(revokedToken, "tbl_01", parsed?.signaturePrefix).first)

    val expiredToken = validToken.copy(expiresAt = Timestamp(Date(System.currentTimeMillis() - 10_000L)))
    assertFalse(QrTokenEngine.isTokenValid(expiredToken, "tbl_01", parsed?.signaturePrefix).first)
  }

  @Test
  fun paymentGuard_preventsDuplicateAndRejectedOrderPayments() {
    assertTrue(PaymentGuard.canRecordPayment(PaymentStatus.UNPAID, OrderStatus.ACCEPTED))
    assertFalse(PaymentGuard.canRecordPayment(PaymentStatus.PAID, OrderStatus.READY))
    assertFalse(PaymentGuard.canRecordPayment(PaymentStatus.UNPAID, OrderStatus.REJECTED))
    assertFalse(PaymentGuard.canRecordPayment(PaymentStatus.UNPAID, OrderStatus.CANCELLED))

    assertEquals(
      listOf(OrderStatus.ACCEPTED, OrderStatus.REJECTED),
      PaymentGuard.nextAllowedStatuses(OrderStatus.PLACED)
    )
    assertTrue(PaymentGuard.nextAllowedStatuses(OrderStatus.COMPLETED).isEmpty())
  }
}
