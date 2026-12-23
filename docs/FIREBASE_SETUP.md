# Rajveer Cafe — Firebase Setup & Deployment Guide

## 1. Existing Connected Firebase Project

This workspace automatically provisioned and reused:

- **Firebase Project ID**: `gen-lang-client-0945658811`
- **Project Number**: `906689188123`
- **Firestore Database ID (Named Enterprise DB)**: `ai-studio-android-rajveerc-b1592ad8-9076-4e1f-a001-406ae5f51f46`
- **Storage Bucket**: `gen-lang-client-0945658811.firebasestorage.app`
- **Live Preview Host Package (already registered)**: `com.aistudio.rajveercafe.hostk`
  - **SHA-1**: `D8:CC:D0:DE:F7:F9:CD:27:29:CD:BB:22:C6:D5:35:6F:0E:5E:71:BC`
  - **SHA-256**: `63:07:DC:DB:08:A2:83:3F:E8:95:46:0A:8B:28:FF:20:53:49:ED:F5:C9:4F:C5:AC:2A:8A:DA:D9:8B:7F:19:96`

## 2. What Requires Manual Firebase Console Configuration

Because automated provisioning in this environment only configures **Firestore** and the preview host app ID, complete these steps directly in the [Firebase Console](https://console.firebase.google.com/project/gen-lang-client-0945658811):

### A. Register Both Standalone Android Apps
1. Go to **Project Settings → General → Your apps → Add app → Android**.
2. Register **Rajveer Cafe Customer**:
   - Package name: `com.rajveercafe.customer`
   - Add your debug & release **SHA-1** and **SHA-256** fingerprints (required for SMS OTP / Play Integrity).
   - Download `google-services.json` and save as `customer/google-services.json`.
3. Register **Rajveer Cafe Admin**:
   - Package name: `com.rajveercafe.admin`
   - Add your debug & release **SHA-1** and **SHA-256** fingerprints.
   - Download `google-services.json` and save as `admin/google-services.json`.

### B. Enable Authentication Providers
1. Go to **Authentication → Sign-in method**.
2. Enable **Phone** (required for **Customer** SMS OTP login/registration AND **Admin** Mobile OTP login).
   - Add test phone numbers for QA (e.g., `+91 9876543210` with OTP `123456`) under *Phone numbers for testing*.
   - For real SMS delivery in production, ensure the project is upgraded to **Blaze (Pay-as-you-go)** and Play Integrity API is enabled in Google Cloud.
3. Enable **Email/Password** (used **ONLY** by the **Admin App** — Customer App never displays Email/Password or Google Sign-In).
4. Create the first Owner account under **Authentication → Users** (email: `royalfashion.now@gmail.com`) and verify its email so `bootstrapFirstOwner` succeeds.

### C. Enable Firebase Storage & Cloud Functions
1. Upgrade to the **Blaze** plan if deploying Cloud Functions or sending live SMS OTPs.
2. Enable **Storage** in the Firebase Console (`gen-lang-client-0945658811.firebasestorage.app`).
3. Enable **Cloud Messaging (FCM)** for push notifications (`rajveer_admin_orders` topic + per-customer device tokens).

## 3. Deploy Rules & Cloud Functions (CLI Commands)

```bash
# 1. Authenticate & select project
firebase login
firebase use gen-lang-client-0945658811

# 2. Deploy Firestore Rules & Storage Rules
firebase deploy --only firestore:rules,storage

# 3. Set required secret for HMAC-signed expiring table QR tokens
firebase functions:secrets:set QR_TOKEN_SECRET

# 4. Install & deploy TypeScript Cloud Functions
cd functions
npm install
npm run build
cd ..
firebase deploy --only functions
```

## 4. GitHub Actions Secrets Checklist

To enable automated APK builds with Firebase configs and signed releases in `.github/workflows/build.yml`, add these repository **Secrets** under *Settings → Secrets and variables → Actions*:

| Secret Name | Value |
| --- | --- |
| `CUSTOMER_GOOGLE_SERVICES_JSON_B64` | Base64 of `customer/google-services.json` |
| `ADMIN_GOOGLE_SERVICES_JSON_B64` | Base64 of `admin/google-services.json` |
| `KEYSTORE_BASE64` | Base64 of your upload `.jks` keystore (for release builds) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Upload key alias |
| `KEY_PASSWORD` | Upload key password |

```bash
# Generate Base64 safely on Linux/macOS:
base64 -w 0 customer/google-services.json
base64 -w 0 admin/google-services.json
```

## 5. Architecture & Module Map

- `:core` — Shared Rajveer Cafe design system (theme, local Playfair Display + Plus Jakarta Sans fonts, generated cafe photography), 15 Firestore models, pricing/GST/coupon/QR engines, Firebase Auth & Firestore repository, Customer & Admin UI modules.
- `:customer` — Standalone **Rajveer Cafe Customer** APK (`com.rajveercafe.customer`). Launches strictly Customer Phone OTP flow.
- `:admin` — Standalone **Rajveer Cafe Admin** APK (`com.rajveercafe.admin`). Launches strictly Admin Email/Password + Phone OTP console with RBAC checks.
- `:app` — Live previewable host app (`com.aistudio.rajveercafe.hostk`) allowing immediate preview of both Customer and Admin screens in Google AI Studio.
