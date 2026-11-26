package com.abihaniisa.hani.ui.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.abihaniisa.hani.data.local.entity.*
import com.abihaniisa.hani.data.repository.HaniRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CustomerAccountSummary(
    val customer: CustomerEntity,
    val openGoodsTotal: Double,
    val openPaymentsTotal: Double,
    val currentBalance: Double, // Positive = Customer owes business; Negative = Advance credit
    val openTransactionCount: Int,
    val lastActivityTimestamp: Long
)

class LedgerViewModel(private val repo: HaniRepository) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val customerSummaries: StateFlow<List<CustomerAccountSummary>> = combine(
        repo.observeCustomers(),
        repo.observeAllTransactions(),
        _searchQuery
    ) { customers, allTxs, query ->
        val q = query.trim().lowercase()
        val txByCustomer = allTxs.groupBy { it.customerId }
        customers
            .filter {
                q.isEmpty() ||
                    it.name.lowercase().contains(q) ||
                    it.phone.lowercase().contains(q) ||
                    it.businessOrTag.lowercase().contains(q)
            }
            .map { customer ->
                val customerTxs = txByCustomer[customer.id].orEmpty()
                val openTxs = customerTxs.filter { it.settlementPeriodId == null }
                val goods = openTxs
                    .filter { it.type == LedgerEntryType.GOODS_COLLECTED }
                    .sumOf { it.amount }
                val payments = openTxs
                    .filter { it.type == LedgerEntryType.PAYMENT_RECEIVED }
                    .sumOf { it.amount }
                val latestTs = customerTxs.maxOfOrNull { it.timestamp } ?: customer.createdAt
                CustomerAccountSummary(
                    customer = customer,
                    openGoodsTotal = goods,
                    openPaymentsTotal = payments,
                    currentBalance = goods - payments,
                    openTransactionCount = openTxs.size,
                    lastActivityTimestamp = latestTs
                )
            }
            .sortedByDescending { it.lastActivityTimestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun observeCustomer(customerId: Long): Flow<CustomerEntity?> = repo.observeCustomer(customerId)

    fun observeCustomerTransactions(customerId: Long): Flow<List<LedgerTransactionEntity>> =
        repo.observeCustomerTransactions(customerId)

    fun observeSettlementPeriods(customerId: Long): Flow<List<SettlementPeriodEntity>> =
        repo.observeSettlementPeriods(customerId)

    fun observeCustomerMemories(customerId: Long): Flow<List<CustomerMemoryEntity>> =
        repo.observeCustomerMemories(customerId)

    fun saveCustomer(id: Long = 0, name: String, phone: String, tag: String) {
        viewModelScope.launch {
            repo.saveCustomer(
                CustomerEntity(
                    id = id,
                    name = name,
                    phone = phone.trim(),
                    businessOrTag = tag.trim()
                )
            )
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repo.deleteCustomer(customer)
        }
    }

    fun saveTransaction(
        id: Long = 0,
        customerId: Long,
        type: LedgerEntryType,
        amount: Double,
        description: String,
        notes: String,
        timestamp: Long,
        settlementPeriodId: Long? = null
    ) {
        viewModelScope.launch {
            repo.saveTransaction(
                LedgerTransactionEntity(
                    id = id,
                    customerId = customerId,
                    type = type,
                    amount = amount,
                    description = description,
                    notes = notes.trim(),
                    timestamp = timestamp,
                    settlementPeriodId = settlementPeriodId
                )
            )
        }
    }

    fun deleteTransaction(tx: LedgerTransactionEntity) {
        viewModelScope.launch {
            repo.deleteTransaction(tx)
        }
    }

    fun settlePeriod(
        customerId: Long,
        periodLabel: String,
        openTransactions: List<LedgerTransactionEntity>,
        note: String,
        carryForwardRemaining: Boolean
    ) {
        viewModelScope.launch {
            repo.settleAccountPeriod(
                customerId = customerId,
                periodLabel = periodLabel,
                openTransactions = openTransactions,
                note = note,
                carryForwardRemaining = carryForwardRemaining
            )
        }
    }

    fun saveCustomerMemory(id: Long = 0, customerId: Long, fieldName: String, fieldValue: String) {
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

    fun deleteCustomerMemory(memory: CustomerMemoryEntity) {
        viewModelScope.launch {
            repo.deleteMemory(memory)
        }
    }

    class Factory(private val repo: HaniRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LedgerViewModel(repo) as T
    }
}
