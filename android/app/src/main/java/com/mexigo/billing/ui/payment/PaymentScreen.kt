package com.mexigo.billing.ui.payment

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
import com.mexigo.billing.core.model.PaymentDirection
import com.mexigo.billing.core.model.PaymentMode

data class PaymentUiModel(
    val id: Long,
    val partyName: String,
    val direction: PaymentDirection,
    val mode: PaymentMode,
    val amountPaise: Long,
    val date: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Payment In, 1: Payment Out

    val payments = remember {
        mutableStateListOf(
            PaymentUiModel(1, "Sharma Traders", PaymentDirection.IN, PaymentMode.UPI, 1500000L, "2026-11-29"),
            PaymentUiModel(2, "Gupta Enterprises", PaymentDirection.OUT, PaymentMode.BANK, 850000L, "2026-11-28")
        )
    }

    var partyName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var referenceText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(PaymentMode.CASH) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payments (भुगतान In / Out)") },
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Payment")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Payment In (प्राप्त)") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Payment Out (भुगतान)") }
                )
            }

            val filtered = payments.filter {
                if (selectedTab == 0) it.direction == PaymentDirection.IN else it.direction == PaymentDirection.OUT
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered) { p ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = p.partyName,
                                    style = MaterialTheme.colorScheme.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Mode: ${p.mode.name} | Date: ${p.date}",
                                    style = MaterialTheme.colorScheme.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = Money.format(p.amountPaise),
                                style = MaterialTheme.colorScheme.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (p.direction == PaymentDirection.IN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (selectedTab == 0) "Record Payment In" else "Record Payment Out") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = partyName,
                        onValueChange = { partyName = it },
                        label = { Text("Party Name *") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (₹) *") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = referenceText,
                        onValueChange = { referenceText = it },
                        label = { Text("Reference / UTR / Cheque No") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (partyName.isNotBlank() && amountText.isNotBlank()) {
                            val amtPaise = try { (amountText.toDouble() * 100).toLong() } catch (e: Exception) { 0L }
                            payments.add(
                                PaymentUiModel(
                                    id = (payments.maxOfOrNull { it.id } ?: 0L) + 1,
                                    partyName = partyName,
                                    direction = if (selectedTab == 0) PaymentDirection.IN else PaymentDirection.OUT,
                                    mode = selectedMode,
                                    amountPaise = amtPaise,
                                    date = "2026-11-29"
                                )
                            )
                            partyName = ""
                            amountText = ""
                            referenceText = ""
                            showAddDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
