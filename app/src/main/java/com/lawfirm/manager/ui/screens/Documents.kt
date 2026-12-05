package com.lawfirm.manager.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lawfirm.manager.data.DocumentEntity
import com.lawfirm.manager.ui.components.*
import com.lawfirm.manager.util.DocStore
import com.lawfirm.manager.util.Fmt
import com.lawfirm.manager.viewmodel.CaseDetailViewModel
import com.lawfirm.manager.viewmodel.appViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val DocCategories = listOf("هوية", "توكيل", "محضر", "مذكرة", "حكم", "أخرى")

@Composable
fun DocumentsScreen(caseId: Long, onBack: () -> Unit) {
    val vm = appViewModel(key = "case$caseId") { CaseDetailViewModel(it, caseId) }
    val c by vm.case.collectAsStateWithLifecycle()
    val docs by vm.documents.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Uri?>(null) }
    var category by remember { mutableStateOf(DocCategories[0]) }
    var menu by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<DocumentEntity?>(null) }
    var captureUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { pending = it }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) pending = captureUri }

    AppScaffold("أرشيف المستندات${c?.let { " – ${it.caseNumber}" } ?: ""}", onBack, fab = {
        Box {
            FloatingActionButton(onClick = { menu = true }, containerColor = MaterialTheme.colorScheme.secondary) { Icon(Icons.Filled.Add, "إضافة") }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text("التقاط صورة بالكاميرا") }, leadingIcon = { Icon(Icons.Filled.PhotoCamera, null) },
                    onClick = { menu = false; captureUri = DocStore.newCaptureUri(ctx); camera.launch(captureUri!!) })
                DropdownMenuItem(text = { Text("إرفاق صورة / PDF") }, leadingIcon = { Icon(Icons.Filled.AttachFile, null) },
                    onClick = { menu = false; picker.launch(arrayOf("application/pdf", "image/*")) })
            }
        }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)) {
            if (docs.isEmpty()) item { EmptyState("لا توجد مستندات. أضف هوية أو توكيلاً أو محضراً") }
            items(docs, key = { it.id }) { d ->
                ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (d.mime.startsWith("image")) Icons.Filled.Image else Icons.Filled.PictureAsPdf, null,
                            tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.name, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                            Text("${d.category} • ${Fmt.date(d.createdAt)}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { DocStore.open(ctx, d.relPath, d.mime) }) { Icon(Icons.Filled.OpenInNew, "فتح") }
                        IconButton(onClick = { DocStore.share(ctx, DocStore.file(ctx, d.relPath), d.mime) }) { Icon(Icons.Filled.Share, "مشاركة") }
                        IconButton(onClick = { toDelete = d }) { Icon(Icons.Filled.Delete, "حذف") }
                    }
                }
            }
        }
    }

    pending?.let { uri ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("تصنيف المستند") },
            text = { DropdownField("النوع", category, DocCategories, { category = it }) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) { DocStore.save(ctx, caseId, uri) }
                        if (saved != null) vm.addDocument(DocumentEntity(caseId = caseId, category = category,
                            name = saved.displayName, relPath = saved.relPath, mime = saved.mime))
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("إلغاء") } }
        )
    }
    toDelete?.let { d -> ConfirmDialog("حذف المستند", "سيتم حذف الملف نهائياً من الجهاز.", "حذف",
        { DocStore.delete(ctx, d.relPath); vm.deleteDocument(d) }, { toDelete = null }) }
}
