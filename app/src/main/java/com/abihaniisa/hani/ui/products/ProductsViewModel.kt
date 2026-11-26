package com.abihaniisa.hani.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.abihaniisa.hani.data.local.entity.PackagingLevel
import com.abihaniisa.hani.data.local.entity.ProductEntity
import com.abihaniisa.hani.data.repository.HaniRepository
import com.abihaniisa.hani.util.ComputedLevelBreakdown
import com.abihaniisa.hani.util.Formatters
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ProductUiModel(
    val entity: ProductEntity,
    val levels: List<PackagingLevel>,
    val breakdown: List<ComputedLevelBreakdown>
)

class ProductsViewModel(private val repo: HaniRepository) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val products: StateFlow<List<ProductUiModel>> = combine(
        repo.observeProducts(),
        _searchQuery
    ) { entities, query ->
        val trimmed = query.trim().lowercase()
        entities
            .filter {
                trimmed.isEmpty() ||
                    it.name.lowercase().contains(trimmed) ||
                    it.skuOrNote.lowercase().contains(trimmed)
            }
            .map { entity ->
                val levels = repo.deserializeLevels(entity.packagingLevelsJson)
                ProductUiModel(
                    entity = entity,
                    levels = levels,
                    breakdown = Formatters.computePackagingBreakdown(
                        entity.totalPurchaseCost,
                        levels
                    )
                )
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun saveProduct(
        id: Long = 0,
        name: String,
        skuOrNote: String,
        totalPurchaseCost: Double,
        currencySymbol: String,
        levels: List<PackagingLevel>
    ) {
        viewModelScope.launch {
            repo.saveProduct(id, name, skuOrNote, totalPurchaseCost, currencySymbol, levels)
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repo.deleteProduct(product)
        }
    }

    class Factory(private val repo: HaniRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProductsViewModel(repo) as T
    }
}
