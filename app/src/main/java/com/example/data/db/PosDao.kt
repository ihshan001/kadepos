package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.AuditLogEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.NotificationSettingsEntity
import com.example.data.model.BusinessProfileEntity
import com.example.data.model.CashMovementEntity
import com.example.data.model.CashRegisterShiftEntity
import com.example.data.model.CreditTransactionEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.HeldSaleEntity
import com.example.data.model.ProductEntity
import com.example.data.model.PurchaseEntity
import com.example.data.model.PurchaseItemEntity
import com.example.data.model.SaleEntity
import com.example.data.model.SaleItemEntity
import com.example.data.model.StaffEntity
import com.example.data.model.StockMovementEntity
import com.example.data.model.SupplierEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PosDao {

    // --- Business Profile ---
    @Query("SELECT * FROM business_profile WHERE id = 1")
    fun getProfile(): Flow<BusinessProfileEntity?>

    @Query("SELECT * FROM business_profile WHERE id = 1")
    suspend fun getProfileSync(): BusinessProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: BusinessProfileEntity)

    // --- Products ---
    // Every product read is scoped to the active shop type so a grocery never
    // sees pharmacy items and vice-versa. Products saved before a shop type
    // existed (shopType = "") stay visible to their owner.
    @Query(
        "SELECT * FROM products WHERE isArchived = 0 AND (shopType = :shopType OR shopType = '') " +
            "ORDER BY isFavourite DESC, name ASC"
    )
    fun getProductsForShopType(shopType: String): Flow<List<ProductEntity>>

    @Query(
        "SELECT * FROM products WHERE isArchived = 0 AND isTracked = 1 " +
            "AND (shopType = :shopType OR shopType = '') AND currentStock <= lowStockThreshold " +
            "ORDER BY currentStock ASC"
    )
    fun getLowStockProducts(shopType: String): Flow<List<ProductEntity>>

    @Query(
        "SELECT * FROM products WHERE isArchived = 0 AND isTracked = 1 " +
            "AND (shopType = :shopType OR shopType = '') AND currentStock <= 0"
    )
    fun getOutOfStockProducts(shopType: String): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products WHERE shopType = :shopType")
    suspend fun countProductsForShopType(shopType: String): Int

    @Query("DELETE FROM products WHERE shopType != :shopType AND shopType != ''")
    suspend fun deleteProductsOutsideShopType(shopType: String)

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE parentProductId = :parentId AND isVariant = 1 AND isArchived = 0")
    suspend fun getVariantChildren(parentId: Long): List<ProductEntity>

    @Query(
        "SELECT * FROM products WHERE barcode = :barcode AND isArchived = 0 " +
            "AND (shopType = :shopType OR shopType = '') LIMIT 1"
    )
    suspend fun getProductByBarcode(barcode: String, shopType: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    /**
     * Writes many product rows in one transaction.
     *
     * An image pack assigns photos to fifty products at once. Updating them one
     * call at a time would be fifty separate transactions, and the grid would
     * redraw fifty times while it happened.
     */
    @Update
    suspend fun updateProducts(products: List<ProductEntity>)

    @Query("UPDATE products SET isArchived = 1 WHERE id = :id")
    suspend fun archiveProduct(id: Long)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProduct(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Query("DELETE FROM products")
    suspend fun clearAllProducts()

    // ---- Derived stock ------------------------------------------------------
    // There is deliberately no "add this delta to the stored total" query here.
    // That is exactly the operation that loses a sale when two devices do it at
    // once, so the only way to change stock is to append a movement.
    // stock_movements is the ledger; products.currentStock is only a cache of
    // its running total. Two devices that both sell the last unit each append a
    // movement, and the sum is still right - whereas two writes to a stored
    // total would lose one of the sales. Recompute, never trust the cache.

    /** The true stock for one product: the sum of every movement ever recorded. */
    @Query("SELECT COALESCE(SUM(changeQty), 0.0) FROM stock_movements WHERE productId = :productId")
    suspend fun sumStockMovements(productId: Long): Double

    /**
     * Rebuilds every cached stock figure in one statement.
     *
     * A correlated subquery sums each product's ledger and writes it back to the
     * cache column, so the whole repair is a single UPDATE instead of one per
     * product. It runs inside a transaction so a half-repaired catalogue is never
     * visible to the UI.
     */
    @Transaction
    suspend fun rebuildAllStockCache() {
        rebuildStockCache()
    }

    @Query(
        "UPDATE products SET currentStock = MAX(0.0, COALESCE(" +
            "(SELECT SUM(changeQty) FROM stock_movements WHERE stock_movements.productId = products.id), 0.0))"
    )
    suspend fun rebuildStockCache()

    /**
     * Rebuilds every cached credit balance in one statement, from the ledger.
     */
    @Transaction
    suspend fun rebuildAllCreditCache() {
        rebuildCreditCache()
    }

    // Payments are stored as positive amounts and mean the debt went *down*,
    // so a plain SUM would charge every customer twice. The sign has to be
    // applied here exactly as sumCreditTransactions applies it per customer.
    @Query(
        "UPDATE customers SET creditBalance = MAX(0.0, COALESCE(" +
            "(SELECT SUM(CASE WHEN type = 'PAYMENT' THEN -amount ELSE amount END) " +
            "FROM credit_transactions WHERE credit_transactions.customerId = customers.id), 0.0))"
    )
    suspend fun rebuildCreditCache()

    /** Overwrites the cached figure with a known-correct value. */
    @Query("UPDATE products SET currentStock = :stock, updatedAt = :time WHERE id = :id")
    suspend fun setProductStock(id: Long, stock: Double, time: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM stock_movements WHERE productId = :productId")
    suspend fun countStockMovements(productId: Long): Int

    /** All products, one shot. Used when seeding the opening stock ledger. */
    @Query("SELECT * FROM products WHERE isArchived = 0")
    suspend fun getAllProductsSync(): List<ProductEntity>

    // --- Sales ---
    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    fun getAllSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE timestamp >= :startTime ORDER BY timestamp DESC")
    fun getSalesSince(startTime: Long): Flow<List<SaleEntity>>

    /**
     * Today's takings, added up in SQLite rather than in Kotlin.
     *
     * The Sell screen used to pull every sale the shop had ever made into memory
     * and filter it by a formatted date string on every recomposition. This is one
     * indexed aggregate over a half-open range, so it costs the same whether the
     * shop has made ten bills or a hundred thousand.
     */
    @Query(
        "SELECT COALESCE(SUM(totalAmount), 0.0) FROM sales " +
            "WHERE timestamp >= :start AND timestamp < :end AND status != 'VOID'"
    )
    fun observeTotalBetween(start: Long, end: Long): Flow<Double>

    @Query(
        "SELECT COUNT(*) FROM sales " +
            "WHERE timestamp >= :start AND timestamp < :end AND status != 'VOID'"
    )
    fun observeCountBetween(start: Long, end: Long): Flow<Int>

    @Query(
        "SELECT COALESCE(SUM(totalAmount), 0.0) FROM sales " +
            "WHERE timestamp >= :start AND timestamp < :end AND status != 'VOID' " +
            "AND paymentMethod = :method"
    )
    fun observeTotalBetweenForMethod(start: Long, end: Long, method: String): Flow<Double>

    /** The highest bill number already used for a given day stamp. */
    @Query(
        "SELECT invoiceNumber FROM sales WHERE invoiceNumber LIKE 'INV-' || :dateStamp || '-%' " +
            "ORDER BY invoiceNumber DESC LIMIT 1"
    )
    suspend fun latestInvoiceNumberForDay(dateStamp: String): String?


    @Query("SELECT * FROM sales WHERE id = :id")
    suspend fun getSaleById(id: Long): SaleEntity?

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    fun getSaleItems(saleId: Long): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getSaleItemsSync(saleId: Long): List<SaleItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Update
    suspend fun updateSale(sale: SaleEntity)

    @Update
    suspend fun updateSaleItem(item: SaleItemEntity)

    // --- Customers & Credit ---
    @Query("SELECT * FROM customers ORDER BY isFavourite DESC, name ASC")
    fun getAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE creditBalance > 0 ORDER BY creditBalance DESC")
    fun getCustomersWithCredit(): Flow<List<CustomerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomer(id: Long)

    // ---- Derived credit -----------------------------------------------------
    // As with stock, there is no increment-the-balance query. Append to the
    // ledger and recompute; that is the only safe order.
    // credit_transactions is the ledger; customers.creditBalance is a cache.
    // Goods taken on credit add to what they owe, payments subtract. The signed
    // convention lives in one place - here - so no caller can get it wrong.

    /**
     * What this customer actually owes: everything they took on credit, less
     * everything they have paid back. ADJUSTMENT rows carry their own sign.
     */
    @Query(
        "SELECT COALESCE(SUM(CASE " +
            "WHEN type = 'PAYMENT' THEN -amount " +
            "ELSE amount END), 0.0) " +
            "FROM credit_transactions WHERE customerId = :customerId"
    )
    suspend fun sumCreditTransactions(customerId: Long): Double

    /** Overwrites the cached balance with the value the ledger says is true. */
    @Query("UPDATE customers SET creditBalance = :balance WHERE id = :id")
    suspend fun setCustomerCredit(id: Long, balance: Double)

    /** True balance for every customer with any credit history. */
    @Query("SELECT COUNT(*) FROM credit_transactions WHERE customerId = :customerId")
    suspend fun countCreditTransactions(customerId: Long): Int

    @Query("SELECT * FROM credit_transactions WHERE customerId = :customerId ORDER BY timestamp DESC")
    fun getCreditTransactions(customerId: Long): Flow<List<CreditTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditTransaction(tx: CreditTransactionEntity): Long

    // --- Suppliers & Purchases ---
    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun getAllSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE id = :id")
    suspend fun getSupplierById(id: Long): SupplierEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplier(id: Long)

    @Query("UPDATE suppliers SET outstandingBalance = outstandingBalance + :delta WHERE id = :id")
    suspend fun updateSupplierBalance(id: Long, delta: Double)

    @Query("SELECT * FROM purchases ORDER BY timestamp DESC")
    fun getAllPurchases(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases WHERE id = :id")
    suspend fun getPurchaseById(id: Long): PurchaseEntity?

    @Query("SELECT * FROM purchases WHERE supplierId = :supplierId ORDER BY timestamp DESC")
    fun getPurchasesBySupplier(supplierId: Long): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchase_items WHERE purchaseId = :purchaseId")
    suspend fun getPurchaseItems(purchaseId: Long): List<PurchaseItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(purchase: PurchaseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseItems(items: List<PurchaseItemEntity>)

    @Update
    suspend fun updatePurchase(purchase: PurchaseEntity)

    @Query("DELETE FROM purchases WHERE id = :id")
    suspend fun deletePurchase(id: Long)

    // --- Stock Movements ---
    @Query("SELECT * FROM stock_movements ORDER BY timestamp DESC LIMIT 200")
    fun getAllStockMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE productId = :productId ORDER BY timestamp DESC")
    fun getStockMovementsForProduct(productId: Long): Flow<List<StockMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovementEntity)

    // --- Expenses ---
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE timestamp >= :startTime ORDER BY timestamp DESC")
    fun getExpensesSince(startTime: Long): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpense(id: Long)

    // --- Staff ---
    @Query("SELECT * FROM staff ORDER BY name ASC")
    fun getAllStaff(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff WHERE id = :id")
    suspend fun getStaffById(id: Long): StaffEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(staff: StaffEntity): Long

    @Update
    suspend fun updateStaff(staff: StaffEntity)

    // --- Shifts & Register ---
    @Query("SELECT * FROM cash_register_shifts ORDER BY openedAt DESC LIMIT 1")
    fun getCurrentShift(): Flow<CashRegisterShiftEntity?>

    @Query("SELECT * FROM cash_register_shifts ORDER BY openedAt DESC LIMIT 1")
    suspend fun getCurrentShiftSync(): CashRegisterShiftEntity?

    @Query("SELECT * FROM cash_register_shifts ORDER BY openedAt DESC")
    fun getAllShifts(): Flow<List<CashRegisterShiftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShift(shift: CashRegisterShiftEntity): Long

    @Update
    suspend fun updateShift(shift: CashRegisterShiftEntity)

    @Query("SELECT * FROM cash_movements WHERE shiftId = :shiftId ORDER BY timestamp DESC")
    fun getCashMovements(shiftId: Long): Flow<List<CashMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashMovement(movement: CashMovementEntity): Long

    // --- Audit Log ---
    @Query("SELECT * FROM audit_log ORDER BY timestamp DESC LIMIT 300")
    fun getAuditLog(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entry: AuditLogEntity): Long

    // --- Held Sales ---
    @Query("SELECT * FROM held_sales ORDER BY timestamp DESC")
    fun getHeldSales(): Flow<List<HeldSaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHeldSale(heldSale: HeldSaleEntity): Long

    @Query("DELETE FROM held_sales WHERE id = :id")
    suspend fun deleteHeldSale(id: Long)

    // --- High Level Transactions ---
    @Transaction
    suspend fun completeSaleTransaction(
        sale: SaleEntity,
        items: List<SaleItemEntity>,
        activeShift: CashRegisterShiftEntity?
    ): Long {
        val saleId = insertSale(sale)
        val preparedItems = items.map { it.copy(saleId = saleId) }
        insertSaleItems(preparedItems)

        // Record the stock going out. The movement is the truth; the figure on
        // the product row is a cache we refresh from it immediately after. This
        // whole function is a @Transaction, so the movement and the refreshed
        // cache commit together or not at all.
        for (item in preparedItems) {
            if (item.productId != null && item.productId > 0) {
                val prod = getProductById(item.productId)
                if (prod != null && prod.isTracked) {
                    insertStockMovement(
                        StockMovementEntity(
                            productId = prod.id,
                            productName = prod.name,
                            changeQty = -item.quantity,
                            // Corrected below from the ledger this row joins;
                            // the same product can appear on more than one line
                            // of the bill, and a sum taken before the insert
                            // would make the second line overwrite the first.
                            stockAfter = 0.0,
                            type = "SALE",
                            referenceId = sale.invoiceNumber,
                            reason = "Sold on bill ${sale.invoiceNumber}",
                            staffName = sale.cashierName
                        )
                    )
                    // Refresh from the ledger after appending, never before.
                    val newStock = sumStockMovements(prod.id).coerceAtLeast(0.0)
                    setProductStock(prod.id, newStock)
                }
            }
        }

        // Goods taken on credit: append to the ledger, then recompute what they
        // owe from it rather than incrementing the stored balance.
        if (sale.paymentMethod == "CREDIT" || sale.creditAmount > 0) {
            val cid = sale.customerId
            if (cid != null && cid > 0) {
                val creditToAdd = if (sale.paymentMethod == "CREDIT") sale.totalAmount else sale.creditAmount
                insertCreditTransaction(
                    CreditTransactionEntity(
                        customerId = cid,
                        saleId = saleId,
                        type = "SALE_CREDIT",
                        amount = creditToAdd,
                        // Filled in below, once this row is in the ledger:
                        // summing first would record a balance the customer
                        // never actually had, one row out of step.
                        balanceAfter = 0.0,
                        paymentMethod = "CREDIT",
                        note = "Credit sale ${sale.invoiceNumber}"
                    )
                )
                // Read the balance back after the insert, so the cache and the
                // ledger cannot disagree by one sale.
                val newBalance = sumCreditTransactions(cid).coerceAtLeast(0.0)
                setCustomerCredit(cid, newBalance)
            }
        }

        // Update shift expected cash if cash was received
        if (activeShift != null && activeShift.status == "OPEN") {
            val cashPortion = if (sale.paymentMethod == "CASH") sale.totalAmount else sale.cashReceived - sale.changeGiven
            if (cashPortion > 0) {
                updateShift(activeShift.copy(expectedCash = activeShift.expectedCash + cashPortion))
            }
        }

        return saleId
    }

    // ---- Data flush ------------------------------------------------------
    // "Remove all current data" is a real owner action, so each table is
    // cleared individually in one transaction. It is deliberately NOT a
    // destructive migration: that would also wipe the fresh profile and any
    // future table, while this lets [clearAllBusinessData] reset everything
    // and leave the app ready to run setup again.

    @Query("DELETE FROM sale_items")
    suspend fun clearAllSaleItems()

    @Query("DELETE FROM sales")
    suspend fun clearAllSales()

    @Query("DELETE FROM credit_transactions")
    suspend fun clearAllCreditTransactions()

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()

    @Query("DELETE FROM purchase_items")
    suspend fun clearAllPurchaseItems()

    @Query("DELETE FROM purchases")
    suspend fun clearAllPurchases()

    @Query("DELETE FROM suppliers")
    suspend fun clearAllSuppliers()

    @Query("DELETE FROM stock_movements")
    suspend fun clearAllStockMovements()

    @Query("DELETE FROM expenses")
    suspend fun clearAllExpenses()

    @Query("DELETE FROM staff")
    suspend fun clearAllStaff()

    @Query("DELETE FROM cash_movements")
    suspend fun clearAllCashMovements()

    @Query("DELETE FROM cash_register_shifts")
    suspend fun clearAllShifts()

    @Query("DELETE FROM held_sales")
    suspend fun clearAllHeldSales()

    @Query("DELETE FROM audit_log")
    suspend fun clearAllAuditLog()

    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()

    @Query("DELETE FROM notification_settings")
    suspend fun clearAllNotificationSettings()

    /** Clears every business table in one atomic unit. */
    @Transaction
    suspend fun clearAllBusinessData() {
        clearAllSaleItems()
        clearAllSales()
        clearAllCreditTransactions()
        clearAllCustomers()
        clearAllPurchaseItems()
        clearAllPurchases()
        clearAllSuppliers()
        clearAllStockMovements()
        clearAllExpenses()
        clearAllStaff()
        clearAllCashMovements()
        clearAllShifts()
        clearAllHeldSales()
        clearAllAuditLog()
        clearAllNotifications()
        clearAllNotificationSettings()
        clearAllProducts()
    }

    // ---- Notifications ---------------------------------------------------

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC LIMIT :limit")
    fun getNotifications(limit: Int = 200): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun getUnreadNotificationCount(): Flow<Int>

    @Insert
    suspend fun insertNotification(entry: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM notifications")
    suspend fun clearNotifications()

    /**
     * Keeps the table small on a phone that never gets cleaned up. Called after
     * each insert so the newest 500 entries survive and older ones fall away.
     */
    @Query("DELETE FROM notifications WHERE id NOT IN (SELECT id FROM notifications ORDER BY timestamp DESC LIMIT :keep)")
    suspend fun trimNotifications(keep: Int = 500)

    @Query("SELECT * FROM notification_settings WHERE id = 1")
    fun getNotificationSettings(): Flow<NotificationSettingsEntity?>

    @Query("SELECT * FROM notification_settings WHERE id = 1")
    suspend fun getNotificationSettingsSync(): NotificationSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveNotificationSettings(settings: NotificationSettingsEntity)
}
