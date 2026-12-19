package com.docuscan.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.docuscan.app.DocViewModel
import com.docuscan.app.data.DocRecord
import com.docuscan.app.util.ShareUtil
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun DocumentsScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { vm.refreshDocs() }

    var viewing by remember { mutableStateOf<DocRecord?>(null) }
    var renaming by remember { mutableStateOf<DocRecord?>(null) }
    var sortBy by remember { mutableStateOf("newest") }
    var query by remember { mutableStateOf("") }
    val filtered = if (query.isBlank()) {
        vm.docs
    } else {
        val q = query.trim()
        vm.docs.filter {
            it.title.contains(q, ignoreCase = true) || it.searchText.contains(q, ignoreCase = true)
        }
    }
    val docs = when (sortBy) {
        "name" -> filtered.sortedBy { it.title.lowercase() }
        "pages" -> filtered.sortedByDescending { it.pageCount }
        else -> filtered
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "문서",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("제목 검색…") }
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.material3.FilterChip(
                selected = sortBy == "newest",
                onClick = { sortBy = "newest" },
                label = { Text("최신순") }
            )
            androidx.compose.material3.FilterChip(
                selected = sortBy == "name",
                onClick = { sortBy = "name" },
                label = { Text("이름순") }
            )
            androidx.compose.material3.FilterChip(
                selected = sortBy == "pages",
                onClick = { sortBy = "pages" },
                label = { Text("페이지순") }
            )
        }
        Spacer(Modifier.height(8.dp))
        if (docs.isEmpty()) {
            EmptyState(
                Icons.Default.DateRange,
                "아직 문서가 없습니다",
                "홈 탭에서 첫 문서를 스캔하거나 가져와 보세요.",
                Modifier.fillMaxSize()
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(docs, key = { it.id }) { doc ->
                    DocCard(
                        doc = doc,
                        onClick = { viewing = doc },
                        onRename = { renaming = doc },
                        onDelete = {
                            vm.deleteDoc(doc.id)
                            scope.launch { snackbar.showSnackbar("문서를 삭제했습니다") }
                        }
                    )
                }
            }
        }
    }

    renaming?.let { doc ->
        var newName by remember(doc.id) { mutableStateOf(doc.title) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("문서 이름 변경") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("제목") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.renameDoc(doc.id, newName)
                    renaming = null
                }) { Text("저장") }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text("취소") }
            }
        )
    }

    viewing?.let { doc ->
        DocViewerDialog(
            doc = doc,
            onDismiss = { viewing = null },
            onShare = {
                when {
                    doc.pdfUri != null -> ShareUtil.shareUri(context, android.net.Uri.parse(doc.pdfUri), "application/pdf")
                    doc.jpgUris.isNotEmpty() -> ShareUtil.shareUri(context, android.net.Uri.parse(doc.jpgUris[0]), "image/jpeg")
                }
            },
            onDelete = {
                viewing = null
                vm.deleteDoc(doc.id)
                scope.launch { snackbar.showSnackbar("문서를 삭제했습니다") }
            },
            onOpenPdf = {
                doc.pdfUri?.let { ShareUtil.openUri(context, android.net.Uri.parse(it), "application/pdf") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocCard(doc: DocRecord, onClick: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val fmt = remember { SimpleDateFormat("yyyy년 M월 d일", Locale.KOREA) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menu = true }
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
        ) {
            if (doc.jpgUris.isNotEmpty()) {
                RemoteBitmap(doc.jpgUris.first(), Modifier.fillMaxSize(), maxDim = 600)
            } else {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Icon(
                        AppIcons.Gallery,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp).align(Alignment.Center),
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "옵션", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("이름 변경") }, onClick = {
                        menu = false
                        onRename()
                    })
                    DropdownMenuItem(text = { Text("공유") }, onClick = {
                        menu = false
                        when {
                            doc.pdfUri != null -> ShareUtil.shareUri(context, android.net.Uri.parse(doc.pdfUri), "application/pdf")
                            doc.jpgUris.isNotEmpty() -> ShareUtil.shareUri(context, android.net.Uri.parse(doc.jpgUris[0]), "image/jpeg")
                        }
                    })
                    DropdownMenuItem(text = { Text("삭제") }, onClick = {
                        menu = false
                        onDelete()
                    })
                }
            }
        }
        Column(Modifier.padding(10.dp)) {
            Text(
                doc.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                "${fmt.format(Date(doc.timestamp))} • ${doc.pageCount}페이지 • ${formatLabel(doc.format)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DocViewerDialog(
    doc: DocRecord,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onOpenPdf: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Text(
                doc.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "${doc.pageCount}페이지",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            if (doc.jpgUris.isNotEmpty()) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp)
                ) {
                    doc.jpgUris.forEach { uri ->
                        RemoteBitmap(uri, Modifier.fillMaxWidth().padding(vertical = 4.dp), maxDim = 1400)
                    }
                }
            } else {
                Text(
                    "이 문서는 PDF로만 내보냈습니다.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (doc.pdfUri != null) {
                    TextButton(onClick = onOpenPdf) { Text("PDF 열기") }
                }
                TextButton(onClick = onShare) { Text("공유") }
                TextButton(onClick = onDelete) { Text("삭제") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("닫기") }
            }
        }
    }
}

private fun formatLabel(format: String): String = when (format) {
    "pdf" -> "PDF"
    "jpg" -> "JPG"
    else -> "PDF + JPG"
}
