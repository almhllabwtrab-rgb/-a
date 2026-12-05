package com.lawfirm.manager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.util.Fmt
import com.lawfirm.manager.util.toLocalDate
import com.lawfirm.manager.viewmodel.ScheduleViewModel
import com.lawfirm.manager.viewmodel.appViewModel
import java.time.LocalDate

@Composable
fun ScheduleScreen(onBack: () -> Unit, onOpenCase: (Long) -> Unit) {
    val vm = appViewModel { ScheduleViewModel(it) }
    val range by vm.range.collectAsStateWithLifecycle()
    val hearings by vm.hearings.collectAsStateWithLifecycle()
    val grouped = hearings.groupBy { it.date }.toSortedMap()
    val labels = listOf("اليوم", "7 أيام", "كل القادمة")

    AppScaffold("جدول الجلسات اليومية", onBack) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                labels.forEachIndexed { i, l -> FilterChip(selected = range == i, onClick = { vm.range.value = i }, label = { Text(l) }) }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (grouped.isEmpty()) item { EmptyState("لا توجد جلسات في هذه الفترة") }
                grouped.forEach { (date, list) ->
                    val d = date.toLocalDate()
                    val title = when (d) {
                        LocalDate.now() -> "اليوم – ${Fmt.dateLong(d)}"
                        LocalDate.now().plusDays(1) -> "غداً – ${Fmt.dateLong(d)}"
                        else -> Fmt.dateLong(d)
                    }
                    item(key = "h$date") { SectionTitle(title) }
                    items(list, key = { it.sessionId }) { h -> HearingCard(h) { onOpenCase(h.caseId) } }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
