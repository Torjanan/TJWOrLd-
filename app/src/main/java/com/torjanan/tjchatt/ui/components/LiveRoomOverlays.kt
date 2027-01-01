package com.torjanan.tjchatt.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.torjanan.tjchatt.ui.theme.TjScreenColours
import com.torjanan.tjchatt.ui.components.tjSheetColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.RoseSoft
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.repository.RechargeRepository
import com.torjanan.tjchatt.data.repository.RechargeRequest
import com.torjanan.tjchatt.data.repository.SadaPayRechargeConfig
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.torjanan.tjchatt.core.LiveModerationUtils
import com.torjanan.tjchatt.data.model.DEFAULT_LIVE_GIFTS
import com.torjanan.tjchatt.data.model.LiveGiftOption
import com.torjanan.tjchatt.data.model.LiveGiftTier
import com.torjanan.tjchatt.data.model.LiveGuestRequest
import com.torjanan.tjchatt.data.model.LiveStream
import com.torjanan.tjchatt.data.model.LiveViewer
import com.torjanan.tjchatt.ui.theme.TjGiftBurstSize
import com.torjanan.tjchatt.ui.theme.TjGiftEmojiSize
import com.torjanan.tjchatt.ui.theme.TjGiftPickerEmojiSize
import com.torjanan.tjchatt.ui.theme.CallAcceptGreen
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.LiveCrimson
import com.torjanan.tjchatt.ui.theme.LiveGold
import com.torjanan.tjchatt.ui.viewmodel.FloatingGiftBanner
import kotlin.math.roundToInt
import kotlin.math.sin
import com.torjanan.tjchatt.core.LocalAppStrings

data class FloatingHeartParticle(
    val id: Long,
    val horizontalBiasDp: Float,
    val tint: Color
)

@Composable
fun FloatingHeartsOverlay(
    hearts: List<FloatingHeartParticle>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        hearts.forEach { particle ->
            val progress = remember(particle.id) { Animatable(0f) }
            LaunchedEffect(particle.id) {
                progress.animateTo(1f, animationSpec = tween(1700, easing = LinearEasing))
            }
            val p = progress.value
            if (p < 1f) {
                val yOffset = (-360f * p).roundToInt()
                val xSway = (particle.horizontalBiasDp + sin(p * 8f) * 18f).roundToInt()
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = particle.tint,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset { IntOffset(xSway, yOffset) }
                        .size((24 + (p * 10)).dp)
                        .alpha(1f - p)
                )
            }
        }
    }
}

