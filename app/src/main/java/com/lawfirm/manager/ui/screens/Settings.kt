package com.lawfirm.manager.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.lawfirm.manager.LawFirmApp
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private enum class Pending { EXPORT, IMPORT, DRIVE }

@Composable
fun SettingsScreen(onBack: () -> Unit, onLockChanged: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = (ctx.applicationContext as LawFirmApp).container.prefs
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    var lock by remember { mutableStateOf(prefs.lockEnabled) }
    var theme by remember { mutableIntStateOf(prefs.theme.value) }
    var action by remember { mutableStateOf<Pending?>(null) }
    var password by remember { mutableStateOf("") }
    var targetUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }

    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) { targetUri = uri; action = Pending.EXPORT; password = "" }
    }
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { targetUri = uri; action = Pending.IMPORT; password = "" }
    }

    fun run(block: suspend () -> Unit) {
        busy = true
        scope.launch {
            try { block() } catch (e: BackupException) { snack.showSnackbar(e.message ?: "فشلت العملية") }
            catch (e: Exception) { snack.showSnackbar("فشلت العملية: ${e.localizedMessage}") }
            busy = false
        }
    }

    AppScaffold("الإعدادات والنسخ الاحتياطي", onBack) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("المظهر")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("حسب النظام", "فاتح", "داكن").forEachIndexed { i, l ->
                    FilterChip(theme == i, { theme = i; prefs.setTheme(i) }, { Text(l) })
                }
            }
            SectionTitle("قفل الخصوصية")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("قفل التطبيق بالبصمة / بيانات الجهاز")
                    Text("يُطلب عند فتح التطبيق وبعد غيابه أكثر من دقيقة", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(lock, { on ->
                    if (on && !Biometrics.available(ctx)) {
                        scope.launch { snack.showSnackbar("فعّل قفل الشاشة أو البصمة في إعدادات الجهاز أولاً") }
                    } else { lock = on; prefs.lockEnabled = on; onLockChanged() }
                })
            }
            SectionTitle("النسخ الاحتياطي المشفّر")
            Text("تُشفَّر النسخة بـ AES-256 بكلمة مرور تختارها (قاعدة البيانات + المستندات). لا يمكن استرجاعها بدون كلمة المرور.",
                style = MaterialTheme.typography.bodySmall)
            Button(onClick = { createDoc.launch("lawfirm_backup_${LocalDate.now()}.lfbk") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("تصدير نسخة إلى التخزين") }
            OutlinedButton(onClick = { openDoc.launch(arrayOf("*/*")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("استيراد نسخة واسترجاعها") }
            FilledTonalButton(onClick = { action = Pending.DRIVE; password = "" }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("حفظ النسخة في Google Drive") }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            SnackbarHost(snack)
        }
    }

    action?.let { act ->
        AlertDialog(
            onDismissRequest = { action = null },
            title = { Text(if (act == Pending.IMPORT) "كلمة مرور النسخة" else "اختر كلمة مرور للتشفير") },
            text = {
                Column {
                    OutlinedTextField(password, { password = it }, singleLine = true, label = { Text("كلمة المرور") },
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                    if (act == Pending.IMPORT) Text("سيتم استبدال كل بيانات التطبيق الحالية ثم إعادة تشغيله.",
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(enabled = password.length >= 6, onClick = {
                    val pw = password.toCharArray(); val uri = targetUri
                    action = null
                    when (act) {
                        Pending.EXPORT -> run {
                            withContext(Dispatchers.IO) { BackupManager.export(ctx, pw, ctx.contentResolver.openOutputStream(uri!!)!!) }
                            snack.showSnackbar("تم تصدير النسخة الاحتياطية")
                        }
                        Pending.DRIVE -> run {
                            val f = withContext(Dispatchers.IO) { BackupManager.exportToCache(ctx, pw) }
                            DriveShare.share(ctx, f)
                        }
                        Pending.IMPORT -> run {
                            withContext(Dispatchers.IO) { BackupManager.restore(ctx, pw, ctx.contentResolver.openInputStream(uri!!)!!) }
                            BackupManager.restartApp(ctx)
                        }
                    }
                }) { Text("متابعة") }
            },
            dismissButton = { TextButton(onClick = { action = null }) { Text("إلغاء") } }
        )
    }
}
