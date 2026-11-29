package com.mexigo.billing.ui.invoice

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mexigo.billing.core.model.Money
import com.mexigo.billing.core.model.TaxCalculator

data class InvoiceLineItem(
    val itemName: String,
    val qtyMilli: Long,
    val ratePaise: Long,
    val taxRateBp: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateInvoiceScreen(
    onBack: () -> Unit
) {
    var partyName by remember { mutableStateOf("Sharma Traders") }
    var invoiceNumber by remember { mutableStateOf("INV-001") }
    var isInterState by remember { mutableStateOf(false) }

    val lineItems = remember {
        mutableStateListOf(
            InvoiceLineItem("Basmati Rice 5kg", 2000L, 45000L, 500), // 5% tax
            InvoiceLineItem("Refined Sunflower Oil 1L", 5000L, 14000L, 1200) // 12% tax
        )
    }

    var showAddItemDialog by remember { mutableStateOf(false) }
    var newItemName by remember { mutableStateOf("") }
    var newItemQty by remember { mutableStateOf("1") }
    var newItemRate by remember { mutableStateOf("100") }
    var newItemTax by remember { mutableStateOf("5") }

    // Compute totals using TaxCalculator
    val calcInputLines = lineItems.map {
        TaxCalculator.LineInput(
            qtyMilli = it.qtyMilli,
            ratePaise = it.ratePaise,
            taxRateBp = it.taxRateBp
        )
    }
    val docResult = if (calcInputLines.isNotEmpty()) {
        TaxCalculator.compute(calcInputLines, interState = isInterState)
    } else {
        null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create GST Invoice (सेल बिल बनाएं)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Grand Total", style = MaterialTheme.colorScheme.bodySmall)
                        Text(
                            text = Money.format(docResult?.totals?.totalPaise ?: 0L),
                            style = MaterialTheme.colorScheme.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = {
                            // Save invoice logic to Room database here
                            onBack()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save & Print Invoice")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Meta card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = partyName,
                        onValueChange = { partyName = it },
                        label = { Text("Customer (पार्टी)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = invoiceNumber,
                            onValueChange = { invoiceNumber = it },
                            label = { Text("Invoice No") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Checkbox(
                                checked = isInterState,
                                onCheckedChange = { isInterState = it }
                            )
                            Text("IGST (Inter-State)")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Items (${lineItems.size})",
                    style = MaterialTheme.colorScheme.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { showAddItemDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Item")
                }
            }

            // Line items list
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(lineItems) { line ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.itemName, fontWeight = FontWeight.Bold)
                                Text("Qty: ${line.qtyMilli / 1000} | Rate: ${Money.format(line.ratePaise)}")
                            }
                            Text(
                                text = Money.format(Money.mul(line.ratePaise, line.qtyMilli)),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Totals breakdown card
            if (docResult != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal")
                            Text(Money.format(docResult.totals.subtotalPaise))
                        }
                        if (isInterState) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("IGST Tax")
                                Text(Money.format(docResult.totals.igstPaise))
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("CGST Tax")
                                Text(Money.format(docResult.totals.cgstPaise))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("SGST Tax")
                                Text(Money.format(docResult.totals.sgstPaise))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Round Off")
                            Text(Money.format(docResult.totals.roundOffPaise))
                        }
                    }
                }
            }
        }
    }

    if (showAddItemDialog) {
        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = { Text("Add Item to Invoice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newItemName,
                        onValueChange = { newItemName = it },
                        label = { Text("Item Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newItemQty,
                        onValueChange = { newItemQty = it },
                        label = { Text("Quantity") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newItemRate,
                        onValueChange = { newItemRate = it },
                        label = { Text("Rate per unit (₹)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newItemTax,
                        onValueChange = { newItemTax = it },
                        label = { Text("GST Rate % (e.g. 5, 12, 18)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newItemName.isNotBlank()) {
                            val qty = (newItemQty.toDoubleOrNull() ?: 1.0) * 1000L
                            val rate = (newItemRate.toDoubleOrNull() ?: 0.0) * 100L
                            val taxBp = ((newItemTax.toDoubleOrNull() ?: 5.0) * 100).toInt()
                            lineItems.add(InvoiceLineItem(newItemName, qty.toLong(), rate.toLong(), taxBp))
                            newItemName = ""
                            newItemQty = "1"
                            newItemRate = "100"
                            newItemTax = "5"
                            showAddItemDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddItemDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
