package com.rajveercafe.core.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.PhoneAuthProvider
import com.rajveercafe.core.data.AuthManager
import com.rajveercafe.core.data.CafeRepository
import com.rajveercafe.core.data.PhoneOtpCallbackEvent
import com.rajveercafe.core.engine.ValidationEngine
import com.rajveercafe.core.model.Addon
import com.rajveercafe.core.model.AuditLog
import com.rajveercafe.core.model.CafeOrder
import com.rajveercafe.core.model.CafeSettings
import com.rajveercafe.core.model.CafeTable
import com.rajveercafe.core.model.CounterPaymentMethod
import com.rajveercafe.core.model.Coupon
import com.rajveercafe.core.model.MenuCategory
import com.rajveercafe.core.model.MenuItem
import com.rajveercafe.core.model.NotificationRecord
import com.rajveercafe.core.model.OrderStatus
import com.rajveercafe.core.model.PaymentRecord
import com.rajveercafe.core.model.PaymentStatus
import com.rajveercafe.core.model.StaffMember
import com.rajveercafe.core.model.TableToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminAuthMethod { EMAIL_PASSWORD, PHONE_OTP }

data class AdminUiState(
  val authorizedStaff: StaffMember? = null,
  val isUnauthorizedAccount: Boolean = false,
  val authMethod: AdminAuthMethod = AdminAuthMethod.EMAIL_PASSWORD,
  val emailInput: String = "",
  val passwordInput: String = "",
  val mobileInput: String = "",
  val otpInput: String = "",
  val verificationId: String? = null,
  val resendCooldownSec: Int = 0,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val statusMessage: String? = null,
  val orders: List<CafeOrder> = emptyList(),
  val categories: List<MenuCategory> = emptyList(),
  val menuItems: List<MenuItem> = emptyList(),
  val addons: List<Addon> = emptyList(),
  val coupons: List<Coupon> = emptyList(),
  val tables: List<CafeTable> = emptyList(),
  val staffList: List<StaffMember> = emptyList(),
  val payments: List<PaymentRecord> = emptyList(),
  val notifications: List<NotificationRecord> = emptyList(),
  val auditLogs: List<AuditLog> = emptyList(),
  val settings: CafeSettings = CafeSettings(),
  val activeQrPreview: Pair<TableToken, String>? = null
) {
  val totalRevenuePaise: Long get() = payments.sumOf { it.amountPaise }
  val activeOrderCount: Int
    get() = orders.count {
      it.statusEnum in setOf(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY)
    }
  val unpaidOrderCount: Int
    get() = orders.count {
      it.paymentStatusEnum == PaymentStatus.UNPAID &&
        it.statusEnum != OrderStatus.REJECTED &&
        it.statusEnum != OrderStatus.CANCELLED
    }
  val occupiedTableCount: Int get() = tables.count { it.occupied }
}

