package com.rajveercafe.core.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.PhoneAuthProvider
import com.rajveercafe.core.data.AuthManager
import com.rajveercafe.core.data.CafeRepository
import com.rajveercafe.core.data.PhoneOtpCallbackEvent
import com.rajveercafe.core.engine.PricingEngine
import com.rajveercafe.core.engine.QrTokenEngine
import com.rajveercafe.core.engine.ValidationEngine
import com.rajveercafe.core.model.Addon
import com.rajveercafe.core.model.CafeOrder
import com.rajveercafe.core.model.CafeSettings
import com.rajveercafe.core.model.CafeTable
import com.rajveercafe.core.model.CartLineItem
import com.rajveercafe.core.model.CounterPaymentMethod
import com.rajveercafe.core.model.Coupon
import com.rajveercafe.core.model.CustomerProfile
import com.rajveercafe.core.model.MenuCategory
import com.rajveercafe.core.model.MenuItem
import com.rajveercafe.core.model.NotificationRecord
import com.rajveercafe.core.model.OrderPricingBreakdown
import com.rajveercafe.core.model.OrderType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CustomerAuthStep {
  SPLASH,
  REGISTER_OR_LOGIN,
  OTP_VERIFY,
  AUTHENTICATED
}

data class CustomerUiState(
  val authStep: CustomerAuthStep = CustomerAuthStep.SPLASH,
  val isExistingLoginMode: Boolean = false,
  val fullNameInput: String = "",
  val mobileInput: String = "",
  val emailInput: String = "",
  val otpInput: String = "",
  val verificationId: String? = null,
  val resendCooldownSec: Int = 0,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val statusMessage: String? = null,
  val customer: CustomerProfile? = null,
  val categories: List<MenuCategory> = emptyList(),
  val menuItems: List<MenuItem> = emptyList(),
  val addons: List<Addon> = emptyList(),
  val coupons: List<Coupon> = emptyList(),
  val tables: List<CafeTable> = emptyList(),
  val settings: CafeSettings = CafeSettings(),
  val orders: List<CafeOrder> = emptyList(),
  val notifications: List<NotificationRecord> = emptyList(),
  val selectedCategoryId: String? = null,
  val searchQuery: String = "",
  val cart: List<CartLineItem> = emptyList(),
  val appliedCoupon: Coupon? = null,
  val orderType: OrderType = OrderType.TAKEAWAY,
  val verifiedTable: CafeTable? = null,
  val verifiedTableTokenId: String? = null,
  val preferredCounterMethod: CounterPaymentMethod = CounterPaymentMethod.UPI,
  val orderNotes: String = "",
  val lastPlacedOrder: CafeOrder? = null,
  val offlineDraftNotice: String? = null
) {
  val pricing: OrderPricingBreakdown
    get() = PricingEngine.calculate(cart, appliedCoupon, settings)

  val filteredMenuItems: List<MenuItem>
    get() = menuItems.filter { item ->
      val catMatch = selectedCategoryId == null || item.categoryId == selectedCategoryId
      val q = searchQuery.trim()
      val searchMatch = q.isEmpty() ||
        item.name.contains(q, ignoreCase = true) ||
        item.description.contains(q, ignoreCase = true)
      catMatch && searchMatch
    }.sortedWith(compareByDescending<MenuItem> { it.featured }.thenBy { it.name })
}

