package com.torjanan.tjchatt.ui.screens
import androidx.compose.runtime.setValue
import com.torjanan.tjchatt.ui.theme.family
import com.torjanan.tjchatt.ui.theme.Creamy
import androidx.compose.runtime.getValue

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.LocalAppStrings
import com.torjanan.tjchatt.data.auth.onGoogleSignInClicked
import com.torjanan.tjchatt.data.auth.createAccountWithEmail
import com.torjanan.tjchatt.data.auth.signInWithEmail
import com.torjanan.tjchatt.data.auth.sendPasswordReset
import com.torjanan.tjchatt.data.auth.EmailAuthValidation
import com.torjanan.tjchatt.data.model.ProfileSearchKeys
import kotlinx.coroutines.launch
import com.torjanan.tjchatt.ui.components.DreamEntryPlanner
import com.torjanan.tjchatt.ui.components.TjPremiumTokens
import com.torjanan.tjchatt.ui.theme.BrandBrown
import com.torjanan.tjchatt.ui.theme.CinzelFontFamily
import com.torjanan.tjchatt.ui.theme.OutfitFontFamily
import com.torjanan.tjchatt.ui.theme.PlusJakartaFontFamily
import com.torjanan.tjchatt.ui.theme.Cream
import com.torjanan.tjchatt.ui.theme.CreamSoft
import com.torjanan.tjchatt.ui.theme.GoldDeep
import com.torjanan.tjchatt.ui.theme.RoseDeep
import com.torjanan.tjchatt.ui.theme.RosePrimary
import com.torjanan.tjchatt.ui.theme.TjGold
import com.torjanan.tjchatt.ui.theme.TjGoldDeep
import com.torjanan.tjchatt.ui.theme.TjGoldInk
import com.torjanan.tjchatt.ui.theme.TjGoldSoft
import com.torjanan.tjchatt.ui.components.TjWordmark
import com.torjanan.tjchatt.ui.components.tjAuthGoldFrame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import com.torjanan.tjchatt.ui.theme.TjScene0AFFF6E8
import com.torjanan.tjchatt.ui.theme.TjScene14FFF6E8
import com.torjanan.tjchatt.ui.theme.TjScene26FFF3E0
import com.torjanan.tjchatt.ui.theme.TjScene73FFEFDB
import com.torjanan.tjchatt.ui.theme.TjScene8CFFF6E8
import com.torjanan.tjchatt.ui.theme.TjSceneD9FFF3E0
import com.torjanan.tjchatt.ui.theme.TjSceneD9FFFBF2
import com.torjanan.tjchatt.ui.theme.TjSceneF2FDE8EC
import com.torjanan.tjchatt.ui.theme.TjSceneF7FFFBF2
import com.torjanan.tjchatt.ui.theme.TjSceneFF2C1909
import com.torjanan.tjchatt.ui.theme.TjSceneFF33231A
import com.torjanan.tjchatt.ui.theme.TjSceneFF34A853
import com.torjanan.tjchatt.ui.theme.TjSceneFF4285F4
import com.torjanan.tjchatt.ui.theme.TjSceneFF4A2C36
import com.torjanan.tjchatt.ui.theme.TjSceneFF8C5B28
import com.torjanan.tjchatt.ui.theme.TjSceneFFC98A2D
import com.torjanan.tjchatt.ui.theme.TjSceneFFD6336C
import com.torjanan.tjchatt.ui.theme.TjSceneFFD99E52
import com.torjanan.tjchatt.ui.theme.TjSceneFFEA4335
import com.torjanan.tjchatt.ui.theme.TjSceneFFFBBC05
import com.torjanan.tjchatt.ui.theme.TjSceneFFFFE49E
import com.torjanan.tjchatt.ui.theme.TjSceneFFFFF3E0

// Creamy dream-entry palette: soft cream wash over the enchanted tree,
// rose/gold aurora and ornaments, warm dark writing. No dark blue void.
private val CreamWashTop = TjScene8CFFF6E8
private val CreamWashMid = TjScene73FFEFDB
private val CreamWashBottom = TjSceneD9FFF3E0
private val InkWarm = TjSceneFF33231A
private val VividMagenta = TjSceneFFD6336C
private val VividGold = TjSceneFFC98A2D

private val RopeShadow = TjSceneFF2C1909
private val RopeCore = TjSceneFF8C5B28
private val RopeStrand = TjSceneFFD99E52
private val RopeHighlight = TjSceneFFFFE49E

/**
 * Next-Generation Cinematic Enchanted Tree Splash Screen.
 * Uses pre-bundled 3D Unreal-Engine-grade bioluminescent tree backdrop paired with crisp
 * spatial glass medallion and hanging TJWOrLd typography.
 */
