import * as crypto from "node:crypto";
import * as admin from "firebase-admin";
import { getFirestore, FieldValue, Timestamp } from "firebase-admin/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onDocumentCreated, onDocumentUpdated } from "firebase-functions/v2/firestore";

admin.initializeApp();

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-rajveerc-b1592ad8-9076-4e1f-a001-406ae5f51f46";
const db = getFirestore(admin.app(), DATABASE_ID);
const OWNER_BOOTSTRAP_EMAIL =
  process.env.OWNER_BOOTSTRAP_EMAIL || "royalfashion.now@gmail.com";

function getQrSigningSecret(): string {
  const configured = process.env.QR_TOKEN_SECRET;
  if (configured && configured.length >= 16) {
    return configured;
  }
  return crypto.createHash("sha256").update(DATABASE_ID).digest("hex");
}

function signTablePayload(tableId: string, tokenVersion: number, expiresAtMs: number): string {
  return crypto
    .createHmac("sha256", getQrSigningSecret())
    .update(`${tableId}:${tokenVersion}:${expiresAtMs}`)
    .digest("hex");
}

type StaffRole = "OWNER" | "MANAGER" | "STAFF";

async function requireStaffRole(
  uid: string | undefined,
  allowed: StaffRole[]
): Promise<{ uid: string; role: StaffRole }> {
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  const staffSnap = await db.collection("staff").doc(uid).get();
  if (staffSnap.exists && staffSnap.data()?.active === true) {
    const role = staffSnap.data()?.role as StaffRole;
    if (allowed.includes(role)) {
      return { uid, role };
    }
  }
  const adminSnap = await db.collection("admins").doc(uid).get();
  if (adminSnap.exists && adminSnap.data()?.active === true) {
    const role = adminSnap.data()?.role as StaffRole;
    if (allowed.includes(role)) {
      return { uid, role };
    }
  }
  throw new HttpsError("permission-denied", "Insufficient staff role permissions.");
}

async function writeAuditLog(
  actorUid: string,
  actorRole: string,
  action: string,
  entityType: string,
  entityId: string,
  summary: string
): Promise<void> {
  await db.collection("audit_logs").add({
    actorUid,
    actorRole,
    action,
    entityType,
    entityId,
    summary,
    createdAt: FieldValue.serverTimestamp(),
  });
}

/**
 * 1. Secure First-Owner Bootstrap
 * Grants OWNER custom claim strictly once to the verified bootstrap email.
 */
export const bootstrapFirstOwner = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in first.");
  }
  const email = (request.auth.token.email || "").toLowerCase();
  const emailVerified = request.auth.token.email_verified === true;
  if (!emailVerified || email !== OWNER_BOOTSTRAP_EMAIL.toLowerCase()) {
    throw new HttpsError("permission-denied", "Only the verified bootstrap owner can claim ownership.");
  }

  const uid = request.auth.uid;
  const existingOwners = await db.collection("admins").where("role", "==", "OWNER").limit(1).get();
  if (!existingOwners.empty && existingOwners.docs[0].id !== uid) {
    throw new HttpsError("already-exists", "An Owner account is already bootstrapped.");
  }

  await admin.auth().setCustomUserClaims(uid, { role: "OWNER" });
  const now = FieldValue.serverTimestamp();
  await db.collection("admins").doc(uid).set(
    {
      uid,
      email,
      role: "OWNER",
      active: true,
      createdAt: now,
    },
    { merge: true }
  );
  await db.collection("staff").doc(uid).set(
    {
      uid,
      fullName: "Rajveer Cafe Owner",
      email,
      role: "OWNER",
      permissions: ["ALL"],
      active: true,
      createdAt: now,
      updatedAt: now,
    },
    { merge: true }
  );
  await writeAuditLog(uid, "OWNER", "BOOTSTRAP_OWNER", "admins", uid, "Bootstrapped first owner account.");
  return { ok: true, role: "OWNER" };
});

/**
 * 2. Owner-only Staff Role & Custom Claims assignment
 */
