package com.torjanan.tjchatt.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.AppCheckDiagnostic
import com.torjanan.tjchatt.core.DocumentParserHelper
import com.torjanan.tjchatt.core.UploadedDocFile
import com.torjanan.tjchatt.data.model.AiChatMessage
import com.torjanan.tjchatt.data.repository.ExtractedDocData
import com.torjanan.tjchatt.ui.theme.CosmicPink
import com.torjanan.tjchatt.ui.theme.ElectricBlue
import com.torjanan.tjchatt.ui.theme.EmeraldNeon
import com.torjanan.tjchatt.ui.theme.EmeraldPrimary
import com.torjanan.tjchatt.ui.theme.RoyalPurple
import com.torjanan.tjchatt.ui.theme.SkyCyan
import com.torjanan.tjchatt.ui.theme.SpecularWhiteHigh
import com.torjanan.tjchatt.ui.theme.SpecularWhiteLow
import com.torjanan.tjchatt.ui.theme.SunsetOrange
import com.torjanan.tjchatt.ui.theme.UniverseGlassDark
import com.torjanan.tjchatt.ui.theme.VioletNeon
import com.torjanan.tjchatt.ui.theme.YellowHeartGold
import com.torjanan.tjchatt.ui.theme.isDark
import com.torjanan.tjchatt.ui.viewmodel.AiUiState
import com.torjanan.tjchatt.ui.viewmodel.DocExtractionUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiDocumentWorkspace(
    context: Context,
    attachedDoc: UploadedDocFile?,
    docMessages: List<AiChatMessage>,
    docUiState: AiUiState,
    docExtractionState: DocExtractionUiState,
    appCheckDiagnostic: AppCheckDiagnostic?,
    onAttachDocumentUri: (Uri) -> Unit,
    onClearDocument: () -> Unit,
    onAskAboutDoc: (String) -> Unit,
    onExtractStructuredData: () -> Unit,
    onVerifyAppCheck: () -> Unit,
    onRetryDoc: () -> Unit,
    onDismissDocError: () -> Unit,
    onDismissExtractionError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.isDark
    val listState = rememberLazyListState()

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAttachDocumentUri(uri)
        }
    }

    LaunchedEffect(docMessages.size, docMessages.lastOrNull()?.text) {
        if (docMessages.isNotEmpty()) {
            listState.animateScrollToItem(docMessages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (docUiState is AiUiState.Error) {
            AiErrorBanner(
                context = context,
                message = docUiState.message,
                isAppCheckError = docUiState.isAppCheckError,
                debugTokenUuid = docUiState.debugTokenUuid,
                firebaseProjectId = docUiState.firebaseProjectId,
                firebaseAppId = docUiState.firebaseAppId,
                appCheckDiagnostic = appCheckDiagnostic,
                hasRetry = !docUiState.failedPrompt.isNullOrBlank(),
                onVerifyAppCheck = onVerifyAppCheck,
                onRetry = onRetryDoc,
                onDismiss = onDismissDocError
            )
        }

        if (docExtractionState is DocExtractionUiState.Error) {
            AiErrorBanner(
                context = context,
                message = docExtractionState.message,
                isAppCheckError = docExtractionState.isAppCheckError,
                debugTokenUuid = docExtractionState.debugTokenUuid,
                firebaseProjectId = docExtractionState.firebaseProjectId,
                firebaseAppId = docExtractionState.firebaseAppId,
                appCheckDiagnostic = appCheckDiagnostic,
                hasRetry = attachedDoc != null,
                onVerifyAppCheck = onVerifyAppCheck,
                onRetry = onExtractStructuredData,
                onDismiss = onDismissExtractionError
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Upload Card or Loaded Document Header
            item(key = "doc_header_card") {
                if (attachedDoc == null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(listOf(SpecularWhiteHigh, SkyCyan.copy(alpha = 0.55f), VioletNeon.copy(alpha = 0.4f)))
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Brush.linearGradient(listOf(RoyalPurple, SkyCyan))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.UploadFile,
                                    contentDescription = "Upload document",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Analyze Docs & Files",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Upload PDF (.pdf), Word (.docx), Excel (.xlsx), or PowerPoint (.pptx) files to summarize key points, extract structured data, and ask grounded questions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "PDF" to CosmicPink,
                                    "DOCX" to ElectricBlue,
                                    "XLSX" to EmeraldPrimary,
                                    "PPTX" to SunsetOrange
                                ).forEach { (badge, color) ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = color.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = color,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    docPickerLauncher.launch(DocumentParserHelper.SUPPORTED_PICKER_MIME_TYPES)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ai_doc_upload_button")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Choose PDF, Word, Excel or PPTX", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    val badgeColor = when (attachedDoc.extension) {
                        "pdf" -> CosmicPink
                        "docx" -> ElectricBlue
                        "xlsx" -> EmeraldPrimary
                        "pptx" -> SunsetOrange
                        else -> VioletNeon
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(badgeColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = attachedDoc.extension.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = badgeColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = attachedDoc.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${attachedDoc.formattedSize} • ${attachedDoc.previewNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onClearDocument,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove document",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onAskAboutDoc("Summarize the key points, main themes, and important takeaways from this document clearly with bullet points.")
                                    },
                                    enabled = docUiState !is AiUiState.Generating,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("ai_doc_summarize_button")
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Summarize Key Points", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = onExtractStructuredData,
                                    enabled = docExtractionState !is DocExtractionUiState.Extracting,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("ai_doc_extract_button")
                                ) {
                                    Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Extract Structured Data", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = {
                                        docPickerLauncher.launch(DocumentParserHelper.SUPPORTED_PICKER_MIME_TYPES)
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Replace File", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Structured JSON Extraction Loading / Card
            when (docExtractionState) {
                is DocExtractionUiState.Extracting -> {
                    item(key = "doc_extract_loading") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(color = SkyCyan, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Extracting structured schema data from ${docExtractionState.fileName}...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                is DocExtractionUiState.Success -> {
                    item(key = "doc_extract_result") {
                        StructuredDocExtractionCard(
                            context = context,
                            data = docExtractionState.data,
                            isDark = isDark
                        )
                    }
                }
                else -> Unit
            }

            // Grounded Q&A Messages for the Document
            itemsIndexed(docMessages, key = { index, msg -> "${msg.id}_$index" }) { _, msg ->
                val bubbleShape = if (msg.fromUser) {
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
                } else {
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = when {
                            msg.fromUser -> RoyalPurple
                            isDark -> UniverseGlassDark
                            else -> MaterialTheme.colorScheme.surface
                        },
                        shape = bubbleShape,
                        border = if (msg.fromUser) null else BorderStroke(
                            0.9.dp,
                            Brush.verticalGradient(listOf(SpecularWhiteHigh, SkyCyan.copy(alpha = 0.35f), SpecularWhiteLow))
                        ),
                        modifier = Modifier.widthIn(max = 315.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                            if (msg.streaming && msg.text.isBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        color = SkyCyan,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = (docUiState as? AiUiState.Generating)?.statusText ?: "Analyzing...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.fromUser) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StructuredDocExtractionCard(
    context: Context,
    data: ExtractedDocData,
    isDark: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) UniverseGlassDark else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = YellowHeartGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = data.documentTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldPrimary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = data.documentType,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldNeon,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (data.executiveSummary.isNotBlank()) {
                Text(
                    text = data.executiveSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (data.keyPoints.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Text(
                    text = "Key Points",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SkyCyan
                )
                data.keyPoints.forEach { point ->
                    Text(
                        text = "• $point",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (data.entitiesAndMetrics.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Text(
                    text = "Extracted Fields & Metrics",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldNeon
                )
                data.entitiesAndMetrics.forEach { metric ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = metric.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.45f)
                        )
                        Text(
                            text = metric.value,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(0.55f)
                        )
                    }
                }
            }

            if (data.actionItems.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Text(
                    text = "Action Items",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = VioletNeon
                )
                data.actionItems.forEach { item ->
                    Text(
                        text = "✓ $item",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = {
                        val copyText = buildString {
                            appendLine("${data.documentTitle} (${data.documentType})")
                            if (data.executiveSummary.isNotBlank()) {
                                appendLine()
                                appendLine(data.executiveSummary)
                            }
                            if (data.keyPoints.isNotEmpty()) {
                                appendLine("\nKey Points:")
                                data.keyPoints.forEach { appendLine("- $it") }
                            }
                            if (data.entitiesAndMetrics.isNotEmpty()) {
                                appendLine("\nExtracted Data:")
                                data.entitiesAndMetrics.forEach { appendLine("${it.label}: ${it.value}") }
                            }
                            if (data.actionItems.isNotEmpty()) {
                                appendLine("\nAction Items:")
                                data.actionItems.forEach { appendLine("- $it") }
                            }
                        }
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("TJ AI Extracted Data", copyText))
                        Toast.makeText(context, "Structured data copied", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Report", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