@Composable
fun LiveGiftCelebrationBanner(
    banner: FloatingGiftBanner?,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    AnimatedVisibility(
        visible = banner != null,
        enter = slideInHorizontally { -it } + fadeIn(),
        exit = slideOutHorizontally { -it } + fadeOut(),
        modifier = modifier
    ) {
        if (banner != null) {
            val legendary = banner.gift.tier == LiveGiftTier.LEGENDARY
            val pulse = remember(banner.id) { Animatable(0.7f) }
            LaunchedEffect(banner.id) {
                pulse.animateTo(1.15f, animationSpec = tween(450))
                pulse.animateTo(1f, animationSpec = tween(350))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (legendary) {
                    Text(
                        text = banner.gift.emoji,
                        fontSize = TjGiftBurstSize,
                        modifier = Modifier.scale(pulse.value)
                    )
                    Text(
                        text = banner.gift.emote,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = LiveGold
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, LiveGold),
                    modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd)
                ) {
                    Row(
                        modifier = Modifier
                            .background(Brush.horizontalGradient(listOf(RoseDeep.copy(alpha = 0.94f), RosePrimary.copy(alpha = 0.90f))))
                            .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = banner.gift.emoji, fontSize = TjGiftEmojiSize)
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Column {
                            Text(
                                text = banner.senderName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = LiveGold
                            )
                            Text(
                                text = strings.giftSentScore.format(banner.gift.name, banner.gift.coins),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LiveGiftPickerSheet(
    walletBalance: Long = 0L,
    onDismiss: () -> Unit,
    onSendGift: (LiveGiftOption) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTier by remember { mutableStateOf<LiveGiftTier?>(null) }
    val gifts = DEFAULT_LIVE_GIFTS.filter { selectedTier == null || it.tier == selectedTier }
    // Gulab Bagh gift panel: creamy sheet, rose/gold tiles.
    // Appreciation only — koi cash wada nahi, text/locks wohi.
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = tjSheetColor(TjScreenColours.GiftsWallet)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm)
        ) {
            Text(
                text = strings.giftPickerTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.giftBalanceNote.format(walletBalance),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm), verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                listOf<Pair<String, LiveGiftTier?>>(
                    strings.allLabel to null,
                    strings.giftTierSmall to LiveGiftTier.SMALL,
                    strings.giftTierBig to LiveGiftTier.BIG,
                    strings.giftTierLegendary to LiveGiftTier.LEGENDARY
                ).forEach { (label, tier) ->
                    Surface(
                        onClick = { selectedTier = tier },
                        shape = RoundedCornerShape(50),
                        color = if (selectedTier == tier) RoseDeep else RoseSoft.copy(alpha = 0.55f),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("gift_tier_${tier?.name ?: "ALL"}")
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTier == tier) Color.White else RoseDeep
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
            // Batch4 layout: fixed 280dp nested grid hata — gifts outer
            // scroll mein poori list, koi andar-phansa scroll nahi.
            gifts.chunked(3).forEach { giftRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                ) {
                giftRow.forEach { gift ->
                    val affordable = walletBalance >= gift.coins
                    Surface(
                        onClick = {
                            if (affordable) {
                                onSendGift(gift)
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                        color = RoseSoft.copy(alpha = if (affordable) 0.55f else 0.25f),
                        border = BorderStroke(1.dp, TjGold.copy(alpha = if (gift.tier == LiveGiftTier.LEGENDARY) 0.95f else 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gift_option_${gift.id}")
                            .alpha(if (affordable) 1f else 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = TjPremiumTokens.SpaceMd, horizontal = TjPremiumTokens.SpaceSm),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = gift.emoji, fontSize = TjGiftPickerEmojiSize)
                            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                            Text(
                                text = gift.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = gift.emote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.coinsCount.format(gift.coins),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseDeep,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                repeat(3 - giftRow.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
            }
            // SadaPay recharge (manual verify): pay, submit txn id,
            // coins only after admin sees the real payment.
            val rechargeContext = LocalContext.current
            val rechargeScope = rememberCoroutineScope()
            var selectedPack by remember { mutableStateOf(SadaPayRechargeConfig.PACKS.first()) }
            var txnText by remember { mutableStateOf("") }
            var payerNameText by remember { mutableStateOf("") }
            var rechargeStatus by remember { mutableStateOf<String?>(null) }
            var rechargeSending by remember { mutableStateOf(false) }
            var rechargeHistory by remember { mutableStateOf<List<RechargeRequest>>(emptyList()) }
            LaunchedEffect(Unit) {
                runCatching {
                    RechargeRepository(
                        FirebaseFirestore.getInstance(
                            rechargeContext.getString(R.string.firestore_database_id)
                        )
                    ).loadMyRequests()
                }.onSuccess { rechargeHistory = it }
            }
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
            Text(
                text = strings.rechargeTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (!SadaPayRechargeConfig.isConfigured()) {
                Text(
                    text = strings.rechargeSoon,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = strings.rechargePayHint.format(selectedPack.second, SadaPayRechargeConfig.RECEIVING_DETAIL, SadaPayRechargeConfig.RECEIVING_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm), verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)) {
                    SadaPayRechargeConfig.PACKS.forEach { pack ->
                        Surface(
                            onClick = { selectedPack = pack },
                            shape = RoundedCornerShape(50),
                            color = if (selectedPack == pack) RoseDeep else RoseSoft.copy(alpha = 0.55f),
                            modifier = Modifier.heightIn(min = 44.dp).testTag("recharge_pack_${pack.first}")
                        ) {
                            Text(
                                text = if (pack.first > pack.second) "${strings.coinsCount.format(pack.first)} • ${pack.second} PKR 🌸 ${strings.rechargeBonus}" else "${strings.coinsCount.format(pack.first)} • ${pack.second} PKR",
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceSm),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedPack == pack) Color.White else RoseDeep
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                OutlinedTextField(
                    value = payerNameText,
                    onValueChange = { payerNameText = it.take(80) },
                    label = { Text(strings.rechargePayerName) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("recharge_payer")
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                OutlinedTextField(
                    value = txnText,
                    onValueChange = { txnText = it.take(64) },
                    label = { Text(strings.rechargeTxnId) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("recharge_txn")
                )
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Surface(
                    onClick = {
                        if (!rechargeSending) {
                            rechargeSending = true
                            rechargeScope.launch {
                                val repo = RechargeRepository(
                                    FirebaseFirestore.getInstance(
                                        rechargeContext.getString(R.string.firestore_database_id)
                                    )
                                )
                                repo.submitRequest(selectedPack.first, selectedPack.second, txnText, payerNameText)
                                    .onSuccess {
                                        rechargeStatus = strings.rechargeSent
                                        txnText = ""; payerNameText = ""
                                    }
                                    .onFailure { rechargeStatus = it.message }
                                rechargeSending = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    color = RoseDeep,
                    modifier = Modifier.heightIn(min = 44.dp).testTag("recharge_submit")
                ) {
                    Text(
                        text = if (rechargeSending) strings.rechargeSending else strings.rechargeSubmit,
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.SpaceLg, vertical = TjPremiumTokens.SpaceSm),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                rechargeStatus?.let { msg ->
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(text = msg, style = MaterialTheme.typography.bodySmall, color = RoseDeep)
                }
            }
            if (rechargeHistory.isNotEmpty()) {
                Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                Text(
                    text = strings.rechargeHistory,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                rechargeHistory.forEach { item ->
                    Text(
                        text = "🌸 ${strings.coinsCount.format(item.coins)} • ${item.pkr} PKR • ${item.status}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveGuestsAndViewersSheet(
    stream: LiveStream,
    currentUserId: String,
    isHost: Boolean,
    guestRequests: List<LiveGuestRequest>,
    viewers: List<LiveViewer>,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onRequestJoin: () -> Unit,
    onLeaveCoHost: () -> Unit,
    onToggleMyGuestMic: (LiveGuestRequest) -> Unit,
    onRespondGuest: (LiveGuestRequest, Boolean) -> Unit,
    onRemoveGuest: (String) -> Unit,
    onToggleMuteViewer: (String, String) -> Unit,
    onKickViewer: (String, String) -> Unit,
    // Avatar/name tap opens that member's profile. Disabled for the
    // host: navigating away would tear down their own LIVE room.
    onAuthorClick: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    val pendingRequests = guestRequests.filter { it.status == "pending" }
    val acceptedGuests = guestRequests.filter { it.status == "accepted" }
    val myRequest = guestRequests.firstOrNull { it.requesterId == currentUserId }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = tjSheetColor(TjScreenColours.CoHost)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.coHostsCount.format(acceptedGuests.size + pendingRequests.size)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.viewersCount.format(viewers.size)) }
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(TjPremiumTokens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
                ) {
                    if (!isHost) {
                        when (myRequest?.status) {
                            "accepted" -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
                                ) {
                                    TjGlassButton(tone = TjGlassTone.NEUTRAL,
                                        onClick = { onToggleMyGuestMic(myRequest) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            if (myRequest.micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                        Text(if (myRequest.micMuted) strings.unmuteMicLabel else strings.muteMicLabel)
                                    }
                                    TjGlassButton(tone = TjGlassTone.DANGER,
                                        onClick = onLeaveCoHost,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text(strings.leaveStage)
                                    }
                                }
                            }
                            "pending" -> {
                                Surface(
                                    shape = RoundedCornerShape(TjPremiumTokens.RadiusMd),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.coHostRequestWaiting.format(stream.hostName),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(TjPremiumTokens.SpaceMd)
                                    )
                                }
                            }
                            else -> {
                                TjGlassButton(tone = TjGlassTone.DANGER,
                                    onClick = onRequestJoin,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("request_cohost_button")
                                ) {
                                    Text(strings.requestCoHost, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (isHost && pendingRequests.isNotEmpty()) {
                        Text(
                            text = strings.joinRequestsLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        pendingRequests.forEach { req ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !isHost) {
                                            onDismiss()
                                            onAuthorClick(req.requesterId)
                                        }
                                        .testTag("live_guest_request_profile")
                                ) {
                                    UserAvatar(displayName = req.requesterName, avatarUrl = req.requesterAvatarUrl, size = TjPremiumTokens.AvatarMd)
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.requesterName, fontWeight = FontWeight.SemiBold)
                                        Text(req.requesterHandle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                TjGlassIconButton(
                                    onClick = { onRespondGuest(req, true) },
                                    modifier = Modifier.testTag("accept_guest_${req.requesterId}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = strings.acceptGuestLabel, tint = CallAcceptGreen)
                                }
                                TjGlassIconButton(
                                    onClick = { onRespondGuest(req, false) },
                                    modifier = Modifier.testTag("decline_guest_${req.requesterId}")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = strings.declineGuestLabel, tint = LiveCrimson)
                                }
                            }
                        }
                    }

                    if (acceptedGuests.isNotEmpty()) {
                        Text(
                            text = strings.onStageGuestsLabel.format(acceptedGuests.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        acceptedGuests.forEach { guest ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !isHost) {
                                            onDismiss()
                                            onAuthorClick(guest.requesterId)
                                        }
                                        .testTag("live_guest_profile")
                                ) {
                                    UserAvatar(displayName = guest.requesterName, avatarUrl = guest.requesterAvatarUrl, size = TjPremiumTokens.AvatarMd)
                                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(guest.requesterName, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (guest.micMuted) strings.micMutedLabel else strings.micLiveLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isHost) {
                                    TjGlassIconButton(onClick = { onToggleMyGuestMic(guest) }) {
                                        Icon(
                                            if (guest.micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                            contentDescription = strings.toggleGuestMicLabel
                                        )
                                    }
                                    TjGlassIconButton(
                                        onClick = { onRemoveGuest(guest.requesterId) },
                                        modifier = Modifier.testTag("remove_guest_${guest.requesterId}")
                                    ) {
                                        Icon(Icons.Default.PersonRemove, contentDescription = strings.removeGuestLabel, tint = LiveCrimson)
                                    }
                                }
                            }
                        }
                    } else if (pendingRequests.isEmpty()) {
                        Text(
                            text = strings.noGuestsYetLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm),
                    modifier = Modifier.heightIn(min = 220.dp, max = 560.dp)
                ) {
                    if (viewers.isEmpty()) {
                        item {
                            Text(
                                text = strings.waitingViewersLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(viewers, key = { it.userId }) { viewer ->
                        val isMuted = viewer.userId in stream.mutedUserIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isHost) {
                                        onDismiss()
                                        onAuthorClick(viewer.userId)
                                    }
                                    .testTag("live_viewer_profile")
                            ) {
                                UserAvatar(displayName = viewer.displayName, avatarUrl = viewer.avatarUrl, size = TjPremiumTokens.AvatarMd)
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(viewer.displayName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (isMuted) "${viewer.handle} • ${strings.mutedLabel}" else viewer.handle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isHost && viewer.userId != stream.hostId) {
                                TjGlassIconButton(
                                    onClick = { onToggleMuteViewer(viewer.userId, viewer.displayName) },
                                    modifier = Modifier.testTag("mute_viewer_${viewer.userId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeOff,
                                        contentDescription = if (isMuted) strings.unmuteViewerLabel else strings.muteViewerLabel,
                                        tint = if (isMuted) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TjGlassIconButton(
                                    onClick = { onKickViewer(viewer.userId, viewer.displayName) },
                                    modifier = Modifier.testTag("kick_viewer_${viewer.userId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonRemove,
                                        contentDescription = strings.removeViewerLabel,
                                        tint = LiveCrimson
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LiveModerationSheet(
    stream: LiveStream,
    onDismiss: () -> Unit,
    onSaveModeration: (slowModeSeconds: Int, bannedWordsEnabled: Boolean, bannedWords: List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    var slowMode by remember(stream.id) { mutableIntStateOf(stream.slowModeSeconds) }
    var filterEnabled by remember(stream.id) { mutableStateOf(stream.bannedWordsEnabled) }
    var bannedRaw by remember(stream.id) { mutableStateOf(stream.bannedWords.joinToString(", ")) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = tjSheetColor(TjScreenColours.Privacy)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TjPremiumTokens.SpaceMd, vertical = TjPremiumTokens.SpaceMd),
            verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceMd)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = LiveCrimson)
                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                Text(
                    text = strings.roomModerationLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(strings.slowMode, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm), verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceXs)) {
                listOf(0, 5, 15, 30).forEach { sec ->
                    TjGlassButton(
                        tone = if (slowMode == sec) TjGlassTone.DANGER else TjGlassTone.NEUTRAL,
                        compact = true,
                        selected = slowMode == sec,
                        onClick = { slowMode = sec }
                    ) {
                        Text(if (sec == 0) strings.offLabel else "${sec}s")
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.bannedWordsFilterLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Switch(checked = filterEnabled, onCheckedChange = { filterEnabled = it })
            }
            OutlinedTextField(
                value = bannedRaw,
                onValueChange = { bannedRaw = it },
                label = { Text(strings.bannedWordsHint) },
                enabled = filterEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("moderation_banned_words_input")
            )
            TjGlassButton(tone = TjGlassTone.DANGER,
                onClick = {
                    onSaveModeration(slowMode, filterEnabled, LiveModerationUtils.parseBannedWordsInput(bannedRaw))
                    onDismiss()
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_moderation_button")
            ) {
                Text(strings.applyModerationLabel, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
        }
    }
}

@Composable
fun LiveReportAndBlockDialog(
    hostName: String,
    isBlocked: Boolean,
    onDismiss: () -> Unit,
    onSubmitReport: (reason: String, details: String) -> Unit,
    onToggleBlockHost: () -> Unit
) {
    val strings = LocalAppStrings.current
    val reasons = listOf(
        "Spam or scam" to strings.reportReasonSpam,
        "Harassment" to strings.reportReasonHarassment,
        "Inappropriate content" to strings.reportReasonInappropriate,
        "Impersonation" to strings.reportReasonImpersonation
    )
    var selectedReason by remember { mutableStateOf(reasons.first().first) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        containerColor = tjSheetColor(TjScreenColours.CoHost),
        onDismissRequest = onDismiss,
        title = { Text(strings.reportOrBlockName.replace("%s", hostName), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(TjPremiumTokens.SpaceSm)
            ) {
                reasons.forEach { (reason, reasonLabel) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clickable { selectedReason = reason }
                            .padding(vertical = TjPremiumTokens.SpaceXs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Text(reasonLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 500) details = it },
                    label = { Text(strings.additionalDetailsOptional) },
                    modifier = Modifier.fillMaxWidth()
                )
                TjGlassButton(tone = TjGlassTone.DANGER,
                    onClick = {
                        onToggleBlockHost()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, tint = LiveCrimson)
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                    Text(if (isBlocked) strings.unblockHostLabel.format(hostName) else strings.blockHostLabel.format(hostName), color = LiveCrimson)
                }
            }
        },
        confirmButton = {
            TjGlassButton(tone = TjGlassTone.DANGER,
                onClick = {
                    onSubmitReport(selectedReason, details)
                    onDismiss()
                }
            ) {
                Text(strings.submitReport)
            }
        },
        dismissButton = {
            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun EndLiveConfirmationDialog(
    viewerCount: Long,
    onDismiss: () -> Unit,
    onConfirmEnd: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        containerColor = tjSheetColor(TjScreenColours.CoHost),
        onDismissRequest = onDismiss,
        title = { Text(strings.endLiveTitle, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                if (viewerCount > 0L) {
                    strings.endLiveViewersBody.format(LiveModerationUtils.formatCompactCount(viewerCount))
                } else {
                    strings.endLiveBody
                }
            )
        },
        confirmButton = {
            TjGlassButton(tone = TjGlassTone.DANGER,
                onClick = onConfirmEnd,
                modifier = Modifier.testTag("confirm_end_live_button")
            ) {
                Text(strings.endLiveLabel)
            }
        },
        dismissButton = {
            TjGlassButton(tone = TjGlassTone.NEUTRAL, compact = true, onClick = onDismiss) { Text(strings.keepStreaming) }
        }
    )
}