export const assignStaffRole = onCall(async (request) => {
  const actor = await requireStaffRole(request.auth?.uid, ["OWNER"]);
  const { targetUid, fullName, email, phoneE164, role, permissions, active } = request.data as {
    targetUid: string;
    fullName: string;
    email?: string;
    phoneE164?: string;
    role: StaffRole;
    permissions: string[];
    active: boolean;
  };
  if (!targetUid || !["OWNER", "MANAGER", "STAFF"].includes(role)) {
    throw new HttpsError("invalid-argument", "Invalid targetUid or role.");
  }

  await admin.auth().setCustomUserClaims(targetUid, { role: active ? role : null });
  const now = FieldValue.serverTimestamp();
  const payload: Record<string, unknown> = {
    uid: targetUid,
    fullName: (fullName || "Staff Member").slice(0, 80),
    role,
    permissions: Array.isArray(permissions) ? permissions.slice(0, 20) : [],
    active: Boolean(active),
    updatedAt: now,
  };
  if (email) payload.email = email.slice(0, 120);
  if (phoneE164) payload.phoneE164 = phoneE164.slice(0, 20);

  const staffRef = db.collection("staff").doc(targetUid);
  const snap = await staffRef.get();
  if (!snap.exists) payload.createdAt = now;
  await staffRef.set(payload, { merge: true });

  if (role === "OWNER" || role === "MANAGER") {
    await db.collection("admins").doc(targetUid).set(
      {
        uid: targetUid,
        email: email || "",
        phoneE164: phoneE164 || "",
        role,
        active: Boolean(active),
        createdAt: snap.exists ? snap.data()?.createdAt || now : now,
      },
      { merge: true }
    );
  } else {
    await db.collection("admins").doc(targetUid).delete();
  }

  await writeAuditLog(
    actor.uid,
    actor.role,
    "ASSIGN_STAFF_ROLE",
    "staff",
    targetUid,
    `Set ${role} (active=${active}) for ${targetUid}.`
  );
  return { ok: true };
});

/**
 * 3. Generate & Rotate Expiring Table QR Token (invalidates previous tokens immediately)
 */
export const generateTableQrToken = onCall(async (request) => {
  const actor = await requireStaffRole(request.auth?.uid, ["OWNER", "MANAGER", "STAFF"]);
  const { tableId, expiryMinutes } = request.data as { tableId: string; expiryMinutes?: number };
  if (!tableId) {
    throw new HttpsError("invalid-argument", "tableId is required.");
  }

  const settingsSnap = await db.collection("cafe_settings").doc("primary").get();
  const defaultExpiry = settingsSnap.data()?.qrExpiryMinutes || 120;
  const minutes = Math.min(Math.max(expiryMinutes || defaultExpiry, 5), 1440);

  const tableRef = db.collection("tables").doc(tableId);
  const result = await db.runTransaction(async (tx) => {
    const tableSnap = await tx.get(tableRef);
    if (!tableSnap.exists) {
      throw new HttpsError("not-found", "Table not found.");
    }
    const table = tableSnap.data()!;
    const nextVersion = Number(table.currentTokenVersion || 0) + 1;
    const oldTokenId = table.currentTokenId as string | undefined;
    if (oldTokenId) {
      tx.update(db.collection("table_tokens").doc(oldTokenId), { revoked: true });
    }

    const expiresAtMs = Date.now() + minutes * 60 * 1000;
    const signatureHash = signTablePayload(tableId, nextVersion, expiresAtMs);
    const tokenRef = db.collection("table_tokens").doc();

    tx.set(tokenRef, {
      tableId,
      tableCode: table.tableCode,
      tokenVersion: nextVersion,
      signatureHash,
      revoked: false,
      expiresAt: Timestamp.fromMillis(expiresAtMs),
      createdByUid: actor.uid,
      createdAt: FieldValue.serverTimestamp(),
    });
    tx.update(tableRef, {
      currentTokenVersion: nextVersion,
      currentTokenId: tokenRef.id,
      updatedAt: FieldValue.serverTimestamp(),
    });

    return {
      tokenId: tokenRef.id,
      tableId,
      tableCode: table.tableCode,
      tokenVersion: nextVersion,
      expiresAtMs,
      qrPayload: `RAJVEER|${table.tableCode}|${tableId}|${tokenRef.id}|${signatureHash.slice(0, 16)}`,
    };
  });

  await writeAuditLog(
    actor.uid,
    actor.role,
    "ROTATE_QR_TOKEN",
    "tables",
    tableId,
    `Generated QR token v${result.tokenVersion} for table ${result.tableCode}.`
  );
  return result;
});

