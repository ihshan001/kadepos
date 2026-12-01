package com.example.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Real migrations, one per schema version.
 *
 * Until now the database was built with `fallbackToDestructiveMigration`, which
 * silently drops every table whenever the version number changes. That is
 * survivable while the app is only on our own phones; it would destroy a real
 * shop's entire sales history, credit book and product list the first time they
 * installed an update. Nothing here is clever - it is just the difference
 * between an update and a disaster.
 *
 * Rules for adding one:
 *  - Never edit a migration that has shipped. Add the next one instead.
 *  - `ALTER TABLE ... ADD COLUMN` must supply a NOT NULL default that matches
 *    the Kotlin default exactly, or Room's schema validation will reject it.
 *  - Text columns are `TEXT NOT NULL DEFAULT ''`, booleans are
 *    `INTEGER NOT NULL DEFAULT 0/1`, money is `REAL NOT NULL DEFAULT 0.0`.
 *    Room maps Kotlin `Boolean` to INTEGER and `Double` to REAL; using any
 *    other affinity will fail validation even though SQLite itself allows it.
 */

/**
 * v1 -> v2. The rebrand from "The System" to Arro-POS.
 *
 * Adds shop-type isolation, real printer hardware fields, the signed-in staff
 * record, and the audit log table. The v1 database also shipped with demo
 * defaults baked into the entity ("ABC Stores", a fake phone number, a fake
 * printer); those were only *defaults* for new rows, so no data rewriting is
 * needed here - the setup flow overwrites them.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // --- business_profile: shop type + real printer configuration ---
        db.execSQL("ALTER TABLE business_profile ADD COLUMN shopTypeKey TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN printerAddress TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN printerConnectionType TEXT NOT NULL DEFAULT 'NONE'")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN printerPort INTEGER NOT NULL DEFAULT 9100")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN activeStaffRole TEXT NOT NULL DEFAULT 'Owner'")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN requirePinOnOpen INTEGER NOT NULL DEFAULT 0")

        // --- products: which shop type owns this item ---
        db.execSQL("ALTER TABLE products ADD COLUMN shopType TEXT NOT NULL DEFAULT ''")

        // --- the audit log is new in v2 ---
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS audit_log (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                staffId INTEGER NOT NULL DEFAULT 0,
                staffName TEXT NOT NULL DEFAULT '',
                action TEXT NOT NULL,
                description TEXT NOT NULL,
                amount REAL NOT NULL DEFAULT 0.0,
                reference TEXT NOT NULL DEFAULT '',
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

/**
 * v2 -> v3. Role-based access control and the bill designer.
 *
 * Staff rows gain per-person permission overrides; the profile gains the
 * receipt-design switches.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // --- staff: per-person permission tweaks on top of the role ---
        db.execSQL("ALTER TABLE staff ADD COLUMN extraPermissions TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE staff ADD COLUMN revokedPermissions TEXT NOT NULL DEFAULT ''")

        // --- business_profile: what the printed bill shows ---
        db.execSQL("ALTER TABLE business_profile ADD COLUMN receiptHeaderName TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN receiptHeaderNote TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN receiptShowAddress INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN receiptShowPhone INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN receiptShowDateTime INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN receiptShowCashier INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN receiptShowItemCount INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE business_profile ADD COLUMN receiptReturnNote TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * v3 -> v4. Notifications.
 *
 * Two new tables. `notification_settings` is seeded with a single row so the
 * app never has to special-case "no settings yet" on the hot path of
 * completing a sale.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notifications (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                type TEXT NOT NULL,
                title TEXT NOT NULL,
                body TEXT NOT NULL,
                amount REAL NOT NULL DEFAULT 0.0,
                actorName TEXT NOT NULL DEFAULT '',
                reference TEXT NOT NULL DEFAULT '',
                timestamp INTEGER NOT NULL,
                isRead INTEGER NOT NULL DEFAULT 0,
                importance TEXT NOT NULL DEFAULT 'NORMAL'
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notification_settings (
                id INTEGER PRIMARY KEY NOT NULL,
                enabled INTEGER NOT NULL DEFAULT 1,
                enabledKeys TEXT NOT NULL DEFAULT '',
                largeSaleThreshold REAL NOT NULL DEFAULT 10000.0,
                largeDiscountThreshold REAL NOT NULL DEFAULT 500.0,
                quietHoursEnabled INTEGER NOT NULL DEFAULT 0,
                quietFromHour INTEGER NOT NULL DEFAULT 21,
                quietToHour INTEGER NOT NULL DEFAULT 7
            )
            """.trimIndent()
        )
        // Seed the defaults an existing shop should wake up with. These keys
        // mirror the enum defaults; a unit test fails if the two ever drift.
        db.execSQL(
            """
            INSERT OR IGNORE INTO notification_settings
                (id, enabled, enabledKeys, largeSaleThreshold, largeDiscountThreshold,
                 quietHoursEnabled, quietFromHour, quietToHour)
            VALUES (1, 1, '$DEFAULT_NOTIFICATION_KEYS', 10000.0, 500.0, 0, 21, 7)
            """.trimIndent()
        )
    }
}

/**
 * v4 -> v5. The cash drawer becomes optional.
 *
 * Existing shops were already using the drawer screens before it was a choice,
 * so they migrate with it ON. Only brand new shops default to off (the entity
 * default), which is why this value deliberately differs from the Kotlin
 * default - it preserves what the shop already had.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE business_profile ADD COLUMN cashDrawerEnabled INTEGER NOT NULL DEFAULT 1")
    }
}

/**
 * v5 -> v6. Flexible product catalogue.
 *
 * Products get a proper sub-category path, a small "variants" definitions box,
 * and enough parent/child hints to turn a variation into its own stock line
 * without editing the table again. Everything ships with defaults so existing
 * rows keep working untouched.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Helper functions are top-level in this file, so calling them before
        // their declaration is fine in Kotlin. Making ALTERs conditional is
        // deliberately defensive: a corrupted/partial upgrade can never turn
        // into a repeat-column crash at app launch.
        addColumnIfMissing(db, "products", "subCategory", "ALTER TABLE products ADD COLUMN subCategory TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "products", "variants", "ALTER TABLE products ADD COLUMN variants TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "products", "parentProductId", "ALTER TABLE products ADD COLUMN parentProductId INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "products", "isVariant", "ALTER TABLE products ADD COLUMN isVariant INTEGER NOT NULL DEFAULT 0")
    }
}

/** Column names of a table, used to keep a migration idempotent. */
private fun columnNames(db: SupportSQLiteDatabase, table: String): Set<String> {
    val columns = mutableSetOf<String>()
    val cursor = db.query("PRAGMA table_info($table)") ?: return emptySet()
    cursor.use { c ->
        val nameIndex = c.getColumnIndex("name")
        while (c.moveToNext()) {
            columns.add(c.getString(nameIndex))
        }
    }
    return columns
}

