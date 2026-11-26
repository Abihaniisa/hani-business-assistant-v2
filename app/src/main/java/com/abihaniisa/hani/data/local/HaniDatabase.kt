package com.abihaniisa.hani.data.local

import android.content.Context
import androidx.room.*
import com.abihaniisa.hani.data.local.dao.*
import com.abihaniisa.hani.data.local.entity.*

class HaniTypeConverters {
    @TypeConverter
    fun fromLedgerEntryType(value: LedgerEntryType): String = value.name

    @TypeConverter
    fun toLedgerEntryType(value: String): LedgerEntryType = LedgerEntryType.valueOf(value)
}

@Database(
    entities = [
        ProductEntity::class,
        CustomerEntity::class,
        LedgerTransactionEntity::class,
        SettlementPeriodEntity::class,
        CustomerMemoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(HaniTypeConverters::class)
abstract class HaniDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun memoryDao(): MemoryDao

    companion object {
        @Volatile
        private var INSTANCE: HaniDatabase? = null

        fun getInstance(context: Context): HaniDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HaniDatabase::class.java,
                    "hani_business_assistant.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
