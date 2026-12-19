package com.docuscan.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.docuscan.app.DocViewModel
import com.docuscan.app.ScannedPage
import com.docuscan.app.scan.AutoEnhance
import com.docuscan.app.scan.BitmapUtil
import com.docuscan.app.scan.Exporter
import com.docuscan.app.scan.FILTERS
import com.docuscan.app.scan.applyFilter
import com.docuscan.app.util.ShareUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun EditorScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val page = vm.pages.getOrNull(vm.selectedPage)

    var cropMode by remember { mutableStateOf(false) }
    var cropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showAdjust by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var exportCurrent by remember { mutableIntStateOf(0) }
    var exportTotal by remember { mutableIntStateOf(0) }
    var exportCancelFlag by remember { mutableStateOf<AtomicBoolean?>(null) }
    var saveMenu by remember { mutableStateOf(false) }
    var jpgOptions by remember { mutableStateOf(false) }
    var addDialog by remember { mutableStateOf(false) }
    var discardDialog by remember { mutableStateOf(false) }
    var renameDialog by remember { mutableStateOf(false) }
    var pageManagerOpen by remember { mutableStateOf(false) }
    var applyToAll by remember { mutableStateOf(false) }
    var comparingOriginal by remember { mutableStateOf(false) }
    var rememberCameraForSession by remember(vm.cameraPreferredForSession) {
        mutableStateOf(vm.cameraPreferredForSession)
    }

    val pagesStripState = rememberLazyListState()

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val bitmaps = withContext(Dispatchers.IO) {
                    uris.mapNotNull { BitmapUtil.loadFromUri(context, it, DocViewModel.MAX_IMPORT_DIM) }
                }
                if (bitmaps.isNotEmpty()) vm.addBitmaps(bitmaps)
                else snackbar.showSnackbar("이미지를 불러올 수 없습니다")
            }
        }
    }

    fun openCropForCurrentPage() {
        val cur = vm.pages.getOrNull(vm.selectedPage) ?: return
        scope.launch {
            val full = withContext(Dispatchers.IO) { vm.pageStore.loadRawOrFull(cur.id) }
            if (full != null) {
                cropBitmap = full
                cropMode = true
            }
        }
    }

    LaunchedEffect(vm.screen, vm.autoCropNextPage, page?.id) {
        if (vm.screen == com.docuscan.app.Screen.Editor && vm.autoCropNextPage && page != null) {
            vm.consumeAutoCropNextPage()
            openCropForCurrentPage()
        }
    }

    LaunchedEffect(vm.selectedPage, vm.pages.size) {
        if (vm.selectedPage in vm.pages.indices) {
            runCatching { pagesStripState.animateScrollToItem((vm.selectedPage + 1).coerceAtMost(vm.pages.size)) }
        }
    }

    if (page == null) {
        LaunchedEffect(Unit) { vm.selectTab(com.docuscan.app.Tab.Home) }
        return
    }

    // Load display-resolution bitmap from disk-backed PageStore.
    val srcBitmap by produceState<Bitmap?>(initialValue = null, page.id, page.bitmapRevision) {
        value = withContext(Dispatchers.IO) { vm.pageStore.loadPreview(page.id, 1800) }
    }

    val autoEnhance = vm.settings.autoEnhance
    var filtered by remember(page.id, page.bitmapRevision, page.filterId, page.brightness, page.contrast, autoEnhance) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(srcBitmap, page.filterId, page.brightness, page.contrast, autoEnhance) {
        val src = srcBitmap ?: return@LaunchedEffect
        filtered = withContext(Dispatchers.Default) {
            val base = applyFilter(src, page.filterId, page.brightness, page.contrast)
            if (autoEnhance) AutoEnhance.apply(base) else base
        }
    }

    // Cached mini filter previews for the current page.
    val filterMiniPreviews = remember(page.id, page.bitmapRevision) { mutableStateMapOf<String, Bitmap>() }
    LaunchedEffect(srcBitmap, page.id, page.bitmapRevision) {
        val src = srcBitmap ?: return@LaunchedEffect
        val mini = withContext(Dispatchers.Default) { BitmapUtil.fitMax(src, 110) }
        for (opt in FILTERS) {
            if (!filterMiniPreviews.containsKey(opt.id)) {
                val thumb = withContext(Dispatchers.Default) {
                    applyFilter(mini, opt.id, 0f, 1f)
                }
                filterMiniPreviews[opt.id] = thumb
            }
        }
    }

    var zoom by remember(page.id, page.bitmapRevision) { mutableFloatStateOf(1f) }
    var pan by remember(page.id, page.bitmapRevision) { mutableStateOf(Offset.Zero) }

    fun doExport(format: String) {
        val cancelFlag = AtomicBoolean(false)
        exportCancelFlag = cancelFlag
        exportCurrent = 0
        exportTotal = vm.pages.size
        exporting = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                Exporter.run(
                    context = context,
                    vm = vm,
                    format = format,
                    onProgress = { cur, tot ->
                        exportCurrent = cur
                        exportTotal = tot
                    },
                    isCancelled = { cancelFlag.get() }
                )
            }
            exporting = false
            exportCancelFlag = null
            if (res.cancelled) {
                snackbar.showSnackbar("내보내기를 취소했습니다")
                return@launch
            }
            val where = when (format) {
                "jpg" -> "Pictures/DocuScan"
                else -> "Download/DocuScan"
            }
            val what = when (format) {
                "both" -> "PDF + JPG"
                "pdf" -> "PDF"
                "jpg" -> "JPGs"
                else -> "문서"
            }
            val inbox = if (vm.settings.inboxEnabled) " + 받은 문서함" else ""
            snackbar.showSnackbar("$what 파일을 $where$inbox 에 저장했습니다")
            vm.newDoc()
            vm.selectTab(com.docuscan.app.Tab.Documents)
        }
    }

    fun sharePdf() {
        val cancelFlag = AtomicBoolean(false)
        exportCancelFlag = cancelFlag
        exportCurrent = 0
        exportTotal = vm.pages.size
        exporting = true
        scope.launch {
            val f = withContext(Dispatchers.IO) {
                Exporter.makePdf(
                    context = context,
                    vm = vm,
                    onProgress = { cur, tot ->
                        exportCurrent = cur
                        exportTotal = tot
                    },
                    isCancelled = { cancelFlag.get() }
                )
            }
            exporting = false
            exportCancelFlag = null
            if (f != null) ShareUtil.shareFile(context, f, "application/pdf")
        }
    }

    BackHandler(enabled = cropMode) {
        cropMode = false
        cropBitmap = null
    }

    if (cropMode && cropBitmap != null) {
        CropOverlay(
            bitmap = cropBitmap!!,
            initialNormQuad = page.cropQuadNorm,
            onApply = { bmp, quadNorm, rotDeg ->
                vm.replaceSelected(bmp, cropQuadNorm = quadNorm, rawRotDegrees = rotDeg)
                cropMode = false
                cropBitmap = null
            },
            onCancel = {
                cropMode = false
                cropBitmap = null
            }
        )
        return
    }

    if (renameDialog) {
        var draftTitle by remember { mutableStateOf(vm.documentTitle) }
        AlertDialog(
            onDismissRequest = { renameDialog = false },
            title = { Text("문서 이름") },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    singleLine = true,
                    label = { Text("제목") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateDocumentTitle(draftTitle.trim().ifBlank { "스캔" })
                    renameDialog = false
                }) { Text("저장") }
            },
            dismissButton = {
                TextButton(onClick = { renameDialog = false }) { Text("취소") }
            }
        )
    }

    if (pageManagerOpen) {
        PageManagerDialog(
            vm = vm,
            onDismiss = { pageManagerOpen = false },
            onJump = { idx ->
                vm.selectPage(idx)
                pageManagerOpen = false
            }
        )
    }

    if (addDialog) {
        AlertDialog(
            onDismissRequest = { addDialog = false },
            title = { Text("페이지 추가") },
            text = {
                Column {
                    Text("카메라로 페이지를 더 스캔하거나 갤러리에서 이미지를 가져오세요.")
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "이번 실행 동안 카메라 자동 사용",
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = rememberCameraForSession,
                            onCheckedChange = { rememberCameraForSession = it }
                        )
                    }
                    Text(
                        "도큐스캔을 종료할 때까지 적용됩니다.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        addDialog = false
                        vm.updateCameraPreferredForSession(rememberCameraForSession)
                        vm.openCamera(fromEditor = true, autoCrop = false)
                    }) {
                        Icon(AppIcons.Camera, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("카메라")
                    }
                    TextButton(onClick = {
                        addDialog = false
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(AppIcons.Gallery, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("갤러리")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { addDialog = false }) { Text("취소") }
            }
        )
    }

    if (discardDialog) {
        AlertDialog(
            onDismissRequest = { discardDialog = false },
            title = { Text("이 스캔을 삭제할까요?") },
            text = { Text("임시 저장된 ${vm.pages.size}페이지가 모두 삭제됩니다.") },
            confirmButton = {
                TextButton(onClick = {
                    discardDialog = false
                    vm.newDoc()
                    vm.selectTab(com.docuscan.app.Tab.Home)
                }) { Text("삭제", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { discardDialog = false }) { Text("계속 편집") }
            }
        )
    }

    if (jpgOptions) {
        JpgOptionsDialog(
            vm = vm,
            onExport = { jpgOptions = false; doExport("jpg") },
            onDismiss = { jpgOptions = false }
        )
    }

    if (exporting) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("문서 내보내는 중…") },
            text = {
                Column {
                    val tot = exportTotal.coerceAtLeast(1)
                    val prog = (exportCurrent.toFloat() / tot).coerceIn(0f, 1f)
                    Text("${tot}페이지 중 ${exportCurrent}페이지 처리 중")
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { exportCancelFlag?.set(true) }) { Text("취소") }
            }
        )
    }

    Column(Modifier.fillMaxSize()) {
        // ===== Top bar =====
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (vm.pages.isNotEmpty()) discardDialog = true else vm.selectTab(com.docuscan.app.Tab.Home) }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "뒤로")
            }
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { renameDialog = true }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        vm.documentTitle.ifBlank { "제목 없는 스캔" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "이름 변경",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${vm.selectedPage + 1} / ${vm.pages.size} 페이지 · 눌러서 관리",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { pageManagerOpen = true }
                )
            }
            IconButton(onClick = { sharePdf() }) {
                Icon(Icons.Default.Share, contentDescription = "공유")
            }
            Box {
                IconButton(onClick = { saveMenu = true }) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "저장")
                }
                DropdownMenu(expanded = saveMenu, onDismissRequest = { saveMenu = false }) {
                    DropdownMenuItem(text = { Text("PDF + JPG로 저장") }, onClick = { saveMenu = false; doExport("both") })
                    DropdownMenuItem(text = { Text("PDF로 저장") }, onClick = { saveMenu = false; doExport("pdf") })
                    DropdownMenuItem(text = { Text("JPG로 저장") }, onClick = { saveMenu = false; doExport("jpg") })
                    DropdownMenuItem(
                        text = { Text("JPG로 저장 (옵션…)") },
                        onClick = { saveMenu = false; jpgOptions = true }
                    )
                }
            }
        }

        // ===== Image area (pinch-to-zoom + hold-to-compare) =====
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .pointerInput(page.id) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        val nextZoom = (zoom * zoomChange).coerceIn(1f, 5f)
                        zoom = nextZoom
                        pan = if (nextZoom > 1.02f) {
                            Offset(pan.x + panChange.x, pan.y + panChange.y)
                        } else {
                            Offset.Zero
                        }
                    }
                }
                .pointerInput(page.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (zoom > 1.1f) {
                                zoom = 1f
                                pan = Offset.Zero
                            } else {
                                zoom = 2.4f
                            }
                        }
                    )
                }
        ) {
            val f = filtered
            val displayBmp = if (comparingOriginal) srcBitmap else (f ?: srcBitmap)
            if (displayBmp != null) {
                Image(
                    bitmap = displayBmp.asImageBitmap(),
                    contentDescription = "스캔한 페이지",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = pan.x
                            translationY = pan.y
                        },
                    contentScale = ContentScale.Fit
                )
            }
            if (f == null && !comparingOriginal) {
                LinearProgressIndicator(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                )
            }

            // Hold-to-compare Original vs Filtered badge
            if (page.filterId != "original" || page.brightness != 0f || page.contrast != 1f || autoEnhance) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (comparingOriginal) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.55f),
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    comparingOriginal = true
                                    tryAwaitRelease()
                                    comparingOriginal = false
                                }
                            )
                        }
                ) {
                    Text(
                        if (comparingOriginal) "원본" else "길게 눌러 비교",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // ===== Bottom control deck (translucent glass) =====
        GlassPanel(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionButton("자르기", AppIcons.Crop) { openCropForCurrentPage() }
                ActionButton("회전", Icons.Default.Refresh) { vm.rotateSelected() }
                ActionButton("수평 보정", AppIcons.Ocr) {
                    vm.straightenSelected { leveled ->
                        scope.launch {
                            snackbar.showSnackbar(if (leveled) "페이지를 똑바로 폈습니다" else "이미 수평입니다")
                        }
                    }
                }
                ActionButton("분할", AppIcons.Gallery) {
                    vm.splitSelectedSpread()
                    scope.launch { snackbar.showSnackbar("펼침면 2쪽을 왼쪽·오른쪽으로 나눴습니다") }
                }
                ActionButton("삭제", Icons.Default.Delete) { vm.removePage(vm.selectedPage) }
            }

            if (showAdjust) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("밝기", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { vm.resetAdjustments(applyToAll) }) { Text("초기화") }
                }
                Slider(
                    value = page.brightness,
                    onValueChange = { vm.setBrightness(it, applyToAll) },
                    valueRange = -1f..1f
                )
                Text("대비", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = page.contrast,
                    onValueChange = { vm.setContrast(it, applyToAll) },
                    valueRange = 0.5f..1.6f
                )
            }

            if (vm.pages.size > 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "필터와 조정을 ${vm.pages.size}페이지 전체에 적용",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Switch(checked = applyToAll, onCheckedChange = { applyToAll = it })
                }
            }
        }

        // ===== Filters with live mini thumbnails =====
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = showAdjust,
                    onClick = { showAdjust = !showAdjust },
                    label = { Text("조정") },
                    leadingIcon = {
                        Icon(
                            AppIcons.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
            itemsIndexed(FILTERS) { _, f ->
                val selected = page.filterId == f.id
                val previewThumb = filterMiniPreviews[f.id]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { vm.setFilter(f.id, applyToAll) }
                        .padding(2.dp)
                ) {
                    Box(
                        Modifier
                            .size(width = 52.dp, height = 60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            )
                    ) {
                        if (previewThumb != null) {
                            Image(
                                bitmap = previewThumb.asImageBitmap(),
                                contentDescription = f.label,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        f.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // ===== Pages strip (disk-backed lazy thumbnails) =====
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { pageManagerOpen = true },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            ) {
                Text(
                    "페이지 (${vm.pages.size}) ▾",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    if (vm.selectedPage > 0) {
                        vm.movePage(vm.selectedPage, -1)
                    } else {
                        scope.launch {
                            snackbar.showSnackbar(
                                if (vm.pages.size <= 1) "순서를 바꾸려면 페이지를 더 추가하세요"
                                else "이미 첫 번째 페이지입니다"
                            )
                        }
                    }
                }
            ) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "페이지를 왼쪽으로 이동")
            }
            IconButton(
                onClick = {
                    if (vm.selectedPage < vm.pages.size - 1) {
                        vm.movePage(vm.selectedPage, 1)
                    } else {
                        scope.launch {
                            snackbar.showSnackbar(
                                if (vm.pages.size <= 1) "순서를 바꾸려면 페이지를 더 추가하세요"
                                else "이미 마지막 페이지입니다"
                            )
                        }
                    }
                }
            ) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "페이지를 오른쪽으로 이동")
            }
            IconButton(onClick = { vm.removePage(vm.selectedPage) }, enabled = vm.pages.isNotEmpty()) {
                Icon(Icons.Default.Delete, contentDescription = "페이지 삭제", tint = MaterialTheme.colorScheme.error)
            }
        }

        LazyRow(
            state = pagesStripState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                AddPageTile {
                    if (vm.cameraPreferredForSession) {
                        vm.openCamera(fromEditor = true, autoCrop = false)
                    } else {
                        addDialog = true
                    }
                }
            }
            itemsIndexed(vm.pages, key = { _, p -> p.id }) { index, p ->
                val selected = index == vm.selectedPage
                PageStripTile(
                    vm = vm,
                    page = p,
                    index = index,
                    selected = selected,
                    onClick = { vm.selectPage(index) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun PageStripTile(
    vm: DocViewModel,
    page: ScannedPage,
    index: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val thumb by produceState<Bitmap?>(initialValue = null, page.id, page.bitmapRevision) {
        value = withContext(Dispatchers.IO) { vm.pageStore.loadThumb(page.id) }
    }
    Box(
        Modifier
            .size(68.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = "${index + 1}페이지",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Text(
            "${index + 1}",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(topStart = 8.dp))
                .padding(horizontal = 6.dp, vertical = 1.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun PageManagerDialog(
    vm: DocViewModel,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit
) {
    var jumpText by remember { mutableStateOf("") }
    var selectMode by remember { mutableStateOf(false) }
    val selectedSet = remember { mutableStateMapOf<Int, Boolean>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "전체 페이지 (${vm.pages.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        TextButton(onClick = { vm.reversePageOrder() }) { Text("순서 뒤집기") }
                        TextButton(onClick = {
                            selectMode = !selectMode
                            if (!selectMode) selectedSet.clear()
                        }) { Text(if (selectMode) "완료" else "선택") }
                    }
                }

                // Instant jump-to-page bar for huge 1,000–10,000 page books
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = jumpText,
                        onValueChange = { jumpText = it.filter(Char::isDigit) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("페이지로 이동 (1–${vm.pages.size})") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val target = jumpText.toIntOrNull()
                            if (target != null && target in 1..vm.pages.size) {
                                onJump(target - 1)
                            }
                        },
                        enabled = (jumpText.toIntOrNull() ?: 0) in 1..vm.pages.size
                    ) { Text("이동") }
                }

                if (selectMode && selectedSet.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${selectedSet.size}개 선택됨", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = {
                            vm.removePages(selectedSet.keys.toSet())
                            selectedSet.clear()
                            selectMode = false
                            if (vm.pages.isEmpty()) onDismiss()
                        }) {
                            Text("선택 삭제", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(vm.pages, key = { _, p -> p.id }) { idx, p ->
                        val isPicked = selectedSet[idx] == true
                        val isCurrent = idx == vm.selectedPage
                        val thumb by produceState<Bitmap?>(initialValue = null, p.id, p.bitmapRevision) {
                            value = withContext(Dispatchers.IO) { vm.pageStore.loadThumb(p.id) }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (isPicked || isCurrent) 2.5.dp else 1.dp,
                                    color = when {
                                        isPicked -> MaterialTheme.colorScheme.error
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    if (selectMode) {
                                        if (isPicked) selectedSet.remove(idx) else selectedSet[idx] = true
                                    } else {
                                        onJump(idx)
                                    }
                                }
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb!!.asImageBitmap(),
                                    contentDescription = "${idx + 1}페이지",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            if (isPicked) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .background(MaterialTheme.colorScheme.error, RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                "${idx + 1}",
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(topStart = 8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("닫기") }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        contentColor = LocalContentColor.current
    ) {
        Row(
            Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AddPageTile(onClick: () -> Unit) {
    Box(
        Modifier
            .size(68.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("추가", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun JpgOptionsDialog(vm: DocViewModel, onExport: () -> Unit, onDismiss: () -> Unit) {
    val s = vm.settings
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("JPG 내보내기 옵션") },
        text = {
            Column {
                Text("품질", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.jpegQuality.toFloat(),
                    onValueChange = { vm.updateSettings(s.copy(jpegQuality = it.toInt())) },
                    valueRange = 90f..100f
                )
                Text(
                    "${s.jpegQuality}% — 100%는 최고 품질 유지",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row {
                    FilterChip(
                        selected = s.jpegColor,
                        onClick = { vm.updateSettings(s.copy(jpegColor = true)) },
                        label = { Text("컬러") }
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = !s.jpegColor,
                        onClick = { vm.updateSettings(s.copy(jpegColor = false)) },
                        label = { Text("흑백") }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onExport) { Text("내보내기") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}
