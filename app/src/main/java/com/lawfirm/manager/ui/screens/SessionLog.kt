package com.lawfirm.manager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lawfirm.manager.data.SessionEntity
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.util.Fmt
import com.lawfirm.manager.util.toLocalDate
import com.lawfirm.manager.util.toMillis
import com.lawfirm.manager.viewmodel.CaseDetailViewModel
import com.lawfirm.manager.viewmodel.appViewModel
import java.time.LocalDate

@Composable
fun SessionLogScreen(caseId: Long, onBack: () -> Unit) {
    val vm = appViewModel(key = "case$caseId") { CaseDetailViewModel(it, caseId) }
    val c by vm.case.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<SessionEntity?>(null) }
    var toDelete by remember { mutableStateOf<SessionEntity?>(null) }

    AppScaffold("سجل الجلسات${c?.let { " – ${it.caseNumber}" } ?: ""}", onBack,
        fab = { FloatingActionButton(onClick = { editing = SessionEntity(caseId = caseId, date = LocalDate.now().toMillis()) },
            containerColor = MaterialTheme.colorScheme.secondary) { Icon(Icons.Filled.Add, "جلسة جديدة") } }
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)) {
            if (sessions.isEmpty()) item { EmptyState("لا توجد جلسات. اضغط + لإضافة جلسة") }
            items(sessions, key = { it.id }) { s ->
                val upcoming = !s.date.toLocalDate().isBefore(LocalDate.now())
                ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(Fmt.dateLong(s.date), style = MaterialTheme.typography.titleMedium)
                                if (s.timeText.isNotBlank()) Text(s.timeText, style = MaterialTheme.typography.bodySmall)
                            }
                            if (upcoming) AssistChip(onClick = {}, label = { Text("قادمة") })
                            IconButton(onClick = { editing = s }) { Icon(Icons.Filled.Edit, "تعديل") }
                            IconButton(onClick = { toDelete = s }) { Icon(Icons.Filled.Delete, "حذف") }
                        }
                        SectionTitle("ما تم في الجلسة (الوقائع وقرار القاضي)")
                        Text(s.happened.ifBlank { "—" })
                        SectionTitle("المطلوب للجلسة القادمة")
                        Text(s.requiredNext.ifBlank { "—" })
                    }
                }
            }
        }
    }

    editing?.let { s ->
        var date by remember(s) { mutableStateOf(s.date.toLocalDate()) }
        var time by remember(s) { mutableStateOf(s.timeText) }
        var happened by remember(s) { mutableStateOf(s.happened) }
        var req by remember(s) { mutableStateOf(s.requiredNext) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (s.id == 0L) "جلسة جديدة" else "تعديل الجلسة") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateField("تاريخ الجلسة", date, { date = it })
                    Field("الوقت (اختياري)", time, { time = it })
                    Field("ما حدث في الجلسة / قرار القاضي", happened, { happened = it }, minLines = 3)
                    Field("المطلوب للجلسة القادمة (مذكرات، شهود، مستندات)", req, { req = it }, minLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveSession(s.copy(date = date.toMillis(), timeText = time.trim(), happened = happened.trim(), requiredNext = req.trim()))
                    editing = null
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("إلغاء") } }
        )
    }
    toDelete?.let { s -> ConfirmDialog("حذف الجلسة", "هل تريد حذف هذه الجلسة؟", "حذف", { vm.deleteSession(s) }, { toDelete = null }) }
}
