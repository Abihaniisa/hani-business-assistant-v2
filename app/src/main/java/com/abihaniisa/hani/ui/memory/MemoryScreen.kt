package com.abihaniisa.hani.ui.memory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.abihaniisa.hani.data.local.entity.CustomerEntity
import com.abihaniisa.hani.data.local.entity.CustomerMemoryEntity
import com.abihaniisa.hani.ui.components.*
import com.abihaniisa.hani.ui.ledger.MemoryEditorDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(
    viewModel: MemoryViewModel,
    onOpenCustomerDetail: (Long) -> Unit,
    onOpenAbout: () -> Unit
) {
    val itemsList by viewModel.memories.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<CustomerMemoryEntity?>(null) }
    var deletingMemory by remember { mutableStateOf<CustomerMemoryEntity?>(null) }

    Scaffold(
        topBar = {
            HaniTopHeader(
                title = "Customer Memory",
                subtitle = "Personal details & custom attributes",
                onOpenAbout = onOpenAbout
            )
        },
        floatingActionButton = {
            if (customers.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Save Memory") },
                    shape = RoundedCornerShape(16.dp)
                )
            }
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
                    eyebrow = "Relationship Intelligence",
                    primaryMetric = "${itemsList.size} ${if (itemsList.size == 1) "Saved Fact" else "Saved Facts"}",
                    secondaryInfo = "Custom non-financial details remembered across ${customers.size} customer profiles",
                    badgeText = "Separate from Ledger"
                )
            }

            item {
                HaniSearchBar(
                    query = searchQuery,
                    onQueryChange = viewModel::setSearchQuery,
                    placeholder = "Search by customer, field name, or value..."
                )
            }

            if (itemsList.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Psychology,
                        title = if (customers.isEmpty()) "Add a customer first" else "No customer memory notes yet",
                        description = if (customers.isEmpty())
                            "Create a customer profile in the Credit Ledger tab, then record any personal preferences or custom fields here."
                        else
                            "Record anything a customer shares—delivery preferences, family details, sizes, or notes—using your own custom field names.",
                        actionLabel = if (customers.isEmpty()) "Got It" else "Add Memory Field",
                        onAction = {
                            if (customers.isNotEmpty()) showCreateDialog = true
                        }
                    )
                }
            } else {
                items(itemsList, key = { it.memory.id }) { entry ->
                    GlobalMemoryCard(
                        entry = entry,
                        onOpenCustomer = { onOpenCustomerDetail(entry.customer.id) },
                        onEdit = { editingMemory = entry.memory },
                        onDelete = { deletingMemory = entry.memory }
                    )
                }
            }
        }
    }

    if (showCreateDialog && customers.isNotEmpty()) {
        NewGlobalMemoryDialog(
            customers = customers,
            onDismiss = { showCreateDialog = false },
            onSave = { customerId, fieldName, fieldValue ->
                viewModel.saveMemory(0L, customerId, fieldName, fieldValue)
                showCreateDialog = false
            }
        )
    }

    editingMemory?.let { mem ->
        MemoryEditorDialog(
            existing = mem,
            onDismiss = { editingMemory = null },
            onSave = { id, fieldName, fieldValue ->
                viewModel.saveMemory(id, mem.customerId, fieldName, fieldValue)
                editingMemory = null
            }
        )
    }

    deletingMemory?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingMemory = null },
            title = { Text("Delete Memory Field?") },
            text = { Text("Remove \"${target.fieldName}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteMemory(target)
                        deletingMemory = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingMemory = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GlobalMemoryCard(
    entry: CustomerMemoryWithOwner,
    onOpenCustomer: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenCustomer)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    InitialsAvatar(name = entry.customer.name, sizeDp = 34)
                    Text(
                        text = entry.customer.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = entry.memory.fieldName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = entry.memory.fieldValue,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewGlobalMemoryDialog(
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String) -> Unit
) {
    var selectedCustomer by remember { mutableStateOf(customers.first()) }
    var expanded by remember { mutableStateOf(false) }
    var fieldName by remember { mutableStateOf("") }
    var fieldValue by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Customer Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedCustomer.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Customer") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        customers.forEach { cust ->
                            DropdownMenuItem(
                                text = { Text(cust.name) },
                                onClick = {
                                    selectedCustomer = cust
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = fieldName,
                    onValueChange = { fieldName = it },
                    label = { Text("Custom Field Name *") },
                    placeholder = { Text("e.g., Shop Address, Favorite Item") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fieldValue,
                    onValueChange = { fieldValue = it },
                    label = { Text("Value / Details *") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedCustomer.id, fieldName, fieldValue) },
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
