package com.lawfirm.manager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lawfirm.manager.data.CaseEntity
import com.lawfirm.manager.ui.Routes
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.viewmodel.CasesViewModel
import com.lawfirm.manager.viewmodel.appViewModel

val CaseTypes = listOf("مدني", "جنائي", "تجاري", "أحوال شخصية", "مواريث", "إداري", "عمالي", "أسرة", "أخرى")
val ClientRoles = listOf("مدعي", "مدعى عليه")

@Composable
fun CasesListScreen(mode: String, nav: NavController) {
    val vm = appViewModel { CasesViewModel(it) }
    val cases by vm.cases.collectAsStateWithLifecycle()
    val q by vm.query.collectAsStateWithLifecycle()
    val type by vm.typeFilter.collectAsStateWithLifecycle()
    val title = when (mode) { "sessions" -> "اختر قضية – سجل الجلسات"; "docs" -> "اختر قضية – الأرشيف"; else -> "القضايا" }

    AppScaffold(title, { nav.popBackStack() },
        fab = { if (mode == "details") FloatingActionButton(onClick = { nav.navigate(Routes.caseEdit()) },
            containerColor = MaterialTheme.colorScheme.secondary) { Icon(Icons.Filled.Add, "إضافة") } }
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp)) {
            OutlinedTextField(q, { vm.query.value = it }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true,
                placeholder = { Text("بحث برقم القضية أو الاسم أو المحكمة") },
                leadingIcon = { Icon(Icons.Filled.Search, null) }, shape = RoundedCornerShape(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                item { FilterChip(type == null, { vm.typeFilter.value = null }, { Text("الكل") }) }
                items(CaseTypes) { t -> FilterChip(type == t, { vm.typeFilter.value = if (type == t) null else t }, { Text(t) }) }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
                if (cases.isEmpty()) item { EmptyState("لا توجد قضايا") }
                items(cases, key = { it.id }) { c ->
                    ElevatedCard(onClick = {
                        nav.navigate(when (mode) { "sessions" -> Routes.sessions(c.id); "docs" -> Routes.docs(c.id); else -> Routes.case(c.id) })
                    }, shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(14.dp).fillMaxWidth()) {
                            Row {
                                Text("قضية ${c.caseNumber}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                AssistChip(onClick = {}, label = { Text(if (c.isClosed) "مغلقة" else c.caseType) })
                            }
                            Text("${c.clientName} (${c.clientRole})  ضد  ${c.opponentName}")
                            Text("${c.court} – ${c.circuit}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CaseEditScreen(id: Long, onBack: () -> Unit) {
    val vm = appViewModel { CasesViewModel(it) }
    var loaded by remember { mutableStateOf(id == 0L) }
    var existing by remember { mutableStateOf<CaseEntity?>(null) }
    var number by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(CaseTypes[0]) }
    var court by remember { mutableStateOf("") }
    var circuit by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var opponent by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(ClientRoles[0]) }
    var fee by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var closed by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id != 0L) vm.load(id)?.let { c ->
            existing = c; number = c.caseNumber; type = c.caseType; court = c.court; circuit = c.circuit
            client = c.clientName; opponent = c.opponentName; role = c.clientRole
            fee = if (c.agreedFee == 0.0) "" else c.agreedFee.toString(); notes = c.notes; closed = c.isClosed
        }
        loaded = true
    }

    AppScaffold(if (id == 0L) "قضية جديدة" else "تعديل القضية", onBack) { pad ->
        if (!loaded) return@AppScaffold
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Field("رقم القضية *", number, { number = it }, error = showErrors && number.isBlank())
            DropdownField("نوع القضية", type, CaseTypes, { type = it })
            Field("المحكمة", court, { court = it })
            Field("الدائرة", circuit, { circuit = it })
            Field("اسم الموكّل *", client, { client = it }, error = showErrors && client.isBlank())
            Field("اسم الخصم", opponent, { opponent = it })
            Text("صفة الموكّل", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClientRoles.forEach { r -> FilterChip(role == r, { role = r }, { Text(r) }) }
            }
            Field("الأتعاب المتفق عليها", fee, { fee = it }, KeyboardType.Decimal)
            Field("ملاحظات", notes, { notes = it }, minLines = 3)
            if (id != 0L) Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("قضية مغلقة", Modifier.weight(1f)); Switch(closed, { closed = it })
            }
            Button(onClick = {
                if (number.isBlank() || client.isBlank()) { showErrors = true; return@Button }
                val base = existing ?: CaseEntity(caseNumber = "", caseType = "", court = "", circuit = "", clientName = "", opponentName = "", clientRole = "")
                vm.save(base.copy(caseNumber = number.trim(), caseType = type, court = court.trim(), circuit = circuit.trim(),
                    clientName = client.trim(), opponentName = opponent.trim(), clientRole = role,
                    agreedFee = fee.replace(',', '.').toDoubleOrNull() ?: 0.0, notes = notes.trim(), isClosed = closed)) { onBack() }
            }, Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) { Text("حفظ") }
        }
    }
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, type: KeyboardType = KeyboardType.Text,
          minLines: Int = 1, error: Boolean = false, modifier: Modifier = Modifier) {
    OutlinedTextField(value, onChange, modifier.fillMaxWidth(), label = { Text(label) }, minLines = minLines, isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = type), shape = RoundedCornerShape(12.dp),
        supportingText = if (error) ({ Text("حقل مطلوب") }) else null)
}
