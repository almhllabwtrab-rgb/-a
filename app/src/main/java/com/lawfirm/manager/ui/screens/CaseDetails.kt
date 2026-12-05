package com.lawfirm.manager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lawfirm.manager.ui.Routes
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.util.DocStore
import com.lawfirm.manager.util.Fmt
import com.lawfirm.manager.util.PdfReport
import com.lawfirm.manager.viewmodel.CaseDetailViewModel
import com.lawfirm.manager.viewmodel.appViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun CaseDetailsScreen(id: Long, nav: NavController) {
    val vm = appViewModel(key = "case$id") { CaseDetailViewModel(it, id) }
    val c by vm.case.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val docs by vm.documents.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }

    AppScaffold("تفاصيل القضية", { nav.popBackStack() }, actions = {
        IconButton(onClick = { nav.navigate(Routes.caseEdit(id)) }) { Icon(Icons.Filled.Edit, "تعديل") }
        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "حذف") }
    }) { pad ->
        val cs = c ?: return@AppScaffold
        val received = payments.sumOf { it.amount }
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("قضية ${cs.caseNumber}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    InfoRow("النوع", cs.caseType); InfoRow("المحكمة", cs.court); InfoRow("الدائرة", cs.circuit)
                    InfoRow("الموكّل", "${cs.clientName} (${cs.clientRole})"); InfoRow("الخصم", cs.opponentName)
                    InfoRow("الحالة", if (cs.isClosed) "مغلقة" else "متداولة"); InfoRow("ملاحظات", cs.notes)
                }
            }
            cs.deadlineDate?.let { d ->
                val left = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), java.time.Instant.ofEpochMilli(d).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
                ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("ميعاد إجرائي: ${cs.deadlineLabel ?: ""}", style = MaterialTheme.typography.titleSmall)
                        Text("${Fmt.dateLong(d)} – " + if (left >= 0) "متبقي $left يوم" else "انقضى منذ ${-left} يوم")
                    }
                }
            }
            ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("الحساب المالي", style = MaterialTheme.typography.titleMedium)
                    Row { Text("الأتعاب", Modifier.weight(1f)); Money(cs.agreedFee) }
                    Row { Text("المحصّل", Modifier.weight(1f)); Money(received) }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    Row { Text("المتبقي", Modifier.weight(1f)); Money(cs.agreedFee - received, bold = true, color = MaterialTheme.colorScheme.primary) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionBtn("الجلسات (${sessions.size})", Icons.Filled.EditNote, Modifier.weight(1f)) { nav.navigate(Routes.sessions(id)) }
                ActionBtn("المستندات (${docs.size})", Icons.Filled.FolderCopy, Modifier.weight(1f)) { nav.navigate(Routes.docs(id)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionBtn("الحسابات", Icons.Filled.AccountBalanceWallet, Modifier.weight(1f)) { nav.navigate(Routes.caseLedger(id)) }
                ActionBtn("المدد القانونية", Icons.Filled.Timer, Modifier.weight(1f)) { nav.navigate(Routes.DEADLINES) }
            }
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            val f = withContext(Dispatchers.IO) { PdfReport.generate(ctx, cs, sessions, payments, docs) }
                            DocStore.share(ctx, f, "application/pdf", "تقرير القضية")
                        }.onFailure { snack.showSnackbar("تعذر إنشاء التقرير") }
                        busy = false
                    }
                },
                enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)
            ) {
                Icon(Icons.Filled.PictureAsPdf, null); Spacer(Modifier.width(8.dp))
                Text(if (busy) "جارٍ الإنشاء…" else "تقرير القضية PDF (مشاركة)")
            }
            SnackbarHost(snack)
        }
        if (confirmDelete) ConfirmDialog("حذف القضية", "سيتم حذف القضية وكل جلساتها ومدفوعاتها ومستنداتها نهائياً.", "حذف",
            onConfirm = {
                scope.launch {
                    docs.forEach { DocStore.delete(ctx, it.relPath) }
                    vm.deleteCase(cs) { nav.popBackStack() }
                }
            }, onDismiss = { confirmDelete = false })
    }
}

@Composable
private fun ActionBtn(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(onClick, modifier.height(52.dp), shape = RoundedCornerShape(14.dp)) {
        Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)); Text(label, maxLines = 1)
    }
}