@Composable
fun SplashScreen(onSkip: () -> Unit = {}) {
    val strings = LocalAppStrings.current
    // Unpredictable dream entry: fresh variant every launch (aurora palette,
    // shooting-star timing/path, fireflies, portal jitter), all inside the
    // 3.3s splash budget, tap anywhere skips, no sound, TJ identity kept.
    val dream = remember { DreamEntryPlanner.plan(DreamEntryPlanner.launchSeed()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleActive by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isLifecycleActive = when (event) {
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> false
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> true
                else -> isLifecycleActive
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pulse: Float
    val shimmer: Float
    if (isLifecycleActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "nextgen_splash")
        pulse = infiniteTransition.animateFloat(
            initialValue = 0.98f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(dream.pulsePeriodMs),
                repeatMode = RepeatMode.Reverse
            ),
            label = "splash_pulse"
        ).value
        shimmer = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "splash_shimmer"
        ).value
    } else {
        pulse = 1f
        shimmer = 0f
    }

    // Dream-world entry: portal zoom-in, tap anywhere to skip instantly.
    var portalStarted by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { portalStarted = true }
    val portal by animateFloatAsState(
        targetValue = if (portalStarted) 1f else 0f,
        animationSpec = tween(dream.portalDurationMs, easing = LinearEasing),
        label = "dream_portal"
    )
    // Elapsed clock for the variant shooting star, capped at the 3.3s budget.
    val dreamElapsed by animateFloatAsState(
        targetValue = if (portalStarted) DreamEntryPlanner.SPLASH_BUDGET_MS.toFloat() else 0f,
        animationSpec = tween(DreamEntryPlanner.SPLASH_BUDGET_MS, easing = LinearEasing),
        label = "dream_elapsed"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onSkip() }
            .testTag("splash_dream_entry"),
        contentAlignment = Alignment.Center
    ) {
        // Creamy rose dream background (Abdul 2026-12-27): soft pink roses
        // frame the edges, bright cream centre stays clean so the whole
        // rose and the writing stay perfectly readable.
        Image(
            painter = painterResource(id = R.drawable.img_rose_dream_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Very light creamy wash top/bottom only, for writing contrast.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CreamWashTop.copy(alpha = 0.35f),
                            Color.Transparent,
                            Color.Transparent,
                            CreamWashBottom.copy(alpha = 0.55f)
                        )
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawDreamAurora(variant = dream, phase = shimmer)
            drawVariantFireflies(variant = dream, shimmerPhase = shimmer)
            drawVariantShootingStar(variant = dream, elapsedMs = dreamElapsed)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = TjPremiumTokens.SpaceXl)
                .scale(dream.portalStartScale + (1f - dream.portalStartScale) * portal)
        ) {
            // Poora gulab, bina kisi gol ghairay ke: phool, dono kaliyan,
            // patte, kaante aur poora stem — kuch kata nahi (Abdul ki photo
            // jaisa). Tall box is liye hai ke gulab lamba hai; square box
            // mein woh chhota lagta tha aur ghaira kata hua mehsoos hota tha.
            Image(
                painter = painterResource(id = R.drawable.rose_full),
                contentDescription = strings.pinkRoseDesc,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(228.dp)
                    .height(378.dp)
                    .scale(pulse)
                    .testTag("splash_personal_logo")
            )
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
            HangingWorldTypography(
                fontSizeSp = 40f,
                modifier = Modifier.testTag("splash_title")
            )
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
            EnchantedPrismUnderline(modifier = Modifier.width(172.dp))
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
            TjWordmark(showMark = false)
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
            Text(
                text = strings.splashDigitalUniverse,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = TjPremiumTokens.TypeBrandEyebrow,
                color = TjGoldDeep,
                letterSpacing = 2.4.sp
            )
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXl))
            CircularProgressIndicator(
                color = VividGold,
                trackColor = RoseDeep.copy(alpha = 0.18f),
                strokeWidth = 2.6.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * TJWOrLd – Next-Generation Enchanted Tree Spatial Login Experience.
 * Photorealistic 3D enchanted tree artwork layered cleanly beneath braided tree-branch ropes,
 * upper-left 3D illuminated personal creator medallion, hanging TJWOrLd typography, and a
 * central translucent spatial-glass "Continue with Google" pill with zero rectangular boxes.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLifecycleActive by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isLifecycleActive = when (event) {
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> false
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> true
                else -> isLifecycleActive
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shimmerPhase = if (isLifecycleActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "nextgen_login")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(5600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_phase"
        ).value
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        // 1. Enchanted tree softened under the creamy wash (dream entry kept)
        Image(
            painter = painterResource(id = R.drawable.img_enchanted_tree_bg),
            contentDescription = strings.universeTreeDesc,
            contentScale = ContentScale.Crop,
            alpha = 1f,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Creamy wash for crisp dark writing without hiding the tree
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to TjScene14FFF6E8,
                        0.45f to TjScene0AFFF6E8,
                        1.0f to TjScene26FFF3E0
                    )
                )
        )

        // 3. Responsive Safe-Area Scene Overlays
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val w = maxWidth
            val h = maxHeight
            val needsScroll = h < 520.dp
            val effectiveH = if (needsScroll) 620.dp else h
            val sceneW = w.coerceAtMost(520.dp)
            val centerX = w / 2f

            // Branch anchors mapped harmoniously to the 3D tree's sweeping upper-left and upper-right boughs
            val logoSize = if (w < 380.dp) 68.dp else 78.dp
            val logoAnchorX = (centerX - sceneW * 0.36f).coerceAtLeast(18.dp + logoSize / 2f)
            val logoBranchY = effectiveH * 0.125f
            val logoRopeLen = 28.dp
            val logoTopY = logoBranchY + logoRopeLen

            val leftRopeAttachX = centerX - sceneW * 0.33f
            val leftRopeAttachY = effectiveH * 0.185f
            val rightRopeAttachX = centerX + sceneW * 0.33f
            val rightRopeAttachY = effectiveH * 0.185f
            val ropeSagY = effectiveH * 0.228f

            val titleWidth = (sceneW * 0.66f).coerceIn(210.dp, 310.dp)
            val titleTopY = effectiveH * 0.270f
            val titleRopeLeftX = centerX - (titleWidth * 0.28f)
            val titleRopeRightX = centerX + (titleWidth * 0.28f)

            val density = LocalDensity.current

            val sceneModifier = if (needsScroll) {
                Modifier
                    .fillMaxWidth()
                    .height(effectiveH)
                    .verticalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxSize()
            }

            Box(modifier = sceneModifier) {
                // Lightweight Braided Ropes, Branch Lashings & Living Firefly Glows
                Canvas(modifier = Modifier.fillMaxSize()) {
                    with(density) {
                        val cxPx = centerX.toPx()
                        val leftJoin = Offset(leftRopeAttachX.toPx(), leftRopeAttachY.toPx())
                        val rightJoin = Offset(rightRopeAttachX.toPx(), rightRopeAttachY.toPx())
                        val logoJoin = Offset(logoAnchorX.toPx(), logoBranchY.toPx())

                        // Horizontal braided rope spanning cleanly across upper-middle between left & right branches
                        val ropeMidControl = Offset(
                            x = cxPx,
                            y = ropeSagY.toPx() + (ropeSagY.toPx() - leftJoin.y) * 0.72f
                        )
                        drawRealisticCatenaryRope(
                            start = leftJoin,
                            control = ropeMidControl,
                            end = rightJoin,
                            thickness = 5.dp.toPx()
                        )
                        drawBranchWrappedLashing(center = leftJoin, radius = 6.5.dp.toPx(), angleDeg = -20f)
                        drawBranchWrappedLashing(center = rightJoin, radius = 6.5.dp.toPx(), angleDeg = 20f)

                        // Upper-left vertical braided rope suspending Personal Creator Logo
                        val logoRingPoint = Offset(logoAnchorX.toPx(), logoTopY.toPx() + 3.dp.toPx())
                        drawRealisticVerticalRope(
                            top = logoJoin,
                            bottom = logoRingPoint,
                            thickness = 4.dp.toPx()
                        )
                        drawBranchWrappedLashing(center = logoJoin, radius = 5.8.dp.toPx(), angleDeg = -14f)

                        // Vertical suspension ropes dropping from horizontal rope onto TJWOrLd title
                        val titleRingY = titleTopY.toPx() + 6.dp.toPx()
                        val tLeftX = titleRopeLeftX.toPx()
                        val tRightX = titleRopeRightX.toPx()
                        val leftTopAttach = evalQuadraticBezier(
                            p0 = leftJoin,
                            p1 = ropeMidControl,
                            p2 = rightJoin,
                            t = ((tLeftX - leftJoin.x) / (rightJoin.x - leftJoin.x)).coerceIn(0.15f, 0.85f)
                        )
                        val rightTopAttach = evalQuadraticBezier(
                            p0 = leftJoin,
                            p1 = ropeMidControl,
                            p2 = rightJoin,
                            t = ((tRightX - leftJoin.x) / (rightJoin.x - leftJoin.x)).coerceIn(0.15f, 0.85f)
                        )
                        drawRealisticVerticalRope(
                            top = leftTopAttach,
                            bottom = Offset(tLeftX, titleRingY),
                            thickness = 3.6.dp.toPx()
                        )
                        drawRealisticVerticalRope(
                            top = rightTopAttach,
                            bottom = Offset(tRightX, titleRingY),
                            thickness = 3.6.dp.toPx()
                        )
                        drawRopeKnot(center = leftTopAttach, radius = 4.6.dp.toPx())
                        drawRopeKnot(center = rightTopAttach, radius = 4.6.dp.toPx())
                        drawTitleEyeletRing(center = Offset(tLeftX, titleRingY + 1.dp.toPx()), radius = 3.6.dp.toPx())
                        drawTitleEyeletRing(center = Offset(tRightX, titleRingY + 1.dp.toPx()), radius = 3.6.dp.toPx())

                        // Subtle glowing hanging crystal ornaments on left & right boughs to complement 3D tree
                        drawLuminousOrbPendant(
                            branchAnchor = Offset(centerX.toPx() - sceneW.toPx() * 0.42f, effectiveH.toPx() * 0.25f),
                            center = Offset(centerX.toPx() - sceneW.toPx() * 0.42f, effectiveH.toPx() * 0.36f),
                            radius = 7.dp.toPx(),
                            coreColor = RoseDeep,
                            glowColor = GoldDeep,
                            shimmerPhase = shimmerPhase + 0.8f
                        )
                        drawLuminousOrbPendant(
                            branchAnchor = Offset(centerX.toPx() + sceneW.toPx() * 0.41f, effectiveH.toPx() * 0.23f),
                            center = Offset(centerX.toPx() + sceneW.toPx() * 0.41f, effectiveH.toPx() * 0.34f),
                            radius = 7.dp.toPx(),
                            coreColor = VividMagenta,
                            glowColor = VividGold,
                            shimmerPhase = shimmerPhase + 2.2f
                        )

                        // Soft floating firefly motes
                        drawAmbientFireflies(shimmerPhase = shimmerPhase)
                    }
                }

                // Upper-Left 3D Illuminated Personal Logo Medallion
                IlluminatedPersonalMedallion(
                    size = logoSize,
                    pulseScale = 1f,
                    showSuspensionRing = true,
                    modifier = Modifier
                        .offset(x = logoAnchorX - logoSize / 2f, y = logoTopY)
                        .testTag("login_personal_logo")
                )

                // Upper-Middle Hanging TJWOrLd Typography (Zero Boxes)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(titleWidth)
                        .offset(x = centerX - titleWidth / 2f, y = titleTopY)
                        .testTag("login_hanging_title")
                ) {
                    HangingWorldTypography(fontSizeSp = if (w < 360.dp) 34f else 39f)
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceXs))
                    EnchantedPrismUnderline(modifier = Modifier.width(titleWidth * 0.72f))
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.nextGenDigitalUniverse,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = TjPremiumTokens.TypeBrandEyebrowSmall,
                        color = TjGoldDeep,
                        letterSpacing = 1.8.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Central Spatial Frosted-Glass Google Sign-In Pill (Zero Rectangular Containers)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = effectiveH * 0.16f)
                        .widthIn(max = 356.dp)
                        .fillMaxWidth()
                        .padding(horizontal = TjPremiumTokens.SpaceLg)
                        .clip(RoundedCornerShape(TjPremiumTokens.RadiusLg))
                        .background(TjSceneF7FFFBF2)
                        .tjAuthGoldFrame()
                        .padding(horizontal = TjPremiumTokens.SpaceLg, vertical = 22.dp)
                ) {
                    // Login/Create/Forgot original 4: gold branding,
                    // creamy card (colour-swapped rejected).
                    TjWordmark()
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.enterLivingUniverse,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = TjPremiumTokens.TypeBrandTitle,
                        color = InkWarm,
                        letterSpacing = 0.3.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
                    Text(
                        text = strings.spatialChatsLine,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = TjPremiumTokens.TypeBrandCaption,
                        color = BrandBrown,
                        letterSpacing = 0.5.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

                    EmailAuthSection(
                        onAuthSuccess = onAuthSuccess,
                        onError = { errorMessage = it }
                    )

                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                    Text(
                        text = strings.authOrDivider,
                        color = BrandBrown,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))

                    SpatialGlassGoogleSignInPill(
                        isLoading = isLoading,
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        }
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceMd))
                        Surface(
                            color = TjSceneF2FDE8EC,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, VividMagenta.copy(alpha = 0.78f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = strings.signInErrorDesc,
                                    tint = RoseDeep,
                                    modifier = Modifier.size(TjPremiumTokens.IconSm)
                                )
                                Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                                Text(
                                    text = errorMessage.orEmpty(),
                                    color = InkWarm,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Minimal Frosted Capsule Signature Near Forest Roots (Zero Version Labels)
                Surface(
                    color = TjSceneD9FFFBF2,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        width = 0.9.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                VividGold.copy(alpha = 0.55f),
                                RoseDeep.copy(alpha = 0.45f),
                                RosePrimary.copy(alpha = 0.40f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp, start = 20.dp, end = 20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = TjPremiumTokens.ScreenPadding, vertical = TjPremiumTokens.SpaceSm)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = GoldDeep,
                            modifier = Modifier.size(TjPremiumTokens.IconSm)
                        )
                        Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceSm))
                        Text(
                            text = strings.byTorJananSecured,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = TjPremiumTokens.TypeBrandFooter,
                            color = InkWarm.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * 3D Crystal-Obsidian Illuminated Personal Creator Medallion preserving `R.drawable.tj_creator_photo`.
 */
@Composable
private fun IlluminatedPersonalMedallion(
    size: Dp,
    pulseScale: Float = 1f,
    showSuspensionRing: Boolean = true,
    showFlower: Boolean = false,
    modifier: Modifier = Modifier
 ) {
    val strings = LocalAppStrings.current
    Box(
        modifier = modifier
            .size(size)
            .scale(pulseScale),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Soft volumetric radial halo behind portrait
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoseDeep.copy(alpha = 0.55f),
                        RosePrimary.copy(alpha = 0.34f),
                        VividGold.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.24f
                ),
                radius = radius * 1.24f,
                center = center
            )

            // Deep shadow rim for 3D detachment
            drawCircle(
                color = TjSceneFF4A2C36.copy(alpha = 0.55f),
                radius = radius * 0.91f,
                center = Offset(center.x, center.y + 3f)
            )

            // Brushed metallic prismatic bezel
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        CreamSoft.copy(alpha = 0.92f),
                        RoseDeep,
                        RosePrimary,
                        VividGold,
                        GoldDeep,
                        CreamSoft.copy(alpha = 0.92f)
                    ),
                    center = center
                ),
                radius = radius * 0.88f,
                center = center,
                style = Stroke(width = (size.toPx() * 0.062f).coerceAtLeast(3.dp.toPx()))
            )

            if (showSuspensionRing) {
                drawCircle(
                    color = VividGold,
                    radius = (size.toPx() * 0.072f).coerceAtLeast(3.8.dp.toPx()),
                    center = Offset(center.x, center.y - radius * 0.90f),
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
        }

        if (showFlower) {
            // Startup flower: the whole dewy pink rose, never circle-cropped,
            // on the creamy dream-entry wash (same rose as the launcher icon
            // and the system splash, so startup is one continuous entry).
            Image(
                painter = painterResource(id = R.drawable.rose_full),
                contentDescription = strings.pinkRoseDesc,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.96f)
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.tj_creator_photo),
                contentDescription = strings.creatorLogoDesc,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size * 0.80f)
                    .clip(CircleShape)
                    .border(1.2.dp, CreamSoft.copy(alpha = 0.85f), CircleShape)
            )
        }

        // Subtle optical crystal top-left specular gleam
        Canvas(modifier = Modifier.size(size * 0.80f)) {
            drawArc(
                brush = Brush.verticalGradient(
                    colors = listOf(CreamSoft.copy(alpha = 0.55f), Color.Transparent)
                ),
                startAngle = 200f,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Floating luminous typography displaying exact brand name "TJWOrLd".
 */
@Composable
private fun HangingWorldTypography(
    fontSizeSp: Float,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        Text(
            text = "TJWOrLd",
            fontFamily = CinzelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            letterSpacing = 2.0.sp,
            style = TextStyle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        InkWarm,
                        RoseDeep,
                        GoldDeep
                    )
                ),
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun EnchantedPrismUnderline(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(10.dp)) {
        val w = size.width
        val h = size.height
        val vine = Path().apply {
            moveTo(0f, h * 0.55f)
            cubicTo(w * 0.25f, h * 0.15f, w * 0.42f, h * 0.85f, w * 0.50f, h * 0.45f)
            cubicTo(w * 0.58f, h * 0.85f, w * 0.75f, h * 0.15f, w, h * 0.55f)
        }
        drawPath(
            path = vine,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, RoseDeep, VividGold, VividMagenta, Color.Transparent)
            ),
            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = VividGold,
            radius = 2.6.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.45f)
        )
    }
}

