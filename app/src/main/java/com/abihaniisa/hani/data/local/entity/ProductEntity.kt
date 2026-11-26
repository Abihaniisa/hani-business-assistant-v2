package com.abihaniisa.hani.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

data class PackagingLevel(
    val levelName: String,
    val quantityPerParent: Double
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val skuOrNote: String = "",
    val totalPurchaseCost: Double,
    val currencySymbol: String = "₦",
    val packagingLevelsJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)