/**
 * 4. Validate Table QR Token
 */
export const validateTableQrToken = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in required.");
  }
  const { tableId, tokenId, signaturePrefix } = request.data as {
    tableId: string;
    tokenId: string;
    signaturePrefix: string;
  };
  const tokenSnap = await db.collection("table_tokens").doc(tokenId).get();
  if (!tokenSnap.exists) {
    throw new HttpsError("not-found", "Invalid QR token.");
  }
  const token = tokenSnap.data()!;
  if (token.tableId !== tableId || token.revoked === true) {
    throw new HttpsError("failed-precondition", "QR code has been revoked. Please scan the latest table QR.");
  }
  const expiresAtMs = (token.expiresAt as Timestamp).toMillis();
  if (expiresAtMs < Date.now()) {
    throw new HttpsError("deadline-exceeded", "QR code has expired. Please ask counter staff to refresh it.");
  }
  const expected = signTablePayload(tableId, Number(token.tokenVersion), expiresAtMs);
  if (!signaturePrefix || !expected.startsWith(signaturePrefix)) {
    throw new HttpsError("permission-denied", "QR signature mismatch.");
  }
  return { valid: true, tableId, tableCode: token.tableCode, tokenId };
});

/**
 * 5. Server-Calculated Secure Order Placement (prevents price tampering & duplicates)
 */