/**
 * Spatial frosted-glass pill Google Sign-In button with top specular edge and Official Google G logo.
 */
@Composable
private fun SpatialGlassGoogleSignInPill(
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "google_pill_press"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
    ) {
        // Subtle ambient prismatic aura behind glass pill
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(62.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            TjGoldSoft.copy(alpha = 0.35f),
                            TjGold.copy(alpha = 0.30f),
                            RosePrimary.copy(alpha = 0.16f),
                            GoldDeep.copy(alpha = 0.24f)
                        )
                    )
                )
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .minimumInteractiveComponentSize()
                .shadow(18.dp, RoundedCornerShape(50), ambientColor = TjGoldDeep, spotColor = TjGold)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White,
                            TjSceneFFFFF3E0
                        )
                    )
                )
                .border(
                    width = 1.35.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            TjGoldDeep,
                            TjGold,
                            TjGoldSoft,
                            TjGoldDeep
                        )
                    ),
                    shape = RoundedCornerShape(50)
                )
                .clickable(
                    enabled = !isLoading,
                    interactionSource = interactionSource,
                    indication = ripple(color = TjGoldDeep),
                    role = Role.Button,
                    onClick = onClick
                )
                .testTag("google_sign_in_button")
        ) {
            if (isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = VividGold,
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(TjPremiumTokens.IconMd)
                    )
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                    Text(
                        text = strings.connectingLabel,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = TjPremiumTokens.TypeStatusLabel,
                        color = InkWarm
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 22.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            OfficialGoogleGLogo(modifier = Modifier.size(TjPremiumTokens.IconMd))
                        }
                    }
                    Spacer(modifier = Modifier.width(TjPremiumTokens.SpaceMd))
                    Text(
                        text = strings.continueWithGoogle,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = TjPremiumTokens.TypeButtonLabel,
                        color = InkWarm,
                        letterSpacing = 0.25.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficialGoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.22f
        val pad = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(pad, pad)

        drawArc(
            color = TjSceneFFEA4335,
            startAngle = 212f,
            sweepAngle = 116f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = TjSceneFFFBBC05,
            startAngle = 138f,
            sweepAngle = 76f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = TjSceneFF34A853,
            startAngle = 42f,
            sweepAngle = 98f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = TjSceneFF4285F4,
            startAngle = -5f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = TjSceneFF4285F4,
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - stroke * 0.15f, size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}

// ---------------------------------------------------------------------------
// Realistic Braided Ropes, Branch Lashings, Ornaments & Ambient Fireflies
// ---------------------------------------------------------------------------

private fun evalQuadraticBezier(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    t: Float
): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    )
}

