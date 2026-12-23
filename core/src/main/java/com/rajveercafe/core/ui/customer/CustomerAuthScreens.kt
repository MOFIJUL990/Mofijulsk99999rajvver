package com.rajveercafe.core.ui.customer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.SoftBeige
import com.rajveercafe.core.theme.WarmCream
import com.rajveercafe.core.ui.components.BrandCrestBadge
import com.rajveercafe.core.viewmodel.CustomerUiState

fun Context.findActivity(): Activity? {
  var current: Context? = this
  while (current is ContextWrapper) {
    if (current is Activity) return current
    current = current.baseContext
  }
  return null
}

@Composable
fun CustomerSplashScreen() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(listOf(DeepCoffee, EspressoBrown, DeepCoffee))
      ),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      BrandCrestBadge(size = 104.dp)
      Spacer(Modifier.height(22.dp))
      Text(
        text = "RAJVEER CAFE",
        style = MaterialTheme.typography.displayMedium,
        color = WarmCream
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = "Royal artisanal brews & warm hospitality",
        style = MaterialTheme.typography.bodyLarge,
        color = SaffronGold
      )
      Spacer(Modifier.height(28.dp))
      CircularProgressIndicator(color = SaffronGold, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
    }
  }
}

@Composable
fun CustomerAuthScreen(
  state: CustomerUiState,
  onSetLoginMode: (Boolean) -> Unit,
  onNameChange: (String) -> Unit,
  onMobileChange: (String) -> Unit,
  onEmailChange: (String) -> Unit,
  onSendOtp: (Activity) -> Unit,
  onSwitchToHost: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val activity = context.findActivity()

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .imePadding()
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      if (onSwitchToHost != null) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
          IconButton(onClick = onSwitchToHost) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to mode selector")
          }
        }
      }

      Spacer(Modifier.height(8.dp))
      BrandCrestBadge(size = 78.dp)
      Spacer(Modifier.height(14.dp))
      Text(
        text = "Rajveer Cafe",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = if (state.isExistingLoginMode) "Sign in securely with SMS OTP" else "One-step customer registration",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )

      Spacer(Modifier.height(22.dp))

      Card(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            FilterChip(
              selected = !state.isExistingLoginMode,
              onClick = { onSetLoginMode(false) },
              label = { Text("New Customer") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = EspressoBrown,
                selectedLabelColor = WarmCream
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("customer_mode_register")
            )
            FilterChip(
              selected = state.isExistingLoginMode,
              onClick = { onSetLoginMode(true) },
              label = { Text("Existing Login") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = EspressoBrown,
                selectedLabelColor = WarmCream
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("customer_mode_login")
            )
          }

          Spacer(Modifier.height(18.dp))

          AnimatedVisibility(visible = !state.isExistingLoginMode) {
            Column {
              OutlinedTextField(
                value = state.fullNameInput,
                onValueChange = onNameChange,
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("customer_name_input")
              )
              Spacer(Modifier.height(12.dp))
            }
          }

          OutlinedTextField(
            value = state.mobileInput,
            onValueChange = onMobileChange,
            label = { Text("Mobile Number") },
            prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
            placeholder = { Text("98XXXXXXXX") },
            leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("customer_mobile_input")
          )

          AnimatedVisibility(visible = !state.isExistingLoginMode) {
            Column {
              Spacer(Modifier.height(12.dp))
              OutlinedTextField(
                value = state.emailInput,
                onValueChange = onEmailChange,
                label = { Text("Email Address (profile only)") },
                placeholder = { Text("you@example.com") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                supportingText = { Text("No email verification link required.") },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("customer_email_input")
              )
            }
          }

          if (!state.errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = state.errorMessage,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
              )
            }
          }

          Spacer(Modifier.height(18.dp))

          Button(
            onClick = { if (activity != null) onSendOtp(activity) },
            enabled = !state.isLoading && activity != null,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = EspressoBrown,
              contentColor = WarmCream
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("send_otp_button")
          ) {
            if (state.isLoading) {
              CircularProgressIndicator(color = SaffronGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
              Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Send SMS OTP", style = MaterialTheme.typography.labelLarge)
            }
          }

          Spacer(Modifier.height(14.dp))
          Surface(
            color = SoftBeige.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Rounded.Lock, contentDescription = null, tint = EspressoBrown, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Mobile OTP is the only sign-in method for Rajveer Cafe customers.",
                style = MaterialTheme.typography.bodySmall,
                color = DeepCoffee
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun CustomerOtpScreen(
  state: CustomerUiState,
  onOtpChange: (String) -> Unit,
  onVerifyOtp: () -> Unit,
  onResendOtp: (Activity) -> Unit,
  onChangeMobile: () -> Unit
) {
  val activity = LocalContext.current.findActivity()

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .imePadding(),
    contentAlignment = Alignment.Center
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 480.dp)
        .padding(22.dp),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        BrandCrestBadge(size = 64.dp)
        Spacer(Modifier.height(14.dp))
        Text("Verify Mobile Number", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Enter the 6-digit SMS code sent to +91 ${state.mobileInput}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
          value = state.otpInput,
          onValueChange = onOtpChange,
          label = { Text("6-Digit OTP") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_otp_input")
        )

        if (!state.errorMessage.isNullOrBlank()) {
          Spacer(Modifier.height(10.dp))
          Text(
            text = state.errorMessage,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
          )
        }

        Spacer(Modifier.height(18.dp))
        Button(
          onClick = onVerifyOtp,
          enabled = !state.isLoading && state.otpInput.length == 6,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = EspressoBrown, contentColor = WarmCream),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("verify_otp_button")
        ) {
          if (state.isLoading) {
            CircularProgressIndicator(color = SaffronGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
          } else {
            Text("Verify & Continue")
          }
        }

        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          TextButton(onClick = onChangeMobile, modifier = Modifier.testTag("change_mobile_button")) {
            Text("Change Mobile")
          }
          TextButton(
            onClick = { if (activity != null) onResendOtp(activity) },
            enabled = state.resendCooldownSec == 0 && !state.isLoading,
            modifier = Modifier.testTag("resend_otp_button")
          ) {
            Text(
              if (state.resendCooldownSec > 0) "Resend in ${state.resendCooldownSec}s" else "Resend OTP"
            )
          }
        }
      }
    }
  }
}
