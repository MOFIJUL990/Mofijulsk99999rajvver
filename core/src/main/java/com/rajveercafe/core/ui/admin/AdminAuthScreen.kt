package com.rajveercafe.core.ui.admin

import android.app.Activity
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rajveercafe.core.theme.DeepCoffee
import com.rajveercafe.core.theme.EspressoBrown
import com.rajveercafe.core.theme.SaffronGold
import com.rajveercafe.core.theme.WarmCream
import com.rajveercafe.core.ui.components.BrandCrestBadge
import com.rajveercafe.core.ui.customer.findActivity
import com.rajveercafe.core.viewmodel.AdminAuthMethod
import com.rajveercafe.core.viewmodel.AdminUiState

@Composable
fun AdminAuthScreen(
  state: AdminUiState,
  onSetMethod: (AdminAuthMethod) -> Unit,
  onEmailChange: (String) -> Unit,
  onPasswordChange: (String) -> Unit,
  onMobileChange: (String) -> Unit,
  onOtpChange: (String) -> Unit,
  onEmailLogin: () -> Unit,
  onResetPassword: () -> Unit,
  onSendOtp: (Activity, Boolean) -> Unit,
  onVerifyOtp: () -> Unit,
  onSignOutUnauthorized: () -> Unit,
  onSwitchToHost: (() -> Unit)? = null
) {
  val activity = LocalContext.current.findActivity()
  var passwordVisible by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(DeepCoffee, EspressoBrown)))
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .imePadding()
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      if (onSwitchToHost != null) {
        Row(modifier = Modifier.fillMaxWidth()) {
          IconButton(onClick = onSwitchToHost) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WarmCream)
          }
        }
      }
      Spacer(Modifier.height(10.dp))
      BrandCrestBadge(size = 74.dp)
      Spacer(Modifier.height(14.dp))
      Surface(color = SaffronGold.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("STAFF CONSOLE", style = MaterialTheme.typography.labelSmall, color = SaffronGold, fontWeight = FontWeight.Bold)
        }
      }
      Spacer(Modifier.height(8.dp))
      Text("Rajveer Cafe Admin", style = MaterialTheme.typography.headlineLarge, color = WarmCream)
      Text(
        "Authorized Owner, Manager & Staff access only",
        style = MaterialTheme.typography.bodySmall,
        color = WarmCream.copy(alpha = 0.78f),
        textAlign = TextAlign.Center
      )
      Spacer(Modifier.height(22.dp))

      if (state.isUnauthorizedAccount) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 500.dp),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(10.dp))
            Text("Unauthorized Account", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.height(6.dp))
            Text(
              "This account does not have Owner, Manager, or Staff permissions in Rajveer Cafe. Ask the cafe Owner to grant access in Staff Permissions.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick = onSignOutUnauthorized) { Text("Sign Out") }
          }
        }
        return@Column
      }

      Card(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 500.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = WarmCream),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
              selected = state.authMethod == AdminAuthMethod.EMAIL_PASSWORD,
              onClick = { onSetMethod(AdminAuthMethod.EMAIL_PASSWORD) },
              label = { Text("Email + Password") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = EspressoBrown,
                selectedLabelColor = WarmCream
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("admin_method_email")
            )
            FilterChip(
              selected = state.authMethod == AdminAuthMethod.PHONE_OTP,
              onClick = { onSetMethod(AdminAuthMethod.PHONE_OTP) },
              label = { Text("Mobile OTP") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = EspressoBrown,
                selectedLabelColor = WarmCream
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("admin_method_otp")
            )
          }
          Spacer(Modifier.height(16.dp))

          if (state.authMethod == AdminAuthMethod.EMAIL_PASSWORD) {
            OutlinedTextField(
              value = state.emailInput,
              onValueChange = onEmailChange,
              label = { Text("Staff Email Address") },
              leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_email_input")
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
              value = state.passwordInput,
              onValueChange = onPasswordChange,
              label = { Text("Password") },
              leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
              trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                  Icon(
                    if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = "Toggle password visibility"
                  )
                }
              },
              visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_password_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              TextButton(onClick = onResetPassword) { Text("Forgot Password?") }
            }
            Spacer(Modifier.height(6.dp))
            Button(
              onClick = onEmailLogin,
              enabled = !state.isLoading,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = DeepCoffee, contentColor = SaffronGold),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_email_login_button")
            ) {
              if (state.isLoading) CircularProgressIndicator(color = SaffronGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
              else Text("Sign In to Admin Console", fontWeight = FontWeight.Bold)
            }
          } else {
            OutlinedTextField(
              value = state.mobileInput,
              onValueChange = onMobileChange,
              label = { Text("Registered Staff Mobile") },
              prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
              leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_mobile_input")
            )
            Spacer(Modifier.height(10.dp))
            if (state.verificationId != null) {
              OutlinedTextField(
                value = state.otpInput,
                onValueChange = onOtpChange,
                label = { Text("6-Digit OTP") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_otp_input")
              )
              Spacer(Modifier.height(12.dp))
              Button(
                onClick = onVerifyOtp,
                enabled = !state.isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepCoffee, contentColor = SaffronGold),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
              ) { Text("Verify OTP & Enter Console") }
              TextButton(
                onClick = { if (activity != null) onSendOtp(activity, true) },
                enabled = state.resendCooldownSec == 0 && !state.isLoading
              ) {
                Text(if (state.resendCooldownSec > 0) "Resend in ${state.resendCooldownSec}s" else "Resend OTP")
              }
            } else {
              Button(
                onClick = { if (activity != null) onSendOtp(activity, false) },
                enabled = !state.isLoading && activity != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepCoffee, contentColor = SaffronGold),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
              ) {
                Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Send Staff SMS OTP")
              }
            }
          }

          if (!state.errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(state.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }
          if (!state.statusMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(state.statusMessage, color = EspressoBrown, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
          }
          Spacer(Modifier.height(10.dp))
          Text(
            "No public admin registration. Access is verified on the backend via Owner-controlled roles.",
            style = MaterialTheme.typography.labelSmall,
            color = EspressoBrown.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
          )
        }
      }
    }
  }
}