private fun DrawScope.drawRealisticCatenaryRope(
    start: Offset,
    control: Offset,
    end: Offset,
    thickness: Float
) {
    val ropePath = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(control.x, control.y, end.x, end.y)
    }

    drawPath(
        path = ropePath,
        color = Color.Black.copy(alpha = 0.55f),
        style = Stroke(width = thickness * 1.45f, cap = StrokeCap.Round)
    )
    drawPath(
        path = ropePath,
        color = RopeShadow,
        style = Stroke(width = thickness * 1.1f, cap = StrokeCap.Round)
    )
    drawPath(
        path = ropePath,
        color = RopeCore,
        style = Stroke(width = thickness * 0.78f, cap = StrokeCap.Round)
    )

    val steps = 42
    for (i in 0 until steps) {
        val t0 = i.toFloat() / steps
        val t1 = (i + 0.65f) / steps
        val pt0 = evalQuadraticBezier(start, control, end, t0)
        val pt1 = evalQuadraticBezier(start, control, end, t1)
        val twistColor = if (i % 2 == 0) RopeStrand else RopeHighlight
        drawLine(
            color = twistColor.copy(alpha = if (i % 2 == 0) 0.90f else 0.72f),
            start = pt0 - Offset(0f, thickness * 0.14f),
            end = pt1 + Offset(0f, thickness * 0.14f),
            strokeWidth = thickness * 0.34f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawRealisticVerticalRope(
    top: Offset,
    bottom: Offset,
    thickness: Float
) {
    val len = hypot((bottom.x - top.x).toDouble(), (bottom.y - top.y).toDouble()).toFloat().coerceAtLeast(1f)
    val steps = (len / (thickness * 1.4f)).toInt().coerceIn(5, 22)

    drawLine(
        color = Color.Black.copy(alpha = 0.45f),
        start = top + Offset(1.5f, 1.5f),
        end = bottom + Offset(1.5f, 1.5f),
        strokeWidth = thickness * 1.25f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = RopeShadow,
        start = top,
        end = bottom,
        strokeWidth = thickness,
        cap = StrokeCap.Round
    )
    drawLine(
        color = RopeCore,
        start = top,
        end = bottom,
        strokeWidth = thickness * 0.65f,
        cap = StrokeCap.Round
    )

    for (i in 0 until steps) {
        val t0 = i.toFloat() / steps
        val t1 = (i + 0.65f) / steps
        val x0 = top.x + (bottom.x - top.x) * t0 - thickness * 0.22f
        val y0 = top.y + (bottom.y - top.y) * t0
        val x1 = top.x + (bottom.x - top.x) * t1 + thickness * 0.22f
        val y1 = top.y + (bottom.y - top.y) * t1
        drawLine(
            color = if (i % 2 == 0) RopeStrand else RopeHighlight.copy(alpha = 0.85f),
            start = Offset(x0, y0),
            end = Offset(x1, y1),
            strokeWidth = thickness * 0.36f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawBranchWrappedLashing(
    center: Offset,
    radius: Float,
    angleDeg: Float
) {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = cos(rad).toFloat() * radius
    val dy = sin(rad).toFloat() * radius
    for (i in -1..1) {
        val off = Offset(dx * i * 0.32f, dy * i * 0.32f)
        drawLine(
            color = RopeShadow,
            start = center + off - Offset(-dy * 0.7f, dx * 0.7f),
            end = center + off + Offset(-dy * 0.7f, dx * 0.7f),
            strokeWidth = radius * 0.56f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = RopeStrand,
            start = center + off - Offset(-dy * 0.58f, dx * 0.58f),
            end = center + off + Offset(-dy * 0.58f, dx * 0.58f),
            strokeWidth = radius * 0.28f,
            cap = StrokeCap.Round
        )
    }
    drawRopeKnot(center = center + Offset(0f, radius * 0.42f), radius = radius * 0.54f)
}

private fun DrawScope.drawRopeKnot(
    center: Offset,
    radius: Float
) {
    drawCircle(color = Color.Black.copy(alpha = 0.50f), radius = radius * 1.18f, center = center + Offset(1f, 2f))
    drawCircle(color = RopeShadow, radius = radius, center = center)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(RopeHighlight, RopeStrand, RopeCore),
            center = center - Offset(radius * 0.28f, radius * 0.28f),
            radius = radius * 1.15f
        ),
        radius = radius * 0.86f,
        center = center
    )
}

private fun DrawScope.drawTitleEyeletRing(
    center: Offset,
    radius: Float
) {
    drawCircle(color = RopeShadow, radius = radius * 1.25f, center = center)
    drawCircle(color = VividGold, radius = radius, center = center, style = Stroke(width = 2.0f))
    drawCircle(color = CreamSoft.copy(alpha = 0.78f), radius = radius * 0.50f, center = center)
}

private fun DrawScope.drawLuminousOrbPendant(
    branchAnchor: Offset,
    center: Offset,
    radius: Float,
    coreColor: Color,
    glowColor: Color,
    shimmerPhase: Float
) {
    val sway = sin(shimmerPhase).toFloat() * (radius * 0.35f)
    val orbCenter = Offset(center.x + sway, center.y)
    drawRealisticVerticalRope(
        top = branchAnchor,
        bottom = Offset(orbCenter.x, orbCenter.y - radius * 1.05f),
        thickness = (radius * 0.26f).coerceAtLeast(2.2f)
    )
    val pulse = 0.78f + 0.22f * ((sin(shimmerPhase * 1.5f) + 1f) / 2f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = 0.58f * pulse), coreColor.copy(alpha = 0.22f), Color.Transparent),
            center = orbCenter,
            radius = radius * 2.5f
        ),
        radius = radius * 2.5f,
        center = orbCenter
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(CreamSoft, glowColor, coreColor),
            center = orbCenter - Offset(radius * 0.28f, radius * 0.28f),
            radius = radius * 1.1f
        ),
        radius = radius,
        center = orbCenter
    )
    drawCircle(
        color = CreamSoft.copy(alpha = 0.7f),
        radius = radius,
        center = orbCenter,
        style = Stroke(width = 1.2f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawAmbientFireflies(shimmerPhase: Float) {
    val w = size.width
    val h = size.height
    val motes = listOf(
        Triple(0.14f, 0.44f, RoseDeep),
        Triple(0.84f, 0.42f, VividGold),
        Triple(0.24f, 0.70f, GoldDeep),
        Triple(0.75f, 0.68f, VividMagenta),
        Triple(0.46f, 0.20f, VividGold),
        Triple(0.62f, 0.84f, RoseDeep)
    )
    motes.forEachIndexed { idx, (fx, fy, color) ->
        val driftX = sin(shimmerPhase + idx * 1.4f).toFloat() * (w * 0.018f)
        val driftY = cos(shimmerPhase * 0.85f + idx).toFloat() * (h * 0.014f)
        val alpha = 0.35f + 0.55f * ((sin(shimmerPhase * 1.6f + idx * 1.1f) + 1f) / 2f)
        val pt = Offset(w * fx + driftX, h * fy + driftY)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.50f * alpha), Color.Transparent),
                center = pt,
                radius = 12f
            ),
            radius = 12f,
            center = pt
        )
        drawCircle(
            color = VividGold.copy(alpha = 0.9f * alpha),
            radius = 2.2f,
            center = pt
        )
    }
}

