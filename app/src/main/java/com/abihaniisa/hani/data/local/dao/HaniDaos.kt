package com.abihaniisa.hani.data.local.dao

import androidx.room.*
import com.abihaniisa.hani.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY updatedAt DESC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity): Long

    @Delete
    suspend fun deleteProduct(product: ProductEntity)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id")
    fun observeCustomerById(id: Long): Flow<CustomerEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity): Long

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM ledger_transactions ORDER BY timestamp DESC")
    fun observeAllTransactions(): Flow<List<LedgerTransactionEntity>>

    @Query("SELECT * FROM ledger_transactions WHERE customerId = :customerId ORDER BY timestamp DESC")
    fun observeTransactionsForCustomer(customerId: Long): Flow<List<LedgerTransactionEntity>>

    @Query("SELECT * FROM settlement_periods WHERE customerId = :customerId ORDER BY settledAt DESC")
    fun observeSettlementPeriodsForCustomer(customerId: Long): Flow<List<SettlementPeriodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: LedgerTransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(tx: LedgerTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettlementPeriod(period: SettlementPeriodEntity): Long

    @Query("UPDATE ledger_transactions SET settlementPeriodId = :periodId WHERE customerId = :customerId AND settlementPeriodId IS NULL")
    suspend fun assignOpenTransactionsToPeriod(customerId: Long, periodId: Long)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM customer_memories ORDER BY updatedAt DESC")
    fun observeAllMemories(): Flow<List<CustomerMemoryEntity>>

    @Query("SELECT * FROM customer_memories WHERE customerId = :customerId ORDER BY fieldName COLLATE NOCASE ASC")
    fun observeMemoriesForCustomer(customerId: Long): Flow<List<CustomerMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: CustomerMemoryEntity): Long

    @Delete
    suspend fun deleteMemory(memory: CustomerMemoryEntity)
}
