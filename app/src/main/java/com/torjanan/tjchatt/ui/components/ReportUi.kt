package com.torjanan.tjchatt.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.repository.AlreadyReportedException
import com.torjanan.tjchatt.data.repository.ReportLimitException
import com.torjanan.tjchatt.data.repository.ReportLogic
import com.torjanan.tjchatt.data.repository.ReportRepository
import com.torjanan.tjchatt.data.repository.ReportTarget
import com.torjanan.tjchatt.ui.theme.CallDeclineRed
import com.torjanan.tjchatt.ui.theme.OptionChats
import com.torjanan.tjchatt.ui.theme.OptionFavourite
import com.torjanan.tjchatt.ui.theme.OptionReels
import com.torjanan.tjchatt.ui.theme.ReportOrange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * One shared report entry point for every content menu (post, video,
 * reel, story, comment, profile). Menus only call
 * [ReportLauncher.request]; [ReportHost] (mounted once in the
 * authenticated shell) shows the reason dialog and submits through
 * [ReportRepository]. This keeps every menu wiring one line and the
 * dialog/design identical everywhere.
 */
object ReportLauncher {
    var pendingTarget by mutableStateOf<ReportTarget?>(null)
        private set

    fun request(target: ReportTarget) {
        pendingTarget = target
    }

    fun clear() {
        pendingTarget = null
    }
}

/** Orange flag colour, distinct from Block red and every other option. */
val TjReportOrange: Color = ReportOrange

/** "Report" row for a content/profile dropdown menu. */
@Composable
fun ReportMenuItem(target: ReportTarget, onClick: () -> Unit = {}) {
    val strings = LocalAppStrings.current
    DropdownMenuItem(
        text = { Text(strings.report, color = TjReportOrange) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Flag,
                contentDescription = null,
                tint = TjReportOrange,
                modifier = Modifier.size(TjPremiumTokens.IconSm)
            )
        },
        onClick = {
            onClick()
            ReportLauncher.request(target)
        },
        modifier = Modifier.testTag("report_${target.targetType}_${target.targetId}")
    )
}

/** Small orange flag button (comment rows, story viewer). */
@Composable
fun ReportIconButton(target: ReportTarget) {
    androidx.compose.material3.IconButton(
        onClick = { ReportLauncher.request(target) },
        modifier = Modifier
            .size(36.dp)
            .testTag("report_${target.targetType}_${target.targetId}")
    ) {
        Icon(
            imageVector = Icons.Filled.Flag,
            contentDescription = "Report",
            tint = TjReportOrange,
            modifier = Modifier.size(TjPremiumTokens.IconSm)
        )
    }
}

@Composable
fun ReportHost(reportRepository: ReportRepository) {
    val strings = LocalAppStrings.current
    val target = ReportLauncher.pendingTarget ?: return
    val scope = rememberCoroutineScope()
    var reason by remember(target) { mutableStateOf("scam") }
    var details by remember(target) { mutableStateOf("") }
    var sending by remember(target) { mutableStateOf(false) }
    var resultMessage by remember(target) { mutableStateOf<String?>(null) }

    val typeLabel = ReportLogic.targetLabel(target.targetType)
    val title = if (target.label.isNotBlank()) {
        "$typeLabel report karo — ${target.label}"
    } else {
        "$typeLabel report karo"
    }

    AlertDialog(
        onDismissRequest = { if (!sending) ReportLauncher.clear() },
        title = {
            Row {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = null,
                    tint = TjReportOrange,
                    modifier = Modifier.size(TjPremiumTokens.IconMd)
                )
                Spacer(modifier = Modifier.size(TjPremiumTokens.SpaceSm))
                Text(title, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                val message = resultMessage
                if (message != null) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Text(
                        text = "Wajah chuno. Report sirf admin ko jayegi, " +
                            "jis ko report kiya use pata nahi chalega.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    // Two chips per row, each reason its own colour.
                    val reasonColors = listOf(
                        CallDeclineRed, OptionReels,
                        OptionFavourite, OptionChats
                    )
                    ReportLogic.REASONS.chunked(2).forEachIndexed { rowIndex, rowReasons ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                        ) {
                            rowReasons.forEachIndexed { colIndex, item ->
                                val color = reasonColors[
                                    (rowIndex * 2 + colIndex) % reasonColors.size
                                ]
                                FilterChip(
                                    selected = reason == item,
                                    onClick = { reason = item },
                                    label = {
                                        Text(
                                            ReportLogic.reasonLabel(item),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Flag,
                                            contentDescription = null,
                                            tint = color,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = color.copy(alpha = 0.18f),
                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("report_reason_$item")
                                )
                            }
                            if (rowReasons.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = {
                            details = it.take(ReportLogic.MAX_DETAILS_CHARS)
                        },
                        placeholder = { Text(strings.reportDetailsOptional) },
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = TjPremiumTokens.SpaceSm)
                            .testTag("report_details_input")
                    )
                }
            }
        },
        confirmButton = {
            if (resultMessage != null) {
                TjGlassButton(
                    tone = TjGlassTone.PRIMARY,
                    compact = true,
                    onClick = { ReportLauncher.clear() }
                ) { Text(strings.okay) }
            } else {
                TjGlassButton(
                    tone = TjGlassTone.ORANGE,
                    compact = true,
                    enabled = !sending,
                    onClick = {
                        sending = true
                        scope.launch {
                            resultMessage = try {
                                reportRepository.submitReport(target, reason, details)
                                "Report bhej di gayi hai. Admin dekh kar action lega. Shukriya!"
                            } catch (e: AlreadyReportedException) {
                                e.message ?: "Tum ye pehle hi report kar chuke ho."
                            } catch (e: ReportLimitException) {
                                e.message ?: "Aaj ki reports ho gayi hain."
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                "Report nahi gayi. Internet check karke dobara try karo."
                            }
                            sending = false
                        }
                    }
                ) {
                    if (sending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(strings.sendReport)
                    }
                }
            }
        },
        dismissButton = {
            if (resultMessage == null) {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    enabled = !sending,
                    onClick = { ReportLauncher.clear() }
                ) { Text(strings.cancel) }
            }
        }
    )
}
