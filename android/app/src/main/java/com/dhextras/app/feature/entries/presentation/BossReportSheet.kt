package com.dhextras.app.feature.entries.presentation

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dhextras.app.R
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.NotebookReportData
import com.dhextras.app.core.ui.components.DhIcons
import com.dhextras.app.core.ui.components.OutlinedActionButton
import com.dhextras.app.core.ui.components.PrimaryActionButton
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BossReportSheetOverlay(
    reportData: NotebookReportData,
    onShareError: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalWorldPalette.current
    val chooserTitle = stringResource(R.string.boss_report_share_chooser)
    val coroutineScope = rememberCoroutineScope()
    var isSharing by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (!isSharing) {
            onDismiss()
        }
    }

    // Render GPU-safe preview bitmap off the main thread; API 26+ NativeAllocationRegistry reclaims it safely.
    val previewBitmap by produceState<Bitmap?>(initialValue = null, key1 = reportData) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                NotebookReportBitmapRenderer.renderPreviewBitmap(context, reportData)
            }.getOrNull()
        }
    }
    val previewImageBitmap = remember(previewBitmap) {
        previewBitmap?.asImageBitmap()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DhColors.Scrim)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outline, sheetShape)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        if (reportData.entryType == EntryType.HOURS) {
                            R.string.boss_report_hours_title
                        } else {
                            R.string.boss_report_days_title
                        },
                    ),
                    style = DhTextStyles.TitleLarge,
                    color = palette.ink,
                )
                OutlinedActionButton(
                    text = stringResource(R.string.action_close),
                    icon = DhIcons.Cross,
                    onClick = onDismiss,
                    height = 48.dp,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 420.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFFDF7))
                    .border(2.dp, palette.outline, RoundedCornerShape(12.dp))
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center,
            ) {
                if (previewImageBitmap != null) {
                    Image(
                        bitmap = previewImageBitmap,
                        contentDescription = stringResource(R.string.boss_report_image_desc),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    CircularProgressIndicator(color = palette.accent)
                }
            }

            PrimaryActionButton(
                text = stringResource(R.string.boss_report_share_whatsapp),
                icon = DhIcons.Share,
                enabled = !isSharing && previewBitmap != null,
                onClick = {
                    if (isSharing) return@PrimaryActionButton
                    isSharing = true
                    coroutineScope.launch {
                        val shareUri = withContext(Dispatchers.IO) {
                            runCatching {
                                val exportBitmap = NotebookReportBitmapRenderer.renderExportBitmap(
                                    context,
                                    reportData,
                                )
                                NotebookReportBitmapRenderer.writePngAndGetShareUri(context, exportBitmap)
                            }.getOrNull()
                        }
                        isSharing = false
                        if (shareUri == null) {
                            onShareError()
                            return@launch
                        }
                        val launched = runCatching {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                clipData = ClipData.newRawUri(null, shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(chooser)
                        }.isSuccess
                        if (!launched) {
                            onShareError()
                        }
                    }
                },
                height = 64.dp,
            )
        }
    }
}
