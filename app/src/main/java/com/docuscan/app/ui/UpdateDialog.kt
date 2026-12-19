package com.docuscan.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.docuscan.app.BuildConfig
import com.docuscan.app.update.ApkInstaller
import com.docuscan.app.update.UpdateInfo
import java.io.File
import kotlinx.coroutines.launch

private enum class Stage { Offer, Downloading, Ready, Failed }

/**
 * Shown when a newer release exists. "Update" downloads the APK and launches the system installer;
 * a "Release page" button opens the GitHub release so it can be grabbed manually instead.
 */
@Composable
fun UpdateDialog(info: UpdateInfo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf(Stage.Offer) }
    var progress by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    var apkFile by remember { mutableStateOf<File?>(null) }

    fun startDownload() {
        error = null
        stage = Stage.Downloading
        progress = 0f
        scope.launch {
            runCatching {
                val apk = ApkInstaller.download(context, info.downloadUrl) { progress = it }
                apkFile = apk
                if (ApkInstaller.canInstall(context)) {
                    ApkInstaller.install(context, apk)
                    onDismiss()
                } else {
                    stage = Stage.Ready
                }
            }.onFailure {
                error = it.message ?: it.javaClass.simpleName
                stage = Stage.Failed
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (stage != Stage.Downloading) onDismiss() },
        title = { Text(if (stage == Stage.Ready) "설치 준비 완료" else "업데이트 있음") },
        text = {
            Column {
                when (stage) {
                    Stage.Offer -> {
                        Text(
                            "도큐스캔 ${info.versionName} 버전을 사용할 수 있습니다. 현재 버전은 " +
                                "${BuildConfig.VERSION_NAME}입니다."
                        )
                        if (info.notes.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                info.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .heightIn(max = 180.dp)
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                    }
                    Stage.Downloading -> {
                        Text("도큐스캔 ${info.versionName} 다운로드 중…")
                        Spacer(Modifier.height(12.dp))
                        if (progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Stage.Ready -> {
                        Text(
                            "다운로드가 완료되었습니다. 도큐스캔의 업데이트 설치를 허용한 뒤 " +
                                "'설치'를 눌러 마무리하세요."
                        )
                    }
                    Stage.Failed -> {
                        Text("다운로드에 실패했습니다. 다시 시도하거나 릴리스 페이지에서 APK를 받아 주세요.")
                        error?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (stage) {
                Stage.Offer, Stage.Failed -> Button(onClick = { startDownload() }) { Text("업데이트") }
                Stage.Downloading -> Button(onClick = {}, enabled = false) { Text("다운로드 중…") }
                Stage.Ready -> Button(onClick = {
                    val apk = apkFile
                    if (apk != null && ApkInstaller.canInstall(context)) {
                        runCatching { ApkInstaller.install(context, apk) }
                    } else {
                        ApkInstaller.openInstallPermissionSettings(context)
                    }
                }) { Text("설치") }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { ApkInstaller.openReleasePage(context, info.releasePageUrl) }) {
                    Text("릴리스 페이지")
                }
                TextButton(onClick = onDismiss, enabled = stage != Stage.Downloading) { Text("나중에") }
            }
        }
    )
}
