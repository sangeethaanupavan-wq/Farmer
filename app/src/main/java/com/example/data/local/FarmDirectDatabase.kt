package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        ProfileEntity::class,
        FarmerEntity::class,
        CustomerEntity::class,
        FarmLocationEntity::class,
        ProductCategoryEntity::class,
        ProductEntity::class,
        MarketPriceEntity::class,
        MarketUpdateLogEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        NotificationEntity::class,
        ReviewEntity::class,
        CartItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FarmDirectDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun farmerDao(): FarmerDao
    abstract fun customerDao(): CustomerDao
    abstract fun farmLocationDao(): FarmLocationDao
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun marketPriceDao(): MarketPriceDao
    abstract fun marketUpdateLogDao(): MarketUpdateLogDao
    abstract fun orderDao(): OrderDao
    abstract fun notificationDao(): NotificationDao
    abstract fun reviewDao(): ReviewDao
    abstract fun cartDao(): CartDao

    companion object {
        @Volatile
        private var INSTANCE: FarmDirectDatabase? = null

        fun getInstance(context: Context): FarmDirectDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): FarmDirectDatabase {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                context,
                FarmDirectDatabase::class.java,
                "farmdirect.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scope.launch {
                            seedInitialData(getInstance(context))
                        }
                    }
                })
                .fallbackToDestructiveMigration(true)
                .build()
        }

        suspend fun seedInitialData(db: FarmDirectDatabase) {
            if (db.profileDao().countAdmins() > 0) return

            val now = System.currentTimeMillis()
            val today = FormatUtils.todayIso()

            // Categories
            val catVeg = db.categoryDao().insert(ProductCategoryEntity(nameEn = "Vegetables", nameKn = "ತರಕಾರಿಗಳು", iconKey = "veg"))
            val catFruits = db.categoryDao().insert(ProductCategoryEntity(nameEn = "Fruits", nameKn = "ಹಣ್ಣುಗಳು", iconKey = "fruits"))
            val catGrains = db.categoryDao().insert(ProductCategoryEntity(nameEn = "Grains", nameKn = "ಧಾನ್ಯಗಳು", iconKey = "grains"))
            val catPulses = db.categoryDao().insert(ProductCategoryEntity(nameEn = "Pulses", nameKn = "ಬೇಳೆಕಾಳುಗಳು", iconKey = "pulses"))
            val catSpices = db.categoryDao().insert(ProductCategoryEntity(nameEn = "Spices", nameKn = "ಮಸಾಲೆ ಪದಾರ್ಥಗಳು", iconKey = "spices"))
            val catDairy = db.categoryDao().insert(ProductCategoryEntity(nameEn = "Dairy", nameKn = "ಹಾಲಿನ ಉತ್ಪನ್ನಗಳು", iconKey = "dairy"))
            db.categoryDao().insert(ProductCategoryEntity(nameEn = "Other", nameKn = "ಇತರೆ ಕೃಷಿ ಉತ್ಪನ್ನಗಳು", iconKey = "other"))

            // Clearly labeled DEMO Admin, Farmer & Customer accounts
            db.profileDao().insert(
                ProfileEntity(
                    fullName = "FarmDirect Admin (DEMO)",
                    mobile = "9000000001",
                    email = "admin@farmdirect.local",
                    passwordHash = SecurityUtils.hashPassword("Admin@123"),
                    role = UserRole.ADMIN,
                    preferredLanguage = "en",
                    isDemo = true
                )
            )

            // Demo Farmer 1 — Mysuru / Nanjangud
            val farmer1ProfileId = db.profileDao().insert(
                ProfileEntity(
                    fullName = "Ramesh Gowda",
                    mobile = "9845012345",
                    email = "ramesh@farmdirect.local",
                    passwordHash = SecurityUtils.hashPassword("Farmer@123"),
                    role = UserRole.FARMER,
                    preferredLanguage = "kn",
                    isDemo = true
                )
            )
            val farmer1Id = db.farmerDao().insert(
                FarmerEntity(
                    profileId = farmer1ProfileId,
                    farmName = "Kaveri Organic Farm [DEMO]",
                    farmAddress = "Near Kaveri Canal Road, Bidarahalli Post",
                    village = "Bidarahalli",
                    district = "Mysuru",
                    state = "Karnataka",
                    verificationStatus = VerificationStatus.VERIFIED,
                    verificationNote = "Seeded demo farm profile",
                    preferredLanguage = "kn",
                    isDemo = true
                )
            )
            db.farmLocationDao().upsert(
                FarmLocationEntity(
                    farmerId = farmer1Id,
                    latitude = 12.2958,
                    longitude = 76.6394,
                    landmark = "Opposite Village Milk Dairy, Bidarahalli",
                    isConfigured = true,
                    updatedAt = now
                )
            )

            // Demo Farmer 2 — Mandya
            val farmer2ProfileId = db.profileDao().insert(
                ProfileEntity(
                    fullName = "Lakshmi Devi",
                    mobile = "9845098765",
                    email = "lakshmi@farmdirect.local",
                    passwordHash = SecurityUtils.hashPassword("Farmer@123"),
                    role = UserRole.FARMER,
                    preferredLanguage = "en",
                    isDemo = true
                )
            )
            val farmer2Id = db.farmerDao().insert(
                FarmerEntity(
                    profileId = farmer2ProfileId,
                    farmName = "Sahyadri Green Orchard [DEMO]",
                    farmAddress = "Srirangapatna Bypass Cross, Plot 14",
                    village = "Kirangur",
                    district = "Mandya",
                    state = "Karnataka",
                    verificationStatus = VerificationStatus.VERIFIED,
                    verificationNote = "Seeded demo farm profile",
                    preferredLanguage = "en",
                    isDemo = true
                )
            )
            db.farmLocationDao().upsert(
                FarmLocationEntity(
                    farmerId = farmer2Id,
                    latitude = 12.4244,
                    longitude = 76.6957,
                    landmark = "Near Banyan Tree Junction, Kirangur",
                    isConfigured = true,
                    updatedAt = now
                )
            )

            // Demo Farmer 3 — Pending verification (for Admin workflow showcase)
            val farmer3ProfileId = db.profileDao().insert(
                ProfileEntity(
                    fullName = "Basavaraj Patil",
                    mobile = "9740011223",
                    email = "basavaraj@farmdirect.local",
                    passwordHash = SecurityUtils.hashPassword("Farmer@123"),
                    role = UserRole.FARMER,
                    preferredLanguage = "kn",
                    isDemo = true
                )
            )
            val farmer3Id = db.farmerDao().insert(
                FarmerEntity(
                    profileId = farmer3ProfileId,
                    farmName = "Tungabhadra Spice Estate [DEMO]",
                    farmAddress = "Survey No. 42, Hill Road",
                    village = "Koppa",
                    district = "Chikkamagaluru",
                    state = "Karnataka",
                    verificationStatus = VerificationStatus.PENDING,
                    preferredLanguage = "kn",
                    isDemo = true
                )
            )
            db.farmLocationDao().upsert(
                FarmLocationEntity(
                    farmerId = farmer3Id,
                    latitude = null,
                    longitude = null,
                    landmark = "Location pending setup",
                    isConfigured = false,
                    updatedAt = now
                )
            )

            // Demo Customer
            val customerProfileId = db.profileDao().insert(
                ProfileEntity(
                    fullName = "Ananya Rao",
                    mobile = "9900112233",
                    email = "customer@farmdirect.local",
                    passwordHash = SecurityUtils.hashPassword("Customer@123"),
                    role = UserRole.CUSTOMER,
                    preferredLanguage = "en",
                    isDemo = true
                )
            )
            val customerId = db.customerDao().insert(
                CustomerEntity(
                    profileId = customerProfileId,
                    address = "Vijayanagar 2nd Stage, Mysuru"
                )
            )

            // Demo Products
            val pTomato = db.productDao().insert(
                ProductEntity(
                    farmerId = farmer1Id,
                    categoryId = catVeg,
                    name = "Country Tomato",
                    description = "Sun-ripened desi tomatoes harvested early morning. Ideal for sambar and salads.",
                    unit = "kg",
                    sellingPrice = 25.0,
                    availableStock = 50.0,
                    imageKey = "veg",
                    commodityKey = "Tomato",
                    isDemo = true
                )
            )
            db.productDao().insert(
                ProductEntity(
                    farmerId = farmer1Id,
                    categoryId = catVeg,
                    name = "Tender Lady Finger (Okra)",
                    description = "Crisp, pesticide-free bhindi picked daily from canal-irrigated plots.",
                    unit = "kg",
                    sellingPrice = 38.0,
                    availableStock = 30.0,
                    imageKey = "veg",
                    commodityKey = "Bhindi(Ladies Finger)",
                    isDemo = true
                )
            )
            db.productDao().insert(
                ProductEntity(
                    farmerId = farmer1Id,
                    categoryId = catGrains,
                    name = "Organic Finger Millet (Ragi)",
                    description = "Naturally dried red ragi grains cleaned and stone-sorted on farm.",
                    unit = "kg",
                    sellingPrice = 44.0,
                    availableStock = 80.0,
                    imageKey = "grains",
                    commodityKey = "Ragi (Finger Millet)",
                    isDemo = true
                )
            )
            db.productDao().insert(
                ProductEntity(
                    farmerId = farmer1Id,
                    categoryId = catDairy,
                    name = "Fresh A2 Farm Milk",
                    description = "Morning milk from free-grazing Malnad Gidda cows. Bring your clean vessel at pickup.",
                    unit = "L",
                    sellingPrice = 62.0,
                    availableStock = 20.0,
                    imageKey = "grains",
                    commodityKey = "Milk",
                    isDemo = true
                )
            )

            val pMango = db.productDao().insert(
                ProductEntity(
                    farmerId = farmer2Id,
                    categoryId = catFruits,
                    name = "Badami Mango",
                    description = "Carbide-free orchard mangoes ripened naturally in hay crates.",
                    unit = "kg",
                    sellingPrice = 95.0,
                    availableStock = 40.0,
                    imageKey = "fruits",
                    commodityKey = "Mango",
                    isDemo = true
                )
            )
            db.productDao().insert(
                ProductEntity(
                    farmerId = farmer2Id,
                    categoryId = catFruits,
                    name = "Ruby Pomegranate",
                    description = "Sweet Bhagwa pomegranates directly from family orchard trees.",
                    unit = "kg",
                    sellingPrice = 120.0,
                    availableStock = 25.0,
                    imageKey = "fruits",
                    commodityKey = "Pomegranate",
                    isDemo = true
                )
            )
            db.productDao().insert(
                ProductEntity(
                    farmerId = farmer2Id,
                    categoryId = catPulses,
                    name = "Unpolished Toor Dal",
                    description = "Farm-split pigeon peas with zero artificial polish or oil.",
                    unit = "kg",
                    sellingPrice = 148.0,
                    availableStock = 35.0,
                    imageKey = "grains",
                    commodityKey = "Arhar (Tur/Red Gram)",
                    isDemo = true
                )
            )
            db.productDao().insert(
                ProductEntity(
                    farmerId = farmer3Id,
                    categoryId = catSpices,
                    name = "Farm Turmeric Powder",
                    description = "Single-origin sun-cured turmeric ground fresh in small batches.",
                    unit = "kg",
                    sellingPrice = 240.0,
                    availableStock = 18.0,
                    imageKey = "grains",
                    commodityKey = "Turmeric",
                    isDemo = true
                )
            )

            // Clearly labeled DEMO REFERENCE market prices (NEVER labeled as live AGMARKNET!)
            db.marketPriceDao().insertAll(
                listOf(
                    MarketPriceEntity(
                        commodityName = "Tomato",
                        marketName = "Mysuru APMC [DEMO REF]",
                        district = "Mysuru",
                        state = "Karnataka",
                        minPricePerKg = 18.0,
                        maxPricePerKg = 28.0,
                        modalPricePerKg = 22.0,
                        marketDate = today,
                        sourceType = "DEMO_REFERENCE",
                        isLive = false
                    ),
                    MarketPriceEntity(
                        commodityName = "Bhindi(Ladies Finger)",
                        marketName = "Mysuru APMC [DEMO REF]",
                        district = "Mysuru",
                        state = "Karnataka",
                        minPricePerKg = 30.0,
                        maxPricePerKg = 44.0,
                        modalPricePerKg = 36.0,
                        marketDate = today,
                        sourceType = "DEMO_REFERENCE",
                        isLive = false
                    ),
                    MarketPriceEntity(
                        commodityName = "Ragi (Finger Millet)",
                        marketName = "Mandya APMC [DEMO REF]",
                        district = "Mandya",
                        state = "Karnataka",
                        minPricePerKg = 38.0,
                        maxPricePerKg = 46.0,
                        modalPricePerKg = 42.0,
                        marketDate = today,
                        sourceType = "DEMO_REFERENCE",
                        isLive = false
                    ),
                    MarketPriceEntity(
                        commodityName = "Mango",
                        marketName = "Ramanagara APMC [DEMO REF]",
                        district = "Ramanagara",
                        state = "Karnataka",
                        minPricePerKg = 80.0,
                        maxPricePerKg = 115.0,
                        modalPricePerKg = 92.0,
                        marketDate = today,
                        sourceType = "DEMO_REFERENCE",
                        isLive = false
                    ),
                    MarketPriceEntity(
                        commodityName = "Pomegranate",
                        marketName = "Bengaluru Binny Mill [DEMO REF]",
                        district = "Bengaluru",
                        state = "Karnataka",
                        minPricePerKg = 105.0,
                        maxPricePerKg = 140.0,
                        modalPricePerKg = 122.0,
                        marketDate = today,
                        sourceType = "DEMO_REFERENCE",
                        isLive = false
                    ),
                    MarketPriceEntity(
                        commodityName = "Arhar (Tur/Red Gram)",
                        marketName = "Kalaburagi APMC [DEMO REF]",
                        district = "Kalaburagi",
                        state = "Karnataka",
                        minPricePerKg = 132.0,
                        maxPricePerKg = 158.0,
                        modalPricePerKg = 145.0,
                        marketDate = today,
                        sourceType = "DEMO_REFERENCE",
                        isLive = false
                    ),
                    MarketPriceEntity(
                        commodityName = "Turmeric",
                        marketName = "Chamarajanagar APMC [DEMO REF]",
                        district = "Chamarajanagar",
                        state = "Karnataka",
                        minPricePerKg = 190.0,
                        maxPricePerKg = 250.0,
                        modalPricePerKg = 218.0,
                        marketDate = today,
                        sourceType = "DEMO_REFERENCE",
                        isLive = false
                    )
                )
            )

            db.marketUpdateLogDao().insert(
                MarketUpdateLogEntity(
                    sourceName = "AGMARKNET (data.gov.in)",
                    status = "UNCONFIGURED",
                    recordsFetched = 0,
                    message = "DATA_GOV_IN_API_KEY is not configured in Secrets panel. Showing clearly labeled DEMO reference prices until configured."
                )
            )

            // Seed one sample DEMO Ready-for-Pickup order so both Farmer & Customer can explore right away
            val order1Id = db.orderDao().insertOrder(
                OrderEntity(
                    bookingCode = "FD-1001",
                    customerId = customerId,
                    farmerId = farmer1Id,
                    status = OrderStatus.READY_FOR_PICKUP,
                    pickupDate = today,
                    arrivalTime = "10:30 AM",
                    customerNotes = "DEMO order: Will bring cloth bags for pickup.",
                    totalAmount = 125.0,
                    stockReserved = true
                )
            )
            db.orderDao().insertOrderItems(
                listOf(
                    OrderItemEntity(
                        orderId = order1Id,
                        productId = pTomato,
                        productNameSnapshot = "Country Tomato",
                        unitSnapshot = "kg",
                        unitPriceSnapshot = 25.0,
                        quantity = 5.0,
                        lineTotal = 125.0
                    )
                )
            )
            // Reflect reserved stock for demo order
            db.productDao().reserveStock(pTomato, 5.0)

            val order2Id = db.orderDao().insertOrder(
                OrderEntity(
                    bookingCode = "FD-1002",
                    customerId = customerId,
                    farmerId = farmer2Id,
                    status = OrderStatus.BOOKING_REQUESTED,
                    pickupDate = today,
                    arrivalTime = "04:00 PM",
                    customerNotes = "DEMO order: Please select slightly firm mangoes.",
                    totalAmount = 190.0,
                    stockReserved = false
                )
            )
            db.orderDao().insertOrderItems(
                listOf(
                    OrderItemEntity(
                        orderId = order2Id,
                        productId = pMango,
                        productNameSnapshot = "Badami Mango",
                        unitSnapshot = "kg",
                        unitPriceSnapshot = 95.0,
                        quantity = 2.0,
                        lineTotal = 190.0
                    )
                )
            )

            // Seed welcome notifications
            db.notificationDao().insert(
                NotificationEntity(
                    userId = customerProfileId,
                    titleEn = "Your Order is Ready for Pickup! [DEMO]",
                    messageEn = "Booking FD-1001 at Kaveri Organic Farm is packed. Open Google Maps to navigate to the farm.",
                    titleKn = "ನಿಮ್ಮ ಆರ್ಡರ್ ಪಡೆಯಲು ಸಿದ್ಧವಾಗಿದೆ! [DEMO]",
                    messageKn = "ಕಾವೇರಿ ಸಾವಯವ ಫಾರ್ಮ್‌ನಲ್ಲಿ ಬುಕಿಂಗ್ FD-1001 ಸಿದ್ಧವಾಗಿದೆ.",
                    relatedOrderId = order1Id,
                    category = "PICKUP"
                )
            )
            db.notificationDao().insert(
                NotificationEntity(
                    userId = farmer1ProfileId,
                    titleEn = "Booking FD-1001 marked Ready for Pickup",
                    messageEn = "Ananya Rao is scheduled to arrive at 10:30 AM for farm pickup.",
                    titleKn = "ಬುಕಿಂಗ್ FD-1001 ಪಡೆಯಲು ಸಿದ್ಧವಾಗಿದೆ",
                    messageKn = "ಅನನ್ಯ ರಾವ್ ಬೆಳಿಗ್ಗೆ 10:30 ಕ್ಕೆ ಫಾರ್ಮ್‌ಗೆ ಬರಲಿದ್ದಾರೆ.",
                    relatedOrderId = order1Id,
                    category = "PICKUP"
                )
            )
            db.notificationDao().insert(
                NotificationEntity(
                    userId = farmer2ProfileId,
                    titleEn = "New Booking Request FD-1002",
                    messageEn = "Ananya Rao requested 2 kg Badami Mango for pickup at 04:00 PM.",
                    titleKn = "ಹೊಸ ಬುಕಿಂಗ್ ಕೋರಿಕೆ FD-1002",
                    messageKn = "ಅನನ್ಯ ರಾವ್ 2 ಕೆಜಿ ಬಾದಾಮಿ ಮಾವು ಬುಕ್ ಮಾಡಿದ್ದಾರೆ.",
                    relatedOrderId = order2Id,
                    category = "BOOKING"
                )
            )

            // Seed a demo review
            db.reviewDao().insert(
                ReviewEntity(
                    orderId = order1Id,
                    customerId = customerId,
                    farmerId = farmer1Id,
                    rating = 5,
                    comment = "DEMO Review: Fresh country tomatoes straight from the vine and friendly farm pickup!",
                    isComplaint = false
                )
            )
        }
    }
}
