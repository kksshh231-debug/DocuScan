package com.docuscan.app.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.docuscan.app.BuildConfig
import com.docuscan.app.DocViewModel
import com.docuscan.app.data.AppSettings
import com.docuscan.app.scan.FILTERS
import com.docuscan.app.update.UpdateChecker
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val s = vm.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val inboxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (e: Exception) {
            }
            vm.updateSettings(vm.settings.copy(inboxUri = uri.toString(), inboxEnabled = true))
            scope.launch { snackbar.showSnackbar("받은 문서함 폴더를 설정했습니다") }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "설정",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        SectionTitle("새 페이지 기본 필터")
        Text(
            "모든 새 페이지에 적용됩니다. 편집기에서 페이지별로 바꿀 수도 있습니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FILTERS) { f ->
                FilterChip(
                    selected = s.defaultFilter == f.id,
                    onClick = { vm.updateSettings(s.copy(defaultFilter = f.id)) },
                    label = { Text(f.label) }
                )
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("카메라 및 책 스캔")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("촬영 시 자동 자르기 및 똑바로 펴기", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "촬영 직후 페이지 모서리를 자동으로 감지하고 원근을 바로잡아 글자를 똑바로 펴 줍니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = s.autoCropOnCapture,
                onCheckedChange = { vm.updateSettings(s.copy(autoCropOnCapture = it)) }
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("흔들림 없으면 자동 촬영", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "문서가 프레임 안에서 움직이지 않으면 자동으로 촬영합니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = s.autoCapture,
                onCheckedChange = { vm.updateSettings(s.copy(autoCapture = it)) }
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("책 펼침면 2쪽 분할을 기본으로", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "가로로 찍은 책 두 쪽 사진을 가운데 제본선 기준으로 두 페이지로 나눕니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = s.bookSplitMode,
                onCheckedChange = { vm.updateSettings(s.copy(bookSplitMode = it)) }
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("자동 보정")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "모든 페이지를 자동으로 밝게 하고 레벨 보정",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "기기 안에서 빠른 레벨 스트레치로 처리하므로 편집할 때 페이지가 더 깔끔하게 보이고 내보낼 때도 보정이 적용됩니다. 속도와 배터리에는 눈에 띄는 영향이 없습니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Switch(
                checked = s.autoEnhance,
                onCheckedChange = { vm.updateSettings(s.copy(autoEnhance = it)) }
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("내보내기 형식")
        RadioRow(
            label = "PDF + JPG",
            hint = "두 형식을 모두 저장",
            selected = s.format == "both",
            onClick = { vm.updateSettings(s.copy(format = "both")) }
        )
        RadioRow(
            label = "PDF만",
            hint = "여러 페이지를 파일 하나로",
            selected = s.format == "pdf",
            onClick = { vm.updateSettings(s.copy(format = "pdf")) }
        )
        RadioRow(
            label = "JPG만",
            hint = "페이지마다 이미지 한 장",
            selected = s.format == "jpg",
            onClick = { vm.updateSettings(s.copy(format = "jpg")) }
        )

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("JPEG 내보내기")
        Text(
            "품질: ${s.jpegQuality}% — 100%는 최고 품질 유지",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = s.jpegQuality.toFloat(),
            onValueChange = { vm.updateSettings(s.copy(jpegQuality = it.toInt())) },
            valueRange = 90f..100f
        )
        Row(Modifier.padding(bottom = 6.dp)) {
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

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("PDF 내보내기")
        Text(
            "페이지 형식 — '이미지에 맞춤'은 각 페이지의 원래 비율을 그대로 사용합니다(여백 없음).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(com.docuscan.app.data.PageFormat.entries) { f ->
                FilterChip(
                    selected = s.pageFormat == f.name,
                    onClick = { vm.updateSettings(s.copy(pageFormat = f.name)) },
                    label = { Text(f.label) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "품질 프리셋 — DPI가 높을수록 글자가 선명하고 파일이 커집니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        com.docuscan.app.data.PdfQualityPreset.entries.forEach { q ->
            RadioRow(
                label = q.label,
                hint = "${q.targetDpi} dpi${if (q.forceGrayscale) ", 회색조" else ""}",
                selected = s.pdfQuality == q.name,
                onClick = { vm.updateSettings(s.copy(pdfQuality = q.name)) }
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("받은 문서함 모드")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "내보낸 파일을 지정한 폴더에 자동으로 저장",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (s.inboxEnabled && s.inboxUri.isNotBlank()) {
                    Text(
                        "폴더 설정됨",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Switch(
                checked = s.inboxEnabled,
                onCheckedChange = { on ->
                    if (on && s.inboxUri.isBlank()) {
                        inboxLauncher.launch(null)
                    } else {
                        vm.updateSettings(s.copy(inboxEnabled = on))
                    }
                }
            )
        }
        if (s.inboxEnabled && s.inboxUri.isNotBlank()) {
            OutlinedButton(onClick = { inboxLauncher.launch(null) }) {
                Text("폴더 변경")
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("접근성 모드")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "음성 안내와 진동 피드백을 제공하며, 카메라에서 볼륨 버튼을 셔터로 사용합니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = s.accessibilityEnabled,
                onCheckedChange = { vm.updateSettings(s.copy(accessibilityEnabled = it)) }
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("화면 테마")
        RadioRow(
            label = "시스템",
            hint = "기기 테마를 따름",
            selected = s.theme == "system",
            onClick = { vm.updateSettings(s.copy(theme = "system")) }
        )
        RadioRow(
            label = "라이트",
            hint = "항상 밝게",
            selected = s.theme == "light",
            onClick = { vm.updateSettings(s.copy(theme = "light")) }
        )
        RadioRow(
            label = "다크",
            hint = "항상 어둡게",
            selected = s.theme == "dark",
            onClick = { vm.updateSettings(s.copy(theme = "dark")) }
        )

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("업데이트")
        Text(
            "도큐스캔은 시작할 때 GitHub 릴리스에서 새 버전을 확인합니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (vm.noUpdateFound) {
            Text(
                "최신 버전을 사용 중입니다.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        val availableUpdate = vm.latestUpdate
        if (availableUpdate != null) {
            Button(onClick = { vm.openUpdateDialog() }) {
                Text("${availableUpdate.versionName} 버전으로 업데이트")
            }
        } else {
            OutlinedButton(
                onClick = {
                    if (!vm.updateChecking) {
                        vm.beginUpdateCheck(manual = true)
                        scope.launch {
                            vm.finishUpdateCheck(
                                runCatching { UpdateChecker.check() }.getOrNull(),
                                manual = true
                            )
                        }
                    }
                },
                enabled = !vm.updateChecking
            ) {
                Text(if (vm.updateChecking) "확인 중…" else "업데이트 확인")
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SectionTitle("정보")
        Row(Modifier.padding(vertical = 6.dp)) {
            Text("버전", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            "도큐스캔은 로컬 우선 문서 스캐너입니다. 스캔, 필터 적용, 내보내기가 모두 기기 안에서 이루어지며 " +
                "문서는 오롯이 내 것으로 남습니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun RadioRow(label: String, hint: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