export const placeOrderSecure = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Customer authentication required.");
  }
  const uid = request.auth.uid;
  const {
    orderType,
    tableId,
    tableTokenId,
    couponCode,
    preferredCounterMethod,
    notes,
    idempotencyKey,
    items,
  } = request.data as {
    orderType: "DINE_IN" | "TAKEAWAY";
    tableId?: string;
    tableTokenId?: string;
    couponCode?: string;
    preferredCounterMethod?: "CASH" | "UPI";
    notes?: string;
    idempotencyKey: string;
    items: Array<{
      menuItemId: string;
      quantity: number;
      selectedSize?: string;
      addonIds?: string[];
      customizationNote?: string;
    }>;
  };

  if (!idempotencyKey || idempotencyKey.length < 8) {
    throw new HttpsError("invalid-argument", "Missing idempotencyKey.");
  }
  if (!Array.isArray(items) || items.length === 0 || items.length > 50) {
    throw new HttpsError("invalid-argument", "Order must contain between 1 and 50 line items.");
  }

  // Prevent duplicate order submission
  const dupSnap = await db
    .collection("orders")
    .where("userId", "==", uid)
    .where("idempotencyKey", "==", idempotencyKey)
    .limit(1)
    .get();
  if (!dupSnap.empty) {
    return { orderId: dupSnap.docs[0].id, duplicate: true };
  }

  const customerSnap = await db.collection("customers").doc(uid).get();
  if (!customerSnap.exists || customerSnap.data()?.phoneVerified !== true) {
    throw new HttpsError("failed-precondition", "Verified mobile number required before ordering.");
  }
  const customer = customerSnap.data()!;

  const settingsSnap = await db.collection("cafe_settings").doc("primary").get();
  const settings = settingsSnap.data() || { openForOrders: true, gstEnabled: true, gstPercent: 5 };
  if (settings.openForOrders === false) {
    throw new HttpsError("failed-precondition", "Rajveer Cafe is currently closed for orders.");
  }

  // Validate dine-in table token
  let verifiedTableCode = "";
  if (orderType === "DINE_IN") {
    if (!tableId || !tableTokenId) {
      throw new HttpsError("invalid-argument", "Valid table QR token is required for dine-in.");
    }
    const tokenSnap = await db.collection("table_tokens").doc(tableTokenId).get();
    if (!tokenSnap.exists || tokenSnap.data()?.revoked === true || tokenSnap.data()?.tableId !== tableId) {
      throw new HttpsError("failed-precondition", "Table QR token is invalid or revoked.");
    }
    const expiresAtMs = (tokenSnap.data()?.expiresAt as Timestamp).toMillis();
    if (expiresAtMs < Date.now()) {
      throw new HttpsError("deadline-exceeded", "Table QR token has expired.");
    }
    verifiedTableCode = tokenSnap.data()?.tableCode || "";
  }

  // Server-side price lookup for every item and add-on
  let subtotalPaise = 0;
  let itemCount = 0;
  const computedLines: Array<Record<string, unknown>> = [];

  for (const line of items) {
    const qty = Math.max(1, Math.min(50, Math.floor(Number(line.quantity || 1))));
    const itemSnap = await db.collection("menu_items").doc(line.menuItemId).get();
    if (!itemSnap.exists || itemSnap.data()?.available !== true) {
      throw new HttpsError("failed-precondition", `Item ${line.menuItemId} is unavailable.`);
    }
    const menuItem = itemSnap.data()!;
    let unitPrice = Number(menuItem.pricePaise || 0);
    if (line.selectedSize === "Large") unitPrice += 4000;
    if (line.selectedSize === "Regular") unitPrice += 0;

    const selectedAddonNames: string[] = [];
    if (Array.isArray(line.addonIds) && line.addonIds.length > 0) {
      for (const addonId of line.addonIds.slice(0, 10)) {
        const addonSnap = await db.collection("addons").doc(addonId).get();
        if (addonSnap.exists && addonSnap.data()?.available === true) {
          unitPrice += Number(addonSnap.data()?.pricePaise || 0);
          selectedAddonNames.push(String(addonSnap.data()?.name || ""));
        }
      }
    }

    const lineTotal = unitPrice * qty;
    subtotalPaise += lineTotal;
    itemCount += qty;
    computedLines.push({
      menuItemId: line.menuItemId,
      itemName: menuItem.name,
      unitPricePaise: unitPrice,
      quantity: qty,
      selectedSize: line.selectedSize || "Regular",
      selectedAddons: selectedAddonNames,
      customizationNote: (line.customizationNote || "").slice(0, 200),
      lineTotalPaise: lineTotal,
    });
  }

  // Server-side coupon validation
  let discountPaise = 0;
  let appliedCoupon = "";
  if (couponCode) {
    const normalized = couponCode.trim().toUpperCase();
    const couponSnap = await db
      .collection("coupons")
      .where("code", "==", normalized)
      .where("active", "==", true)
      .limit(1)
      .get();
    if (!couponSnap.empty) {
      const c = couponSnap.docs[0].data();
      const notExpired = !c.expiresAt || (c.expiresAt as Timestamp).toMillis() > Date.now();
      if (notExpired && subtotalPaise >= Number(c.minOrderPaise || 0)) {
        if (c.discountType === "PERCENT") {
          discountPaise = Math.floor((subtotalPaise * Number(c.discountValue || 0)) / 100);
          if (c.maxDiscountPaise) {
            discountPaise = Math.min(discountPaise, Number(c.maxDiscountPaise));
          }
        } else {
          discountPaise = Number(c.discountValue || 0);
        }
        discountPaise = Math.min(discountPaise, subtotalPaise);
        appliedCoupon = normalized;
      }
    }
  }

  const taxablePaise = Math.max(0, subtotalPaise - discountPaise);
  const taxPaise = settings.gstEnabled ? Math.round((taxablePaise * Number(settings.gstPercent || 0)) / 100) : 0;
  const totalPaise = taxablePaise + taxPaise;

  const orderRef = db.collection("orders").doc();
  const orderNumber = `RVC-${Date.now().toString().slice(-6)}`;
  const batch = db.batch();
  const now = FieldValue.serverTimestamp();

  batch.set(orderRef, {
    orderNumber,
    userId: uid,
    customerName: customer.fullName,
    customerPhone: customer.phoneE164,
    orderType,
    tableId: tableId || "",
    tableCode: verifiedTableCode,
    tableTokenId: tableTokenId || "",
    status: "PLACED",
    paymentStatus: "UNPAID",
    preferredCounterMethod: preferredCounterMethod || "UPI",
    subtotalPaise,
    discountPaise,
    taxPaise,
    totalPaise,
    couponCode: appliedCoupon,
    notes: (notes || "").slice(0, 300),
    idempotencyKey,
    itemCount,
    createdAt: now,
    updatedAt: now,
  });

  for (const line of computedLines) {
    batch.set(db.collection("order_items").doc(), {
      ...line,
      orderId: orderRef.id,
      userId: uid,
      createdAt: now,
    });
  }

  batch.set(db.collection("notifications").doc(), {
    recipientUid: "ADMIN_ALL",
    audience: "ADMIN",
    orderId: orderRef.id,
    title: `New ${orderType === "DINE_IN" ? "Dine-in" : "Takeaway"} Order`,
    body: `${orderNumber} • ₹${(totalPaise / 100).toFixed(0)} • ${customer.fullName}`,
    read: false,
    createdAt: now,
  });

  await batch.commit();
  return { orderId: orderRef.id, orderNumber, totalPaise };
});

