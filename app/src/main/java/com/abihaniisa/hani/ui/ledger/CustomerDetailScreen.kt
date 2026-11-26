package com.abihaniisa.hani.ui.ledger

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.abihaniisa.hani.data.local.entity.*
import com.abihaniisa.hani.ui.components.EmptyStateView
import com.abihaniisa.hani.ui.components.HeroSummaryCard
import com.abihaniisa.hani.ui.theme.CreditGreen
import com.abihaniisa.hani.ui.theme.DebtRed
import com.abihaniisa.hani.util.Formatters
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customerId: Long,
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    val customer by viewModel.observeCustomer(customerId).collectAsState(initial = null)
    val allTransactions by viewModel.observeCustomerTransactions(customerId).collectAsState(initial = emptyList())
    val settlementPeriods by viewModel.observeSettlementPeriods(customerId).collectAsState(initial = emptyList())
    val memories by viewModel.observeCustomerMemories(customerId).collectAsState(initial = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Active Ledger, 1 = Settled History, 2 = Customer Memory
    var showEditCustomer by remember { mutableStateOf(false) }
    var showDeleteCustomerConfirm by remember { mutableStateOf(false) }

    var transactionSheetType by remember { mutableStateOf<LedgerEntryType?>(null) }
    var editingTransaction by remember { mutableStateOf<LedgerTransactionEntity?>(null) }
    var deletingTransaction by remember { mutableStateOf<LedgerTransactionEntity?>(null) }
    var showSettleDialog by remember { mutableStateOf(false) }

    var showMemoryDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<CustomerMemoryEntity?>(null) }
    var deletingMemory by remember { mutableStateOf<CustomerMemoryEntity?>(null) }

    val openTransactions = remember(allTransactions) {
        allTransactions.filter { it.settlementPeriodId == null }
    }
    val openGoods = openTransactions.filter { it.type == LedgerEntryType.GOODS_COLLECTED }.sumOf { it.amount }
    val openPayments = openTransactions.filter { it.type == LedgerEntryType.PAYMENT_RECEIVED }.sumOf { it.amount }
    val currentBalance = openGoods - openPayments

    val currentCustomer = customer

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = currentCustomer?.name ?: "Customer",
                            style = MaterialTheme.typography.titleLarge
                        )
                        val subtitle = listOfNotNull(
                            currentCustomer?.businessOrTag?.takeIf { it.isNotBlank() },
                            currentCustomer?.phone?.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (currentCustomer != null) {
                        IconButton(onClick = { showEditCustomer = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit customer")
                        }
                        IconButton(onClick = { showDeleteCustomerConfirm = true }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete customer",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 36.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                val statusBadge = when {
                    currentBalance > 0.009 -> "Outstanding Balance"
                    currentBalance < -0.009 -> "Customer Advance Credit"
                    else -> "Account Balanced"
                }
                HeroSummaryCard(
                    eyebrow = "Current Period Balance",
                    primaryMetric = Formatters.formatMoney(currentBalance),
                    secondaryInfo = "Goods: ${Formatters.formatMoney(openGoods)}  •  Payments: ${Formatters.formatMoney(openPayments)}",
                    badgeText = statusBadge
                )
            }

            // Quick Action Row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            editingTransaction = null
                            transactionSheetType = LedgerEntryType.GOODS_COLLECTED
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Goods")
                    }
                    FilledTonalButton(
                        onClick = {
                            editingTransaction = null
                            transactionSheetType = LedgerEntryType.PAYMENT_RECEIVED
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Payment")
                    }
                    OutlinedButton(
                        onClick = { showSettleDialog = true },
                        enabled = openTransactions.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Settle")
                    }
                }
            }

            // Section Selector Tabs (keeps financial ledger strictly separate from Customer Memory)
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 3)
                    ) {
                        Text("Ledger (${openTransactions.size})")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 3)
                    ) {
                        Text("Settled (${settlementPeriods.size})")
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 3)
                    ) {
                        Text("Memory (${memories.size})")
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (openTransactions.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.ReceiptLong,
                                title = "No active transactions",
                                description = "Record goods collected or payments received for this customer.",
                                actionLabel = "Record Goods Collected",
                                onAction = {
                                    editingTransaction = null
                                    transactionSheetType = LedgerEntryType.GOODS_COLLECTED
                                }
                            )
                        }
                    } else {
                        items(openTransactions, key = { it.id }) { tx ->
                            TransactionCard(
                                tx = tx,
                                isArchived = false,
                                onEdit = {
                                    editingTransaction = tx
                                    transactionSheetType = tx.type
                                },
                                onDelete = { deletingTransaction = tx }
                            )
                        }
                    }
                }

                1 -> {
                    if (settlementPeriods.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.History,
                                title = "No settled periods yet",
                                description = "When you settle an account period, its summary and all historical entries remain safely archived here.",
                                actionLabel = "Back to Active Ledger",
                                onAction = { selectedTab = 0 }
                            )
                        }
                    } else {
                        items(settlementPeriods, key = { it.id }) { period ->
                            val periodTxs = allTransactions.filter { it.settlementPeriodId == period.id }
                            SettledPeriodCard(period = period, transactions = periodTxs)
                        }
                    }
                }

                2 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Personal & Business Notes",
                                style = MaterialTheme.typography.titleMedium
                            )
                            FilledTonalButton(
                                onClick = {
                                    editingMemory = null
                                    showMemoryDialog = true
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Field")
                            }
                        }
                    }
                    if (memories.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.Psychology,
                                title = "No customer memory saved",
                                description = "Save custom details like preferred delivery day, family milestones, sizes, or special preferences.",
                                actionLabel = "Add Custom Field",
                                onAction = {
                                    editingMemory = null
                                    showMemoryDialog = true
                                }
                            )
                        }
                    } else {
                        items(memories, key = { it.id }) { mem ->
                            MemoryFieldCard(
                                memory = mem,
                                onEdit = {
                                    editingMemory = mem
                                    showMemoryDialog = true
                                },
                                onDelete = { deletingMemory = mem }
                            )
                        }
                    }
                }
            }
        }
    }

    // Transaction Add/Edit Sheet
    transactionSheetType?.let { activeType ->
        TransactionEditorSheet(
            customerId = customerId,
            initialType = activeType,
            existing = editingTransaction,
            onDismiss = {
                transactionSheetType = null
                editingTransaction = null
            },
            onSave = { id, type, amount, desc, notes, ts ->
                viewModel.saveTransaction(
                    id = id,
                    customerId = customerId,
                    type = type,
                    amount = amount,
                    description = desc,
                    notes = notes,
                    timestamp = ts,
                    settlementPeriodId = editingTransaction?.settlementPeriodId
                )
                transactionSheetType = null
                editingTransaction = null
            }
        )
    }

    // Settle Period Dialog
    if (showSettleDialog) {
        SettlePeriodDialog(
            currentBalance = currentBalance,
            transactionCount = openTransactions.size,
            onDismiss = { showSettleDialog = false },
            onConfirm = { label, note, carryForward ->
                viewModel.settlePeriod(
                    customerId = customerId,
                    periodLabel = label,
                    openTransactions = openTransactions,
                    note = note,
                    carryForwardRemaining = carryForward
                )
                showSettleDialog = false
            }
        )
    }

    // Edit Customer Dialog
    if (showEditCustomer && currentCustomer != null) {
        CustomerProfileDialog(
            existing = currentCustomer,
            onDismiss = { showEditCustomer = false },
            onSave = { id, name, phone, tag ->
                viewModel.saveCustomer(id, name, phone, tag)
                showEditCustomer = false
            }
        )
    }

    // Delete Customer Confirm
    if (showDeleteCustomerConfirm && currentCustomer != null) {
        AlertDialog(
            onDismissRequest = { showDeleteCustomerConfirm = false },
            title = { Text("Delete Customer Account?") },
            text = {
                Text("This permanently removes ${currentCustomer.name}, all ledger entries, settled periods, and saved memory fields.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCustomer(currentCustomer)
                        showDeleteCustomerConfirm = false
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCustomerConfirm = false }) { Text("Cancel") }
            }
        )
    }

    // Delete Transaction Confirm
    deletingTransaction?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingTransaction = null },
            title = { Text("Delete Entry?") },
            text = { Text("Delete \"${target.description}\" (${Formatters.formatMoney(target.amount)})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTransaction(target)
                        deletingTransaction = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingTransaction = null }) { Text("Cancel") }
            }
        )
    }

    // Memory Add/Edit Dialog
    if (showMemoryDialog) {
        MemoryEditorDialog(
            existing = editingMemory,
            onDismiss = {
                showMemoryDialog = false
                editingMemory = null
            },
            onSave = { id, fieldName, fieldValue ->
                viewModel.saveCustomerMemory(id, customerId, fieldName, fieldValue)
                showMemoryDialog = false
                editingMemory = null
            }
        )
    }

    deletingMemory?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingMemory = null },
            title = { Text("Remove Memory Field?") },
            text = { Text("Remove \"${target.fieldName}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCustomerMemory(target)
                        deletingMemory = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deletingMemory = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TransactionCard(
    tx: LedgerTransactionEntity,
    isArchived: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isGoods = tx.type == LedgerEntryType.GOODS_COLLECTED
    val amountColor = if (isGoods) DebtRed else CreditGreen
    val prefix = if (isGoods) "+" else "-"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGoods) "GOODS COLLECTED" else "PAYMENT RECEIVED",
                        style = MaterialTheme.typography.labelSmall,
                        color = amountColor
                    )
                    Text(
                        text = tx.description,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "$prefix${Formatters.formatMoney(tx.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
            }

            if (tx.notes.isNotBlank()) {
                Text(
                    text = tx.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Formatters.formatDateTime(tx.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isArchived) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit entry",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettledPeriodCard(
    period: SettlementPeriodEntity,
    transactions: List<LedgerTransactionEntity>
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = period.periodLabel, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Settled on ${Formatters.formatDateTime(period.settledAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Hide (${transactions.size})" else "View (${transactions.size})")
                }
            }
            Text(
                text = "Goods: ${Formatters.formatMoney(period.totalGoods)} • Paid: ${Formatters.formatMoney(period.totalPayments)} • Closing: ${Formatters.formatMoney(period.closingBalance)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (period.note.isNotBlank()) {
                Text(
                    text = "Note: ${period.note}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (expanded) {
                HorizontalDivider()
                transactions.forEach { tx ->
                    TransactionCard(tx = tx, isArchived = true, onEdit = {}, onDelete = {})
                }
            }
        }
    }
}

@Composable
private fun MemoryFieldCard(
    memory: CustomerMemoryEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = memory.fieldName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = memory.fieldValue,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit field", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete field",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionEditorSheet(
    customerId: Long,
    initialType: LedgerEntryType,
    existing: LedgerTransactionEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, LedgerEntryType, Double, String, String, Long) -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(existing?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            existing?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
        )
    }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var timestamp by remember { mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis()) }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val isValid = parsedAmount > 0.0 && description.trim().isNotEmpty()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Record Ledger Entry" else "Edit Ledger Entry",
                style = MaterialTheme.typography.headlineMedium
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == LedgerEntryType.GOODS_COLLECTED,
                    onClick = { type = LedgerEntryType.GOODS_COLLECTED },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text("Goods Collected")
                }
                SegmentedButton(
                    selected = type == LedgerEntryType.PAYMENT_RECEIVED,
                    onClick = { type = LedgerEntryType.PAYMENT_RECEIVED },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text("Payment Received")
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Amount (₦) *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = {
                    Text(
                        if (type == LedgerEntryType.GOODS_COLLECTED) "Items / Description *"
                        else "Payment Method / Description *"
                    )
                },
                placeholder = {
                    Text(
                        if (type == LedgerEntryType.GOODS_COLLECTED) "e.g., 3 Cartons Indomie & 2 Bags Rice"
                        else "e.g., Bank Transfer / Cash Payment"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                cal.set(Calendar.YEAR, y)
                                cal.set(Calendar.MONTH, m)
                                cal.set(Calendar.DAY_OF_MONTH, d)
                                timestamp = cal.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(Formatters.formatDate(timestamp))
                }

                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                        TimePickerDialog(
                            context,
                            { _, h, min ->
                                cal.set(Calendar.HOUR_OF_DAY, h)
                                cal.set(Calendar.MINUTE, min)
                                timestamp = cal.timeInMillis
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            false
                        ).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(Formatters.formatTime(timestamp))
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Optional Notes") },
                placeholder = { Text("Receipt ref, collector name, agreed due date...") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(existing?.id ?: 0L, type, parsedAmount, description, notes, timestamp)
                },
                enabled = isValid,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (existing == null) "Save Entry" else "Update Entry")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettlePeriodDialog(
    currentBalance: Double,
    transactionCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Boolean) -> Unit
) {
    var label by remember { mutableStateOf("Period ending ${Formatters.formatDate(System.currentTimeMillis())}") }
    var note by remember { mutableStateOf("") }
    var carryForward by remember { mutableStateOf(kotlin.math.abs(currentBalance) > 0.009) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settle Account Period") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Archives $transactionCount active entries without deleting history. Closing balance: ${Formatters.formatMoney(currentBalance)}.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Period Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Settlement Note (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (kotlin.math.abs(currentBalance) > 0.009) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(checked = carryForward, onCheckedChange = { carryForward = it })
                        Text(
                            text = "Carry remaining ${Formatters.formatMoney(kotlin.math.abs(currentBalance))} forward into new period",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(label, note, carryForward) }) {
                Text("Settle Period")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun MemoryEditorDialog(
    existing: CustomerMemoryEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String) -> Unit
) {
    var fieldName by remember { mutableStateOf(existing?.fieldName ?: "") }
    var fieldValue by remember { mutableStateOf(existing?.fieldValue ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Customer Memory" else "Edit Customer Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fieldName,
                    onValueChange = { fieldName = it },
                    label = { Text("Custom Field Name *") },
                    placeholder = { Text("e.g., Preferred Delivery Day, Birthday, Favorite Brand") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fieldValue,
                    onValueChange = { fieldValue = it },
                    label = { Text("Value / Details *") },
                    placeholder = { Text("e.g., Fridays before 2 PM") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(existing?.id ?: 0L, fieldName, fieldValue) },
                enabled = fieldName.trim().isNotEmpty() && fieldValue.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