/** Adds a column when an older install is missing it. Never drops or rewrites. */
private fun addColumnIfMissing(db: SupportSQLiteDatabase, table: String, column: String, ddl: String) {
    if (column !in columnNames(db, table)) {
        db.execSQL(ddl)
    }
}

/** True when a table exists in the database. */
private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean =
    columnNames(db, table).isNotEmpty()

/**
 * v6 -> v7. Keep supplier and purchase rows readable even after an older
 * install that predates their richer fields. Products already got their
 * flexible catalogue in 5->6; this closes the same gap on the buy side.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        if (!tableExists(db, "suppliers")) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS suppliers (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    contactPerson TEXT NOT NULL DEFAULT '',
                    phone TEXT NOT NULL DEFAULT '',
                    email TEXT NOT NULL DEFAULT '',
                    address TEXT NOT NULL DEFAULT '',
                    outstandingBalance REAL NOT NULL DEFAULT 0.0,
                    totalPurchased REAL NOT NULL DEFAULT 0.0,
                    purchaseCount INTEGER NOT NULL DEFAULT 0,
                    notes TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
        } else {
            addColumnIfMissing(db, "suppliers", "name", "ALTER TABLE suppliers ADD COLUMN name TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "suppliers", "contactPerson", "ALTER TABLE suppliers ADD COLUMN contactPerson TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "suppliers", "phone", "ALTER TABLE suppliers ADD COLUMN phone TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "suppliers", "email", "ALTER TABLE suppliers ADD COLUMN email TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "suppliers", "address", "ALTER TABLE suppliers ADD COLUMN address TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "suppliers", "outstandingBalance", "ALTER TABLE suppliers ADD COLUMN outstandingBalance REAL NOT NULL DEFAULT 0.0")
            addColumnIfMissing(db, "suppliers", "totalPurchased", "ALTER TABLE suppliers ADD COLUMN totalPurchased REAL NOT NULL DEFAULT 0.0")
            addColumnIfMissing(db, "suppliers", "purchaseCount", "ALTER TABLE suppliers ADD COLUMN purchaseCount INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "suppliers", "notes", "ALTER TABLE suppliers ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
        }

        if (!tableExists(db, "purchases")) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS purchases (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    supplierId INTEGER,
                    supplierName TEXT NOT NULL DEFAULT 'Local Supplier',
                    invoiceNumber TEXT NOT NULL DEFAULT '',
                    timestamp INTEGER NOT NULL,
                    totalAmount REAL NOT NULL,
                    paidAmount REAL NOT NULL,
                    dueAmount REAL NOT NULL DEFAULT 0.0,
                    paymentStatus TEXT NOT NULL DEFAULT 'PAID',
                    itemsCount INTEGER NOT NULL DEFAULT 0,
                    notes TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
        } else {
            addColumnIfMissing(db, "purchases", "supplierId", "ALTER TABLE purchases ADD COLUMN supplierId INTEGER")
            addColumnIfMissing(db, "purchases", "supplierName", "ALTER TABLE purchases ADD COLUMN supplierName TEXT NOT NULL DEFAULT 'Local Supplier'")
            addColumnIfMissing(db, "purchases", "invoiceNumber", "ALTER TABLE purchases ADD COLUMN invoiceNumber TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "purchases", "timestamp", "ALTER TABLE purchases ADD COLUMN timestamp INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "purchases", "totalAmount", "ALTER TABLE purchases ADD COLUMN totalAmount REAL NOT NULL DEFAULT 0.0")
            addColumnIfMissing(db, "purchases", "paidAmount", "ALTER TABLE purchases ADD COLUMN paidAmount REAL NOT NULL DEFAULT 0.0")
            addColumnIfMissing(db, "purchases", "dueAmount", "ALTER TABLE purchases ADD COLUMN dueAmount REAL NOT NULL DEFAULT 0.0")
            addColumnIfMissing(db, "purchases", "paymentStatus", "ALTER TABLE purchases ADD COLUMN paymentStatus TEXT NOT NULL DEFAULT 'PAID'")
            addColumnIfMissing(db, "purchases", "itemsCount", "ALTER TABLE purchases ADD COLUMN itemsCount INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "purchases", "notes", "ALTER TABLE purchases ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
        }

        if (!tableExists(db, "purchase_items")) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS purchase_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    purchaseId INTEGER NOT NULL,
                    productId INTEGER NOT NULL,
                    productName TEXT NOT NULL,
                    quantity REAL NOT NULL,
                    costPrice REAL NOT NULL,
                    lineTotal REAL NOT NULL
                )
                """.trimIndent()
            )
        } else {
            addColumnIfMissing(db, "purchase_items", "purchaseId", "ALTER TABLE purchase_items ADD COLUMN purchaseId INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "purchase_items", "productId", "ALTER TABLE purchase_items ADD COLUMN productId INTEGER NOT NULL DEFAULT 0")
            addColumnIfMissing(db, "purchase_items", "productName", "ALTER TABLE purchase_items ADD COLUMN productName TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "purchase_items", "quantity", "ALTER TABLE purchase_items ADD COLUMN quantity REAL NOT NULL DEFAULT 0.0")
            addColumnIfMissing(db, "purchase_items", "costPrice", "ALTER TABLE purchase_items ADD COLUMN costPrice REAL NOT NULL DEFAULT 0.0")
            addColumnIfMissing(db, "purchase_items", "lineTotal", "ALTER TABLE purchase_items ADD COLUMN lineTotal REAL NOT NULL DEFAULT 0.0")
        }
    }
}

/**
 * v7 -> v8. Staff members get their own Gmail for cloud backup.
 *
 * A cashier should never need the owner's Google password. Each staff row gains
 * an optional email so the team's accounts can be linked to the owner's main
 * Gmail for the shared Drive backup, while each phone still signs in with the
 * person's own account.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE staff ADD COLUMN email TEXT NOT NULL DEFAULT ''")
    }
}


/**
 * v8 -> v9. Indexes, and an honest invoice number.
 *
 * Everything in the app was doing full table scans: the Sell screen loaded the
 * whole sales table to add up today, the stock screen sorted the entire
 * movement ledger, and every product read filtered the catalogue in memory. On
 * a shop that has been trading for a year those tables are large, and the
 * jank was measurable. These indexes are the fix and cost nothing at runtime.
 *
 * `sales.invoiceNumber` also gets a UNIQUE index. It is generated from a
 * per-day sequence now (see CurrencyUtils.nextInvoiceNumber), and the index is
 * what makes a collision impossible rather than merely unlikely - a duplicate
 * bill number would break reprints, returns and any future sync merge.
 *
 * Indexes are created with IF NOT EXISTS because Room's schema validation only
 * compares the resulting schema, and an index added in two steps must not fail
 * on one of them.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Sales: "today", reports and history all order or filter by time.
        db.execSQL("CREATE INDEX IF NOT EXISTS index_sales_timestamp ON sales (timestamp)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_sales_customerId ON sales (customerId)")
        // A bill number must be unique across the shop's whole history.
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_sales_invoiceNumber ON sales (invoiceNumber)"
        )
        // Bill lines are always fetched by their bill.
        db.execSQL("CREATE INDEX IF NOT EXISTS index_sale_items_saleId ON sale_items (saleId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_sale_items_productId ON sale_items (productId)")

        // Catalogue: every read is scoped to a shop type and skips archived rows.
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_products_shopType_isArchived ON products (shopType, isArchived)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_products_barcode ON products (barcode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_products_parentProductId ON products (parentProductId)")

        // Stock ledger: the truth behind every stock figure.
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_stock_movements_productId_timestamp " +
                "ON stock_movements (productId, timestamp)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_movements_timestamp ON stock_movements (timestamp)")

        // Credit book.
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_credit_transactions_customerId_timestamp " +
                "ON credit_transactions (customerId, timestamp)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_credit_transactions_saleId ON credit_transactions (saleId)")

        // Money and operations.
        db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_timestamp ON expenses (timestamp)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_purchases_supplierId ON purchases (supplierId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_purchases_timestamp ON purchases (timestamp)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_purchase_items_purchaseId ON purchase_items (purchaseId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_audit_log_timestamp ON audit_log (timestamp)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_timestamp ON notifications (timestamp)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_cash_movements_shiftId ON cash_movements (shiftId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_customers_name ON customers (name)")
    }
}

/**
 * The notification types switched on for a shop that has never chosen. Kept as
 * a literal because a migration must describe the schema *as it was at that
 * version* - it can never call into current app code, which will keep changing.
 * `NotificationDefaultsTest` fails if this drifts from the enum.
 */
const val DEFAULT_NOTIFICATION_KEYS: String =
    "LARGE_SALE,REFUND_ISSUED,PRICE_CHANGED,DISCOUNT_GIVEN,LOW_STOCK,OUT_OF_STOCK," +
        "CREDIT_GIVEN,CREDIT_LIMIT,DAY_CLOSED,CASH_SHORTAGE,PERMISSION_BLOCKED"

/** Every migration, in order. Registered on the database builder. */
val ALL_MIGRATIONS: Array<Migration> = arrayOf(
    MIGRATION_1_2,
    MIGRATION_2_3,
    MIGRATION_3_4,
    MIGRATION_4_5,
    MIGRATION_5_6,
    MIGRATION_6_7,
    MIGRATION_7_8,
    MIGRATION_8_9
)
