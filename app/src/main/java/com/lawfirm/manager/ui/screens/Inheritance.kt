package com.lawfirm.manager.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lawfirm.manager.domain.Heir
import com.lawfirm.manager.domain.InheritanceCalculator
import com.lawfirm.manager.domain.InheritanceResult
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.ui.theme.Numeric
import com.lawfirm.manager.util.Fmt

@Composable
fun InheritanceScreen(onBack: () -> Unit) {
    val counts = remember { mutableStateMapOf<Heir, Int>() }
    var estate by remember { mutableStateOf("") }
    var debts by remember { mutableStateOf("") }
    var bequest by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<InheritanceResult?>(null) }
    var net by remember { mutableStateOf(0.0) }

    fun num(s: String) = s.replace(',', '.').toDoubleOrNull() ?: 0.0

    AppScaffold("حساب المواريث", onBack) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)) {
            item {
                SectionTitle("التركة")
                Field("قيمة التركة", estate, { estate = it }, KeyboardType.Decimal)
                Spacer(Modifier.height(8.dp))
                Field("الديون والتجهيز (اختياري)", debts, { debts = it }, KeyboardType.Decimal)
                Spacer(Modifier.height(8.dp))
                Field("الوصية (تُحدّ بثلث الباقي)", bequest, { bequest = it }, KeyboardType.Decimal)
                SectionTitle("الورثة")
            }
            items(Heir.values().toList(), key = { it.name }) { h ->
                val n = counts[h] ?: 0
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(h.ar, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    FilledTonalIconButton({ if (n > 0) counts[h] = n - 1 }, enabled = n > 0) { Icon(Icons.Filled.Remove, "إنقاص") }
                    Text("$n", Modifier.width(36.dp), fontFamily = Numeric, style = MaterialTheme.typography.titleMedium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    FilledTonalIconButton({ if (n < h.max) counts[h] = n + 1 }, enabled = n < h.max) { Icon(Icons.Filled.Add, "زيادة") }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    val e = num(estate); val d = num(debts)
                    val afterDebts = (e - d).coerceAtLeast(0.0)
                    val b = num(bequest).coerceIn(0.0, afterDebts / 3)
                    net = afterDebts - b
                    result = InheritanceCalculator.calculate(counts.filterValues { it > 0 })
                }, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("احسب الأنصبة") }
            }
            result?.let { r ->
                if (r.error != null) item { Text(r.error, color = MaterialTheme.colorScheme.error) }
                else {
                    item {
                        SectionTitle("النتيجة")
                        Text("صافي التركة الموزّع: ${Fmt.money(net)}", style = MaterialTheme.typography.titleSmall)
                    }
                    items(r.shares, key = { it.heir.name }) { s ->
                        val dead = s.share.isZero
                        ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(14.dp)) {
                                Row {
                                    Text("${s.heir.ar}${if (s.count > 1) " (${s.count})" else ""}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                    AssistChip(onClick = {}, label = { Text(if (dead) "محجوب" else s.basis) })
                                }
                                if (dead) Text(s.blockedReason ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                else {
                                    val total = net * s.share.toDouble()
                                    Row { Text("النصيب (الكسر)", Modifier.weight(1f)); Text(s.share.toString(), fontFamily = Numeric) }
                                    Row { Text("النسبة", Modifier.weight(1f)); Text(Fmt.percent(s.share.toDouble() * 100), fontFamily = Numeric) }
                                    Row { Text("المبلغ", Modifier.weight(1f)); Money(total, bold = true, color = MaterialTheme.colorScheme.primary) }
                                    if (s.count > 1) Row { Text("نصيب الفرد", Modifier.weight(1f)); Money(total / s.count) }
                                }
                            }
                        }
                    }
                    items(r.notes) { n -> Text("• $n", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary) }
                    item {
                        Text("تنبيه: الحساب وفق المذهب الحنفي (أساس القانون المصري) ولا يشمل ذوي الأرحام؛ للاسترشاد فقط ويلزم مراجعته قبل اعتماده قانونياً.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
