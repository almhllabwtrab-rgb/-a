package com.lawfirm.manager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lawfirm.manager.data.PaymentEntity
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.util.Fmt
import com.lawfirm.manager.util.toMillis
import com.lawfirm.manager.viewmodel.CaseDetailViewModel
import com.lawfirm.manager.viewmodel.LedgerViewModel
import com.lawfirm.manager.viewmodel.appViewModel
import java.time.LocalDate

@Composable
fun LedgerOverviewScreen(onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val vm = appViewModel { LedgerViewModel(it) }
    val rows by vm.rows.collectAsStateWithLifecycle()
    AppScaffold("الحسابات والأتعاب", onBack) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)) {
            item {
                ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("إجمالي المكتب", style = MaterialTheme.typography.titleMedium)
                        Row { Text("الأتعاب", Modifier.weight(1f)); Money(rows.sumOf { it.agreed }) }
                        Row { Text("المحصّل", Modifier.weight(1f)); Money(rows.sumOf { it.received }) }
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        Row { Text("المتبقي", Modifier.weight(1f)); Money(rows.sumOf { it.remaining }, bold = true, color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
            if (rows.isEmpty()) item { EmptyState("لا توجد قضايا") }
            items(rows, key = { it.caseId }) { r ->
                ElevatedCard(onClick = { onOpen(r.caseId) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("قضية ${r.caseNumber}", style = MaterialTheme.typography.titleSmall)
                            Text(r.clientName, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("المتبقي", style = MaterialTheme.typography.labelSmall)
                            Money(r.remaining, bold = true, color = if (r.remaining > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CaseLedgerScreen(caseId: Long, onBack: () -> Unit) {
    val vm = appViewModel(key = "case$caseId") { CaseDetailViewModel(it, caseId) }
    val c by vm.case.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    var addDialog by remember { mutableStateOf(false) }
    var feeDialog by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<PaymentEntity?>(null) }
    val received = payments.sumOf { it.amount }

    AppScaffold("حساب القضية${c?.let { " – ${it.caseNumber}" } ?: ""}", onBack,
        fab = { FloatingActionButton(onClick = { addDialog = true }, containerColor = MaterialTheme.colorScheme.secondary) { Icon(Icons.Filled.Add, "دفعة") } }
    ) { pad ->
        val cs = c ?: return@AppScaffold
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)) {
            item {
                ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("الأتعاب المتفق عليها", Modifier.weight(1f)); Money(cs.agreedFee, bold = true)
                            IconButton(onClick = { feeDialog = true }) { Icon(Icons.Filled.Edit, "تعديل") }
                        }
                        Row { Text("المحصّل", Modifier.weight(1f)); Money(received) }
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        Row { Text("المتبقي", Modifier.weight(1f)); Money(cs.agreedFee - received, bold = true, color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
            item { SectionTitle("الدفعات المستلمة") }
            if (payments.isEmpty()) item { EmptyState("لا توجد دفعات") }
            items(payments, key = { it.id }) { p ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Money(p.amount, bold = true)
                            Text(Fmt.dateLong(p.date) + if (p.note.isNotBlank()) " • ${p.note}" else "", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { toDelete = p }) { Icon(Icons.Filled.Delete, "حذف") }
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }

        if (feeDialog) {
            var fee by remember { mutableStateOf(if (cs.agreedFee == 0.0) "" else cs.agreedFee.toString()) }
            AlertDialog(onDismissRequest = { feeDialog = false }, title = { Text("الأتعاب المتفق عليها") },
                text = { Field("المبلغ", fee, { fee = it }, KeyboardType.Decimal) },
                confirmButton = { TextButton(onClick = { vm.updateFee(cs, fee.replace(',', '.').toDoubleOrNull() ?: 0.0); feeDialog = false }) { Text("حفظ") } },
                dismissButton = { TextButton(onClick = { feeDialog = false }) { Text("إلغاء") } })
        }
    }

    if (addDialog) {
        var amount by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(LocalDate.now()) }
        AlertDialog(onDismissRequest = { addDialog = false }, title = { Text("دفعة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("المبلغ", amount, { amount = it }, KeyboardType.Decimal)
                    DateField("التاريخ", date, { date = it })
                    Field("ملاحظة", note, { note = it })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val a = amount.replace(',', '.').toDoubleOrNull()
                    if (a != null && a > 0) { vm.addPayment(PaymentEntity(caseId = caseId, amount = a, date = date.toMillis(), note = note.trim())); addDialog = false }
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { addDialog = false }) { Text("إلغاء") } })
    }
    toDelete?.let { p -> ConfirmDialog("حذف الدفعة", "هل تريد حذف هذه الدفعة؟", "حذف", { vm.deletePayment(p) }, { toDelete = null }) }
}
