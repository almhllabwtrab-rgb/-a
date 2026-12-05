package com.lawfirm.manager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lawfirm.manager.domain.DeadlineCalculator
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.util.Fmt
import com.lawfirm.manager.viewmodel.DeadlineViewModel
import com.lawfirm.manager.viewmodel.appViewModel
import java.time.LocalDate

@Composable
fun DeadlineScreen(onBack: () -> Unit) {
    val vm = appViewModel { DeadlineViewModel(it) }
    val cases by vm.cases.collectAsStateWithLifecycle()
    val presets = DeadlineCalculator.presets
    var preset by remember { mutableStateOf(presets[0]) }
    var custom by remember { mutableStateOf("") }
    var judgment by remember { mutableStateOf<LocalDate?>(null) }
    var extend by remember { mutableStateOf(true) }
    var caseId by remember { mutableStateOf<Long?>(null) }
    var saved by remember { mutableStateOf(false) }

    val days = if (preset.days == 0) custom.toIntOrNull() ?: 0 else preset.days
    val deadline = judgment?.takeIf { days > 0 }?.let { DeadlineCalculator.compute(it, days, extend) }
    val label = if (preset.days == 0) "مدة $days يوماً" else preset.label

    AppScaffold("حاسبة المدد القانونية", onBack) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DropdownField("نوع الميعاد", preset.label, presets.map { it.label }, { l -> preset = presets.first { it.label == l } })
            if (preset.days == 0) Field("عدد الأيام", custom, { custom = it.filter(Char::isDigit) }, KeyboardType.Number)
            DateField("تاريخ صدور الحكم", judgment, { judgment = it; saved = false })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("مدّ الميعاد إن صادف عطلة (الجمعة/السبت)", Modifier.weight(1f)); Switch(extend, { extend = it })
            }
            deadline?.let { d ->
                val left = DeadlineCalculator.daysLeft(d)
                ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("آخر موعد للطعن", style = MaterialTheme.typography.labelLarge)
                        Text(Fmt.dateLong(d), style = MaterialTheme.typography.titleLarge)
                        Text(if (left >= 0) "متبقي $left يوم" else "انقضى الميعاد منذ ${-left} يوم",
                            color = if (left in 0..5 || left < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
                SectionTitle("حفظ الميعاد في قضية")
                DropdownField("القضية", cases.firstOrNull { it.id == caseId }?.let { "قضية ${it.caseNumber}" } ?: "اختر",
                    cases.map { "قضية ${it.caseNumber} – ${it.clientName}" }, { sel -> caseId = cases.first { "قضية ${it.caseNumber} – ${it.clientName}" == sel }.id; saved = false })
                Button(onClick = { vm.saveToCase(caseId!!, d, label); saved = true }, enabled = caseId != null, modifier = Modifier.fillMaxWidth()) {
                    Text(if (saved) "تم الحفظ ✓" else "حفظ")
                }
            }
            Text("المدد تختلف بحسب القانون ونوع الدعوى؛ تأكد من المدة المقررة قبل الاعتماد. يبدأ العدّ من اليوم التالي لصدور الحكم.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