/** Occasional dream-world shooting star: one soft streak per shimmer cycle. */
private fun DrawScope.drawDreamShootingStar(phase: Float) {
    val cycle = (phase / (2.0 * PI).toFloat()).coerceIn(0f, 1f)
    if (cycle < 0.55f || cycle > 0.8f) return
    val t = (cycle - 0.55f) / 0.25f
    val startX = size.width * (0.15f + 0.55f * t)
    val startY = size.height * (0.10f + 0.16f * t)
    val tail = size.width * 0.22f
    val alpha = (1f - t) * 0.85f
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, VividGold.copy(alpha = alpha)),
            start = Offset(startX - tail, startY - tail * 0.35f),
            end = Offset(startX, startY)
        ),
        start = Offset(startX - tail, startY - tail * 0.35f),
        end = Offset(startX, startY),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
    drawCircle(RoseDeep.copy(alpha = alpha), radius = 2.6f, center = Offset(startX, startY))
}

/** Aurora colours per palette; every family stays in the TJ violet/pink identity. */
private fun dreamPaletteColors(palette: DreamEntryPlanner.AuroraPalette): List<Color> =
    when (palette) {
        DreamEntryPlanner.AuroraPalette.VIOLET_PINK -> listOf(RosePrimary, VividMagenta, VividGold)
        DreamEntryPlanner.AuroraPalette.INDIGO_MAGENTA -> listOf(VividGold, RosePrimary, VividMagenta)
        DreamEntryPlanner.AuroraPalette.PURPLE_GOLD -> listOf(RosePrimary, VividGold, VividMagenta)
        DreamEntryPlanner.AuroraPalette.VIOLET_CYAN -> listOf(VividMagenta, VividGold, RosePrimary)
    }

