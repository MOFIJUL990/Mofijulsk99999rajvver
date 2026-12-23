package com.rajveercafe.core.data

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

sealed interface PhoneOtpCallbackEvent {
  data class CodeSent(
    val verificationId: String,
    val resendToken: PhoneAuthProvider.ForceResendingToken
  ) : PhoneOtpCallbackEvent

  data class AutoVerified(val user: FirebaseUser) : PhoneOtpCallbackEvent
  data class Failed(val message: String) : PhoneOtpCallbackEvent
}

/**
 * Real Firebase Authentication manager for Rajveer Cafe.
 * - Customer flow: strictly Firebase Phone SMS OTP (no Google Sign-In, no email/password).
 * - Admin flow: both Firebase Phone SMS OTP and Email/Password with password reset.
 */
class AuthManager(
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
  val currentUser: FirebaseUser? get() = auth.currentUser

  fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  fun sendPhoneOtp(
    activity: Activity,
    phoneE164: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onEvent: (PhoneOtpCallbackEvent) -> Unit
  ) {
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
      override fun onVerificationCompleted(credential: PhoneAuthCredential) {
        auth.signInWithCredential(credential)
          .addOnSuccessListener { result ->
            val user = result.user
            if (user != null) {
              onEvent(PhoneOtpCallbackEvent.AutoVerified(user))
            } else {
              onEvent(PhoneOtpCallbackEvent.Failed("Verification completed without user session."))
            }
          }
          .addOnFailureListener { error ->
            onEvent(PhoneOtpCallbackEvent.Failed(error.localizedMessage ?: "OTP auto-verification failed."))
          }
      }

      override fun onVerificationFailed(exception: FirebaseException) {
        onEvent(
          PhoneOtpCallbackEvent.Failed(
            mapPhoneAuthError(exception)
          )
        )
      }

      override fun onCodeSent(
        verificationId: String,
        token: PhoneAuthProvider.ForceResendingToken
      ) {
        onEvent(PhoneOtpCallbackEvent.CodeSent(verificationId, token))
      }
    }

    val builder = PhoneAuthOptions.newBuilder(auth)
      .setPhoneNumber(phoneE164)
      .setTimeout(60L, TimeUnit.SECONDS)
      .setActivity(activity)
      .setCallbacks(callbacks)
    if (resendToken != null) {
      builder.setForceResendingToken(resendToken)
    }
    PhoneAuthProvider.verifyPhoneNumber(builder.build())
  }

  suspend fun verifyPhoneOtp(verificationId: String, smsCode: String): Result<FirebaseUser> {
    return try {
      val credential = PhoneAuthProvider.getCredential(verificationId, smsCode)
      val result = auth.signInWithCredential(credential).await()
      val user = result.user ?: return Result.failure(IllegalStateException("Account session missing after OTP verification."))
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthExceptionMessage(e)))
    }
  }

  suspend fun signInAdminEmailPassword(email: String, password: String): Result<FirebaseUser> {
    return try {
      val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
      val user = result.user ?: return Result.failure(IllegalStateException("Admin sign-in returned no user."))
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthExceptionMessage(e)))
    }
  }

  suspend fun sendAdminPasswordReset(email: String): Result<Unit> {
    return try {
      auth.sendPasswordResetEmail(email.trim()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthExceptionMessage(e)))
    }
  }

  suspend fun signOut() {
    withContext(NonCancellable) {
      auth.signOut()
    }
  }

  private fun mapPhoneAuthError(exception: FirebaseException): String {
    val msg = exception.localizedMessage.orEmpty()
    return when {
      msg.contains("BILLING_NOT_ENABLED", ignoreCase = true) ->
        "SMS OTP requires Firebase Phone Authentication & Blaze billing enabled in the Firebase Console."
      msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ->
        "Phone Sign-In is not yet enabled in Firebase Console → Authentication → Sign-in method."
      msg.contains("TOO_MANY_REQUESTS", ignoreCase = true) ->
        "Too many OTP attempts. Please wait before trying again."
      msg.contains("INVALID_PHONE_NUMBER", ignoreCase = true) ->
        "Invalid Indian mobile number format. Use +91 followed by 10 digits."
      msg.contains("APP_NOT_AUTHORIZED", ignoreCase = true) || msg.contains("Play Integrity", ignoreCase = true) ->
        "Register this app's SHA-1 & SHA-256 fingerprints in Firebase Console for SMS OTP."
      else -> msg.ifBlank { "Unable to send SMS OTP. Check Firebase Console Phone Auth configuration." }
    }
  }

  private fun mapAuthExceptionMessage(exception: Exception): String {
    val msg = exception.localizedMessage.orEmpty()
    return when {
      msg.contains("INVALID_VERIFICATION_CODE", ignoreCase = true) -> "Incorrect OTP code. Please try again."
      msg.contains("SESSION_EXPIRED", ignoreCase = true) -> "OTP session expired. Request a new code."
      msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ->
        "Enable this sign-in method in Firebase Console → Authentication → Sign-in method."
      msg.contains("INVALID_CREDENTIAL", ignoreCase = true) || msg.contains("WRONG_PASSWORD", ignoreCase = true) ->
        "Invalid email or password."
      else -> msg.ifBlank { "Authentication failed. Please try again." }
    }
  }
}