class CustomerViewModel(
  private val repo: CafeRepository,
  private val authManager: AuthManager = AuthManager()
) : ViewModel() {

  private val _state = MutableStateFlow(CustomerUiState())
  val state: StateFlow<CustomerUiState> = _state.asStateFlow()

  private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
  private var cooldownJob: Job? = null
  private var userListenersJob: Job? = null

  init {
    observeCatalog()
    viewModelScope.launch {
      delay(900)
      authManager.observeAuthUser().collect { user ->
        if (user == null) {
          userListenersJob?.cancel()
          _state.update {
            if (it.authStep == CustomerAuthStep.OTP_VERIFY) it
            else it.copy(authStep = CustomerAuthStep.REGISTER_OR_LOGIN, customer = null)
          }
        } else {
          loadCustomerProfile(user.uid, user.phoneNumber.orEmpty())
          observeUserData(user.uid)
        }
      }
    }
  }

  private fun observeCatalog() {
    viewModelScope.launch {
      repo.observeCategories(includeHidden = false)
        .catch { _state.update { s -> s.copy(offlineDraftNotice = "Unable to refresh categories right now.") } }
        .collect { list -> _state.update { it.copy(categories = list.sortedBy { c -> c.sortOrder }) } }
    }
    viewModelScope.launch {
      repo.observeMenuItems()
        .catch { _state.update { s -> s.copy(offlineDraftNotice = "Showing last synced menu. Check connection.") } }
        .collect { list -> _state.update { it.copy(menuItems = list, offlineDraftNotice = null) } }
    }
    viewModelScope.launch {
      repo.observeAddons()
        .catch { /* non-fatal */ }
        .collect { list -> _state.update { it.copy(addons = list.filter { a -> a.available }) } }
    }
    viewModelScope.launch {
      repo.observeCafeSettings()
        .catch { /* keep defaults */ }
        .collect { s -> _state.update { it.copy(settings = s) } }
    }
  }

  private fun observeUserData(uid: String) {
    userListenersJob?.cancel()
    userListenersJob = viewModelScope.launch {
      launch {
        repo.observeCustomerOrders(uid)
          .catch { /* handle cleanly */ }
          .collect { orders ->
            _state.update { it.copy(orders = orders.sortedByDescending { o -> o.createdAt?.seconds ?: 0L }) }
          }
      }
      launch {
        repo.observeCoupons(activeOnly = true)
          .catch { /* ignore */ }
          .collect { list -> _state.update { it.copy(coupons = list) } }
      }
      launch {
        repo.observeTables()
          .catch { /* ignore */ }
          .collect { list -> _state.update { it.copy(tables = list.filter { t -> t.active }) } }
      }
      launch {
        repo.observeCustomerNotifications(uid)
          .catch { /* ignore */ }
          .collect { list ->
            _state.update { it.copy(notifications = list.sortedByDescending { n -> n.createdAt?.seconds ?: 0L }) }
          }
      }
    }
  }

  private fun loadCustomerProfile(uid: String, phoneFromAuth: String) {
    viewModelScope.launch {
      val existing = repo.getCustomerProfile(uid).getOrNull()
      if (existing != null) {
        _state.update {
          it.copy(
            authStep = CustomerAuthStep.AUTHENTICATED,
            customer = existing,
            fullNameInput = existing.fullName,
            mobileInput = existing.phoneE164.removePrefix("+91"),
            emailInput = existing.email,
            isLoading = false,
            errorMessage = null
          )
        }
      } else {
        // Save customer profile right after Phone OTP verification (no email verification needed!)
        val s = _state.value
        val newProfile = CustomerProfile(
          uid = uid,
          fullName = s.fullNameInput.trim().ifBlank { "Rajveer Guest" },
          phoneE164 = phoneFromAuth.ifBlank { ValidationEngine.normalizeIndianMobile(s.mobileInput) },
          email = s.emailInput.trim().lowercase().ifBlank { "guest@rajveercafe.in" },
          phoneVerified = true
        )
        if (phoneFromAuth.isNotBlank() && ValidationEngine.isValidIndianMobile(newProfile.phoneE164)) {
          repo.saveCustomerProfile(newProfile, isCreate = true)
        }
        _state.update {
          it.copy(
            authStep = CustomerAuthStep.AUTHENTICATED,
            customer = newProfile,
            isLoading = false,
            errorMessage = null
          )
        }
      }
    }
  }

  fun setLoginMode(existingUser: Boolean) {
    _state.update { it.copy(isExistingLoginMode = existingUser, errorMessage = null) }
  }

  fun updateFullName(v: String) = _state.update { it.copy(fullNameInput = v, errorMessage = null) }
  fun updateMobile(v: String) = _state.update { it.copy(mobileInput = v.filter { ch -> ch.isDigit() }.take(10), errorMessage = null) }
  fun updateEmail(v: String) = _state.update { it.copy(emailInput = v, errorMessage = null) }
  fun updateOtp(v: String) = _state.update { it.copy(otpInput = v.filter { ch -> ch.isDigit() }.take(6), errorMessage = null) }

  fun requestPhoneOtp(activity: Activity, isResend: Boolean = false) {
    val s = _state.value
    if (isResend && s.resendCooldownSec > 0) return

    val phoneE164 = ValidationEngine.normalizeIndianMobile(s.mobileInput)
    val validationError = if (s.isExistingLoginMode) {
      if (!ValidationEngine.isValidIndianMobile(phoneE164)) "Enter a valid 10-digit Indian mobile number (+91)." else null
    } else {
      ValidationEngine.validateCustomerRegistration(s.fullNameInput, s.mobileInput, s.emailInput)
    }
    if (validationError != null) {
      _state.update { it.copy(errorMessage = validationError) }
      return
    }

    _state.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
    authManager.sendPhoneOtp(
      activity = activity,
      phoneE164 = phoneE164,
      resendToken = if (isResend) resendToken else null
    ) { event ->
      when (event) {
        is PhoneOtpCallbackEvent.CodeSent -> {
          resendToken = event.resendToken
          _state.update {
            it.copy(
              authStep = CustomerAuthStep.OTP_VERIFY,
              verificationId = event.verificationId,
              isLoading = false,
              statusMessage = "SMS OTP sent to $phoneE164"
            )
          }
          startCooldown()
        }
        is PhoneOtpCallbackEvent.AutoVerified -> {
          val phone = event.user.phoneNumber ?: phoneE164
          loadCustomerProfile(event.user.uid, phone)
        }
        is PhoneOtpCallbackEvent.Failed -> {
          _state.update { it.copy(isLoading = false, errorMessage = event.message) }
        }
      }
    }
  }

  fun verifyOtp() {
    val s = _state.value
    val vid = s.verificationId
    if (vid.isNullOrBlank()) {
      _state.update { it.copy(errorMessage = "Request an OTP first.") }
      return
    }
    if (!ValidationEngine.isValidOtp(s.otpInput)) {
      _state.update { it.copy(errorMessage = "Enter the 6-digit SMS OTP code.") }
      return
    }
    _state.update { it.copy(isLoading = true, errorMessage = null) }
    viewModelScope.launch {
      authManager.verifyPhoneOtp(vid, s.otpInput)
        .onSuccess { user ->
          val profile = CustomerProfile(
            uid = user.uid,
            fullName = s.fullNameInput.trim().ifBlank { "Rajveer Guest" },
            phoneE164 = user.phoneNumber ?: ValidationEngine.normalizeIndianMobile(s.mobileInput),
            email = s.emailInput.trim().lowercase().ifBlank { "guest@rajveercafe.in" },
            phoneVerified = true
          )
          val exists = repo.getCustomerProfile(user.uid).getOrNull() != null
          if (!exists && !s.isExistingLoginMode) {
            repo.saveCustomerProfile(profile, isCreate = true)
          }
          _state.update { it.copy(isLoading = false, statusMessage = "Mobile number verified!") }
        }
        .onFailure { err ->
          _state.update { it.copy(isLoading = false, errorMessage = err.message) }
        }
    }
  }

  fun changeMobileNumber() {
    cooldownJob?.cancel()
    _state.update {
      it.copy(
        authStep = CustomerAuthStep.REGISTER_OR_LOGIN,
        otpInput = "",
        verificationId = null,
        resendCooldownSec = 0,
        errorMessage = null,
        statusMessage = null
      )
    }
  }

  private fun startCooldown() {
    cooldownJob?.cancel()
    cooldownJob = viewModelScope.launch {
      for (sec in 60 downTo 1) {
        _state.update { it.copy(resendCooldownSec = sec) }
        delay(1000)
      }
      _state.update { it.copy(resendCooldownSec = 0) }
    }
  }

  fun updateProfile(fullName: String, email: String) {
    val current = _state.value.customer ?: return
    if (!ValidationEngine.isValidFullName(fullName) || !ValidationEngine.isValidEmail(email)) {
      _state.update { it.copy(errorMessage = "Enter valid name and email address.") }
      return
    }
    viewModelScope.launch {
      val updated = current.copy(fullName = fullName.trim(), email = email.trim().lowercase())
      repo.saveCustomerProfile(updated, isCreate = false)
        .onSuccess {
          _state.update { it.copy(customer = updated, statusMessage = "Profile updated.") }
        }
        .onFailure { err -> _state.update { it.copy(errorMessage = err.message) } }
    }
  }

  // --- MENU & CART ---
  fun selectCategory(id: String?) = _state.update { it.copy(selectedCategoryId = id) }
  fun updateSearch(q: String) = _state.update { it.copy(searchQuery = q) }

  fun addToCart(
    item: MenuItem,
    size: String,
    addons: List<Addon>,
    quantity: Int,
    note: String
  ) {
    if (!item.available) {
      _state.update { it.copy(errorMessage = "${item.name} is currently sold out.") }
      return
    }
    val key = "${item.id}|$size|${addons.map { it.id }.sorted().joinToString(",")}|${note.trim()}"
    _state.update { s ->
      val existing = s.cart.firstOrNull { it.cartKey == key }
      val nextCart = if (existing != null) {
        s.cart.map { if (it.cartKey == key) it.copy(quantity = (it.quantity + quantity).coerceAtMost(50)) else it }
      } else {
        s.cart + CartLineItem(key, item, quantity.coerceIn(1, 50), size, addons, note.trim())
      }
      s.copy(cart = nextCart, statusMessage = "Added ${item.name} to cart")
    }
  }

  fun updateCartQty(cartKey: String, delta: Int) {
    _state.update { s ->
      val next = s.cart.mapNotNull { line ->
        if (line.cartKey != cartKey) line
        else {
          val q = line.quantity + delta
          if (q <= 0) null else line.copy(quantity = q.coerceAtMost(50))
        }
      }
      s.copy(cart = next)
    }
  }

  fun applyCouponCode(rawCode: String) {
    val code = rawCode.trim().uppercase()
    if (code.isBlank()) {
      _state.update { it.copy(appliedCoupon = null, statusMessage = "Coupon cleared") }
      return
    }
    val coupon = _state.value.coupons.firstOrNull { it.code.equals(code, ignoreCase = true) }
    if (coupon == null) {
      _state.update { it.copy(errorMessage = "Coupon '$code' not found or inactive.") }
      return
    }
    _state.update { it.copy(appliedCoupon = coupon, statusMessage = "Coupon $code checked!") }
  }

  fun setOrderType(type: OrderType) = _state.update { it.copy(orderType = type, errorMessage = null) }
  fun setPreferredMethod(method: CounterPaymentMethod) = _state.update { it.copy(preferredCounterMethod = method) }
  fun updateOrderNotes(notes: String) = _state.update { it.copy(orderNotes = notes.take(300)) }

  fun verifyScannedQrPayload(rawPayload: String) {
    val parsed = QrTokenEngine.parseQrPayload(rawPayload)
    if (parsed == null) {
      _state.update { it.copy(errorMessage = "Invalid Rajveer Cafe QR code format.") }
      return
    }
    viewModelScope.launch {
      _state.update { it.copy(isLoading = true, errorMessage = null) }
      repo.verifyTableToken(parsed.tokenId, parsed.tableId, parsed.signaturePrefix)
        .onSuccess { token ->
          val table = _state.value.tables.firstOrNull { it.id == token.tableId }
            ?: CafeTable(id = token.tableId, tableCode = token.tableCode, label = "Table ${token.tableCode}")
          _state.update {
            it.copy(
              isLoading = false,
              orderType = OrderType.DINE_IN,
              verifiedTable = table,
              verifiedTableTokenId = token.id,
              statusMessage = "Table ${token.tableCode} verified via QR!"
            )
          }
        }
        .onFailure { err ->
          _state.update { it.copy(isLoading = false, errorMessage = err.message) }
        }
    }
  }

  fun verifyManualTableCode(rawCode: String) {
    if (!ValidationEngine.isValidTableCode(rawCode)) {
      _state.update { it.copy(errorMessage = "Enter a valid table code (e.g., T01).") }
      return
    }
    viewModelScope.launch {
      _state.update { it.copy(isLoading = true, errorMessage = null) }
      repo.findTableByCode(rawCode)
        .onSuccess { (table, token) ->
          val (valid, msg) = QrTokenEngine.isTokenValid(token, table.id)
          if (!valid || token == null) {
            _state.update {
              it.copy(
                isLoading = false,
                errorMessage = if (token == null) "Ask counter staff to generate an active QR token for ${table.tableCode}." else msg
              )
            }
          } else {
            _state.update {
              it.copy(
                isLoading = false,
                orderType = OrderType.DINE_IN,
                verifiedTable = table,
                verifiedTableTokenId = token.id,
                statusMessage = "Table ${table.tableCode} verified!"
              )
            }
          }
        }
        .onFailure { err -> _state.update { it.copy(isLoading = false, errorMessage = err.message) } }
    }
  }

  fun placeOrder(onSuccess: (CafeOrder) -> Unit) {
    val s = _state.value
    val customer = s.customer
    if (customer == null || !customer.phoneVerified) {
      _state.update { it.copy(errorMessage = "Verify your mobile number via SMS OTP before ordering.") }
      return
    }
    if (!s.settings.openForOrders) {
      _state.update { it.copy(errorMessage = "Rajveer Cafe is currently closed for new orders.") }
      return
    }
    if (s.cart.isEmpty()) {
      _state.update { it.copy(errorMessage = "Your cart is empty.") }
      return
    }
    if (s.orderType == OrderType.DINE_IN && (s.verifiedTable == null || s.verifiedTableTokenId.isNullOrBlank())) {
      _state.update { it.copy(errorMessage = "Scan your table QR code or enter a verified table code for Dine-in.") }
      return
    }
    _state.update { it.copy(isLoading = true, errorMessage = null) }
    viewModelScope.launch {
      repo.placeOrder(
        customer = customer,
        cart = s.cart,
        pricing = s.pricing,
        orderType = s.orderType,
        table = s.verifiedTable,
        tableTokenId = s.verifiedTableTokenId,
        preferredMethod = s.preferredCounterMethod,
        notes = s.orderNotes
      ).onSuccess { order ->
        _state.update {
          it.copy(
            isLoading = false,
            cart = emptyList(),
            appliedCoupon = null,
            orderNotes = "",
            lastPlacedOrder = order,
            offlineDraftNotice = null,
            statusMessage = "Order ${order.orderNumber} placed! Pay at the counter."
          )
        }
        onSuccess(order)
      }.onFailure { err ->
        _state.update {
          it.copy(
            isLoading = false,
            offlineDraftNotice = "Order kept safely as draft until connection succeeds.",
            errorMessage = err.message
          )
        }
      }
    }
  }

  fun cancelOrder(orderId: String) {
    viewModelScope.launch {
      repo.cancelCustomerOrder(orderId)
        .onSuccess { _state.update { it.copy(statusMessage = "Order cancelled.") } }
        .onFailure { err -> _state.update { it.copy(errorMessage = err.message) } }
    }
  }

  fun clearMessages() = _state.update { it.copy(errorMessage = null, statusMessage = null) }

  fun signOut() {
    viewModelScope.launch {
      userListenersJob?.cancel()
      authManager.signOut()
      _state.update {
        CustomerUiState(
          authStep = CustomerAuthStep.REGISTER_OR_LOGIN,
          categories = it.categories,
          menuItems = it.menuItems,
          addons = it.addons,
          settings = it.settings
        )
      }
    }
  }
}
