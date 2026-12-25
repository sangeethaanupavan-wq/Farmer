package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object UserRole {
    const val FARMER = "FARMER"
    const val CUSTOMER = "CUSTOMER"
    const val ADMIN = "ADMIN"
}

object VerificationStatus {
    const val PENDING = "PENDING"
    const val VERIFIED = "VERIFIED"
    const val REJECTED = "REJECTED"
}

object OrderStatus {
    const val BOOKING_REQUESTED = "BOOKING_REQUESTED"
    const val ACCEPTED = "ACCEPTED"
    const val PREPARING_ORDER = "PREPARING_ORDER"
    const val READY_FOR_PICKUP = "READY_FOR_PICKUP"
    const val CUSTOMER_ON_THE_WAY = "CUSTOMER_ON_THE_WAY"
    const val CUSTOMER_ARRIVED = "CUSTOMER_ARRIVED"
    const val ORDER_COLLECTED = "ORDER_COLLECTED"
    const val CANCELLED = "CANCELLED"

    fun labelEn(status: String): String = when (status) {
        BOOKING_REQUESTED -> "Booking Requested"
        ACCEPTED -> "Accepted"
        PREPARING_ORDER -> "Preparing Order"
        READY_FOR_PICKUP -> "Ready for Pickup"
        CUSTOMER_ON_THE_WAY -> "Customer On The Way"
        CUSTOMER_ARRIVED -> "Customer Arrived"
        ORDER_COLLECTED -> "Order Collected"
        CANCELLED -> "Cancelled"
        else -> status
    }

    fun labelKn(status: String): String = when (status) {
        BOOKING_REQUESTED -> "ಬುಕಿಂಗ್ ಕೋರಿಕೆ"
        ACCEPTED -> "ಅಂಗೀಕರಿಸಲಾಗಿದೆ"
        PREPARING_ORDER -> "ಸಿದ್ಧಗೊಳಿಸಲಾಗುತ್ತಿದೆ"
        READY_FOR_PICKUP -> "ಪಡೆಯಲು ಸಿದ್ಧ"
        CUSTOMER_ON_THE_WAY -> "ಗ್ರಾಹಕರು ದಾರಿಯಲ್ಲಿದ್ದಾರೆ"
        CUSTOMER_ARRIVED -> "ಗ್ರಾಹಕರು ತಲುಪಿದ್ದಾರೆ"
        ORDER_COLLECTED -> "ಆರ್ಡರ್ ಸಂಗ್ರಹಿಸಲಾಗಿದೆ"
        CANCELLED -> "ರದ್ದುಗೊಳಿಸಲಾಗಿದೆ"
        else -> status
    }
}

@Entity(
    tableName = "profiles",
    indices = [Index(value = ["email"], unique = true), Index(value = ["mobile"])]
)
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val mobile: String,
    val email: String,
    val passwordHash: String,
    val role: String,
    val preferredLanguage: String = "en", // "en" or "kn"
    val isSuspended: Boolean = false,
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "farmers",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["profileId"], unique = true), Index(value = ["district"]), Index(value = ["village"])]
)
data class FarmerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val farmName: String,
    val farmAddress: String,
    val village: String,
    val district: String,
    val state: String,
    val verificationStatus: String = VerificationStatus.PENDING,
    val verificationNote: String = "",
    val preferredLanguage: String = "en",
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "customers",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["profileId"], unique = true)]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val address: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "farm_locations",
    foreignKeys = [
        ForeignKey(
            entity = FarmerEntity::class,
            parentColumns = ["id"],
            childColumns = ["farmerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["farmerId"], unique = true)]
)
data class FarmLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmerId: Long,
    val latitude: Double?,
    val longitude: Double?,
    val landmark: String = "",
    val isConfigured: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "product_categories",
    indices = [Index(value = ["nameEn"], unique = true)]
)
data class ProductCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameEn: String,
    val nameKn: String,
    val iconKey: String = "eco",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = FarmerEntity::class,
            parentColumns = ["id"],
            childColumns = ["farmerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["farmerId"]), Index(value = ["categoryId"]), Index(value = ["commodityKey"])]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmerId: Long,
    val categoryId: Long,
    val name: String,
    val description: String,
    val unit: String, // "kg", "g", "L", "piece", "bag"
    val sellingPrice: Double,
    val availableStock: Double,
    val reservedStock: Double = 0.0,
    val isAvailable: Boolean = true,
    val imageKey: String = "veg", // "veg", "fruits", "grains", or content:// URI string
    val commodityKey: String = "",
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "market_prices",
    indices = [Index(value = ["commodityName"]), Index(value = ["marketDate"])]
)
data class MarketPriceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val commodityName: String,
    val marketName: String,
    val district: String,
    val state: String,
    val minPricePerKg: Double,
    val maxPricePerKg: Double,
    val modalPricePerKg: Double,
    val unitLabel: String = "kg",
    val marketDate: String, // yyyy-MM-dd
    val fetchedAtMillis: Long = System.currentTimeMillis(),
    val sourceType: String = "DEMO_REFERENCE", // "AGMARKNET_LIVE", "MANUAL_ADMIN", "DEMO_REFERENCE"
    val isLive: Boolean = false
)