class AdminViewModel(
  private val repo: CafeRepository,
  private val authManager: AuthManager = AuthManager()
) : ViewModel() {

  private val _state = MutableStateFlow(AdminUiState())
  val state: StateFlow<AdminUiState> = _state.asStateFlow()

  private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
  private var cooldownJob: Job? = null
  private var dataJob: Job? = null

  init {
    viewModelScope.launch {
      authManager.observeAuthUser().collect { user ->
        if (user == null) {
          dataJob?.cancel()
          _state.update { it.copy(authorizedStaff = null, isUnauthorizedAccount = false) }
        } else {
          verifyAdminRole(user.uid)
        }
      }
    }
  }

  private fun verifyAdminRole(uid: String) {
    viewModelScope.launch {
      _state.update { it.copy(isLoading = true, errorMessage = null) }
      val staff = repo.fetchAuthorizedStaff(uid).getOrNull()
      if (staff != null && staff.active) {
        _state.update { it.copy(authorizedStaff = staff, isUnauthorizedAccount = false, isLoading = false) }
        observeAdminStreams()
      } else {
        dataJob?.cancel()
        _state.update {
          it.copy(
            authorizedStaff = null,
            isUnauthorizedAccount = true,
            isLoading = false,
            errorMessage = "Access denied: this account is not authorized as Rajveer Cafe Admin/Staff."
          )
        }
      }
    }
  }

  private fun observeAdminStreams() {
    dataJob?.cancel()
    dataJob = viewModelScope.launch {
      launch { repo.observeAllOrders().catch { }.collect { list -> _state.update { it.copy(orders = list.sortedByDescending { o -> o.createdAt?.seconds ?: 0L }) } } }
      launch { repo.observeCategories(includeHidden = true).catch { }.collect { list -> _state.update { it.copy(categories = list.sortedBy { c -> c.sortOrder }) } } }
      launch { repo.observeMenuItems().catch { }.collect { list -> _state.update { it.copy(menuItems = list.sortedBy { i -> i.name }) } } }
      launch { repo.observeAddons().catch { }.collect { list -> _state.update { it.copy(addons = list) } } }
      launch { repo.observeCoupons(activeOnly = false).catch { }.collect { list -> _state.update { it.copy(coupons = list) } } }
      launch { repo.observeTables().catch { }.collect { list -> _state.update { it.copy(tables = list.sortedBy { t -> t.tableCode }) } } }
      launch { repo.observeStaff().catch { }.collect { list -> _state.update { it.copy(staffList = list) } } }
      launch { repo.observePayments().catch { }.collect { list -> _state.update { it.copy(payments = list.sortedByDescending { p -> p.recordedAt?.seconds ?: 0L }) } } }
      launch { repo.observeAdminNotifications().catch { }.collect { list -> _state.update { it.copy(notifications = list.sortedByDescending { n -> n.createdAt?.seconds ?: 0L }) } } }
      launch { repo.observeAuditLogs().catch { }.collect { list -> _state.update { it.copy(auditLogs = list.sortedByDescending { l -> l.createdAt?.seconds ?: 0L }) } } }
      launch { repo.observeCafeSettings().catch { }.collect { s -> _state.update { it.copy(settings = s) } } }
    }
  }

  fun setAuthMethod(method: AdminAuthMethod) = _state.update { it.copy(authMethod = method, errorMessage = null, statusMessage = null) }
  fun updateEmail(v: String) = _state.update { it.copy(emailInput = v, errorMessage = null) }
  fun updatePassword(v: String) = _state.update { it.copy(passwordInput = v, errorMessage = null) }
  fun updateMobile(v: String) = _state.update { it.copy(mobileInput = v.filter { c -> c.isDigit() }.take(10), errorMessage = null) }
  fun updateOtp(v: String) = _state.update { it.copy(otpInput = v.filter { c -> c.isDigit() }.take(6), errorMessage = null) }

  fun signInWithEmailPassword() {
    val s = _state.value
    if (!ValidationEngine.isValidEmail(s.emailInput)) {
      _state.update { it.copy(errorMessage = "Enter a valid staff email address.") }
      return
    }
    if (s.passwordInput.length < 6) {
      _state.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
      return
    }
    _state.update { it.copy(isLoading = true, errorMessage = null) }
    viewModelScope.launch {
      authManager.signInAdminEmailPassword(s.emailInput, s.passwordInput)
        .onSuccess { user -> verifyAdminRole(user.uid) }
        .onFailure { err -> _state.update { it.copy(isLoading = false, errorMessage = err.message) } }
    }
  }

  fun sendPasswordReset() {
    val email = _state.value.emailInput
    if (!ValidationEngine.isValidEmail(email)) {
      _state.update { it.copy(errorMessage = "Enter your email address first to receive a reset link.") }
      return
    }
    viewModelScope.launch {
      authManager.sendAdminPasswordReset(email)
        .onSuccess { _state.update { it.copy(statusMessage = "Password reset link sent to $email") } }
        .onFailure { err -> _state.update { it.copy(errorMessage = err.message) } }
    }
  }

  fun sendAdminOtp(activity: Activity, isResend: Boolean = false) {
    val phoneE164 = ValidationEngine.normalizeIndianMobile(_state.value.mobileInput)
    if (!ValidationEngine.isValidIndianMobile(phoneE164)) {
      _state.update { it.copy(errorMessage = "Enter a valid 10-digit Indian mobile number (+91).") }
      return
    }
    _state.update { it.copy(isLoading = true, errorMessage = null) }
    authManager.sendPhoneOtp(activity, phoneE164, if (isResend) resendToken else null) { event ->
      when (event) {
        is PhoneOtpCallbackEvent.CodeSent -> {
          resendToken = event.resendToken
          _state.update {
            it.copy(verificationId = event.verificationId, isLoading = false, statusMessage = "OTP sent to $phoneE164")
          }
          cooldownJob?.cancel()
          cooldownJob = viewModelScope.launch {
            for (sec in 60 downTo 1) {
              _state.update { it.copy(resendCooldownSec = sec) }
              delay(1000)
            }
            _state.update { it.copy(resendCooldownSec = 0) }
          }
        }
        is PhoneOtpCallbackEvent.AutoVerified -> verifyAdminRole(event.user.uid)
        is PhoneOtpCallbackEvent.Failed -> _state.update { it.copy(isLoading = false, errorMessage = event.message) }
      }
    }
  }

  fun verifyAdminOtp() {
    val s = _state.value
    val vid = s.verificationId ?: return _state.update { it.copy(errorMessage = "Request an OTP first.") }
    if (!ValidationEngine.isValidOtp(s.otpInput)) {
      _state.update { it.copy(errorMessage = "Enter the 6-digit OTP code.") }
      return
    }
    _state.update { it.copy(isLoading = true, errorMessage = null) }
    viewModelScope.launch {
      authManager.verifyPhoneOtp(vid, s.otpInput)
        .onSuccess { user -> verifyAdminRole(user.uid) }
        .onFailure { err -> _state.update { it.copy(isLoading = false, errorMessage = err.message) } }
    }
  }

  private fun actorRole(): String = _state.value.authorizedStaff?.role ?: "STAFF"
  private fun actorName(): String = _state.value.authorizedStaff?.fullName ?: "Staff"

  fun updateOrderStatus(order: CafeOrder, next: OrderStatus) {
    viewModelScope.launch {
      repo.updateOrderStatus(order, next, actorRole())
        .onSuccess { _state.update { it.copy(statusMessage = "${order.orderNumber} → ${next.label}") } }
        .onFailure { err -> _state.update { it.copy(errorMessage = err.message) } }
    }
  }

  fun recordCounterPayment(order: CafeOrder, method: CounterPaymentMethod, refNote: String) {
    viewModelScope.launch {
      repo.recordCounterPayment(order, method, refNote, actorName(), actorRole())
        .onSuccess { _state.update { it.copy(statusMessage = "Recorded ${method.label} payment for ${order.orderNumber}") } }
        .onFailure { err -> _state.update { it.copy(errorMessage = err.message) } }
    }
  }

  fun saveCategory(cat: MenuCategory) = runAction("Category saved") { repo.saveCategory(cat, actorRole()) }
  fun saveMenuItem(item: MenuItem) = runAction("Menu item saved") { repo.saveMenuItem(item, actorRole()) }
  fun deleteMenuItem(item: MenuItem) = runAction("Menu item deleted") { repo.deleteMenuItem(item.id, item.name, actorRole()) }
  fun saveAddon(addon: Addon) = runAction("Add-on saved") { repo.saveAddon(addon, actorRole()) }
  fun saveCoupon(coupon: Coupon) = runAction("Coupon saved") { repo.saveCoupon(coupon, actorRole()) }
  fun saveTable(table: CafeTable) = runAction("Table saved") { repo.saveTable(table, actorRole()) }
  fun saveStaff(member: StaffMember) = runAction("Staff permissions updated") { repo.saveStaffMember(member, actorRole()) }
  fun saveSettings(settings: CafeSettings) = runAction("Cafe settings updated") { repo.saveCafeSettings(settings, actorRole()) }
  fun seedCatalog() = runAction("Rajveer Cafe starter menu seeded to Firestore") { repo.seedInitialCatalog(actorRole()) }

  fun rotateTableQr(table: CafeTable) {
    viewModelScope.launch {
      _state.update { it.copy(isLoading = true) }
      repo.rotateTableQrToken(table, _state.value.settings.qrExpiryMinutes, actorRole())
        .onSuccess { pair ->
          _state.update {
            it.copy(
              isLoading = false,
              activeQrPreview = pair,
              statusMessage = "Generated QR v${pair.first.tokenVersion} (previous token revoked)"
            )
          }
        }
        .onFailure { err -> _state.update { it.copy(isLoading = false, errorMessage = err.message) } }
    }
  }

  fun dismissQrPreview() = _state.update { it.copy(activeQrPreview = null) }
  fun markNotificationRead(id: String) = viewModelScope.launch { repo.markNotificationRead(id) }
  fun clearMessages() = _state.update { it.copy(errorMessage = null, statusMessage = null) }

  fun signOut() {
    viewModelScope.launch {
      dataJob?.cancel()
      authManager.signOut()
      _state.update { AdminUiState() }
    }
  }

  private fun runAction(okMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      block()
        .onSuccess { _state.update { it.copy(statusMessage = okMessage) } }
        .onFailure { err -> _state.update { it.copy(errorMessage = err.message) } }
    }
  }
}
