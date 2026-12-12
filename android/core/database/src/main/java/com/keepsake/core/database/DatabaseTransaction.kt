package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Transaction

/**
 * Transactions that host a block. Room runs the block through its connection
 * manager, so DAO calls made inside it join the same transaction on both the
 * framework helper and the bundled SQLite driver. The legacy
 * androidx.room.withTransaction extension instead opens a transaction from a
 * SupportSQLiteOpenHelper, which does not exist when a SQLiteDriver is set.
 * Room cannot generate a generic override, so the typed variants are explicit.
 */
@Dao
interface TransactionDao {
    @Transaction
    suspend fun run(block: suspend () -> Unit) {
        block()
    }

    @Transaction
    suspend fun runForBoolean(block: suspend () -> Boolean): Boolean = block()

    @Transaction
    suspend fun runForCount(block: suspend () -> Int): Int = block()

    @Transaction
    suspend fun runForString(block: suspend () -> String?): String? = block()
}

/** Public entry for another module that must commit local rows and sync state together. */
suspend fun AppDatabase.inTransaction(block: suspend () -> Unit) {
    transactionDao().run(block)
}

internal suspend fun AppDatabase.writeTransaction(block: suspend () -> Unit) {
    transactionDao().run(block)
}

internal suspend fun AppDatabase.writeTransactionResult(block: suspend () -> Boolean): Boolean =
    transactionDao().runForBoolean(block)

internal suspend fun AppDatabase.writeTransactionCount(block: suspend () -> Int): Int =
    transactionDao().runForCount(block)

internal suspend fun AppDatabase.writeTransactionValue(block: suspend () -> String?): String? =
    transactionDao().runForString(block)
