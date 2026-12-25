package com.example.data.repository

import androidx.room.withTransaction
import com.example.BuildConfig
import com.example.data.local.*
import com.example.data.remote.AgmarknetApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class FarmDirectRepository(
    private val db: FarmDirectDatabase,
    private val prefs: SessionPreferences,
    private val agmarknetService: AgmarknetApiService = AgmarknetApiService.create()
) {
    val activeUserIdFlow: Flow<Long?> = prefs.activeUserIdFlow
    val farmerLanguageFlow: Flow<String> = prefs.farmerLanguageFlow
    val lastMarketSyncFlow: Flow<Long> = prefs.lastMarketSyncFlow

    val allProfilesFlow: Flow<List<ProfileEntity>> = db.profileDao().observeAll()
    val allCategoriesFlow: Flow<List<ProductCategoryEntity>> = db.categoryDao().observeAll()
    val allMarketPricesFlow: Flow<List<MarketPriceEntity>> = db.marketPriceDao().observeAll()
    val recentMarketLogsFlow: Flow<List<MarketUpdateLogEntity>> = db.marketUpdateLogDao().observeRecent()
    val allReviewsFlow: Flow<List<ReviewEntity>> = db.reviewDao().observeAll()
    val allCustomersFlow: Flow<List<CustomerEntity>> = db.customerDao().observeAll()
    val allNotificationsFlow: Flow<List<NotificationEntity>> = db.notificationDao().observeAll()

    val farmersWithDetailsFlow: Flow<List<FarmerWithDetails>> = combine(
        db.farmerDao().observeAll(),
        db.profileDao().observeAll(),
        db.farmLocationDao().observeAll()
    ) { farmers, profiles, locations ->
        val profileMap = profiles.associateBy { it.id }
        val locMap = locations.associateBy { it.farmerId }
        farmers.mapNotNull { farmer ->
            val profile = profileMap[farmer.profileId] ?: return@mapNotNull null
            FarmerWithDetails(farmer = farmer, profile = profile, location = locMap[farmer.id])
        }
    }

    val productsWithDetailsFlow: Flow<List<ProductWithDetails>> = combine(
        db.productDao().observeAll(),
        db.categoryDao().observeAll(),
        farmersWithDetailsFlow,
        db.marketPriceDao().observeAll()
    ) { products, categories, farmers, marketPrices ->
        val catMap = categories.associateBy { it.id }
        val farmerMap = farmers.associateBy { it.farmer.id }
        val latestPriceByCommodity = marketPrices
            .sortedWith(compareByDescending<MarketPriceEntity> { it.isLive }.thenByDescending { it.marketDate }.thenByDescending { it.fetchedAtMillis })
            .groupBy { it.commodityName.trim().lowercase(Locale.US) }
            .mapValues { it.value.first() }

        products.mapNotNull { prod ->
            val fwd = farmerMap[prod.farmerId] ?: return@mapNotNull null
            val lookupKey = (prod.commodityKey.ifBlank { prod.name }).trim().lowercase(Locale.US)
            val matchedPrice = latestPriceByCommodity[lookupKey]
                ?: latestPriceByCommodity.entries.firstOrNull { (k, _) ->
                    lookupKey.contains(k) || k.contains(lookupKey)
                }?.value
            ProductWithDetails(
                product = prod,
                category = catMap[prod.categoryId],
                farmer = fwd.farmer,
                farmerProfile = fwd.profile,
                location = fwd.location,
                latestMarketPrice = matchedPrice
            )
        }
    }

    val ordersWithDetailsFlow: Flow<List<OrderWithDetails>> = combine(
        db.orderDao().observeAll(),
        db.orderDao().observeAllItems(),
        farmersWithDetailsFlow,
        db.customerDao().observeAll(),
        db.profileDao().observeAll()
    ) { orders, items, farmers, customers, profiles ->
        val itemMap = items.groupBy { it.orderId }
        val farmerMap = farmers.associateBy { it.farmer.id }
        val customerMap = customers.associateBy { it.id }
        val profileMap = profiles.associateBy { it.id }
        orders.mapNotNull { order ->
            val fwd = farmerMap[order.farmerId] ?: return@mapNotNull null
            val cust = customerMap[order.customerId] ?: return@mapNotNull null
            val custProfile = profileMap[cust.profileId] ?: return@mapNotNull null
            OrderWithDetails(
                order = order,
                items = itemMap[order.id].orEmpty(),
                farmer = fwd.farmer,
                farmerProfile = fwd.profile,
                location = fwd.location,
                customer = cust,
                customerProfile = custProfile
            )
        }
    }

    fun observeNotificationsForUser(userId: Long): Flow<List<NotificationEntity>> =
        db.notificationDao().observeForUser(userId)

    fun observeCartForCustomer(customerId: Long): Flow<List<CartItemWithProduct>> = combine(
        db.cartDao().observeForCustomer(customerId),
        db.productDao().observeAll(),
        farmersWithDetailsFlow
    ) { cartItems, products, farmers ->
        val prodMap = products.associateBy { it.id }
        val farmerMap = farmers.associateBy { it.farmer.id }
        cartItems.mapNotNull { item ->
            val prod = prodMap[item.productId] ?: return@mapNotNull null
            val fwd = farmerMap[item.farmerId] ?: return@mapNotNull null
            CartItemWithProduct(
                cartItem = item,
                product = prod,
                farmer = fwd.farmer,
                farmerProfile = fwd.profile,
                location = fwd.location
            )
        }
    }

    suspend fun getProfileById(id: Long): ProfileEntity? = db.profileDao().getById(id)

    suspend fun login(email: String, password: String): Result<ProfileEntity> = runCatching {
        val cleanEmail = email.trim().lowercase(Locale.US)
        require(cleanEmail.isNotBlank() && password.isNotBlank()) { "Please enter both email and password." }
        val profile = db.profileDao().getByEmail(cleanEmail)
            ?: throw IllegalArgumentException("No account found with this email.")
        if (profile.isSuspended) {
            throw IllegalStateException("This account has been suspended by an administrator.")
        }
        if (!SecurityUtils.verifyPassword(password, profile.passwordHash)) {
            throw IllegalArgumentException("Incorrect password. Please try again.")
        }
        prefs.setActiveUser(profile.id)
        if (profile.role == UserRole.FARMER) {
            prefs.setFarmerLanguage(profile.preferredLanguage)
        }
        profile
    }

    suspend fun logout() {
        prefs.setActiveUser(null)
    }

    suspend fun registerFarmer(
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
        preferredLanguage: String
    ): Result<ProfileEntity> = runCatching {
        require(fullName.isNotBlank()) { "Full name is required." }
        require(SecurityUtils.isValidMobile(mobile)) { "Enter a valid 10-digit mobile number." }
        require(SecurityUtils.isValidEmail(email)) { "Enter a valid email address." }
        require(password.length >= 6) { "Password must be at least 6 characters." }
        require(farmName.isNotBlank()) { "Farm name is required." }
        require(farmAddress.isNotBlank()) { "Farm address is required." }
        require(village.isNotBlank() && district.isNotBlank() && state.isNotBlank()) {
            "Village, district, and state are required."
        }
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (db.profileDao().getByEmail(cleanEmail) != null) {
            throw IllegalStateException("An account with this email already exists.")
        }

        val lang = if (preferredLanguage == "kn") "kn" else "en"
        val profile = db.withTransaction {
            val profileId = db.profileDao().insert(
                ProfileEntity(
                    fullName = fullName.trim(),
                    mobile = mobile.trim(),
                    email = cleanEmail,
                    passwordHash = SecurityUtils.hashPassword(password),
                    role = UserRole.FARMER,
                    preferredLanguage = lang,
                    isDemo = false
                )
            )
            val farmerId = db.farmerDao().insert(
                FarmerEntity(
                    profileId = profileId,
                    farmName = farmName.trim(),
                    farmAddress = farmAddress.trim(),
                    village = village.trim(),
                    district = district.trim(),
                    state = state.trim(),
                    verificationStatus = VerificationStatus.PENDING,
                    preferredLanguage = lang,
                    isDemo = false
                )
            )
            val hasCoords = latitude != null && longitude != null &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0
            db.farmLocationDao().upsert(
                FarmLocationEntity(
                    farmerId = farmerId,
                    latitude = if (hasCoords) latitude else null,
                    longitude = if (hasCoords) longitude else null,
                    landmark = landmark.trim(),
                    isConfigured = hasCoords
                )
            )
            db.notificationDao().insert(
                NotificationEntity(
                    userId = profileId,
                    titleEn = "Welcome to FarmDirect!",
                    messageEn = "Your farm is registered and pending admin verification. Add your products and GPS location to get ready for customers.",
                    titleKn = "ಫಾರ್ಮ್‌ಡೈರೆಕ್ಟ್‌ಗೆ ಸುಸ್ವಾಗತ!",
                    messageKn = "ನಿಮ್ಮ ಫಾರ್ಮ್ ನೋಂದಣಿಯಾಗಿದೆ. ಗ್ರಾಹಕರಿಗಾಗಿ ನಿಮ್ಮ ಉತ್ಪನ್ನಗಳು ಮತ್ತು GPS ಸ್ಥಳವನ್ನು ಸೇರಿಸಿ.",
                    category = "SYSTEM"
                )
            )
            db.profileDao().getById(profileId)!!
        }
        prefs.setActiveUser(profile.id)
        prefs.setFarmerLanguage(lang)
        profile
    }

    suspend fun registerCustomer(
        fullName: String,
        mobile: String,
        email: String,
        password: String,
        address: String
    ): Result<ProfileEntity> = runCatching {
        require(fullName.isNotBlank()) { "Full name is required." }
        require(SecurityUtils.isValidMobile(mobile)) { "Enter a valid 10-digit mobile number." }
        require(SecurityUtils.isValidEmail(email)) { "Enter a valid email address." }
        require(password.length >= 6) { "Password must be at least 6 characters." }
        require(address.isNotBlank()) { "Address is required." }
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (db.profileDao().getByEmail(cleanEmail) != null) {
            throw IllegalStateException("An account with this email already exists.")
        }

        val profile = db.withTransaction {
            val profileId = db.profileDao().insert(
                ProfileEntity(
                    fullName = fullName.trim(),
                    mobile = mobile.trim(),
                    email = cleanEmail,
                    passwordHash = SecurityUtils.hashPassword(password),
                    role = UserRole.CUSTOMER,
                    preferredLanguage = "en",
                    isDemo = false
                )
            )
            db.customerDao().insert(
                CustomerEntity(
                    profileId = profileId,
                    address = address.trim()
                )
            )
            db.notificationDao().insert(
                NotificationEntity(
                    userId = profileId,
                    titleEn = "Welcome to FarmDirect!",
                    messageEn = "Browse nearby farms, select your quantities, and pick up fresh produce directly from farmers.",
                    category = "SYSTEM"
                )
            )
            db.profileDao().getById(profileId)!!
        }
        prefs.setActiveUser(profile.id)
        profile
    }

    suspend fun setupAuthorizedAdmin(
        fullName: String,
        mobile: String,
        email: String,
        password: String,
        setupCode: String
    ): Result<ProfileEntity> = runCatching {
        require(setupCode.trim() == SecurityUtils.ADMIN_SETUP_CODE) {
            "Invalid administrator authorization code."
        }
        require(fullName.isNotBlank()) { "Full name is required." }
        require(SecurityUtils.isValidEmail(email)) { "Enter a valid email address." }
        require(password.length >= 8) { "Admin password must be at least 8 characters." }
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (db.profileDao().getByEmail(cleanEmail) != null) {
            throw IllegalStateException("An account with this email already exists.")
        }
        val profile = db.withTransaction {
            val id = db.profileDao().insert(
                ProfileEntity(
                    fullName = fullName.trim(),
                    mobile = mobile.trim().ifBlank { "9000000000" },
                    email = cleanEmail,
                    passwordHash = SecurityUtils.hashPassword(password),
                    role = UserRole.ADMIN,
                    preferredLanguage = "en",
                    isDemo = false
                )
            )
            db.profileDao().getById(id)!!
        }
        prefs.setActiveUser(profile.id)
        profile
    }

    suspend fun setFarmerLanguage(profileId: Long, farmerId: Long?, lang: String) {
        val normalized = if (lang == "kn") "kn" else "en"
        prefs.setFarmerLanguage(normalized)
        db.profileDao().updateLanguage(profileId, normalized)
        if (farmerId != null) {
            db.farmerDao().updateLanguage(farmerId, normalized)
        }
    }

    suspend fun updateProfileDetails(
        profileId: Long,
        fullName: String,
        mobile: String,
        addressOrFarmAddress: String,
        farmName: String? = null,
        village: String? = null,
        district: String? = null,
        state: String? = null
    ): Result<Unit> = runCatching {
        require(fullName.isNotBlank()) { "Name cannot be empty." }
        require(SecurityUtils.isValidMobile(mobile)) { "Enter a valid mobile number." }
        val existing = db.profileDao().getById(profileId) ?: error("Profile not found")
        db.profileDao().update(
            existing.copy(
                fullName = fullName.trim(),
                mobile = mobile.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
        if (existing.role == UserRole.FARMER) {
            val farmer = db.farmerDao().getByProfileId(profileId)
            if (farmer != null) {
                db.farmerDao().update(
                    farmer.copy(
                        farmName = farmName?.trim().takeUnless { it.isNullOrBlank() } ?: farmer.farmName,
                        farmAddress = addressOrFarmAddress.trim().ifBlank { farmer.farmAddress },
                        village = village?.trim().takeUnless { it.isNullOrBlank() } ?: farmer.village,
                        district = district?.trim().takeUnless { it.isNullOrBlank() } ?: farmer.district,
                        state = state?.trim().takeUnless { it.isNullOrBlank() } ?: farmer.state,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        } else if (existing.role == UserRole.CUSTOMER) {
            val cust = db.customerDao().getByProfileId(profileId)
            if (cust != null) {
                db.customerDao().update(
                    cust.copy(
                        address = addressOrFarmAddress.trim().ifBlank { cust.address },
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    // --- Farm Location ---
    suspend fun saveFarmLocation(
        farmerId: Long,
        latitude: Double,
        longitude: Double,
        landmark: String
    ): Result<Unit> = runCatching {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
            "Coordinates must be valid (Lat -90..90, Lng -180..180)."
        }
        val existing = db.farmLocationDao().getByFarmerId(farmerId)
        db.farmLocationDao().upsert(
            FarmLocationEntity(
                id = existing?.id ?: 0,
                farmerId = farmerId,
                latitude = latitude,
                longitude = longitude,
                landmark = landmark.trim(),
                isConfigured = true,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // --- Product CRUD ---
    suspend fun saveProduct(product: ProductEntity): Result<Long> = runCatching {
        require(product.name.isNotBlank()) { "Product name is required." }
        require(product.sellingPrice > 0.0) { "Selling price must be greater than ₹0." }
        require(product.availableStock >= 0.0) { "Stock cannot be negative." }
        val clean = product.copy(
            name = product.name.trim(),
            description = product.description.trim(),
            commodityKey = product.commodityKey.trim().ifBlank { product.name.trim() },
            updatedAt = System.currentTimeMillis()
        )
        if (clean.id == 0L) {
            db.productDao().insert(clean)
        } else {
            db.productDao().update(clean)
            clean.id
        }
    }

    suspend fun deleteProduct(product: ProductEntity): Result<Unit> = runCatching {
        db.productDao().delete(product)
    }

    suspend fun updateStockAndAvailability(
        productId: Long,
        newStock: Double,
        isAvailable: Boolean
    ): Result<Unit> = runCatching {
        require(newStock >= 0.0) { "Stock cannot be negative." }
        val prod = db.productDao().getById(productId) ?: error("Product not found")
        db.productDao().update(
            prod.copy(
                availableStock = newStock,
                isAvailable = isAvailable && newStock > 0.0,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // --- Shopping Cart ---
    suspend fun addToCart(customerId: Long, productId: Long, quantity: Double): Result<Unit> = runCatching {
        require(quantity > 0.0) { "Quantity must be greater than 0." }
        val prod = db.productDao().getById(productId) ?: error("Product not found.")
        if (!prod.isAvailable || prod.availableStock <= 0.0) {
            throw IllegalStateException("${prod.name} is currently out of stock.")
        }
        val existing = db.cartDao().getItem(customerId, productId)
        val totalRequested = (existing?.quantity ?: 0.0) + quantity
        if (totalRequested > prod.availableStock) {
            throw IllegalStateException(
                "Only ${FormatUtils.formatQty(prod.availableStock)} ${prod.unit} of ${prod.name} available."
            )
        }
        if (existing != null) {
            db.cartDao().updateQty(existing.id, totalRequested)
        } else {
            db.cartDao().upsert(
                CartItemEntity(
                    customerId = customerId,
                    productId = productId,
                    farmerId = prod.farmerId,
                    quantity = quantity
                )
            )
        }
    }

    suspend fun updateCartQty(cartItemId: Long, productId: Long, newQty: Double): Result<Unit> = runCatching {
        if (newQty <= 0.0) {
            db.cartDao().deleteById(cartItemId)
            return@runCatching
        }
        val prod = db.productDao().getById(productId) ?: error("Product not found.")
        if (newQty > prod.availableStock) {
            throw IllegalStateException("Max available stock is ${FormatUtils.formatQty(prod.availableStock)} ${prod.unit}.")
        }
        db.cartDao().updateQty(cartItemId, newQty)
    }

    suspend fun removeFromCart(cartItemId: Long) {
        db.cartDao().deleteById(cartItemId)
    }

    // --- Atomic Advance Booking (Creates separate booking per farmer, NO delivery fees!) ---
    suspend fun placeBookingsFromItems(
        customerId: Long,
        items: List<CartItemWithProduct>,
        pickupDate: String,
        arrivalTime: String,
        notes: String
    ): Result<List<String>> = runCatching {
        require(items.isNotEmpty()) { "Your cart is empty." }
        require(pickupDate.isNotBlank()) { "Please select a pickup date." }
        require(arrivalTime.isNotBlank()) { "Please select your expected arrival time." }

        val createdCodes = mutableListOf<String>()
        db.withTransaction {
            val customer = db.customerDao().getById(customerId) ?: error("Customer not found.")
            val customerProfile = db.profileDao().getById(customer.profileId) ?: error("Profile not found.")
            val groupedByFarmer = items.groupBy { it.farmer.id }

            groupedByFarmer.forEach { (farmerId, farmerItems) ->
                val farmer = db.farmerDao().getById(farmerId) ?: error("Farmer not found.")
                var total = 0.0
                val orderItemEntities = mutableListOf<OrderItemEntity>()

                farmerItems.forEach { ci ->
                    val freshProd = db.productDao().getById(ci.product.id)
                        ?: error("Product ${ci.product.name} is no longer available.")
                    if (!freshProd.isAvailable || ci.cartItem.quantity > freshProd.availableStock) {
                        throw IllegalStateException(
                            "Insufficient stock for ${freshProd.name}. Available: ${FormatUtils.formatQty(freshProd.availableStock)} ${freshProd.unit}."
                        )
                    }
                    val lineTotal = ci.cartItem.quantity * freshProd.sellingPrice
                    total += lineTotal
                    orderItemEntities.add(
                        OrderItemEntity(
                            orderId = 0, // filled after insert
                            productId = freshProd.id,
                            productNameSnapshot = freshProd.name,
                            unitSnapshot = freshProd.unit,
                            unitPriceSnapshot = freshProd.sellingPrice,
                            quantity = ci.cartItem.quantity,
                            lineTotal = lineTotal
                        )
                    )
                }

                val code = "FD-${Random.nextInt(1000, 9999)}${(System.currentTimeMillis() % 10)}"
                val orderId = db.orderDao().insertOrder(
                    OrderEntity(
                        bookingCode = code,
                        customerId = customerId,
                        farmerId = farmerId,
                        status = OrderStatus.BOOKING_REQUESTED,
                        pickupDate = pickupDate.trim(),
                        arrivalTime = arrivalTime.trim(),
                        customerNotes = notes.trim(),
                        totalAmount = total,
                        stockReserved = false // Stock reserved ONLY when farmer accepts!
                    )
                )
                db.orderDao().insertOrderItems(orderItemEntities.map { it.copy(orderId = orderId) })
                createdCodes.add(code)

                // Notify Farmer immediately
                db.notificationDao().insert(
                    NotificationEntity(
                        userId = farmer.profileId,
                        titleEn = "New Booking Request $code",
                        messageEn = "${customerProfile.fullName} requested ${farmerItems.size} item(s) totaling ${FormatUtils.formatRupees(total)} for pickup on $pickupDate at $arrivalTime.",
                        titleKn = "ಹೊಸ ಬುಕಿಂಗ್ ಕೋರಿಕೆ $code",
                        messageKn = "${customerProfile.fullName} ಅವರು $pickupDate ($arrivalTime) ಪಿಕಪ್‌ಗಾಗಿ ${FormatUtils.formatRupees(total)} ಆರ್ಡರ್ ಮಾಡಿದ್ದಾರೆ.",
                        relatedOrderId = orderId,
                        category = "BOOKING"
                    )
                )
                // Notify Customer confirmation
                db.notificationDao().insert(
                    NotificationEntity(
                        userId = customerProfile.id,
                        titleEn = "Booking Requested ($code)",
                        messageEn = "Sent to ${farmer.farmName}. Wait for farmer confirmation before travelling to pickup.",
                        relatedOrderId = orderId,
                        category = "BOOKING"
                    )
                )
            }
            db.cartDao().clearForCustomer(customerId)
        }
        createdCodes
    }

    // --- Atomic Order Status Transitions (Farmer & Customer) ---
    suspend fun acceptBooking(orderId: Long): Result<Unit> = runCatching {
        db.withTransaction {
            val order = db.orderDao().getById(orderId) ?: error("Booking not found.")
            if (order.status != OrderStatus.BOOKING_REQUESTED) {
                throw IllegalStateException("Only requested bookings can be accepted.")
            }
            val items = db.orderDao().getItemsForOrder(orderId)
            // Atomically reserve stock for every item
            for (item in items) {
                val updated = db.productDao().reserveStock(item.productId, item.quantity)
                if (updated == 0) {
                    throw IllegalStateException(
                        "Insufficient stock to reserve ${FormatUtils.formatQty(item.quantity)} ${item.unitSnapshot} of ${item.productNameSnapshot}."
                    )
                }
                val refreshed = db.productDao().getById(item.productId)
                if (refreshed != null && refreshed.availableStock <= 0.0) {
                    db.productDao().update(refreshed.copy(isAvailable = false))
                }
            }
            db.orderDao().updateOrder(
                order.copy(
                    status = OrderStatus.ACCEPTED,
                    stockReserved = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
            val customer = db.customerDao().getById(order.customerId)
            val farmer = db.farmerDao().getById(order.farmerId)
            if (customer != null && farmer != null) {
                db.notificationDao().insert(
                    NotificationEntity(
                        userId = customer.profileId,
                        titleEn = "Booking Accepted! (${order.bookingCode})",
                        messageEn = "${farmer.farmName} accepted your booking and reserved your fresh produce for pickup on ${order.pickupDate}.",
                        relatedOrderId = orderId,
                        category = "BOOKING"
                    )
                )
            }
        }
    }

    suspend fun rejectBooking(orderId: Long, reason: String): Result<Unit> = runCatching {
        require(reason.isNotBlank()) { "Please enter a reason for rejecting." }
        db.withTransaction {
            val order = db.orderDao().getById(orderId) ?: error("Booking not found.")
            if (order.stockReserved) {
                val items = db.orderDao().getItemsForOrder(orderId)
                items.forEach { db.productDao().releaseStock(it.productId, it.quantity) }
            }
            db.orderDao().updateOrder(
                order.copy(
                    status = OrderStatus.CANCELLED,
                    rejectionReason = reason.trim(),
                    stockReserved = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
            val customer = db.customerDao().getById(order.customerId)
            val farmer = db.farmerDao().getById(order.farmerId)
            if (customer != null && farmer != null) {
                db.notificationDao().insert(
                    NotificationEntity(
                        userId = customer.profileId,
                        titleEn = "Booking Rejected (${order.bookingCode})",
                        messageEn = "${farmer.farmName} declined your booking. Reason: ${reason.trim()}",
                        relatedOrderId = orderId,
                        category = "BOOKING"
                    )
                )
            }
        }
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: String): Result<Unit> = runCatching {
        db.withTransaction {
            val order = db.orderDao().getById(orderId) ?: error("Booking not found.")
            val farmer = db.farmerDao().getById(order.farmerId) ?: error("Farmer not found.")
            val customer = db.customerDao().getById(order.customerId) ?: error("Customer not found.")
            val customerProfile = db.profileDao().getById(customer.profileId)

            var reservedFlag = order.stockReserved
            if (newStatus == OrderStatus.ORDER_COLLECTED && order.stockReserved) {
                val items = db.orderDao().getItemsForOrder(orderId)
                items.forEach { db.productDao().consumeReservedStock(it.productId, it.quantity) }
                reservedFlag = false
            } else if (newStatus == OrderStatus.CANCELLED && order.stockReserved) {
                val items = db.orderDao().getItemsForOrder(orderId)
                items.forEach { db.productDao().releaseStock(it.productId, it.quantity) }
                reservedFlag = false
            }

            db.orderDao().updateOrder(
                order.copy(
                    status = newStatus,
                    stockReserved = reservedFlag,
                    updatedAt = System.currentTimeMillis()
                )
            )

            when (newStatus) {
                OrderStatus.PREPARING_ORDER -> {
                    db.notificationDao().insert(
                        NotificationEntity(
                            userId = customer.profileId,
                            titleEn = "Farmer is Preparing Your Order (${order.bookingCode})",
                            messageEn = "${farmer.farmName} has started packing your products for pickup.",
                            relatedOrderId = orderId,
                            category = "PICKUP"
                        )
                    )
                }
                OrderStatus.READY_FOR_PICKUP -> {
                    db.notificationDao().insert(
                        NotificationEntity(
                            userId = customer.profileId,
                            titleEn = "Your Order is Ready for Pickup! (${order.bookingCode})",
                            messageEn = "${farmer.farmName} is ready at ${farmer.farmAddress}. Tap 'View Farm Location' to navigate with Google Maps.",
                            relatedOrderId = orderId,
                            category = "PICKUP"
                        )
                    )
                }
                OrderStatus.CUSTOMER_ON_THE_WAY -> {
                    db.notificationDao().insert(
                        NotificationEntity(
                            userId = farmer.profileId,
                            titleEn = "Customer On The Way (${order.bookingCode})",
                            messageEn = "${customerProfile?.fullName ?: "Customer"} is heading to your farm for pickup!",
                            titleKn = "ಗ್ರಾಹಕರು ದಾರಿಯಲ್ಲಿದ್ದಾರೆ (${order.bookingCode})",
                            messageKn = "${customerProfile?.fullName ?: "ಗ್ರಾಹಕರು"} ನಿಮ್ಮ ಫಾರ್ಮ್ ಕಡೆ ಹೊರಟಿದ್ದಾರೆ!",
                            relatedOrderId = orderId,
                            category = "PICKUP"
                        )
                    )
                }
                OrderStatus.CUSTOMER_ARRIVED -> {
                    db.notificationDao().insert(
                        NotificationEntity(
                            userId = farmer.profileId,
                            titleEn = "Customer Has Arrived! (${order.bookingCode})",
                            messageEn = "${customerProfile?.fullName ?: "Customer"} has arrived at your farm to collect the order.",
                            titleKn = "ಗ್ರಾಹಕರು ತಲುಪಿದ್ದಾರೆ! (${order.bookingCode})",
                            messageKn = "${customerProfile?.fullName ?: "ಗ್ರಾಹಕರು"} ಆರ್ಡರ್ ಪಡೆಯಲು ಫಾರ್ಮ್‌ಗೆ ತಲುಪಿದ್ದಾರೆ.",
                            relatedOrderId = orderId,
                            category = "PICKUP"
                        )
                    )
                }
                OrderStatus.ORDER_COLLECTED -> {
                    db.notificationDao().insert(
                        NotificationEntity(
                            userId = customer.profileId,
                            titleEn = "Order Collected (${order.bookingCode})",
                            messageEn = "Thank you for buying directly from ${farmer.farmName}!",
                            relatedOrderId = orderId,
                            category = "PICKUP"
                        )
                    )
                }
                OrderStatus.CANCELLED -> {
                    db.notificationDao().insert(
                        NotificationEntity(
                            userId = farmer.profileId,
                            titleEn = "Booking Cancelled (${order.bookingCode})",
                            messageEn = "Booking ${order.bookingCode} was cancelled. Any reserved stock has been restored.",
                            titleKn = "ಬುಕಿಂಗ್ ರದ್ದುಗೊಳಿಸಲಾಗಿದೆ (${order.bookingCode})",
                            messageKn = "ಬುಕಿಂಗ್ ${order.bookingCode} ರದ್ದಾಗಿದೆ. ಕಾಯ್ದಿರಿಸಿದ ದಾಸ್ತಾನು ಮರುಸ್ಥಾಪಿಸಲಾಗಿದೆ.",
                            relatedOrderId = orderId,
                            category = "BOOKING"
                        )
                    )
                }
            }
        }
    }

    // --- Notifications ---
    suspend fun markNotificationRead(id: Long) = db.notificationDao().markRead(id)
    suspend fun markAllNotificationsRead(userId: Long) = db.notificationDao().markAllRead(userId)

    // --- Reviews & Complaints ---
    suspend fun submitReview(
        orderId: Long?,
        customerId: Long,
        farmerId: Long,
        rating: Int,
        comment: String,
        isComplaint: Boolean
    ): Result<Unit> = runCatching {
        require(comment.isNotBlank()) { "Please write a brief comment." }
        db.reviewDao().insert(
            ReviewEntity(
                orderId = orderId,
                customerId = customerId,
                farmerId = farmerId,
                rating = rating.coerceIn(1, 5),
                comment = comment.trim(),
                isComplaint = isComplaint
            )
        )
    }

    suspend fun resolveComplaint(reviewId: Long, response: String) {
        db.reviewDao().resolveComplaint(reviewId, "RESOLVED", response.trim())
    }

    // --- Admin Actions ---
    suspend fun verifyFarmer(farmerId: Long, status: String, note: String) {
        db.farmerDao().updateVerification(farmerId, status, note.trim())
        val farmer = db.farmerDao().getById(farmerId)
        if (farmer != null) {
            db.notificationDao().insert(
                NotificationEntity(
                    userId = farmer.profileId,
                    titleEn = "Farm Verification: $status",
                    messageEn = note.ifBlank { "Your farm verification status was updated to $status." },
                    titleKn = "ಫಾರ್ಮ್ ಪರಿಶೀಲನೆ: $status",
                    messageKn = "ನಿಮ್ಮ ಫಾರ್ಮ್ ಪರಿಶೀಲನೆ ಸ್ಥಿತಿಯನ್ನು $status ಎಂದು ನವೀಕರಿಸಲಾಗಿದೆ.",
                    category = "SYSTEM"
                )
            )
        }
    }

    suspend fun toggleUserSuspended(profileId: Long, suspended: Boolean) {
        db.profileDao().setSuspended(profileId, suspended)
    }

    suspend fun addCategory(nameEn: String, nameKn: String): Result<Unit> = runCatching {
        require(nameEn.isNotBlank()) { "Category name is required." }
        db.categoryDao().insert(
            ProductCategoryEntity(
                nameEn = nameEn.trim(),
                nameKn = nameKn.trim().ifBlank { nameEn.trim() }
            )
        )
    }

    suspend fun deleteCategory(category: ProductCategoryEntity): Result<Unit> = runCatching {
        db.categoryDao().delete(category)
    }

    suspend fun addManualMarketPrice(
        commodity: String,
        marketName: String,
        district: String,
        state: String,
        minPricePerKg: Double,
        maxPricePerKg: Double,
        modalPricePerKg: Double
    ): Result<Unit> = runCatching {
        require(commodity.isNotBlank() && marketName.isNotBlank()) { "Commodity and market name are required." }
        require(modalPricePerKg > 0.0) { "Reference price must be positive." }
        db.marketPriceDao().insert(
            MarketPriceEntity(
                commodityName = commodity.trim(),
                marketName = marketName.trim(),
                district = district.trim().ifBlank { "Mysuru" },
                state = state.trim().ifBlank { "Karnataka" },
                minPricePerKg = minPricePerKg.coerceAtLeast(0.0),
                maxPricePerKg = maxPricePerKg.coerceAtLeast(minPricePerKg),
                modalPricePerKg = modalPricePerKg,
                marketDate = FormatUtils.todayIso(),
                sourceType = "MANUAL_ADMIN",
                isLive = false
            )
        )
        db.marketUpdateLogDao().insert(
            MarketUpdateLogEntity(
                sourceName = "Admin Manual Entry",
                status = "SUCCESS",
                recordsFetched = 1,
                message = "Updated reference price for $commodity at $marketName (farmer selling prices untouched)."
            )
        )
    }

    // --- Real AGMARKNET API Sync (Honest Unconfigured / Error Reporting) ---
    suspend fun syncAgmarknetPrices(state: String = "Karnataka"): Result<String> {
        val apiKey = BuildConfig.DATA_GOV_IN_API_KEY.trim()
        if (apiKey.isEmpty() || apiKey.contains("YOUR_", ignoreCase = true)) {
            val msg = "AGMARKNET API key (DATA_GOV_IN_API_KEY) is not configured in Secrets panel. Retaining last saved reference prices."
            db.marketUpdateLogDao().insert(
                MarketUpdateLogEntity(
                    sourceName = "AGMARKNET (data.gov.in)",
                    status = "UNCONFIGURED",
                    recordsFetched = 0,
                    message = msg
                )
            )
            return Result.failure(IllegalStateException(msg))
        }

        return runCatching {
            val response = agmarknetService.getDailyPrices(apiKey = apiKey, state = state)
            val now = System.currentTimeMillis()
            val mapped = response.records.mapNotNull { rec ->
                val commodity = rec.commodity?.trim().orEmpty()
                val market = rec.market?.trim().orEmpty()
                if (commodity.isEmpty() || market.isEmpty()) return@mapNotNull null
                // AGMARKNET prices are reported per quintal (100 kg)
                val minQ = rec.minPrice?.toDoubleOrNull() ?: return@mapNotNull null
                val maxQ = rec.maxPrice?.toDoubleOrNull() ?: minQ
                val modalQ = rec.modalPrice?.toDoubleOrNull() ?: ((minQ + maxQ) / 2.0)
                val isoDate = parseAgmarknetDate(rec.arrivalDate)
                MarketPriceEntity(
                    commodityName = commodity,
                    marketName = market,
                    district = rec.district?.trim().orEmpty(),
                    state = rec.state?.trim().orEmpty().ifBlank { state },
                    minPricePerKg = minQ / 100.0,
                    maxPricePerKg = maxQ / 100.0,
                    modalPricePerKg = modalQ / 100.0,
                    marketDate = isoDate,
                    fetchedAtMillis = now,
                    sourceType = "AGMARKNET_LIVE",
                    isLive = true
                )
            }
            if (mapped.isEmpty()) {
                throw IllegalStateException("AGMARKNET returned 0 records for $state today.")
            }
            db.marketPriceDao().insertAll(mapped)
            prefs.setLastMarketSync(now)
            val successMsg = "Fetched ${mapped.size} live AGMARKNET mandi records for $state. Farmer selling prices were NOT overwritten."
            db.marketUpdateLogDao().insert(
                MarketUpdateLogEntity(
                    sourceName = "AGMARKNET (data.gov.in)",
                    status = "SUCCESS",
                    recordsFetched = mapped.size,
                    message = successMsg
                )
            )
            successMsg
        }.onFailure { err ->
            db.marketUpdateLogDao().insert(
                MarketUpdateLogEntity(
                    sourceName = "AGMARKNET (data.gov.in)",
                    status = "FAILED",
                    recordsFetched = 0,
                    message = err.message ?: "Network or API error while fetching AGMARKNET prices."
                )
            )
        }
    }

    private fun parseAgmarknetDate(raw: String?): String {
        if (raw.isNullOrBlank()) return FormatUtils.todayIso()
        return runCatching {
            val inFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
            val outFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d: Date = inFmt.parse(raw.trim()) ?: return@runCatching FormatUtils.todayIso()
            outFmt.format(d)
        }.getOrDefault(FormatUtils.todayIso())
    }
}
