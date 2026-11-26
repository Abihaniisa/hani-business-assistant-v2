package com.abihaniisa.hani.ui.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.abihaniisa.hani.data.local.entity.CustomerEntity
import com.abihaniisa.hani.ui.components.*
import com.abihaniisa.hani.ui.theme.CreditGreen
import com.abihaniisa.hani.ui.theme.CreditGreenSoft
import com.abihaniisa.hani.ui.theme.DebtRed
import com.abihaniisa.hani.ui.theme.DebtRedSoft
import com.abihaniisa.hani.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    viewModel: LedgerViewModel,
    onOpenCustomerDetail: (Long) -> Unit,
    onOpenAbout: () -> Unit
) {
    val summaries by viewModel.customerSummaries.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    var showAddCustomer by remember { mutableStateOf(false) }

    val totalReceivable = summaries.filter { it.currentBalance > 0 }.sumOf { it.currentBalance }
    val activeDebtorsCount = summaries.count { it.currentBalance > 0.009 }

    Scaffold(
        topBar = {
            HaniTopHeader(
                title = "Credit Ledger",
                subtitle = "Customer balances & settlements",
                onOpenAbout = onOpenAbout
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddCustomer = true },
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                text = { Text("New Customer") },
                shape = RoundedCornerShape(16.dp)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 92.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                HeroSummaryCard(
                    eyebrow = "Total Outstanding Receivable",
                    primaryMetric = Formatters.formatMoney(totalReceivable),
                    secondaryInfo = "$activeDebtorsCount active ${if (activeDebtorsCount == 1) "account" else "accounts"} with balance due across ${summaries.size} customers",
                    badgeText = "Live Ledger"
                )
            }

            item {
                HaniSearchBar(
                    query = searchQuery,
                    onQueryChange = viewModel::setSearchQuery,
                    placeholder = "Search customers by name, phone, or tag..."
                )
            }

            if (summaries.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = if (searchQuery.isBlank()) "No customer accounts yet" else "No matching customers",
                        description = if (searchQuery.isBlank())
                            "Create customer profiles to record goods collected on credit, payments received, and settle periods cleanly."
                        else
                            "Try a different name or add a new customer profile.",
                        actionLabel = "Create Customer Profile",
                        onAction = { showAddCustomer = true }
                    )
                }
            } else {
                items(summaries, key = { it.customer.id }) { summary ->
                    CustomerLedgerRowCard(
                        summary = summary,
                        onClick = { onOpenCustomerDetail(summary.customer.id) }
                    )
                }
            }
        }
    }

    if (showAddCustomer) {
        CustomerProfileDialog(
            existing = null,
            onDismiss = { showAddCustomer = false },
            onSave = { id, name, phone, tag ->
                viewModel.saveCustomer(id, name, phone, tag)
                showAddCustomer = false
            }
        )
    }
}

@Composable
private fun CustomerLedgerRowCard(
    summary: CustomerAccountSummary,
    onClick: () -> Unit
) {
    val bal = summary.currentBalance
    val statusLabel = when {
        bal > 0.009 -> "Owes You"
        bal < -0.009 -> "Advance Credit"
        else -> "Settled"
    }
    val statusColor = when {
        bal > 0.009 -> DebtRed
        bal < -0.009 -> CreditGreen
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val badgeBg = when {
        bal > 0.009 -> DebtRedSoft
        bal < -0.009 -> CreditGreenSoft
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InitialsAvatar(name = summary.customer.name, sizeDp = 48)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = summary.customer.name,
                    style = MaterialTheme.typography.titleMedium
                )
                val sub = listOf(summary.customer.businessOrTag, summary.customer.phone)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifEmpty { "Updated ${Formatters.formatDate(summary.lastActivityTimestamp)}" }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = Formatters.formatMoney(kotlin.math.abs(bal)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerProfileDialog(
    existing: CustomerEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var tag by remember { mutableStateOf(existing?.businessOrTag ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "New Customer Profile" else "Edit Customer Profile")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Shop / Location / Tag (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(existing?.id ?: 0L, name, phone, tag) },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
