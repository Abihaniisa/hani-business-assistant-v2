package com.abihaniisa.hani.data.repository

import androidx.room.withTransaction
import com.abihaniisa.hani.data.local.HaniDatabase
import com.abihaniisa.hani.data.local.entity.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow

class HaniRepository(private val db: HaniDatabase) {
    private val productDao = db.productDao()
    private val customerDao = db.customerDao()
    private val ledgerDao = db.ledgerDao()
    private val memoryDao = db.memoryDao()
    private val gson = Gson()

    // --- Packaging JSON helpers ---
    fun serializeLevels(levels: List<PackagingLevel>): String = gson.toJson(levels)

    fun deserializeLevels(json: String): List<PackagingLevel> {
        return try {
            val type = object : TypeToken<List<PackagingLevel>>() {}.type
            gson.fromJson<List<PackagingLevel>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    // --- Products ---
    fun observeProducts(): Flow<List<ProductEntity>> = productDao.observeAllProducts()

    suspend fun saveProduct(
        id: Long = 0,
        name: String,
        skuOrNote: String,
        totalPurchaseCost: Double,
        currencySymbol: String,
        levels: List<PackagingLevel>
    ) {
        productDao.upsertProduct(
            ProductEntity(
                id = id,
                name = name.trim(),
                skuOrNote = skuOrNote.trim(),
                totalPurchaseCost = totalPurchaseCost,
                currencySymbol = currencySymbol,
                packagingLevelsJson = serializeLevels(levels),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteProduct(product: ProductEntity) = productDao.deleteProduct(product)

    // --- Customers ---
    fun observeCustomers(): Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    fun observeCustomer(id: Long): Flow<CustomerEntity?> = customerDao.observeCustomerById(id)

    suspend fun saveCustomer(customer: CustomerEntity): Long =
        customerDao.upsertCustomer(customer.copy(name = customer.name.trim()))

    suspend fun deleteCustomer(customer: CustomerEntity) = customerDao.deleteCustomer(customer)

    // --- Ledger ---
    fun observeAllTransactions(): Flow<List<LedgerTransactionEntity>> =
        ledgerDao.observeAllTransactions()

    fun observeCustomerTransactions(customerId: Long): Flow<List<LedgerTransactionEntity>> =
        ledgerDao.observeTransactionsForCustomer(customerId)

    fun observeSettlementPeriods(customerId: Long): Flow<List<SettlementPeriodEntity>> =
        ledgerDao.observeSettlementPeriodsForCustomer(customerId)

    suspend fun saveTransaction(tx: LedgerTransactionEntity) {
        ledgerDao.upsertTransaction(tx.copy(description = tx.description.trim()))
    }

    suspend fun deleteTransaction(tx: LedgerTransactionEntity) {
        ledgerDao.deleteTransaction(tx)
    }

    suspend fun settleAccountPeriod(
        customerId: Long,
        periodLabel: String,
        openTransactions: List<LedgerTransactionEntity>,
        note: String,
        carryForwardRemaining: Boolean
    ) {
        if (openTransactions.isEmpty()) return
        val goods = openTransactions
            .filter { it.type == LedgerEntryType.GOODS_COLLECTED }
            .sumOf { it.amount }
        val payments = openTransactions
            .filter { it.type == LedgerEntryType.PAYMENT_RECEIVED }
            .sumOf { it.amount }
        val closingBalance = goods - payments

        db.withTransaction {
            val periodId = ledgerDao.insertSettlementPeriod(
                SettlementPeriodEntity(
                    customerId = customerId,
                    periodLabel = periodLabel.trim().ifEmpty { "Settled Period" },
                    totalGoods = goods,
                    totalPayments = payments,
                    closingBalance = closingBalance,
                    settledAt = System.currentTimeMillis(),
                    note = note.trim()
                )
            )
            ledgerDao.assignOpenTransactionsToPeriod(customerId, periodId)

            if (carryForwardRemaining && kotlin.math.abs(closingBalance) > 0.001) {
                val isDebt = closingBalance > 0
                ledgerDao.upsertTransaction(
                    LedgerTransactionEntity(
                        customerId = customerId,
                        type = if (isDebt) LedgerEntryType.GOODS_COLLECTED else LedgerEntryType.PAYMENT_RECEIVED,
                        amount = kotlin.math.abs(closingBalance),
                        description = "Balance brought forward (${periodLabel.trim()})",
                        notes = "Carried forward upon period settlement",
                        timestamp = System.currentTimeMillis(),
                        settlementPeriodId = null
                    )
                )
            }
        }
    }

    // --- Customer Memory ---
    fun observeAllMemories(): Flow<List<CustomerMemoryEntity>> = memoryDao.observeAllMemories()

    fun observeCustomerMemories(customerId: Long): Flow<List<CustomerMemoryEntity>> =
        memoryDao.observeMemoriesForCustomer(customerId)

    suspend fun saveMemory(memory: CustomerMemoryEntity) {
        memoryDao.upsertMemory(
            memory.copy(
                fieldName = memory.fieldName.trim(),
                fieldValue = memory.fieldValue.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMemory(memory: CustomerMemoryEntity) = memoryDao.deleteMemory(memory)
}
