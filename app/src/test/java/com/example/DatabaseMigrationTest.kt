package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.entities.TransactionEntity
import com.example.data.db.entities.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun createV1Database(dbName: String) {
        val config = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Create V1 tables
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `users` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`email` TEXT NOT NULL, " +
                                "`passwordHash` TEXT NOT NULL, " +
                                "`fullName` TEXT NOT NULL, " +
                                "`isEmailVerified` INTEGER NOT NULL, " +
                                "`securityPin` TEXT, " +
                                "`createdAt` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `transactions` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`type` TEXT NOT NULL, " +
                                "`totalAmount` REAL NOT NULL, " +
                                "`timestamp` INTEGER NOT NULL, " +
                                "`category` TEXT NOT NULL, " +
                                "`notes` TEXT NOT NULL, " +
                                "`notes500Count` INTEGER NOT NULL, " +
                                "`notes1000Count` INTEGER NOT NULL, " +
                                "`notes5000Count` INTEGER NOT NULL, " +
                                "`userId` INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `backup_account` (" +
                                "`id` INTEGER PRIMARY KEY NOT NULL, " +
                                "`email` TEXT NOT NULL, " +
                                "`googleAccountId` TEXT, " +
                                "`isOAuthVerified` INTEGER NOT NULL, " +
                                "`isOtpVerified` INTEGER NOT NULL, " +
                                "`driveFolderId` TEXT, " +
                                "`driveFolderName` TEXT NOT NULL, " +
                                "`autoBackupEnabled` INTEGER NOT NULL, " +
                                "`backupFrequency` TEXT NOT NULL, " +
                                "`lastBackupTimestamp` INTEGER, " +
                                "`nextBackupTimestamp` INTEGER, " +
                                "`lastBackupStatus` TEXT NOT NULL)"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `backup_records` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`fileName` TEXT NOT NULL, " +
                                "`cloudFileId` TEXT NOT NULL, " +
                                "`timestamp` INTEGER NOT NULL, " +
                                "`recordCount` INTEGER NOT NULL, " +
                                "`sizeBytes` INTEGER NOT NULL, " +
                                "`status` TEXT NOT NULL, " +
                                "`accountEmail` TEXT NOT NULL)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase

        // Insert sample financial data in V1
        db.execSQL(
            "INSERT INTO users (id, email, passwordHash, fullName, isEmailVerified, securityPin, createdAt) " +
                    "VALUES (1, 'owner@example.com', 'hash_abc123', 'Owner Account', 1, '1234', 1600000000000)"
        )
        db.execSQL(
            "INSERT INTO transactions (id, type, totalAmount, timestamp, category, notes, notes500Count, notes1000Count, notes5000Count, userId) " +
                    "VALUES (1, 'INCOME', 15500.0, 1690000000000, 'Denomination Income', 'Daily sales cash counter', 1, 5, 2, 1)"
        )
        db.execSQL(
            "INSERT INTO transactions (id, type, totalAmount, timestamp, category, notes, notes500Count, notes1000Count, notes5000Count, userId) " +
                    "VALUES (2, 'EXPENSE', 3200.0, 1690050000000, 'Supplies', 'Packaging boxes and tape', 0, 0, 0, 1)"
        )
        db.close()
    }

    private fun createV2Database(dbName: String) {
        createV1Database(dbName)
        val config = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {}
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    AppDatabase.MIGRATION_1_2.migrate(db)
                }
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase
        db.close()
    }

    @Test
    fun testMigration1To2PreservesDataAndCreatesIndexes() {
        val dbName = "test_migration_1_2.db"
        context.deleteDatabase(dbName)
        createV1Database(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        AppDatabase.MIGRATION_1_2.migrate(db)
                    }
                })
                .build()
        )
        val db = helper.writableDatabase

        // Verify transactions index
        val cursorIndices = db.query("PRAGMA index_list('transactions')")
        var foundTimestampIndex = false
        while (cursorIndices.moveToNext()) {
            val name = cursorIndices.getString(cursorIndices.getColumnIndexOrThrow("name"))
            if (name == "index_transactions_timestamp") {
                foundTimestampIndex = true
            }
        }
        cursorIndices.close()
        assertTrue("Expected index_transactions_timestamp on transactions", foundTimestampIndex)

        // Verify financial data integrity
        val txCursor = db.query("SELECT * FROM transactions WHERE id = 1")
        assertTrue(txCursor.moveToFirst())
        assertEquals("INCOME", txCursor.getString(txCursor.getColumnIndexOrThrow("type")))
        assertEquals(15500.0, txCursor.getDouble(txCursor.getColumnIndexOrThrow("totalAmount")), 0.001)
        assertEquals(1690000000000L, txCursor.getLong(txCursor.getColumnIndexOrThrow("timestamp")))
        assertEquals("Denomination Income", txCursor.getString(txCursor.getColumnIndexOrThrow("category")))
        assertEquals("Daily sales cash counter", txCursor.getString(txCursor.getColumnIndexOrThrow("notes")))
        assertEquals(1, txCursor.getInt(txCursor.getColumnIndexOrThrow("notes500Count")))
        assertEquals(5, txCursor.getInt(txCursor.getColumnIndexOrThrow("notes1000Count")))
        assertEquals(2, txCursor.getInt(txCursor.getColumnIndexOrThrow("notes5000Count")))
        assertEquals(1L, txCursor.getLong(txCursor.getColumnIndexOrThrow("userId")))
        txCursor.close()

        db.close()
    }

    @Test
    fun testMigrationFromV1ToLatestV3RoomDatabase() = runBlocking {
        val dbName = "test_migration_v1_to_v3.db"
        context.deleteDatabase(dbName)
        createV1Database(dbName)

        // Open directly with Room at version 3 with all migrations
        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .build()

        val transactions = roomDb.transactionDao().getAllTransactionsList()
        assertEquals(2, transactions.size)

        val tx1 = transactions.first { it.id == 1L }
        assertEquals(TransactionType.INCOME, tx1.type)
        assertEquals(15500.0, tx1.totalAmount, 0.001)
        assertEquals(1690000000000L, tx1.timestamp)
        assertEquals("Denomination Income", tx1.category)
        assertEquals("Daily sales cash counter", tx1.notes)
        assertEquals(1, tx1.notes500Count)
        assertEquals(5, tx1.notes1000Count)
        assertEquals(2, tx1.notes5000Count)
        assertEquals(1L, tx1.userId)

        val tx2 = transactions.first { it.id == 2L }
        assertEquals(TransactionType.EXPENSE, tx2.type)
        assertEquals(3200.0, tx2.totalAmount, 0.001)
        assertEquals("Supplies", tx2.category)
        assertEquals("Packaging boxes and tape", tx2.notes)

        // Verify Room user access
        val user = roomDb.userDao().getUserById(1L)
        assertNotNull(user)
        assertEquals("owner@example.com", user?.email)
        assertEquals("Owner Account", user?.fullName)

        // Verify Room can insert new notifications and transactions without schema mismatch
        val newTxId = roomDb.transactionDao().insertTransaction(
            TransactionEntity(
                type = TransactionType.INCOME,
                totalAmount = 5000.0,
                category = "Cash Sale",
                notes = "Customer walk-in",
                notes5000Count = 1
            )
        )
        assertTrue(newTxId > 0)

        roomDb.close()
    }

    @Test
    fun testMigrationFromV2ToLatestV3RoomDatabase() = runBlocking {
        val dbName = "test_migration_v2_to_v3.db"
        context.deleteDatabase(dbName)
        createV2Database(dbName)

        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .build()

        val transactions = roomDb.transactionDao().getAllTransactionsList()
        assertEquals(2, transactions.size)
        assertEquals(15500.0, transactions.first { it.id == 1L }.totalAmount, 0.001)

        roomDb.close()
    }

    @Test
    fun testFreshInstallAndSchemaValidation() = runBlocking {
        val dbName = "test_fresh_install_v3.db"
        context.deleteDatabase(dbName)

        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .build()

        // Fresh install inserts and queries
        val txId = roomDb.transactionDao().insertTransaction(
            TransactionEntity(
                type = TransactionType.INCOME,
                totalAmount = 25000.0,
                category = "Investment",
                notes = "Initial capital",
                notes5000Count = 5,
                userId = 1L
            )
        )
        assertTrue(txId > 0)

        val txList = roomDb.transactionDao().getAllTransactionsList()
        assertEquals(1, txList.size)
        assertEquals(25000.0, txList[0].totalAmount, 0.001)
        assertEquals(5, txList[0].notes5000Count)

        roomDb.close()
    }

    @Test
    fun testNotificationIndexesCreatedInPragma() {
        val dbName = "test_notification_indices.db"
        context.deleteDatabase(dbName)
        createV1Database(dbName)

        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .build()

        val db = roomDb.openHelper.writableDatabase

        // Verify index_notifications_timestamp and index_notifications_isRead
        val cursorIndices = db.query("PRAGMA index_list('notifications')")
        val indexNames = mutableListOf<String>()
        while (cursorIndices.moveToNext()) {
            indexNames.add(cursorIndices.getString(cursorIndices.getColumnIndexOrThrow("name")))
        }
        cursorIndices.close()

        assertTrue("Expected index_notifications_timestamp", indexNames.contains("index_notifications_timestamp"))
        assertTrue("Expected index_notifications_isRead", indexNames.contains("index_notifications_isRead"))

        // Verify index_transactions_timestamp
        val txIndices = db.query("PRAGMA index_list('transactions')")
        val txIndexNames = mutableListOf<String>()
        while (txIndices.moveToNext()) {
            txIndexNames.add(txIndices.getString(txIndices.getColumnIndexOrThrow("name")))
        }
        txIndices.close()

        assertTrue("Expected index_transactions_timestamp", txIndexNames.contains("index_transactions_timestamp"))

        roomDb.close()
    }
}
