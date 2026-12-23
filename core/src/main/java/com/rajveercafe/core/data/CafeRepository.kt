package com.rajveercafe.core.data

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.rajveercafe.core.engine.PaymentGuard
import com.rajveercafe.core.engine.QrTokenEngine
import com.rajveercafe.core.model.Addon
import com.rajveercafe.core.model.AdminRecord
import com.rajveercafe.core.model.AuditLog
import com.rajveercafe.core.model.CafeOrder
import com.rajveercafe.core.model.CafeSettings
import com.rajveercafe.core.model.CafeTable
import com.rajveercafe.core.model.CartLineItem
import com.rajveercafe.core.model.CounterPaymentMethod
import com.rajveercafe.core.model.Coupon
import com.rajveercafe.core.model.CustomerProfile
import com.rajveercafe.core.model.DiscountType
import com.rajveercafe.core.model.MenuCategory
import com.rajveercafe.core.model.MenuItem
import com.rajveercafe.core.model.NotificationRecord
import com.rajveercafe.core.model.OrderItemLine
import com.rajveercafe.core.model.OrderPricingBreakdown
import com.rajveercafe.core.model.OrderStatus
import com.rajveercafe.core.model.OrderType
import com.rajveercafe.core.model.PaymentRecord
import com.rajveercafe.core.model.PaymentStatus
import com.rajveercafe.core.model.StaffMember
import com.rajveercafe.core.model.StaffRole
import com.rajveercafe.core.model.TableToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

enum class OperationType { READ, WRITE, DELETE, TRANSACTION }

class CafeRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
  companion object {
    const val TAG = "RajveerCafeRepo"
    const val OWNER_BOOTSTRAP_EMAIL = "royalfashion.now@gmail.com"

    fun create(context: Context, databaseIdResName: String = "firestore_database_id"): CafeRepository {
      val resId = context.resources.getIdentifier(databaseIdResName, "string", context.packageName)
      val dbId = if (resId != 0) context.getString(resId) else ""
      val firestore = if (dbId.isNotBlank()) {
        FirebaseFirestore.getInstance(dbId)
      } else {
        FirebaseFirestore.getInstance()
      }
      return CafeRepository(firestore)
    }

    fun handleFirestoreError(error: Throwable, op: OperationType, path: String) {
      val code = (error as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN"
      Log.e(TAG, """{"op":"$op","path":"$path","code":"$code","message":"${error.message?.replace("\"", "'")}"}""")
    }
  }

  private fun requireUserId(): String =
    auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Please sign in to continue.")

  private inline fun <reified T> Query.observeList(path: String): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
      if (error != null) {
        handleFirestoreError(error, OperationType.READ, path)
        close(error)
        return@addSnapshotListener
      }
      val items = snapshot?.documents?.mapNotNull { doc ->
        runCatching { doc.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }.getOrNull()
      }.orEmpty()
      trySend(items)
    }
    awaitClose { registration.remove() }
  }

  // --- REAL-TIME STREAMS ---
  fun observeCategories(includeHidden: Boolean = false): Flow<List<MenuCategory>> {
    val query = if (includeHidden) {
      db.collection("menu_categories")
    } else {
      db.collection("menu_categories").whereEqualTo("visible", true)
    }
    return query.observeList("menu_categories")
  }

  fun observeMenuItems(): Flow<List<MenuItem>> =
    db.collection("menu_items").observeList("menu_items")

  fun observeAddons(): Flow<List<Addon>> =
    db.collection("addons").observeList("addons")

  fun observeCafeSettings(): Flow<CafeSettings> = callbackFlow {
    val reg = db.collection("cafe_settings").document("primary")
      .addSnapshotListener(MetadataChanges.EXCLUDE) { snap, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.READ, "cafe_settings/primary")
          trySend(CafeSettings())
          return@addSnapshotListener
        }
        val settings = snap?.toObject(CafeSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: CafeSettings()
        trySend(settings)
      }
    awaitClose { reg.remove() }
  }

  fun observeCustomerOrders(uid: String): Flow<List<CafeOrder>> =
    db.collection("orders")
      .whereEqualTo("userId", uid)
      .observeList("orders")

  fun observeAllOrders(): Flow<List<CafeOrder>> =
    db.collection("orders").observeList("orders")

  fun observeOrderItems(orderId: String): Flow<List<OrderItemLine>> =
    db.collection("order_items")
      .whereEqualTo("orderId", orderId)
      .observeList("order_items")

  fun observeTables(): Flow<List<CafeTable>> =
    db.collection("tables").observeList("tables")

  fun observeCoupons(activeOnly: Boolean = true): Flow<List<Coupon>> {
    val query = if (activeOnly) {
      db.collection("coupons").whereEqualTo("active", true)
    } else {
      db.collection("coupons")
    }
    return query.observeList("coupons")
  }

  fun observeStaff(): Flow<List<StaffMember>> =
    db.collection("staff").observeList("staff")

  fun observePayments(): Flow<List<PaymentRecord>> =
    db.collection("payments").observeList("payments")

  fun observeCustomerNotifications(uid: String): Flow<List<NotificationRecord>> =
    db.collection("notifications")
      .whereEqualTo("recipientUid", uid)
      .observeList("notifications")

  fun observeAdminNotifications(): Flow<List<NotificationRecord>> =
    db.collection("notifications")
      .whereEqualTo("audience", "ADMIN")
      .observeList("notifications")

  fun observeAuditLogs(): Flow<List<AuditLog>> =
    db.collection("audit_logs").observeList("audit_logs")

  // --- CUSTOMER PROFILE ---
  suspend fun getCustomerProfile(uid: String): Result<CustomerProfile?> = runSafe(OperationType.READ, "customers/$uid") {
    val snap = db.collection("customers").document(uid).get().await()
    if (!snap.exists()) null
    else snap.toObject(CustomerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
  }

  suspend fun saveCustomerProfile(profile: CustomerProfile, isCreate: Boolean): Result<Unit> {
    val uid = requireUserId()
    return runSafe(OperationType.WRITE, "customers/$uid") {
      val data = if (isCreate) {
        profile.copy(uid = uid, phoneVerified = true).toCreateMap()
      } else {
        profile.copy(uid = uid).toUpdateMap()
      }
      val ref = db.collection("customers").document(uid)
      if (isCreate) ref.set(data).await() else ref.update(data).await()
    }
  }

  // --- ADMIN AUTHORIZATION CHECK ---
  suspend fun fetchAuthorizedStaff(uid: String): Result<StaffMember?> = runSafe(OperationType.READ, "staff/$uid") {
    val staffSnap = db.collection("staff").document(uid).get().await()
    if (staffSnap.exists()) {
      val member = staffSnap.toObject(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      if (member != null && member.active) return@runSafe member
    }
    val adminSnap = db.collection("admins").document(uid).get().await()
    if (adminSnap.exists()) {
      val admin = adminSnap.toObject(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      if (admin != null && admin.active) {
        return@runSafe StaffMember(
          id = admin.id,
          uid = admin.uid,
          fullName = "Rajveer Cafe ${admin.role}",
          email = admin.email,
          phoneE164 = admin.phoneE164,
          role = admin.role,
          permissions = listOf("ALL"),
          active = true
        )
      }
    }
    val currentEmail = auth.currentUser?.email.orEmpty()
    val emailVerified = auth.currentUser?.isEmailVerified == true
    if (emailVerified && currentEmail.equals(OWNER_BOOTSTRAP_EMAIL, ignoreCase = true)) {
      return@runSafe StaffMember(
        id = uid,
        uid = uid,
        fullName = "Rajveer Cafe Owner",
        email = currentEmail,
        role = StaffRole.OWNER.name,
        permissions = listOf("ALL"),
        active = true
      )
    }
    null
  }

  // --- TABLE QR VALIDATION & ROTATION ---
  suspend fun verifyTableToken(
    tokenId: String,
    expectedTableId: String? = null,
    expectedSignaturePrefix: String? = null
  ): Result<TableToken> = runSafe(OperationType.READ, "table_tokens/$tokenId") {
    val snap = db.collection("table_tokens").document(tokenId).get().await()
    val token = snap.toObject(TableToken::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    val (valid, message) = QrTokenEngine.isTokenValid(token, expectedTableId, expectedSignaturePrefix)
    if (!valid || token == null) {
      throw IllegalStateException(message)
    }
    token
  }

  suspend fun findTableByCode(code: String): Result<Pair<CafeTable, TableToken?>> =
    runSafe(OperationType.READ, "tables") {
      val normalized = code.trim().uppercase()
      val snap = db.collection("tables").whereEqualTo("tableCode", normalized).get().await()
      val table = snap.documents.firstOrNull()
        ?.toObject(CafeTable::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?: throw IllegalStateException("Table code '$normalized' not found.")
      if (!table.active) throw IllegalStateException("Table ${table.tableCode} is currently inactive.")
      val token = if (table.currentTokenId.isNotBlank()) {
        db.collection("table_tokens").document(table.currentTokenId).get().await()
          .toObject(TableToken::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      } else null
      table to token
    }

  suspend fun rotateTableQrToken(
    table: CafeTable,
    expiryMinutes: Int,
    actorRole: String
  ): Result<Pair<TableToken, String>> {
    val uid = requireUserId()
    return runSafe(OperationType.TRANSACTION, "tables/${table.id}") {
      val nextVersion = table.currentTokenVersion + 1
      val expiresAtMs = System.currentTimeMillis() + expiryMinutes.coerceIn(5, 1440) * 60_000L
      val signatureHash = QrTokenEngine.generateSignatureHash(table.id, nextVersion, expiresAtMs)
      val newTokenRef = db.collection("table_tokens").document()
      val batch = db.batch()

      if (table.currentTokenId.isNotBlank()) {
        batch.update(db.collection("table_tokens").document(table.currentTokenId), mapOf("revoked" to true))
      }

      batch.set(
        newTokenRef,
        mapOf(
          "tableId" to table.id,
          "tableCode" to table.tableCode,
          "tokenVersion" to nextVersion,
          "signatureHash" to signatureHash,
          "revoked" to false,
          "expiresAt" to Timestamp(Date(expiresAtMs)),
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp()
        )
      )
      batch.update(
        db.collection("tables").document(table.id),
        mapOf(
          "currentTokenVersion" to nextVersion,
          "currentTokenId" to newTokenRef.id,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.commit().await()
      logAudit(actorRole, "ROTATE_QR_TOKEN", "tables", table.id, "Rotated QR v$nextVersion for ${table.tableCode}")

      val createdToken = TableToken(
        id = newTokenRef.id,
        tableId = table.id,
        tableCode = table.tableCode,
        tokenVersion = nextVersion,
        signatureHash = signatureHash,
        revoked = false,
        expiresAt = Timestamp(Date(expiresAtMs)),
        createdByUid = uid
      )
      val qrPayload = QrTokenEngine.buildQrPayload(table.tableCode, table.id, newTokenRef.id, signatureHash)
      createdToken to qrPayload
    }
  }

  // --- SECURE ORDER PLACEMENT ---
  suspend fun placeOrder(
    customer: CustomerProfile,
    cart: List<CartLineItem>,
    pricing: OrderPricingBreakdown,
    orderType: OrderType,
    table: CafeTable?,
    tableTokenId: String?,
    preferredMethod: CounterPaymentMethod,
    notes: String,
    idempotencyKey: String = UUID.randomUUID().toString()
  ): Result<CafeOrder> {
    val uid = requireUserId()
    if (cart.isEmpty()) return Result.failure(IllegalArgumentException("Cart is empty."))
    if (orderType == OrderType.DINE_IN && (table == null || tableTokenId.isNullOrBlank())) {
      return Result.failure(IllegalArgumentException("Select or scan a valid table QR for Dine-in."))
    }

    return runSafe(OperationType.TRANSACTION, "orders") {
      val orderRef = db.collection("orders").document()
      val orderNumber = "RVC-${(System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')}"
      val itemCount = cart.sumOf { it.quantity }
      val batch = db.batch()

      val orderMap = buildMap<String, Any> {
        put("orderNumber", orderNumber)
        put("userId", uid)
        put("customerName", customer.fullName.ifBlank { "Guest" })
        if (customer.phoneE164.isNotBlank()) put("customerPhone", customer.phoneE164)
        put("orderType", orderType.name)
        if (table != null) {
          put("tableId", table.id)
          put("tableCode", table.tableCode)
        }
        if (!tableTokenId.isNullOrBlank()) put("tableTokenId", tableTokenId)
        put("status", OrderStatus.PLACED.name)
        put("paymentStatus", PaymentStatus.UNPAID.name)
        put("preferredCounterMethod", preferredMethod.name)
        put("subtotalPaise", pricing.subtotalPaise)
        put("discountPaise", pricing.discountPaise)
        put("taxPaise", pricing.taxPaise)
        put("totalPaise", pricing.totalPaise)
        if (!pricing.appliedCouponCode.isNullOrBlank()) put("couponCode", pricing.appliedCouponCode)
        if (notes.isNotBlank()) put("notes", notes.trim().take(300))
        put("idempotencyKey", idempotencyKey)
        put("itemCount", itemCount)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      batch.set(orderRef, orderMap)

      cart.forEach { line ->
        val itemRef = db.collection("order_items").document()
        batch.set(
          itemRef,
          buildMap<String, Any> {
            put("orderId", orderRef.id)
            put("userId", uid)
            put("menuItemId", line.item.id)
            put("itemName", line.item.name)
            put("unitPricePaise", line.unitPricePaise)
            put("quantity", line.quantity)
            put("selectedSize", line.selectedSize)
            put("selectedAddons", line.selectedAddons.map { it.name })
            if (line.customizationNote.isNotBlank()) {
              put("customizationNote", line.customizationNote.take(200))
            }
            put("lineTotalPaise", line.lineTotalPaise)
            put("createdAt", FieldValue.serverTimestamp())
          }
        )
      }

      batch.set(
        db.collection("notifications").document(),
        mapOf(
          "recipientUid" to "ADMIN_ALL",
          "audience" to "ADMIN",
          "orderId" to orderRef.id,
          "title" to "New ${orderType.label} Order",
          "body" to "$orderNumber • ${customer.fullName} • $itemCount item(s)",
          "read" to false,
          "createdAt" to FieldValue.serverTimestamp()
        )
      )

      batch.commit().await()
      CafeOrder(
        id = orderRef.id,
        orderNumber = orderNumber,
        userId = uid,
        customerName = customer.fullName,
        customerPhone = customer.phoneE164,
        orderType = orderType.name,
        tableId = table?.id.orEmpty(),
        tableCode = table?.tableCode.orEmpty(),
        tableTokenId = tableTokenId.orEmpty(),
        status = OrderStatus.PLACED.name,
        paymentStatus = PaymentStatus.UNPAID.name,
        preferredCounterMethod = preferredMethod.name,
        subtotalPaise = pricing.subtotalPaise,
        discountPaise = pricing.discountPaise,
        taxPaise = pricing.taxPaise,
        totalPaise = pricing.totalPaise,
        couponCode = pricing.appliedCouponCode.orEmpty(),
        notes = notes,
        idempotencyKey = idempotencyKey,
        itemCount = itemCount
      )
    }
  }

  suspend fun cancelCustomerOrder(orderId: String): Result<Unit> =
    runSafe(OperationType.WRITE, "orders/$orderId") {
      db.collection("orders").document(orderId).update(
        mapOf(
          "status" to OrderStatus.CANCELLED.name,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
    }

  // --- ADMIN ORDER & PAYMENT OPERATIONS ---
  suspend fun updateOrderStatus(order: CafeOrder, nextStatus: OrderStatus, actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "orders/${order.id}") {
      db.collection("orders").document(order.id).update(
        mapOf(
          "status" to nextStatus.name,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      db.collection("notifications").add(
        mapOf(
          "recipientUid" to order.userId,
          "audience" to "CUSTOMER",
          "orderId" to order.id,
          "title" to "Order ${order.orderNumber}: ${nextStatus.label}",
          "body" to "Your order is now ${nextStatus.label.lowercase()}.",
          "read" to false,
          "createdAt" to FieldValue.serverTimestamp()
        )
      ).await()
      logAudit(actorRole, "UPDATE_ORDER_STATUS", "orders", order.id, "${order.orderNumber} → ${nextStatus.name}")
    }

  suspend fun recordCounterPayment(
    order: CafeOrder,
    method: CounterPaymentMethod,
    referenceNote: String,
    staffName: String,
    actorRole: String
  ): Result<Unit> {
    val uid = requireUserId()
    if (!PaymentGuard.canRecordPayment(order.paymentStatusEnum, order.statusEnum)) {
      return Result.failure(IllegalStateException("Payment already recorded or order cannot be paid."))
    }
    return runSafe(OperationType.TRANSACTION, "payments/${order.id}") {
      val orderRef = db.collection("orders").document(order.id)
      val paymentRef = db.collection("payments").document(order.id)
      db.runTransaction { tx ->
        val existingPayment = tx.get(paymentRef)
        if (existingPayment.exists()) {
          throw IllegalStateException("Duplicate payment blocked: payment already exists for ${order.orderNumber}.")
        }
        val orderSnap = tx.get(orderRef)
        if (orderSnap.getString("paymentStatus") == PaymentStatus.PAID.name) {
          throw IllegalStateException("Order ${order.orderNumber} is already marked PAID.")
        }
        val paymentData = buildMap<String, Any> {
          put("orderId", order.id)
          put("orderNumber", order.orderNumber)
          put("amountPaise", order.totalPaise)
          put("method", method.name)
          if (referenceNote.isNotBlank()) put("referenceNote", referenceNote.trim().take(120))
          put("staffUid", uid)
          put("staffName", staffName.take(80))
          put("recordedAt", FieldValue.serverTimestamp())
        }
        tx.set(paymentRef, paymentData)
        tx.update(
          orderRef,
          mapOf(
            "paymentStatus" to PaymentStatus.PAID.name,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }.await()
      logAudit(actorRole, "RECORD_PAYMENT", "payments", order.id, "Paid ${order.orderNumber} via ${method.label}")
    }
  }

  // --- ADMIN CRUD ---
  suspend fun saveCategory(category: MenuCategory, actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "menu_categories") {
      val ref = if (category.id.isBlank()) db.collection("menu_categories").document()
      else db.collection("menu_categories").document(category.id)
      if (category.id.isBlank()) ref.set(category.toCreateMap()).await()
      else ref.update(
        mapOf(
          "name" to category.name.trim(),
          "subtitle" to category.subtitle.trim(),
          "sortOrder" to category.sortOrder,
          "visible" to category.visible,
          "iconKey" to category.iconKey,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      logAudit(actorRole, "SAVE_CATEGORY", "menu_categories", ref.id, "Saved category ${category.name}")
    }

  suspend fun saveMenuItem(item: MenuItem, actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "menu_items") {
      val ref = if (item.id.isBlank()) db.collection("menu_items").document()
      else db.collection("menu_items").document(item.id)
      if (item.id.isBlank()) {
        ref.set(item.toCreateMap()).await()
      } else {
        ref.update(
          buildMap<String, Any> {
            put("categoryId", item.categoryId)
            put("name", item.name.trim())
            put("description", item.description.trim())
            put("pricePaise", item.pricePaise)
            put("available", item.available)
            put("vegetarian", item.vegetarian)
            put("featured", item.featured)
            put("prepMinutes", item.prepMinutes.coerceIn(1, 120))
            put("imageKey", item.imageKey.ifBlank { "hero" })
            if (item.imageUrl.isNotBlank()) put("imageUrl", item.imageUrl.trim())
            put("sizeOptions", item.sizeOptions.take(6))
            put("addonIds", item.addonIds.take(20))
            put("updatedAt", FieldValue.serverTimestamp())
          }
        ).await()
      }
      logAudit(actorRole, "SAVE_MENU_ITEM", "menu_items", ref.id, "Saved menu item ${item.name}")
    }

  suspend fun deleteMenuItem(itemId: String, itemName: String, actorRole: String): Result<Unit> =
    runSafe(OperationType.DELETE, "menu_items/$itemId") {
      db.collection("menu_items").document(itemId).delete().await()
      logAudit(actorRole, "DELETE_MENU_ITEM", "menu_items", itemId, "Deleted $itemName")
    }

  suspend fun saveAddon(addon: Addon, actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "addons") {
      val ref = if (addon.id.isBlank()) db.collection("addons").document()
      else db.collection("addons").document(addon.id)
      if (addon.id.isBlank()) ref.set(addon.toCreateMap()).await()
      else ref.update(
        mapOf(
          "name" to addon.name.trim(),
          "pricePaise" to addon.pricePaise,
          "available" to addon.available,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      logAudit(actorRole, "SAVE_ADDON", "addons", ref.id, "Saved add-on ${addon.name}")
    }

  suspend fun saveCoupon(coupon: Coupon, actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "coupons") {
      val ref = if (coupon.id.isBlank()) db.collection("coupons").document()
      else db.collection("coupons").document(coupon.id)
      if (coupon.id.isBlank()) ref.set(coupon.toCreateMap()).await()
      else ref.update(
        buildMap<String, Any> {
          put("code", coupon.code.trim().uppercase())
          put("title", coupon.title.trim())
          put("discountType", coupon.discountType)
          put("discountValue", coupon.discountValue)
          put("minOrderPaise", coupon.minOrderPaise)
          if (coupon.maxDiscountPaise > 0L) put("maxDiscountPaise", coupon.maxDiscountPaise)
          put("active", coupon.active)
          put("updatedAt", FieldValue.serverTimestamp())
        }
      ).await()
      logAudit(actorRole, "SAVE_COUPON", "coupons", ref.id, "Saved coupon ${coupon.code}")
    }

  suspend fun saveTable(table: CafeTable, actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "tables") {
      val ref = if (table.id.isBlank()) db.collection("tables").document()
      else db.collection("tables").document(table.id)
      if (table.id.isBlank()) ref.set(table.toCreateMap()).await()
      else ref.update(
        mapOf(
          "tableCode" to table.tableCode.trim().uppercase(),
          "label" to table.label.trim(),
          "capacity" to table.capacity.coerceIn(1, 30),
          "active" to table.active,
          "occupied" to table.occupied,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      logAudit(actorRole, "SAVE_TABLE", "tables", ref.id, "Saved table ${table.tableCode}")
    }

  suspend fun saveStaffMember(member: StaffMember, actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "staff/${member.uid}") {
      val targetUid = member.uid.trim()
      val ref = db.collection("staff").document(targetUid)
      val snap = ref.get().await()
      if (!snap.exists()) ref.set(member.toCreateMap()).await()
      else ref.update(
        buildMap<String, Any> {
          put("fullName", member.fullName.trim())
          if (member.email.isNotBlank()) put("email", member.email.trim().lowercase())
          if (member.phoneE164.isNotBlank()) put("phoneE164", member.phoneE164.trim())
          put("role", member.role)
          put("permissions", member.permissions.take(20))
          put("active", member.active)
          put("updatedAt", FieldValue.serverTimestamp())
        }
      ).await()
      logAudit(actorRole, "SAVE_STAFF", "staff", targetUid, "Updated staff ${member.fullName} (${member.role})")
    }

  suspend fun saveCafeSettings(settings: CafeSettings, actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "cafe_settings/primary") {
      db.collection("cafe_settings").document("primary").set(settings.toUpdateMap()).await()
      logAudit(actorRole, "UPDATE_SETTINGS", "cafe_settings", "primary", "Updated cafe & GST settings")
    }

  suspend fun markNotificationRead(id: String): Result<Unit> =
    runSafe(OperationType.WRITE, "notifications/$id") {
      db.collection("notifications").document(id).update("read", true).await()
    }

  /**
   * Explicit Owner-triggered initial catalog setup in real Firestore.
   * Writes real Rajveer Cafe categories, signature items, add-ons, coupons, tables, and settings.
   */
  suspend fun seedInitialCatalog(actorRole: String): Result<Unit> =
    runSafe(OperationType.WRITE, "seed_catalog") {
      val now = FieldValue.serverTimestamp()
      val batch = db.batch()
      batch.set(db.collection("cafe_settings").document("primary"), CafeSettings().toUpdateMap())

      val cats = listOf(
        "cat_signature" to Triple("Signature Brews", "House specialty coffees", 1),
        "cat_chai" to Triple("Royal Chai", "Spiced Indian kettle infusions", 2),
        "cat_cold" to Triple("Cold Brews", "Iced saffron & caramel pours", 3),
        "cat_bakery" to Triple("Artisan Bakery", "Warm croissants & puffs", 4)
      )
      cats.forEach { (id, info) ->
        batch.set(
          db.collection("menu_categories").document(id),
          mapOf(
            "name" to info.first,
            "subtitle" to info.second,
            "sortOrder" to info.third,
            "visible" to true,
            "iconKey" to id.removePrefix("cat_"),
            "createdAt" to now,
            "updatedAt" to now
          )
        )
      }

      val addons = listOf(
        "addon_shot" to ("Extra Espresso Shot" to 5000L),
        "addon_oat" to ("Oat Milk Upgrade" to 6000L),
        "addon_saffron" to ("Kashmiri Saffron Drizzle" to 4500L),
        "addon_cheese" to ("Warm Herb Butter" to 3500L)
      )
      addons.forEach { (id, pair) ->
        batch.set(
          db.collection("addons").document(id),
          mapOf(
            "name" to pair.first,
            "pricePaise" to pair.second,
            "available" to true,
            "createdAt" to now,
            "updatedAt" to now
          )
        )
      }

      val items = listOf(
        MenuItem(id = "item_latte", categoryId = "cat_signature", name = "Rajveer Gold Latte", description = "Velvety double espresso steamed with saffron-infused milk.", pricePaise = 24000L, featured = true, prepMinutes = 7, imageKey = "hero", addonIds = listOf("addon_shot", "addon_oat", "addon_saffron")),
        MenuItem(id = "item_cappuccino", categoryId = "cat_signature", name = "Artisan Cappuccino", description = "Single-origin dark roast crowned with silky micro-foam.", pricePaise = 19000L, featured = false, prepMinutes = 6, imageKey = "hero", addonIds = listOf("addon_shot", "addon_oat")),
        MenuItem(id = "item_chai", categoryId = "cat_chai", name = "Royal Masala Chai", description = "Slow-brewed Assam leaves with green cardamom, ginger & star anise.", pricePaise = 12000L, featured = true, prepMinutes = 5, imageKey = "chai", addonIds = listOf("addon_saffron")),
        MenuItem(id = "item_coldbrew", categoryId = "cat_cold", name = "Saffron Caramel Cold Brew", description = "18-hour cold steeped coffee finished with cream swirl & caramel.", pricePaise = 26000L, featured = true, prepMinutes = 5, imageKey = "cold_brew", addonIds = listOf("addon_shot", "addon_oat")),
        MenuItem(id = "item_croissant", categoryId = "cat_bakery", name = "Flaky Butter Croissant", description = "Hand-laminated golden French pastry baked fresh every morning.", pricePaise = 17000L, featured = false, prepMinutes = 4, imageKey = "bakery", addonIds = listOf("addon_cheese")),
        MenuItem(id = "item_puff", categoryId = "cat_bakery", name = "Spiced Paneer Puff", description = "Crisp puff pastry filled with roasted malai paneer and herbs.", pricePaise = 15000L, featured = true, prepMinutes = 6, imageKey = "bakery", addonIds = listOf("addon_cheese"))
      )
      items.forEach { item ->
        batch.set(db.collection("menu_items").document(item.id), item.toCreateMap())
      }

      batch.set(
        db.collection("coupons").document("coup_welcome"),
        mapOf(
          "code" to "RAJVEER10",
          "title" to "10% off orders above ₹300",
          "discountType" to DiscountType.PERCENT.name,
          "discountValue" to 10L,
          "minOrderPaise" to 30000L,
          "maxDiscountPaise" to 10000L,
          "active" to true,
          "createdAt" to now,
          "updatedAt" to now
        )
      )

      (1..4).forEach { idx ->
        val tableId = "tbl_0$idx"
        batch.set(
          db.collection("tables").document(tableId),
          mapOf(
            "tableCode" to "T0$idx",
            "label" to "Table $idx",
            "capacity" to if (idx <= 2) 2 else 4,
            "active" to true,
            "occupied" to false,
            "currentTokenVersion" to 1,
            "createdAt" to now,
            "updatedAt" to now
          )
        )
      }

      batch.commit().await()
      logAudit(actorRole, "SEED_CATALOG", "cafe_settings", "primary", "Initialized Rajveer Cafe starter catalog in Firestore")
    }

  private suspend fun logAudit(role: String, action: String, entityType: String, entityId: String, summary: String) {
    val uid = auth.currentUser?.uid ?: return
    runCatching {
      db.collection("audit_logs").add(
        mapOf(
          "actorUid" to uid,
          "actorRole" to role,
          "action" to action,
          "entityType" to entityType,
          "entityId" to entityId,
          "summary" to summary.take(300),
          "createdAt" to FieldValue.serverTimestamp()
        )
      ).await()
    }
  }

  private suspend fun <T> runSafe(op: OperationType, path: String, block: suspend () -> T): Result<T> = try {
    Result.success(block())
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, op, path)
    Result.failure(e)
  }
}
