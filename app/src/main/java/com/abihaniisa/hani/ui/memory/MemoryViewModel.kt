package com.abihaniisa.hani.ui.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.abihaniisa.hani.data.local.entity.CustomerEntity
import com.abihaniisa.hani.data.local.entity.CustomerMemoryEntity
import com.abihaniisa.hani.data.repository.HaniRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CustomerMemoryWithOwner(
    val memory: CustomerMemoryEntity,
    val customer: CustomerEntity
)

class MemoryViewModel(private val repo: HaniRepository) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val customers: StateFlow<List<CustomerEntity>> = repo.observeCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<CustomerMemoryWithOwner>> = combine(
        repo.observeAllMemories(),
        repo.observeCustomers(),
        _searchQuery
    ) { allMemories, allCustomers, query ->
        val customerMap = allCustomers.associateBy { it.id }
        val q = query.trim().lowercase()
        allMemories.mapNotNull { mem ->
            val owner = customerMap[mem.customerId] ?: return@mapNotNull null
            if (q.isEmpty() ||
                owner.name.lowercase().contains(q) ||
                mem.fieldName.lowercase().contains(q) ||
                mem.fieldValue.lowercase().contains(q)
            ) {
                CustomerMemoryWithOwner(mem, owner)
            } else null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun saveMemory(id: Long = 0, customerId: Long, fieldName: String, fieldValue: String) {
        viewModelScope.launch {
            repo.saveMemory(
                CustomerMemoryEntity(
                    id = id,
                    customerId = customerId,
                    fieldName = fieldName,
                    fieldValue = fieldValue
                )
            )
        }
    }

    fun deleteMemory(memory: CustomerMemoryEntity) {
        viewModelScope.launch {
            repo.deleteMemory(memory)
        }
    }

    class Factory(private val repo: HaniRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MemoryViewModel(repo) as T
    }
}