/**
 * 6. Atomic Counter Payment Recording (prevents duplicate payment records)
 */
export const recordCounterPayment = onCall(async (request) => {
  const actor = await requireStaffRole(request.auth?.uid, ["OWNER", "MANAGER", "STAFF"]);
  const { orderId, method, referenceNote, staffName } = request.data as {
    orderId: string;
    method: "CASH" | "UPI";
    referenceNote?: string;
    staffName?: string;
  };
  if (!orderId || !["CASH", "UPI"].includes(method)) {
    throw new HttpsError("invalid-argument", "Invalid orderId or payment method.");
  }

  const orderRef = db.collection("orders").doc(orderId);
  const paymentRef = db.collection("payments").doc(orderId);

  const amountPaise = await db.runTransaction(async (tx) => {
    const orderSnap = await tx.get(orderRef);
    if (!orderSnap.exists) {
      throw new HttpsError("not-found", "Order not found.");
    }
    const existingPayment = await tx.get(paymentRef);
    if (existingPayment.exists || orderSnap.data()?.paymentStatus === "PAID") {
      throw new HttpsError("already-exists", "Counter payment already recorded for this order.");
    }

    const order = orderSnap.data()!;
    const amount = Number(order.totalPaise || 0);
    const now = FieldValue.serverTimestamp();
    tx.set(paymentRef, {
      orderId,
      orderNumber: order.orderNumber,
      amountPaise: amount,
      method,
      referenceNote: (referenceNote || "").slice(0, 120),
      staffUid: actor.uid,
      staffName: (staffName || actor.role).slice(0, 80),
      recordedAt: now,
    });
    tx.update(orderRef, {
      paymentStatus: "PAID",
      updatedAt: now,
    });
    return amount;
  });

  await writeAuditLog(
    actor.uid,
    actor.role,
    "RECORD_COUNTER_PAYMENT",
    "payments",
    orderId,
    `Confirmed ${method} counter payment of ₹${(amountPaise / 100).toFixed(2)}.`
  );
  return { ok: true, amountPaise };
});

/**
 * 7. FCM Push Notifications Triggers
 */
export const onOrderCreated = onDocumentCreated(
  { document: "orders/{orderId}", database: DATABASE_ID },
  async (event) => {
    const order = event.data?.data();
    if (!order) return;
    await admin.messaging().send({
      topic: "rajveer_admin_orders",
      notification: {
        title: `New Order ${order.orderNumber}`,
        body: `${order.customerName} • ₹${(Number(order.totalPaise || 0) / 100).toFixed(0)} (${order.orderType})`,
      },
      data: { orderId: event.params.orderId, type: "NEW_ORDER" },
    });
  }
);

export const onOrderStatusChanged = onDocumentUpdated(
  { document: "orders/{orderId}", database: DATABASE_ID },
  async (event) => {
    const before = event.data?.before.data();
    const after = event.data?.after.data();
    if (!before || !after || before.status === after.status) return;

    await db.collection("notifications").add({
      recipientUid: after.userId,
      audience: "CUSTOMER",
      orderId: event.params.orderId,
      title: `Order ${after.orderNumber}: ${after.status}`,
      body: `Your order status is now ${after.status}.`,
      read: false,
      createdAt: FieldValue.serverTimestamp(),
    });

    const customerSnap = await db.collection("customers").doc(after.userId).get();
    const fcmToken = customerSnap.data()?.fcmToken as string | undefined;
    if (fcmToken) {
      await admin.messaging().send({
        token: fcmToken,
        notification: {
          title: `Rajveer Cafe • ${after.orderNumber}`,
          body: `Your order is now ${after.status}.`,
        },
        data: { orderId: event.params.orderId, status: String(after.status) },
      });
    }
  }
);
