package com.lawfirm.manager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.lawfirm.manager.ui.Routes
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.util.Fmt
import com.lawfirm.manager.viewmodel.DashboardViewModel
import com.lawfirm.manager.viewmodel.appViewModel
import java.time.LocalDate

private data class Tile(val label: String, val icon: ImageVector, val route: String)

@Composable
fun DashboardScreen(nav: NavController) {
    val vm = appViewModel { DashboardViewModel(it) }
    val today by vm.todayHearings.collectAsStateWithLifecycle()
    val week by vm.weekHearings.collectAsStateWithLifecycle()
    val active by vm.activeCases.collectAsStateWithLifecycle()
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val remaining = ledger.sumOf { it.remaining }

    val tiles = listOf(
        Tile("جدول الجلسات", Icons.Filled.EventNote, Routes.SCHEDULE),
        Tile("القضايا", Icons.Filled.Gavel, Routes.cases()),
        Tile("سجل الجلسات", Icons.Filled.EditNote, Routes.cases("sessions")),
        Tile("أرشيف المستندات", Icons.Filled.FolderCopy, Routes.cases("docs")),
        Tile("الحسابات", Icons.Filled.AccountBalanceWallet, Routes.LEDGER),
        Tile("المدد القانونية", Icons.Filled.Timer, Routes.DEADLINES),
        Tile("حساب المواريث", Icons.Filled.Calculate, Routes.INHERITANCE),
        Tile("الإعدادات والنسخ", Icons.Filled.Settings, Routes.SETTINGS)
    )

    AppScaffold(
        title = "لوحة التحكم",
        fab = { ExtendedFloatingActionButton(onClick = { nav.navigate(Routes.caseEdit()) },
            icon = { Icon(Icons.Filled.Add, null) }, text = { Text("قضية جديدة") },
            containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary) }
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(Fmt.dateLong(LocalDate.now()), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("قضايا متداولة", "$active", Modifier.weight(1f))
                    StatCard("جلسات اليوم", "${today.size}", Modifier.weight(1f))
                    StatCard("خلال 7 أيام", "${week.size}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("إجمالي الأتعاب المتبقية", Modifier.weight(1f))
                        Money(remaining, bold = true, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item {
                Column {
                    tiles.chunked(2).forEach { rowTiles ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowTiles.forEach { t ->
                                ElevatedCard(onClick = { nav.navigate(t.route) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                                    Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(t.icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(t.label, style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { SectionTitle("جلسات اليوم") }
            if (today.isEmpty()) item { EmptyState("لا توجد جلسات اليوم") }
            items(today, key = { it.sessionId }) { h -> HearingCard(h) { nav.navigate(Routes.case(h.caseId)) } }
            item { Spacer(Modifier.height(90.dp)) }
        }
    }
}
