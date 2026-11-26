package com.abihaniisa.hani.ui.products

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.abihaniisa.hani.data.local.entity.PackagingLevel
import com.abihaniisa.hani.ui.components.*
import com.abihaniisa.hani.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    viewModel: ProductsViewModel,
    onOpenAbout: () -> Unit
) {
    val products by viewModel.products.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var editingProduct by remember { mutableStateOf<ProductUiModel?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var inspectingProduct by remember { mutableStateOf<ProductUiModel?>(null) }
    var productToDelete by remember { mutableStateOf<ProductUiModel?>(null) }

    Scaffold(
        topBar = {
            HaniTopHeader(
                title = "Unit Costing",
                subtitle = "Multi-level packaging & unit breakdown",
                onOpenAbout = onOpenAbout
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingProduct = null
                    showEditorSheet = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Product") },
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
                val totalCatalogPurchase = products.sumOf { it.entity.totalPurchaseCost }
                HeroSummaryCard(
                    eyebrow = "Product Catalog",
                    primaryMetric = "${products.size} ${if (products.size == 1) "Product" else "Products"}",
                    secondaryInfo = "Combined batch purchase value: ${Formatters.formatMoney(totalCatalogPurchase)}",
                    badgeText = "Instant Calculator"
                )
            }

            item {
                HaniSearchBar(
                    query = searchQuery,
                    onQueryChange = viewModel::setSearchQuery,
                    placeholder = "Search products by name or note..."
                )
            }

            if (products.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Inventory2,
                        title = if (searchQuery.isBlank()) "No products added yet" else "No matching products",
                        description = if (searchQuery.isBlank())
                            "Add a bulk purchase and define packaging levels (e.g., Carton → Pack → Piece) to compute exact costs automatically."
                        else
                            "Try clearing your search filter or adding a new product.",
                        actionLabel = "Create First Product",
                        onAction = {
                            editingProduct = null
                            showEditorSheet = true
                        }
                    )
                }
            } else {
                items(products, key = { it.entity.id }) { item ->
                    ProductSummaryCard(
                        item = item,
                        onInspect = { inspectingProduct = item },
                        onEdit = {
                            editingProduct = item
                            showEditorSheet = true
                        },
                        onDelete = { productToDelete = item }
                    )
                }
            }
        }
    }

    if (showEditorSheet) {
        ProductEditorBottomSheet(
            existing = editingProduct,
            onDismiss = { showEditorSheet = false },
            onSave = { id, name, note, cost, symbol, levels ->
                viewModel.saveProduct(id, name, note, cost, symbol, levels)
                showEditorSheet = false
            }
        )
    }

    inspectingProduct?.let { selected ->
        ProductBreakdownSheet(
            item = selected,
            onDismiss = { inspectingProduct = null },
            onEdit = {
                inspectingProduct = null
                editingProduct = selected
                showEditorSheet = true
            }
        )
    }

    productToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Delete Product?") },
            text = {
                Text("Remove \"${target.entity.name}\" and its packaging cost breakdown permanently?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProduct(target.entity)
                        productToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProductSummaryCard(
    item: ProductUiModel,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sym = item.entity.currencySymbol
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entity.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (item.entity.skuOrNote.isNotBlank()) {
                        Text(
                            text = item.entity.skuOrNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit product",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete product",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Purchase Cost",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatMoney(item.entity.totalPurchaseCost, sym),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (item.breakdown.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.breakdown.forEach { lvl ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "L${lvl.levelIndex}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${lvl.levelName} (${Formatters.formatNumber(lvl.cumulativeUnitsFromBatch)} total)",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                text = "${Formatters.formatMoney(lvl.unitCost, sym)} / unit",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductBreakdownSheet(
    item: ProductUiModel,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    val sym = item.entity.currencySymbol
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entity.name,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    if (item.entity.skuOrNote.isNotBlank()) {
                        Text(
                            text = item.entity.skuOrNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(onClick = onEdit, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
            }

            HeroSummaryCard(
                eyebrow = "Batch Purchase Cost",
                primaryMetric = Formatters.formatMoney(item.entity.totalPurchaseCost, sym),
                secondaryInfo = "${item.breakdown.size} packaging ${if (item.breakdown.size == 1) "level" else "levels"} configured"
            )

            item.breakdown.forEachIndexed { idx, lvl ->
                val parentLabel = if (idx == 0) "Purchase Batch" else item.breakdown[idx - 1].levelName
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Level ${lvl.levelIndex}: ${lvl.levelName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = Formatters.formatMoney(lvl.unitCost, sym),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${Formatters.formatNumber(lvl.quantityPerParent)} ${lvl.levelName} per $parentLabel • ${Formatters.formatNumber(lvl.cumulativeUnitsFromBatch)} total in batch",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private data class EditableLevelState(
    val id: Int,
    val name: String,
    val quantityText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorBottomSheet(
    existing: ProductUiModel?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, Double, String, List<PackagingLevel>) -> Unit
) {
    var name by remember { mutableStateOf(existing?.entity?.name ?: "") }
    var note by remember { mutableStateOf(existing?.entity?.skuOrNote ?: "") }
    var costText by remember {
        mutableStateOf(
            existing?.entity?.totalPurchaseCost?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var currency by remember { mutableStateOf(existing?.entity?.currencySymbol ?: "₦") }

    var nextRowId by remember { mutableIntStateOf(100) }
    val levelRows = remember {
        mutableStateListOf<EditableLevelState>().apply {
            if (existing != null && existing.levels.isNotEmpty()) {
                existing.levels.forEachIndexed { i, lvl ->
                    add(
                        EditableLevelState(
                            id = i + 1,
                            name = lvl.levelName,
                            quantityText = if (lvl.quantityPerParent % 1.0 == 0.0)
                                lvl.quantityPerParent.toLong().toString()
                            else lvl.quantityPerParent.toString()
                        )
                    )
                }
            } else {
                add(EditableLevelState(1, "Carton", "1"))
                add(EditableLevelState(2, "Pack", "12"))
                add(EditableLevelState(3, "Piece", "10"))
            }
        }
    }

    val parsedCost = costText.toDoubleOrNull() ?: 0.0
    val parsedLevels = levelRows.map {
        PackagingLevel(
            levelName = it.name.trim().ifEmpty { "Unit" },
            quantityPerParent = it.quantityText.toDoubleOrNull()?.takeIf { q -> q > 0 } ?: 1.0
        )
    }
    val livePreview = remember(parsedCost, parsedLevels) {
        Formatters.computePackagingBreakdown(parsedCost, parsedLevels)
    }

    val isValid = name.trim().isNotEmpty() && parsedCost > 0.0 && levelRows.isNotEmpty()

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
                text = if (existing == null) "New Product Breakdown" else "Edit Product Breakdown",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product Name *") },
                placeholder = { Text("e.g., Golden Penny Spaghetti") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currency,
                    onValueChange = { if (it.length <= 4) currency = it },
                    label = { Text("Currency") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.width(96.dp)
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Total Purchase Cost *") },
                    placeholder = { Text("48000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Supplier / Note (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Packaging Levels (Top to Smallest)",
                    style = MaterialTheme.typography.titleMedium
                )
                FilledTonalButton(
                    onClick = {
                        levelRows.add(
                            EditableLevelState(
                                id = nextRowId++,
                                name = "",
                                quantityText = "1"
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Level")
                }
            }

            levelRows.forEachIndexed { index, row ->
                val parentName = if (index == 0) "Purchase" else levelRows[index - 1].name.ifBlank { "Level $index" }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = row.name,
                        onValueChange = { newName ->
                            levelRows[index] = row.copy(name = newName)
                        },
                        label = { Text("Level ${index + 1} Name") },
                        placeholder = { Text("Carton / Pack") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = row.quantityText,
                        onValueChange = { newQty ->
                            levelRows[index] = row.copy(quantityText = newQty.filter { ch -> ch.isDigit() || ch == '.' })
                        },
                        label = { Text("Qty / $parentName") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    if (levelRows.size > 1) {
                        IconButton(onClick = { levelRows.removeAt(index) }) {
                            Icon(
                                Icons.Rounded.RemoveCircleOutline,
                                contentDescription = "Remove level",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (parsedCost > 0 && livePreview.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "LIVE COST PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        livePreview.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${p.levelName} (${Formatters.formatNumber(p.cumulativeUnitsFromBatch)} total)",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = Formatters.formatMoney(p.unitCost, currency.ifBlank { "₦" }),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        existing?.entity?.id ?: 0L,
                        name,
                        note,
                        parsedCost,
                        currency.ifBlank { "₦" },
                        parsedLevels
                    )
                },
                enabled = isValid,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (existing == null) "Save Product Breakdown" else "Update Product Breakdown")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
