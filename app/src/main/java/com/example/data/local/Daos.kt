package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): ProfileEntity?

    @Query("SELECT COUNT(*) FROM profiles WHERE role = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(profile: ProfileEntity): Long

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("UPDATE profiles SET preferredLanguage = :lang, updatedAt = :now WHERE id = :profileId")
    suspend fun updateLanguage(profileId: Long, lang: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE profiles SET isSuspended = :suspended, updatedAt = :now WHERE id = :profileId")
    suspend fun setSuspended(profileId: Long, suspended: Boolean, now: Long = System.currentTimeMillis())
}

@Dao
interface FarmerDao {
    @Query("SELECT * FROM farmers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FarmerEntity>>

    @Query("SELECT * FROM farmers WHERE profileId = :profileId LIMIT 1")
    fun observeByProfileId(profileId: Long): Flow<FarmerEntity?>

    @Query("SELECT * FROM farmers WHERE profileId = :profileId LIMIT 1")
    suspend fun getByProfileId(profileId: Long): FarmerEntity?

    @Query("SELECT * FROM farmers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FarmerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(farmer: FarmerEntity): Long

    @Update
    suspend fun update(farmer: FarmerEntity)

    @Query("UPDATE farmers SET verificationStatus = :status, verificationNote = :note, updatedAt = :now WHERE id = :farmerId")
    suspend fun updateVerification(farmerId: Long, status: String, note: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE farmers SET preferredLanguage = :lang, updatedAt = :now WHERE id = :farmerId")
    suspend fun updateLanguage(farmerId: Long, lang: String, now: Long = System.currentTimeMillis())
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE profileId = :profileId LIMIT 1")
    fun observeByProfileId(profileId: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE profileId = :profileId LIMIT 1")
    suspend fun getByProfileId(profileId: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(customer: CustomerEntity): Long

    @Update
    suspend fun update(customer: CustomerEntity)
}

@Dao
interface FarmLocationDao {
    @Query("SELECT * FROM farm_locations")
    fun observeAll(): Flow<List<FarmLocationEntity>>

    @Query("SELECT * FROM farm_locations WHERE farmerId = :farmerId LIMIT 1")
    fun observeByFarmerId(farmerId: Long): Flow<FarmLocationEntity?>

    @Query("SELECT * FROM farm_locations WHERE farmerId = :farmerId LIMIT 1")
    suspend fun getByFarmerId(farmerId: Long): FarmLocationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(location: FarmLocationEntity): Long
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM product_categories ORDER BY id ASC")
    fun observeAll(): Flow<List<ProductCategoryEntity>>

    @Query("SELECT * FROM product_categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProductCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: ProductCategoryEntity): Long

    @Update
    suspend fun update(category: ProductCategoryEntity)

    @Delete
    suspend fun delete(category: ProductCategoryEntity)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE farmerId = :farmerId ORDER BY createdAt DESC")
    fun observeByFarmer(farmerId: Long): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity): Long

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("UPDATE products SET availableStock = availableStock - :qty, reservedStock = reservedStock + :qty, updatedAt = :now WHERE id = :productId AND availableStock >= :qty")
    suspend fun reserveStock(productId: Long, qty: Double, now: Long = System.currentTimeMillis()): Int

    @Query("UPDATE products SET availableStock = availableStock + :qty, reservedStock = MAX(0.0, reservedStock - :qty), updatedAt = :now WHERE id = :productId")
    suspend fun releaseStock(productId: Long, qty: Double, now: Long = System.currentTimeMillis())

    @Query("UPDATE products SET reservedStock = MAX(0.0, reservedStock - :qty), updatedAt = :now WHERE id = :productId")
    suspend fun consumeReservedStock(productId: Long, qty: Double, now: Long = System.currentTimeMillis())
}

@Dao
interface MarketPriceDao {
    @Query("SELECT * FROM market_prices ORDER BY marketDate DESC, fetchedAtMillis DESC, commodityName ASC")
    fun observeAll(): Flow<List<MarketPriceEntity>>

    @Query("SELECT * FROM market_prices WHERE LOWER(commodityName) = LOWER(:commodity) ORDER BY marketDate DESC, fetchedAtMillis DESC LIMIT 1")
    suspend fun getLatestForCommodity(commodity: String): MarketPriceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(prices: List<MarketPriceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(price: MarketPriceEntity): Long
}

@Dao
interface MarketUpdateLogDao {
    @Query("SELECT * FROM market_update_logs ORDER BY ranAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<MarketUpdateLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: MarketUpdateLogEntity): Long
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE farmerId = :farmerId ORDER BY createdAt DESC")
    fun observeByFarmer(farmerId: Long): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeByCustomer(customerId: Long): Flow<List<OrderEntity>>

    @Query("SELECT * FROM order_items ORDER BY id ASC")
    fun observeAllItems(): Flow<List<OrderItemEntity>>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    suspend fun getItemsForOrder(orderId: Long): List<OrderItemEntity>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    suspend fun getById(orderId: Long): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrder(order: OrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Update
    suspend fun updateOrder(order: OrderEntity)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeForUser(userId: Long): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: Long)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(review: ReviewEntity): Long

    @Query("UPDATE reviews SET complaintStatus = :status, adminResponse = :response WHERE id = :reviewId")
    suspend fun resolveComplaint(reviewId: Long, status: String, response: String)
}

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items WHERE customerId = :customerId ORDER BY addedAt ASC")
    fun observeForCustomer(customerId: Long): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE customerId = :customerId AND productId = :productId LIMIT 1")
    suspend fun getItem(customerId: Long, productId: Long): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CartItemEntity)

    @Query("UPDATE cart_items SET quantity = :qty WHERE id = :cartItemId")
    suspend fun updateQty(cartItemId: Long, qty: Double)

    @Query("DELETE FROM cart_items WHERE id = :cartItemId")
    suspend fun deleteById(cartItemId: Long)

    @Query("DELETE FROM cart_items WHERE customerId = :customerId")
    suspend fun clearForCustomer(customerId: Long)
}
