package com.torjanan.tjchatt.ui.screens

import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.ui.components.tjSheetColor

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.repository.FeedbackItem
import com.torjanan.tjchatt.data.repository.FeedbackLimitException
import com.torjanan.tjchatt.data.repository.FeedbackLogic
import com.torjanan.tjchatt.data.repository.ContentReportItem
import com.torjanan.tjchatt.data.repository.FeedbackRepository
import com.torjanan.tjchatt.data.repository.ReportLogic
import com.torjanan.tjchatt.data.repository.ReportRepository
import com.torjanan.tjchatt.data.repository.RechargeRepository
import com.torjanan.tjchatt.data.repository.RechargeLogic
import com.torjanan.tjchatt.data.repository.RechargeRequest
import com.torjanan.tjchatt.ui.components.TjGlassButton
import com.torjanan.tjchatt.ui.components.TjGlassTone
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.core.LocalAppStrings

/**
 * TJ AI Feedback assistant — a separate sheet inside the TJ AI screen.
 * It never touches the TJ AI chat/image/file/mic/Live Voice state:
 * feedback goes to its own Firestore collection (see
 * FeedbackRepository) and, for Abdul's admin account only, the same
 * sheet lists what users sent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackSheet(onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember {
        FeedbackRepository(
            FirebaseFirestore.getInstance(
                context.getString(R.string.firestore_database_id)
            )
        )
    }
    val isAdmin = remember { repository.isCurrentUserAdmin() }

    var category by remember { mutableStateOf("general") }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var remaining by remember { mutableStateOf<Int?>(null) }
    var adminItems by remember { mutableStateOf<List<FeedbackItem>>(emptyList()) }
    var adminLoading by remember { mutableStateOf(false) }
    var adminCursor by remember { mutableStateOf<DocumentSnapshot?>(null) }
    var adminHasMore by remember { mutableStateOf(false) }
    var adminLoadingMore by remember { mutableStateOf(false) }
    var adminError by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<FeedbackItem?>(null) }
    var deleting by remember { mutableStateOf(false) }

    // Admin content/user reports live in the same inbox sheet.
    val reportRepository = remember {
        ReportRepository(
            FirebaseFirestore.getInstance(
                context.getString(R.string.firestore_database_id)
            )
        )
    }
    var reportItems by remember { mutableStateOf<List<ContentReportItem>>(emptyList()) }
    var reportLoading by remember { mutableStateOf(false) }
    var reportCursor by remember { mutableStateOf<DocumentSnapshot?>(null) }
    var reportHasMore by remember { mutableStateOf(false) }
    var reportError by remember { mutableStateOf<String?>(null) }
    var reportDeleteTarget by remember { mutableStateOf<ContentReportItem?>(null) }

    fun refreshReports() {
        if (!isAdmin) return
        reportLoading = true
        reportError = null
        scope.launch {
            runCatching { reportRepository.loadAdminReportPage() }
                .onSuccess { page ->
                    reportItems = page.items
                    reportCursor = page.lastDocument
                    reportHasMore = page.hasMore
                }
                .onFailure {
                    reportError = strings.adminReportsLoadFailed
                }
            reportLoading = false
        }
    }

    fun loadMoreReports() {
        val cursor = reportCursor ?: return
        if (!isAdmin || reportLoading || !reportHasMore) return
        reportLoading = true
        scope.launch {
            runCatching { reportRepository.loadAdminReportPage(after = cursor) }
                .onSuccess { page ->
                    val seen = reportItems.mapTo(HashSet()) { it.id }
                    reportItems = reportItems + page.items.filter { seen.add(it.id) }
                    reportCursor = page.lastDocument ?: cursor
                    reportHasMore = page.hasMore
                }
                .onFailure { reportError = strings.adminOlderReportsLoadFailed }
            reportLoading = false
        }
    }

    val rechargeRepository = remember {
        RechargeRepository(
            FirebaseFirestore.getInstance(
                context.getString(R.string.firestore_database_id)
            )
        )
    }
    var rechargeItems by remember { mutableStateOf<List<RechargeRequest>>(emptyList()) }
    var rejectedItems by remember { mutableStateOf<List<RechargeRequest>>(emptyList()) }
    var rechargeCursor by remember { mutableStateOf<DocumentSnapshot?>(null) }
    var rejectedCursor by remember { mutableStateOf<DocumentSnapshot?>(null) }
    var rechargeHasMore by remember { mutableStateOf(false) }
    var rejectedHasMore by remember { mutableStateOf(false) }
    var rechargeLoadingMore by remember { mutableStateOf(false) }
    var rejectedLoadingMore by remember { mutableStateOf(false) }
    // Ek waqt mein ek hi approve/reject/release: double-tap par doosra
    // amal shuru hi nahi hota (button band + ye guard dono).
    var rechargeBusyId by remember { mutableStateOf<String?>(null) }
    var rejectTarget by remember { mutableStateOf<RechargeRequest?>(null) }
    var releaseTarget by remember { mutableStateOf<RechargeRequest?>(null) }
    var rechargeStatus by remember { mutableStateOf<String?>(null) }
    fun refreshRecharge() {
        if (!isAdmin) return
        scope.launch {
            // Purani pehle (ASC) + cursor: spam ke neeche asal purani
            // request dab nahi sakti, baqi load-more se aati hai.
            runCatching { rechargeRepository.loadPendingAdminPage() }
                .onSuccess { page ->
                    rechargeItems = page.items
                    rechargeCursor = page.lastDocument
                    rechargeHasMore = page.hasMore
                }
                .onFailure { rechargeStatus = strings.adminRechargeLoadFailed }
            runCatching { rechargeRepository.loadRejectedAdminPage() }
                .onSuccess { page ->
                    rejectedItems = page.items
                    rejectedCursor = page.lastDocument
                    rejectedHasMore = page.hasMore
                }
        }
    }

    fun loadMoreRecharge() {
        val cursor = rechargeCursor ?: return
        if (!isAdmin || rechargeLoadingMore || !rechargeHasMore) return
        rechargeLoadingMore = true
        scope.launch {
            runCatching { rechargeRepository.loadPendingAdminPage(after = cursor) }
                .onSuccess { page ->
                    rechargeItems = RechargeLogic.mergePages(rechargeItems, page.items)
                    rechargeCursor = page.lastDocument ?: cursor
                    rechargeHasMore = page.hasMore
                }
                .onFailure { rechargeStatus = strings.loadMoreFail }
            rechargeLoadingMore = false
        }
    }

    fun loadMoreRejected() {
        val cursor = rejectedCursor ?: return
        if (!isAdmin || rejectedLoadingMore || !rejectedHasMore) return
        rejectedLoadingMore = true
        scope.launch {
            runCatching { rechargeRepository.loadRejectedAdminPage(after = cursor) }
                .onSuccess { page ->
                    rejectedItems = RechargeLogic.mergePages(rejectedItems, page.items)
                    rejectedCursor = page.lastDocument ?: cursor
                    rejectedHasMore = page.hasMore
                }
                .onFailure { rechargeStatus = strings.loadMoreFail }
            rejectedLoadingMore = false
        }
    }

    fun refreshQuota() {
        scope.launch {
            remaining = runCatching {
                FeedbackLogic.remainingToday(repository.sentTodayCount().toLong())
            }.getOrNull()
        }
    }

    fun refreshAdmin() {
        if (!isAdmin) return
        adminLoading = true
        adminError = null
        scope.launch {
            runCatching { repository.loadAdminFeedbackPage() }
                .onSuccess { page ->
                    adminItems = page.items
                    adminCursor = page.lastDocument
                    adminHasMore = page.hasMore
                }
                .onFailure {
                    adminError = strings.adminFeedbackLoadFailed
                }
            adminLoading = false
        }
    }

    fun loadMoreAdmin() {
        val cursor = adminCursor ?: return
        if (!isAdmin || adminLoadingMore || !adminHasMore) return
        adminLoadingMore = true
        adminError = null
        scope.launch {
            runCatching { repository.loadAdminFeedbackPage(after = cursor) }
                .onSuccess { page ->
                    adminItems = FeedbackLogic.mergePages(adminItems, page.items)
                    adminCursor = page.lastDocument ?: cursor
                    adminHasMore = page.hasMore
                }
                .onFailure {
                    adminError = strings.adminOlderFeedbackLoadFailed
                }
            adminLoadingMore = false
        }
    }

    LaunchedEffect(Unit) {
        refreshQuota()
        refreshAdmin()
        refreshReports()
        refreshRecharge()
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = tjSheetColor(TjScreenColours.Feedback)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TjPremiumTokens.SpaceMd)
                .padding(bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Feedback,
                    contentDescription = null,
                    tint = RoseDeep,
                    modifier = Modifier.size(TjPremiumTokens.IconLg)
                )
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.feedbackAssistant,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.feedbackSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)
            ) {
                FeedbackLogic.CATEGORIES.forEach { cat ->
                    val selected = category == cat
                    Surface(
                        onClick = { category = cat },
                        shape = RoundedCornerShape(50),
                        color = if (selected) {
                            RosePrimary.copy(alpha = 0.20f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) RoseDeep else RosePrimary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("feedback_category_$cat")
                    ) {
                        Text(
                            text = FeedbackLogic.categoryLabel(cat),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(FeedbackLogic.MAX_TEXT_CHARS) },
                placeholder = { Text(strings.writeFeedback) },
                minLines = 2,
                maxLines = 6,
                shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feedback_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = remaining?.let { strings.feedbackRemainingToday.format(it) }
                        ?: strings.feedbackDailyMax.format(FeedbackLogic.MAX_PER_DAY),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${text.length}/${FeedbackLogic.MAX_TEXT_CHARS}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            statusMessage?.let { message ->
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseDeep,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm), verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)) {
                TjGlassButton(
                    tone = TjGlassTone.PRIMARY,
                    enabled = !sending && text.isNotBlank(),
                    loading = sending,
                    onClick = {
                        val error = FeedbackLogic.validateText(text)
                        if (error != null) {
                            statusMessage = error
                        } else {
                            sending = true
                            statusMessage = null
                            scope.launch {
                                runCatching {
                                    repository.submitFeedback(category, text)
                                }.onSuccess {
                                    text = ""
                                    statusMessage =
                                        strings.feedbackThanks
                                    refreshQuota()
                                    refreshAdmin()
                                }.onFailure { e ->
                                    // Raw exception kabhi nahi: sirf aam alfaaz.
                                    statusMessage = if (e is FeedbackLimitException) {
                                        strings.feedbackLimitReachedToday
                                            .format(FeedbackLogic.MAX_PER_DAY)
                                    } else {
                                        strings.feedbackSendFailed
                                    }
                                }
                                sending = false
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("feedback_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(strings.sendFeedback, fontWeight = FontWeight.Bold)
                }
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    enabled = text.isNotBlank(),
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_SENDTO,
                            Uri.parse(FeedbackLogic.mailtoUri(category, text))
                        )
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                Toast.makeText(
                                    context,
                                    strings.feedbackNoEmailApp,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    },
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("feedback_email_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Email,
                        contentDescription = null,
                        modifier = Modifier.size(TjPremiumTokens.IconSm)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(strings.authEmail)
                }
            }

            if (isAdmin) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceLg))
                Text(
                    text = strings.adminRechargeTitle.format(rechargeItems.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.adminRechargeVerifyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                rechargeStatus?.let { msg ->
                    Text(text = msg, style = MaterialTheme.typography.bodySmall, color = RoseDeep)
                }
                rechargeItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth().padding(top = TjPremiumTokens.SpaceSm)
                    ) {
                        Column(modifier = Modifier.padding(TjPremiumTokens.SpaceMd)) {
                            Text(
                                text = strings.adminRechargeCoinsTxn.format(item.coins, item.pkr, item.txnId),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.adminPayerUser.format(item.payerName, item.userId),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm), verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)) {
                                TjGlassButton(
                                    text = strings.adminApproveCoins,
                                    enabled = rechargeBusyId == null,
                                    loading = rechargeBusyId == item.id,
                                    onClick = {
                                        if (rechargeBusyId != null) return@TjGlassButton
                                        rechargeBusyId = item.id
                                        scope.launch {
                                            rechargeRepository.approve(item)
                                                .onSuccess {
                                                    rechargeStatus = strings.adminCoinsGiven
                                                    refreshRecharge()
                                                }
                                                .onFailure { rechargeStatus = strings.adminApproveFailed }
                                            rechargeBusyId = null
                                        }
                                    },
                                    modifier = Modifier.testTag("recharge_approve_${item.id}")
                                )
                                TjGlassButton(
                                    text = strings.adminRejectLabel,
                                    enabled = rechargeBusyId == null,
                                    onClick = { rejectTarget = item }
                                )
                            }
                        }
                    }
                }
                if (rechargeHasMore) {
                    TjGlassButton(
                        tone = TjGlassTone.NEUTRAL,
                        enabled = !rechargeLoadingMore,
                        loading = rechargeLoadingMore,
                        onClick = { loadMoreRecharge() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = TjPremiumTokens.SpaceSm)
                            .testTag("recharge_load_more_button")
                    ) {
                        Text(strings.showMoreRechargeRequests)
                    }
                }
                if (rejectedItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceLg))
                    Text(
                        text = strings.adminRejectedTitle.format(rejectedItems.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    rejectedItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth().padding(top = TjPremiumTokens.SpaceSm)
                        ) {
                            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceMd)) {
                                Text(
                                    text = strings.adminRechargeCoinsTxn.format(item.coins, item.pkr, item.txnId),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.adminPayerUser.format(item.payerName, item.userId),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TjGlassButton(
                                    text = strings.adminReleaseTxnLabel,
                                    enabled = rechargeBusyId == null,
                                    onClick = { releaseTarget = item }
                                )
                            }
                        }
                    }
                    if (rejectedHasMore) {
                        TjGlassButton(
                            tone = TjGlassTone.NEUTRAL,
                            enabled = !rejectedLoadingMore,
                            loading = rejectedLoadingMore,
                            onClick = { loadMoreRejected() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = TjPremiumTokens.SpaceSm)
                                .testTag("recharge_rejected_load_more_button")
                        ) {
                            Text(strings.showMoreRejectedRecharge)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceLg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.adminFeedbackTitle.format(adminItems.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (adminLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(TjPremiumTokens.IconSm),
                            strokeWidth = 2.dp,
                            color = RoseDeep
                        )
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                adminError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                }
                if (!adminLoading && adminItems.isEmpty()) {
                    Text(
                        text = strings.adminNoFeedbackYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // Batch4: andar wala fixed list hata — admin items outer
                // scroll mein poore, nested scroll phansa nahi.
                Column(verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                    adminItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceMd)) {
                                Text(
                                    text = "${FeedbackLogic.categoryLabel(item.category)} • ${item.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoseDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = listOf(item.authorName, item.authorEmail, item.day)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm), verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)) {
                                    if (item.status == "new") {
                                        TjGlassButton(
                                            tone = TjGlassTone.NEUTRAL,
                                            compact = true,
                                            onClick = {
                                                scope.launch {
                                                    runCatching {
                                                        repository.updateStatus(item.id, "read")
                                                    }.onSuccess {
                                                        adminItems = FeedbackLogic.withStatus(
                                                            adminItems, item.id, "read"
                                                        )
                                                    }.onFailure {
                                                        adminError =
                                                            strings.adminStatusChangeFailed
                                                    }
                                                }
                                            }
                                        ) { Text(strings.readLabel) }
                                    }
                                    if (item.status != "done") {
                                        TjGlassButton(
                                            tone = TjGlassTone.SUCCESS,
                                            compact = true,
                                            onClick = {
                                                scope.launch {
                                                    runCatching {
                                                        repository.updateStatus(item.id, "done")
                                                    }.onSuccess {
                                                        adminItems = FeedbackLogic.withStatus(
                                                            adminItems, item.id, "done"
                                                        )
                                                    }.onFailure {
                                                        adminError =
                                                            strings.adminStatusChangeFailed
                                                    }
                                                }
                                            }
                                        ) { Text(strings.done) }
                                    }
                                    TjGlassButton(
                                        tone = TjGlassTone.DANGER,
                                        compact = true,
                                        onClick = { deleteTarget = item },
                                        modifier = Modifier.testTag("feedback_delete_${item.id}")
                                    ) { Text(strings.delete) }
                                }
                            }
                        }
                    }
                    if (adminHasMore) {
                            TjGlassButton(
                                tone = TjGlassTone.NEUTRAL,
                                enabled = !adminLoadingMore,
                                loading = adminLoadingMore,
                                onClick = { loadMoreAdmin() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feedback_load_more_button")
                            ) {
                                Text(strings.showOlderFeedback)
                            }
                    }
                }

                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceLg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.adminReportsTitle.format(reportItems.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (reportLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(TjPremiumTokens.IconSm),
                            strokeWidth = 2.dp,
                            color = com.torjanan.tjchatt.ui.components.TjReportOrange
                        )
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                reportError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                }
                if (!reportLoading && reportItems.isEmpty()) {
                    Text(
                        text = strings.adminNoReportsYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                    reportItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                com.torjanan.tjchatt.ui.components.TjReportOrange.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(TjPremiumTokens.SpaceMd)) {
                                Text(
                                    text = "${ReportLogic.targetLabel(item.targetType)} • " +
                                        "${ReportLogic.reasonLabel(item.reason)} • ${item.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = com.torjanan.tjchatt.ui.components.TjReportOrange,
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.details.isNotBlank()) {
                                    Text(
                                        text = item.details,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Text(
                                    text = listOf(
                                        "target: ${item.targetId}",
                                        if (item.parentId.isNotBlank()) {
                                            "parent: ${item.parentType}/${item.parentId}"
                                        } else {
                                            ""
                                        },
                                        "reported: ${item.reportedUserId}",
                                        "reporter: ${item.reporterId}",
                                        item.day
                                    ).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm), verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)) {
                                    if (item.status == "new") {
                                        TjGlassButton(
                                            tone = TjGlassTone.NEUTRAL,
                                            compact = true,
                                            onClick = {
                                                scope.launch {
                                                    runCatching {
                                                        reportRepository.updateStatus(item.id, "read")
                                                    }.onSuccess {
                                                        reportItems = reportItems.map {
                                                            if (it.id == item.id) {
                                                                it.copy(status = "read")
                                                            } else {
                                                                it
                                                            }
                                                        }
                                                    }.onFailure {
                                                        reportError = strings.adminStatusChangeFailed
                                                    }
                                                }
                                            }
                                        ) { Text(strings.readLabel) }
                                    }
                                    if (item.status != "done") {
                                        TjGlassButton(
                                            tone = TjGlassTone.SUCCESS,
                                            compact = true,
                                            onClick = {
                                                scope.launch {
                                                    runCatching {
                                                        reportRepository.updateStatus(item.id, "done")
                                                    }.onSuccess {
                                                        reportItems = reportItems.map {
                                                            if (it.id == item.id) {
                                                                it.copy(status = "done")
                                                            } else {
                                                                it
                                                            }
                                                        }
                                                    }.onFailure {
                                                        reportError = strings.adminStatusChangeFailed
                                                    }
                                                }
                                            }
                                        ) { Text(strings.done) }
                                    }
                                    TjGlassButton(
                                        tone = TjGlassTone.DANGER,
                                        compact = true,
                                        onClick = { reportDeleteTarget = item },
                                        modifier = Modifier.testTag("report_delete_${item.id}")
                                    ) { Text(strings.delete) }
                                }
                            }
                        }
                    }
                    if (reportHasMore) {
                            TjGlassButton(
                                tone = TjGlassTone.NEUTRAL,
                                enabled = !reportLoading,
                                onClick = { loadMoreReports() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("report_load_more_button")
                            ) {
                                Text(strings.showOlderReports)
                            }
                    }
                }
            }
        }
    }

    rejectTarget?.let { target ->
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.Feedback),
            onDismissRequest = { if (rechargeBusyId == null) rejectTarget = null },
            title = { Text(strings.adminRejectConfirmTitle) },
            text = {
                Text(
                    strings.adminRejectConfirmBody.format(
                        target.payerName, target.pkr, target.coins
                    )
                )
            },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    enabled = rechargeBusyId == null,
                    loading = rechargeBusyId == target.id,
                    onClick = {
                        if (rechargeBusyId != null) return@TjGlassButton
                        rechargeBusyId = target.id
                        scope.launch {
                            rechargeRepository.reject(target)
                                .onSuccess { refreshRecharge() }
                                .onFailure {
                                    rechargeStatus = strings.adminRejectFailed
                                }
                            rechargeBusyId = null
                            rejectTarget = null
                        }
                    },
                    modifier = Modifier.testTag("recharge_reject_confirm")
                ) { Text(strings.adminRejectLabel) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    enabled = rechargeBusyId == null,
                    onClick = { rejectTarget = null }
                ) { Text(strings.cancel) }
            }
        )
    }

    releaseTarget?.let { target ->
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.Feedback),
            onDismissRequest = { if (rechargeBusyId == null) releaseTarget = null },
            title = { Text(strings.adminReleaseConfirmTitle) },
            text = {
                Text(
                    strings.adminReleaseConfirmBody.format(
                        target.payerName, target.pkr, target.coins
                    )
                )
            },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    enabled = rechargeBusyId == null,
                    loading = rechargeBusyId == target.id,
                    onClick = {
                        if (rechargeBusyId != null) return@TjGlassButton
                        rechargeBusyId = target.id
                        scope.launch {
                            rechargeRepository.releaseTxn(target)
                                .onSuccess {
                                    rechargeStatus = strings.adminTxnReleased
                                    refreshRecharge()
                                }
                                .onFailure {
                                    rechargeStatus = strings.adminReleaseFailed
                                }
                            rechargeBusyId = null
                            releaseTarget = null
                        }
                    },
                    modifier = Modifier.testTag("recharge_release_confirm")
                ) { Text(strings.adminReleaseTxnLabel) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    enabled = rechargeBusyId == null,
                    onClick = { releaseTarget = null }
                ) { Text(strings.cancel) }
            }
        )
    }

    reportDeleteTarget?.let { target ->
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.Feedback),
            onDismissRequest = { reportDeleteTarget = null },
            title = { Text(strings.reportDeleteTitle) },
            text = {
                Text(
                    strings.adminReportDeleteBody + "\n\n" +
                        "${ReportLogic.targetLabel(target.targetType)} • " +
                        ReportLogic.reasonLabel(target.reason)
                )
            },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    onClick = {
                        scope.launch {
                            runCatching { reportRepository.deleteReport(target.id) }
                                .onSuccess {
                                    reportItems = reportItems.filterNot { it.id == target.id }
                                    reportDeleteTarget = null
                                }
                                .onFailure {
                                    reportError = strings.adminReportDeleteFailed
                                    reportDeleteTarget = null
                                }
                        }
                    },
                    modifier = Modifier.testTag("report_delete_confirm")
                ) { Text(strings.delete) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    onClick = { reportDeleteTarget = null }
                ) { Text(strings.cancel) }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            containerColor = tjSheetColor(TjScreenColours.Feedback),
            onDismissRequest = { if (!deleting) deleteTarget = null },
            title = { Text(strings.feedbackDeleteTitle) },
            text = {
                Text(
                    strings.adminFeedbackDeleteBody + "\n\n" + target.text,
                    modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())
                )
            },
            confirmButton = {
                TjGlassButton(
                    tone = TjGlassTone.DANGER,
                    compact = true,
                    enabled = !deleting,
                    loading = deleting,
                    onClick = {
                        deleting = true
                        scope.launch {
                            runCatching { repository.deleteFeedback(target.id) }
                                .onSuccess {
                                    adminItems = FeedbackLogic.withoutItem(
                                        adminItems, target.id
                                    )
                                    deleteTarget = null
                                }
                                .onFailure {
                                    adminError =
                                        strings.adminFeedbackDeleteFailed
                                    deleteTarget = null
                                }
                            deleting = false
                        }
                    },
                    modifier = Modifier.testTag("feedback_delete_confirm")
                ) { Text(strings.delete) }
            },
            dismissButton = {
                TjGlassButton(
                    tone = TjGlassTone.NEUTRAL,
                    compact = true,
                    enabled = !deleting,
                    onClick = { deleteTarget = null }
                ) { Text(strings.cancel) }
            }
        )
    }
}