/** Soft tilted aurora bands drifting at the variant speed. */
private fun DrawScope.drawDreamAurora(
    variant: DreamEntryPlanner.DreamVariant,
    phase: Float
) {
    val colors = dreamPaletteColors(variant.palette)
    val drift = sin(phase * variant.auroraSpeed).toFloat() * size.width * 0.05f
    val tilt = variant.auroraTiltDegrees / 90f
    colors.forEachIndexed { idx, color ->
        val bandY = size.height * (0.10f + idx * 0.11f)
        val start = Offset(-size.width * 0.1f + drift, bandY + size.height * tilt * 0.4f)
        val end = Offset(size.width * 1.1f + drift, bandY - size.height * tilt * 0.4f)
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    color.copy(alpha = 0.20f - idx * 0.04f),
                    Color.Transparent
                ),
                start = start,
                end = end
            ),
            start = start,
            end = end,
            strokeWidth = size.height * 0.10f,
            cap = StrokeCap.Round
        )
    }
}

/** Variant fireflies: seeded positions, phases, colours and sizes. */
private fun DrawScope.drawVariantFireflies(
    variant: DreamEntryPlanner.DreamVariant,
    shimmerPhase: Float
) {
    val colors = dreamPaletteColors(variant.palette)
    variant.fireflies.forEach { fly ->
        val driftX = sin(shimmerPhase + fly.phaseRadians).toFloat() * (size.width * 0.018f)
        val driftY = cos(shimmerPhase * 0.85f + fly.phaseRadians).toFloat() * (size.height * 0.014f)
        val alpha = 0.35f + 0.55f * ((sin(shimmerPhase * 1.6f + fly.phaseRadians) + 1f) / 2f)
        val pt = Offset(size.width * fly.xFraction + driftX, size.height * fly.yFraction + driftY)
        val glowRadius = 12f * fly.scale
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors[fly.colorSlot % colors.size].copy(alpha = 0.50f * alpha),
                    Color.Transparent
                ),
                center = pt,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = pt
        )
        drawCircle(
            color = VividGold.copy(alpha = 0.9f * alpha),
            radius = 2.2f * fly.scale,
            center = pt
        )
    }
}