@Entity(
    tableName = "market_update_logs",
    indices = [Index(value = ["ranAt"])]
)
data class MarketUpdateLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceName: String,
    val status: String, // "SUCCESS", "FAILED", "UNCONFIGURED"
    val recordsFetched: Int = 0,
    val message: String,
    val ranAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FarmerEntity::class,
            parentColumns = ["id"],
            childColumns = ["farmerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookingCode"], unique = true), Index(value = ["customerId"]), Index(value = ["farmerId"]), Index(value = ["status"])]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingCode: String,
    val customerId: Long,
    val farmerId: Long,
    val status: String = OrderStatus.BOOKING_REQUESTED,
    val pickupDate: String, // yyyy-MM-dd
    val arrivalTime: String, // e.g., "09:30 AM"
    val customerNotes: String = "",
    val rejectionReason: String = "",
    val totalAmount: Double,
    val stockReserved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["orderId"]), Index(value = ["productId"])]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val productId: Long,
    val productNameSnapshot: String,
    val unitSnapshot: String,
    val unitPriceSnapshot: Double,
    val quantity: Double,
    val lineTotal: Double
)

@Entity(
    tableName = "notifications",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"]), Index(value = ["isRead"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val titleEn: String,
    val messageEn: String,
    val titleKn: String = "",
    val messageKn: String = "",
    val relatedOrderId: Long? = null,
    val category: String = "BOOKING", // "BOOKING", "PICKUP", "SYSTEM", "MARKET"
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reviews",
    foreignKeys = [
        ForeignKey(
            entity = FarmerEntity::class,
            parentColumns = ["id"],
            childColumns = ["farmerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["farmerId"]), Index(value = ["customerId"]), Index(value = ["isComplaint"])]
)
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long? = null,
    val customerId: Long,
    val farmerId: Long,
    val rating: Int,
    val comment: String,
    val isComplaint: Boolean = false,
    val complaintStatus: String = "OPEN", // "OPEN", "RESOLVED"
    val adminResponse: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["customerId", "productId"], unique = true), Index(value = ["productId"]), Index(value = ["farmerId"])]
)
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val productId: Long,
    val farmerId: Long,
    val quantity: Double,
    val addedAt: Long = System.currentTimeMillis()
)

// Joined view models for UI convenience
data class FarmerWithDetails(
    val farmer: FarmerEntity,
    val profile: ProfileEntity,
    val location: FarmLocationEntity?
)

data class ProductWithDetails(
    val product: ProductEntity,
    val category: ProductCategoryEntity?,
    val farmer: FarmerEntity,
    val farmerProfile: ProfileEntity,
    val location: FarmLocationEntity?,
    val latestMarketPrice: MarketPriceEntity?
)

data class OrderWithDetails(
    val order: OrderEntity,
    val items: List<OrderItemEntity>,
    val farmer: FarmerEntity,
    val farmerProfile: ProfileEntity,
    val location: FarmLocationEntity?,
    val customer: CustomerEntity,
    val customerProfile: ProfileEntity
)

data class CartItemWithProduct(
    val cartItem: CartItemEntity,
    val product: ProductEntity,
    val farmer: FarmerEntity,
    val farmerProfile: ProfileEntity,
    val location: FarmLocationEntity?
)
