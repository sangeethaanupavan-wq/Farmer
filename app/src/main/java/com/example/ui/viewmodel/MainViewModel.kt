package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.FarmDirectRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AppUiMessage(
    val text: String,
    val isError: Boolean = false,
    val id: Long = System.currentTimeMillis()
)

class MainViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val db = FarmDirectDatabase.getInstance(application)
    private val prefs = SessionPreferences(application)
    val repo = FarmDirectRepository(db, prefs)

    private val _message = MutableStateFlow<AppUiMessage?>(null)
    val message: StateFlow<AppUiMessage?> = _message.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _customerCoords = MutableStateFlow<Pair<Double, Double>?>(null)
    val customerCoords: StateFlow<Pair<Double, Double>?> = _customerCoords.asStateFlow()

    val activeUserId: StateFlow<Long?> = repo.activeUserIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allProfiles: StateFlow<List<ProfileEntity>> = repo.allProfilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentProfile: StateFlow<ProfileEntity?> = combine(activeUserId, allProfiles) { id, list ->
        if (id == null) null else list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val farmerLanguage: StateFlow<String> = combine(repo.farmerLanguageFlow, currentProfile) { prefLang, profile ->
        if (profile?.role == UserRole.FARMER) profile.preferredLanguage else prefLang
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "en")

    val lastMarketSyncMillis: StateFlow<Long> = repo.lastMarketSyncFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val allCategories: StateFlow<List<ProductCategoryEntity>> = repo.allCategoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFarmers: StateFlow<List<FarmerWithDetails>> = repo.farmersWithDetailsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCustomers: StateFlow<List<CustomerEntity>> = repo.allCustomersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProducts: StateFlow<List<ProductWithDetails>> = repo.productsWithDetailsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<OrderWithDetails>> = repo.ordersWithDetailsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMarketPrices: StateFlow<List<MarketPriceEntity>> = repo.allMarketPricesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMarketLogs: StateFlow<List<MarketUpdateLogEntity>> = repo.recentMarketLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReviews: StateFlow<List<ReviewEntity>> = repo.allReviewsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<NotificationEntity>> = repo.allNotificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentFarmer: StateFlow<FarmerWithDetails?> = combine(currentProfile, allFarmers) { profile, farmers ->
        if (profile?.role == UserRole.FARMER) farmers.firstOrNull { it.farmer.profileId == profile.id }
        else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentCustomer: StateFlow<CustomerEntity?> = combine(currentProfile, allCustomers) { profile, customers ->
        if (profile?.role == UserRole.CUSTOMER) customers.firstOrNull { it.profileId == profile.id }
        else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentUserNotifications: StateFlow<List<NotificationEntity>> = combine(currentProfile, allNotifications) { profile, list ->
        if (profile == null) emptyList() else list.filter { it.userId == profile.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentCustomerCart: StateFlow<List<CartItemWithProduct>> = currentCustomer
        .flatMapLatest { cust ->
            if (cust == null) flowOf(emptyList())
            else repo.observeCartForCustomer(cust.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCount: StateFlow<Int> = currentUserNotifications.map { list ->
        list.count { !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun showMessage(text: String, isError: Boolean = false) {
        _message.value = AppUiMessage(text = text, isError = isError)
    }

    fun clearMessage() {
        _message.value = null
    }

    // --- Auth ---
    fun login(email: String, password: String, onSuccess: (ProfileEntity) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repo.login(email, password)
                .onSuccess {
                    showMessage("Welcome back, ${it.fullName}!")
                    onSuccess(it)
                }
                .onFailure { showMessage(it.message ?: "Login failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.logout()
            showMessage("Logged out successfully.")
            onDone()
        }
    }

    fun registerFarmer(
        fullName: String,
        mobile: String,
        email: String,
        password: String,
        farmName: String,
        farmAddress: String,
        village: String,
        district: String,
        state: String,
        latitude: Double?,
        longitude: Double?,
        landmark: String,
        preferredLanguage: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repo.registerFarmer(
                fullName, mobile, email, password, farmName,
                farmAddress, village, district, state,
                latitude, longitude, landmark, preferredLanguage
            ).onSuccess {
                showMessage("Farmer account created successfully!")
                onSuccess()
            }.onFailure {
                showMessage(it.message ?: "Registration failed.", isError = true)
            }
            _isBusy.value = false
        }
    }

    fun registerCustomer(
        fullName: String,
        mobile: String,
        email: String,
        password: String,
        address: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repo.registerCustomer(fullName, mobile, email, password, address)
                .onSuccess {
                    showMessage("Customer account created! Welcome to FarmDirect.")
                    onSuccess()
                }
                .onFailure { showMessage(it.message ?: "Registration failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun setupAdmin(
        fullName: String,
        mobile: String,
        email: String,
        password: String,
        setupCode: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repo.setupAuthorizedAdmin(fullName, mobile, email, password, setupCode)
                .onSuccess {
                    showMessage("Authorized admin account created.")
                    onSuccess()
                }
                .onFailure { showMessage(it.message ?: "Admin setup failed.", isError = true) }
            _isBusy.value = false
        }
    }

    fun setFarmerLanguage(lang: String) {
        val profile = currentProfile.value ?: return
        val farmer = currentFarmer.value?.farmer
        viewModelScope.launch {
            repo.setFarmerLanguage(profile.id, farmer?.id, lang)
        }
    }

    fun updateProfile(
        fullName: String,
        mobile: String,
        addressOrFarmAddress: String,
        farmName: String? = null,
        village: String? = null,
        district: String? = null,
        state: String? = null
    ) {
        val profile = currentProfile.value ?: return
        viewModelScope.launch {
            repo.updateProfileDetails(profile.id, fullName, mobile, addressOrFarmAddress, farmName, village, district, state)
                .onSuccess { showMessage("Profile updated.") }
                .onFailure { showMessage(it.message ?: "Update failed.", isError = true) }
        }
    }

    // --- Location Helper ---
    @Suppress("MissingPermission")
    fun captureCurrentLocation(
        context: Context,
        onCaptured: (Double, Double) -> Unit,
        onFailure: (String) -> Unit
    ) {
        runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc: Location? ->
                    if (loc != null) {
                        _customerCoords.value = loc.latitude to loc.longitude
                        onCaptured(loc.latitude, loc.longitude)
                    } else {
                        client.lastLocation.addOnSuccessListener { last: Location? ->
                            if (last != null) {
                                _customerCoords.value = last.latitude to last.longitude
                                onCaptured(last.latitude, last.longitude)
                            } else {
                                onFailure("GPS fix unavailable right now. Please enter coordinates manually.")
                            }
                        }.addOnFailureListener {
                            onFailure("Could not read GPS location. Enter coordinates manually.")
                        }
                    }
                }
                .addOnFailureListener {
                    onFailure("GPS error: ${it.localizedMessage ?: "try again"}")
                }
        }.onFailure {
            onFailure("Location service unavailable.")
        }
    }

    fun saveFarmLocation(lat: Double, lng: Double, landmark: String) {
        val farmer = currentFarmer.value?.farmer ?: return
        viewModelScope.launch {
            repo.saveFarmLocation(farmer.id, lat, lng, landmark)
                .onSuccess { showMessage("Farm GPS location saved!") }
                .onFailure { showMessage(it.message ?: "Invalid coordinates.", isError = true) }
        }
    }

    // --- Farmer Product Management ---
    fun saveProduct(product: ProductEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.saveProduct(product)
                .onSuccess {
                    showMessage(if (product.id == 0L) "Product added!" else "Product updated!")
                    onDone()
                }
                .onFailure { showMessage(it.message ?: "Could not save product.", isError = true) }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repo.deleteProduct(product)
                .onSuccess { showMessage("Product deleted.") }
                .onFailure {
                    showMessage(
                        "Cannot delete a product that is linked to an existing booking.",
                        isError = true
                    )
                }
        }
    }

    fun updateStock(productId: Long, newStock: Double, isAvailable: Boolean) {
        viewModelScope.launch {
            repo.updateStockAndAvailability(productId, newStock, isAvailable)
                .onSuccess { showMessage("Stock updated successfully.") }
                .onFailure { showMessage(it.message ?: "Could not update stock.", isError = true) }
        }
    }

    // --- Cart & Advance Booking ---
    fun addToCart(productId: Long, qty: Double) {
        val cust = currentCustomer.value ?: return
        viewModelScope.launch {
            repo.addToCart(cust.id, productId, qty)
                .onSuccess { showMessage("Added to cart!") }
                .onFailure { showMessage(it.message ?: "Could not add item.", isError = true) }
        }
    }

    fun updateCartQty(cartItemId: Long, productId: Long, newQty: Double) {
        viewModelScope.launch {
            repo.updateCartQty(cartItemId, productId, newQty)
                .onFailure { showMessage(it.message ?: "Quantity limit reached.", isError = true) }
        }
    }

    fun removeFromCart(cartItemId: Long) {
        viewModelScope.launch {
            repo.removeFromCart(cartItemId)
            showMessage("Removed from cart.")
        }
    }

    fun confirmAdvanceBookings(pickupDate: String, arrivalTime: String, notes: String, onSuccess: (List<String>) -> Unit) {
        val cust = currentCustomer.value ?: return
        val items = currentCustomerCart.value
        viewModelScope.launch {
            _isBusy.value = true
            repo.placeBookingsFromItems(cust.id, items, pickupDate, arrivalTime, notes)
                .onSuccess { codes ->
                    val summary = if (codes.size == 1) "Booking ${codes.first()} sent!"
                    else "${codes.size} separate farm bookings created: ${codes.joinToString(", ")}"
                    showMessage(summary)
                    onSuccess(codes)
                }
                .onFailure { showMessage(it.message ?: "Booking failed.", isError = true) }
            _isBusy.value = false
        }
    }

    // --- Order Workflow ---
    fun acceptBooking(orderId: Long) {
        viewModelScope.launch {
            repo.acceptBooking(orderId)
                .onSuccess { showMessage("Booking accepted & stock reserved!") }
                .onFailure { showMessage(it.message ?: "Could not accept booking.", isError = true) }
        }
    }

    fun rejectBooking(orderId: Long, reason: String) {
        viewModelScope.launch {
            repo.rejectBooking(orderId, reason)
                .onSuccess { showMessage("Booking rejected.") }
                .onFailure { showMessage(it.message ?: "Enter a rejection reason.", isError = true) }
        }
    }

    fun advanceOrderStatus(orderId: Long, newStatus: String) {
        viewModelScope.launch {
            repo.updateOrderStatus(orderId, newStatus)
                .onSuccess { showMessage("Status updated: ${OrderStatus.labelEn(newStatus)}") }
                .onFailure { showMessage(it.message ?: "Status update failed.", isError = true) }
        }
    }

    // --- Notifications ---
    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val profile = currentProfile.value ?: return
        viewModelScope.launch { repo.markAllNotificationsRead(profile.id) }
    }

    // --- Reviews / Complaints ---
    fun submitReview(orderId: Long?, farmerId: Long, rating: Int, comment: String, isComplaint: Boolean) {
        val cust = currentCustomer.value ?: return
        viewModelScope.launch {
            repo.submitReview(orderId, cust.id, farmerId, rating, comment, isComplaint)
                .onSuccess { showMessage(if (isComplaint) "Feedback sent to Admin." else "Review submitted!") }
                .onFailure { showMessage(it.message ?: "Submission failed.", isError = true) }
        }
    }

    fun resolveComplaint(reviewId: Long, response: String) {
        viewModelScope.launch {
            repo.resolveComplaint(reviewId, response)
            showMessage("Complaint marked resolved.")
        }
    }

    // --- Market Sync ---
    fun syncAgmarknet(state: String = "Karnataka") {
        viewModelScope.launch {
            _isBusy.value = true
            repo.syncAgmarknetPrices(state)
                .onSuccess { showMessage(it) }
                .onFailure { showMessage(it.message ?: "AGMARKNET sync unavailable.", isError = true) }
            _isBusy.value = false
        }
    }

    fun addManualMarketPrice(
        commodity: String,
        marketName: String,
        district: String,
        state: String,
        minPrice: Double,
        maxPrice: Double,
        modalPrice: Double
    ) {
        viewModelScope.launch {
            repo.addManualMarketPrice(commodity, marketName, district, state, minPrice, maxPrice, modalPrice)
                .onSuccess { showMessage("Market reference price saved (farmer prices untouched).") }
                .onFailure { showMessage(it.message ?: "Invalid price entry.", isError = true) }
        }
    }

    // --- Admin Actions ---
    fun verifyFarmer(farmerId: Long, status: String, note: String = "") {
        viewModelScope.launch {
            repo.verifyFarmer(farmerId, status, note)
            showMessage("Farmer marked $status.")
        }
    }

    fun toggleUserSuspended(profileId: Long, suspended: Boolean) {
        viewModelScope.launch {
            repo.toggleUserSuspended(profileId, suspended)
            showMessage(if (suspended) "Account suspended." else "Account reactivated.")
        }
    }

    fun addCategory(nameEn: String, nameKn: String) {
        viewModelScope.launch {
            repo.addCategory(nameEn, nameKn)
                .onSuccess { showMessage("Category added.") }
                .onFailure { showMessage(it.message ?: "Could not add category.", isError = true) }
        }
    }

    fun deleteCategory(category: ProductCategoryEntity) {
        viewModelScope.launch {
            repo.deleteCategory(category)
                .onSuccess { showMessage("Category deleted.") }
                .onFailure { showMessage("Cannot delete category containing products.", isError = true) }
        }
    }
}