/** Variant shooting star: seeded start time and path inside the 3.3s budget. */
private fun DrawScope.drawVariantShootingStar(
    variant: DreamEntryPlanner.DreamVariant,
    elapsedMs: Float
) {
    val star = variant.shootingStar
    val t = (elapsedMs - star.startDelayMs) / star.durationMs.toFloat()
    if (t < 0f || t > 1f) return
    val headX = size.width * (star.startXFraction + star.travelXFraction * t)
    val headY = size.height * (star.startYFraction + star.travelYFraction * t)
    val tailX = size.width * star.travelXFraction * 0.45f
    val tailY = size.height * star.travelYFraction * 0.45f
    val alpha = (1f - t) * 0.85f
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, VividGold.copy(alpha = alpha)),
            start = Offset(headX - tailX, headY - tailY),
            end = Offset(headX, headY)
        ),
        start = Offset(headX - tailX, headY - tailY),
        end = Offset(headX, headY),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
    drawCircle(RoseDeep.copy(alpha = alpha), radius = 2.6f, center = Offset(headX, headY))
}

/** Email auth: Create profile / Login / Forgot password —
 *  original 4 gold/creamy (swapped colours rejected). */
@Composable
private fun EmailAuthSection(onAuthSuccess: () -> Unit, onError: (String?) -> Unit) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(0) } // 0 login, 1 create, 2 forgot
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(strings.authLogin, strings.authCreateProfile, strings.authForgot).forEachIndexed { index, label ->
                Surface(
                    color = if (mode == index) TjGoldDeep else CreamSoft,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TjGold),
                    modifier = Modifier.clickable { mode = index; info = null; onError(null) }
                        .testTag("auth_mode_$index")
                ) {
                    Text(
                        label,
                        color = if (mode == index) Color.White else TjGoldInk,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
        if (mode == 1) {
            AuthField(name, { name = it }, strings.authName, "auth_name")
            AuthField(handle, { handle = it }, strings.authHandle, "auth_handle")
        }
        AuthField(email, { email = it }, strings.authEmail, "auth_email")
        if (mode != 2) {
            AuthField(password, { password = it }, strings.authPassword, "auth_password", isPassword = true)
        }
        if (mode == 1) {
            AuthField(confirm, { confirm = it }, strings.authPasswordAgain, "auth_confirm", isPassword = true)
        }
        if (info != null) {
            Text(info.orEmpty(), color = TjGoldDeep, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(TjPremiumTokens.SpaceSm))
        }
        Surface(
            color = TjGoldDeep,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.2.dp, TjGold),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) {
                onError(null); info = null
                val emailErr = EmailAuthValidation.emailError(email)
                if (emailErr != null) { onError(emailErr); return@clickable }
                scope.launch {
                    busy = true
                    try {
                        when (mode) {
                            2 -> info = sendPasswordReset(email).getOrElse {
                                EmailAuthValidation.RESET_SENT_MESSAGE
                            }
                            1 -> {
                                val normalized = ProfileSearchKeys.normalizeHandle(handle)
                                when {
                                    name.trim().length !in 1..60 ->
                                        onError("Naam 1 se 60 harf ka rakho.")
                                    ProfileSearchKeys.isReservedDisplayName(name) ->
                                        onError("Ye naam reserved hai, dusra naam rakho.")
                                    normalized == null ->
                                        onError("Handle sahi likho, masalan @ali123")
                                    ProfileSearchKeys.isReservedHandle(normalized) ->
                                        onError("Ye handle reserved hai, dusra handle rakho.")
                                    EmailAuthValidation.passwordError(password) != null ->
                                        onError(EmailAuthValidation.passwordError(password))
                                    password != confirm ->
                                        onError("Dono password ek jaisay nahi hain.")
                                    else -> {
                                        val r = createAccountWithEmail(
                                            context, name, normalized, email, password
                                        )
                                        if (r.isSuccess) {
                                            info = "Account ban gaya. Email par verification " +
                                                "link bhej diya hai, woh bhi confirm kar lena."
                                            onAuthSuccess()
                                        } else onError(r.exceptionOrNull()?.message)
                                    }
                                }
                            }
                            else -> {
                                if (password.isEmpty()) onError("Password likho.")
                                else {
                                    val r = signInWithEmail(email, password)
                                    if (r.isSuccess) onAuthSuccess()
                                    else onError(r.exceptionOrNull()?.message)
                                }
                            }
                        }
                    } finally { busy = false }
                }
            }.testTag("auth_submit")
        ) {
            Text(
                when {
                    busy -> strings.authWait
                    mode == 1 -> "🌸 Create profile"
                    mode == 2 -> strings.authResetSend
                    else -> "🌸 Login"
                },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    tag: String,
    isPassword: Boolean = false
) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (isPassword)
            androidx.compose.ui.text.input.PasswordVisualTransformation()
        else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = when {
                isPassword -> androidx.compose.ui.text.input.KeyboardType.Password
                tag == "auth_email" -> androidx.compose.ui.text.input.KeyboardType.Email
                else -> androidx.compose.ui.text.input.KeyboardType.Text
            }
        ),
        shape = RoundedCornerShape(50),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TjGoldDeep,
            unfocusedBorderColor = TjGold.copy(alpha = 0.65f),
            focusedLabelColor = TjGoldDeep,
            cursorColor = TjGoldDeep
        ),
        modifier = Modifier.fillMaxWidth().padding(bottom = TjPremiumTokens.SpaceSm).testTag(tag)
    )
}
