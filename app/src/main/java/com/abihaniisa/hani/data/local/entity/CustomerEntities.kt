package com.abihaniisa.hani.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val businessOrTag: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class LedgerEntryType {
    GOODS_COLLECTED,
    PAYMENT_RECEIVED
}

@Entity(
    tableName = "ledger_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId"), Index("settlementPeriodId")]
)
data class LedgerTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val type: LedgerEntryType,
    val amount: Double,
    val description: String,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val settlementPeriodId: Long? = null // null = current active period; non-null = archived settled period
)

@Entity(
    tableName = "settlement_periods",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId")]
)
data class SettlementPeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val periodLabel: String,
    val totalGoods: Double,
    val totalPayments: Double,
    val closingBalance: Double,
    val settledAt: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(
    tableName = "customer_memories",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId")]
)
data class CustomerMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val fieldName: String,
    val fieldValue: String,
    val updatedAt: Long = System.currentTimeMillis()
)
