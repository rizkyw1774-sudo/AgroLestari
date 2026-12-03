package com.agrolestari.gudang.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.agrolestari.gudang.data.model.AutoSnapshotEntity
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.data.model.SyncReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products")
    suspend fun getAllOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ProductEntity)

    @Update
    suspend fun update(item: ProductEntity)

    @Delete
    suspend fun delete(item: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM products")
    suspend fun clearAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM stock_transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<StockTransactionEntity>>

    @Query("SELECT * FROM stock_transactions ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<StockTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: StockTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StockTransactionEntity>)

    @Query("DELETE FROM stock_transactions")
    suspend fun clearAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM sync_reminders")
    fun observeAll(): Flow<List<SyncReminderEntity>>

    @Query("SELECT * FROM sync_reminders")
    suspend fun getAllOnce(): List<SyncReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SyncReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SyncReminderEntity>)

    @Update
    suspend fun update(item: SyncReminderEntity)

    @Query("DELETE FROM sync_reminders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sync_reminders")
    suspend fun clearAll()
}

@Dao
interface SnapshotDao {
    @Query("SELECT * FROM auto_snapshots ORDER BY ts DESC")
    fun observeAll(): Flow<List<AutoSnapshotEntity>>

    @Query("SELECT * FROM auto_snapshots ORDER BY ts DESC")
    suspend fun getAllOnce(): List<AutoSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AutoSnapshotEntity)

    @Query("DELETE FROM auto_snapshots WHERE ts NOT IN (SELECT ts FROM auto_snapshots ORDER BY ts DESC LIMIT 3)")
    suspend fun trimOldKeepThree()
}
