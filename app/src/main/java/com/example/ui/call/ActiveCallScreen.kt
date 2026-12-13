package com.example.ui.call

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ActiveCallSession
import com.example.data.CallBillingPhase
import com.example.data.CallType
import com.example.data.ChatMessage
import com.example.data.RechargePack
import com.example.data.VaaniRepository
import com.example.ui.theme.CrimsonEndCall
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.VelvetBackground
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VelvetSurfaceBright
import com.example.ui.theme.VelvetSurfaceElevated
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveCallScreen(
    session: ActiveCallSession,
    remainingCoins: Long,
    userCoinBalance: Long,
    freeMessageUsed: Boolean,
    chatMessages: List<ChatMessage>,
    isBusy: Boolean,
    onToggleCamera: () -> Unit,
    onToggleCameraLens: () -> Unit,
    onToggleSwapView: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onOpenChat: () -> Unit,
    onCloseChat: () -> Unit,
    onSendChatMessage: (String) -> Unit,
    onOpenRecharge: () -> Unit,
    onCloseRecharge: () -> Unit,
    onRechargePack: (RechargePack) -> Unit,
    onEndCall: () -> Unit
) {
    val context = LocalContext.current
    val isVideo = session.callType == CallType.VIDEO

    BackHandler(onBack = onEndCall)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true || hasCameraPermission
        hasMicPermission = results[Manifest.permission.RECORD_AUDIO] == true || hasMicPermission
    }

    LaunchedEffect(isVideo) {
        val toRequest = buildList {
            if (!hasMicPermission) add(Manifest.permission.RECORD_AUDIO)
            if (isVideo && !hasCameraPermission) add(Manifest.permission.CAMERA)
        }
        if (toRequest.isNotEmpty()) {
            permissionLauncher.launch(toRequest.toTypedArray())
        }
    }

    // Real AudioManager + Ringback tone + Hindi TextToSpeech partner voice
    val isPartnerSpeaking = rememberCallVoiceState(
        connected = session.connected,
        speakerEnabled = session.speakerEnabled,
        micEnabled = session.micEnabled,
        latestSpeech = session.latestPartnerSpeech
    )

    val formattedTimer = remember(session.elapsedSeconds) {
        val mins = session.elapsedSeconds / 60
        val secs = session.elapsedSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    val formattedBundleRemaining = remember(session.remainingBundleSeconds) {
        val mins = session.remainingBundleSeconds / 60
        val secs = session.remainingBundleSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VelvetBackground)
    ) {
        // Main Background Layer: Partner Video OR Swapped Self Camera (Front/Back)
        if (isVideo) {
            if (session.swapCameraView && session.cameraEnabled && hasCameraPermission) {
                CameraPreviewBox(isFrontCamera = session.isFrontCamera)
            } else {
                Image(
                    painter = painterResource(id = session.profile.avatarResId),
                    contentDescription = "${session.profile.name} वीडियो कॉल",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.64f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.84f)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF3E163A),
                                Color(0xFF1A0E24),
                                VelvetBackground
                            )
                        )
                    )
            )
        }

        // Top Bar: Call Info + Voice Indicator + 5-Min Pack Status + Coin Meter + Camera PiP
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (session.connected) EmeraldOnline else GoldCoin)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = session.profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (session.connected) {
                                "${session.callType.labelHi} • $formattedTimer"
                            } else {
                                "कनेक्ट हो रहा है..."
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (session.connected) EmeraldOnline else GoldCoin,
                            modifier = Modifier.testTag("call_timer_text")
                        )
                    }
                }

                // Voice / Sound Live Pill
                if (session.connected) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                        border = BorderStroke(
                            1.dp,
                            if (session.speakerEnabled) EmeraldOnline.copy(alpha = 0.5f) else RosePrimary.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (isPartnerSpeaking) EmeraldOnline else GoldCoin,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !session.speakerEnabled -> "आवाज़ म्यूट (स्पीकर बंद)"
                                    isPartnerSpeaking -> "${session.profile.name} बोल रही हैं..."
                                    else -> "आवाज़ चालू (HD वॉइस)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (session.speakerEnabled) Color(0xFF86EFAC) else RosePrimaryLight,
                                modifier = Modifier.testTag("call_voice_status_text")
                            )
                        }
                    }
                }

                // 5-Minute Starter Bundle OR Extra-Time Ongoing Pill
                if (session.initialBundleSeconds > 0L) {
                    val inBundle = session.billingPhase == CallBillingPhase.INITIAL_BUNDLE
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            if (inBundle) EmeraldOnline.copy(alpha = 0.6f) else RosePrimaryLight.copy(alpha = 0.6f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (inBundle) EmeraldOnline else RosePrimaryLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (inBundle) {
                                    "5 मिनट पैक (100 कॉइन) • शेष $formattedBundleRemaining"
                                } else {
                                    "5 मिनट पूरे • कॉल जारी (${session.extraRatePerMinute}/मि)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (inBundle) Color(0xFF86EFAC) else Color.White,
                                modifier = Modifier.testTag("call_billing_phase_text")
                            )
                        }
                    }
                }

                // Live Coin Billing + Live Host Earnings Pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(
                        1.dp,
                        if (session.incomingHostCall) EmeraldOnline.copy(alpha = 0.55f) else GoldCoin.copy(alpha = 0.45f)
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = if (session.incomingHostCall) EmeraldOnline else GoldCoin,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (session.incomingHostCall) {
                                    "आपकी कमाई: +${session.coinsEarned} • वॉलेट: $remainingCoins"
                                } else {
                                    "खर्च: ${session.coinsSpent} • शेष: $remainingCoins कॉइन"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (session.incomingHostCall) Color(0xFF86EFAC) else GoldCoin,
                                modifier = Modifier.testTag("call_coins_status_text")
                            )
                        }
                        if (!session.incomingHostCall) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "होस्ट कमाई (लाइव): +${session.coinsEarned} कॉइन",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF86EFAC),
                                modifier = Modifier.testTag("call_host_earnings_live_text")
                            )
                        }
                    }
                }

                // Quick In-Call Recharge button for caller
                if (!session.incomingHostCall) {
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenRecharge)
                            .testTag("in_call_quick_recharge_pill"),
                        shape = CircleShape,
                        color = GoldCoin.copy(alpha = 0.92f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddCircle,
                                contentDescription = "रिचार्ज करें",
                                tint = Color(0xFF1F1400),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "कॉइन रिचार्ज करें",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1F1400)
                            )
                        }
                    }
                }
            }

            if (isVideo) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VideoPipContainer(
                        session = session,
                        hasCameraPermission = hasCameraPermission,
                        onSwapView = onToggleSwapView,
                        modifier = Modifier.testTag("self_camera_pip")
                    )

                    // Front / Back Camera Switch Pill under PiP
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onToggleCameraLens)
                            .testTag("pip_camera_flip_pill"),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, RosePrimaryLight.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = "आगे/पीछे कैमरा बदलें",
                                tint = RosePrimaryLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (session.isFrontCamera) "फ्रंट" else "बैक",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Center Audio Call Avatar & Pulsing Waves
        if (!isVideo) {
            val infiniteTransition = rememberInfiniteTransition(label = "audio_pulse")
            val pulseScale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.16f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1100),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse_scale"
            )

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(198.dp)
                            .scale(if (session.connected) pulseScale else 1f)
                            .clip(CircleShape)
                            .background(RosePrimary.copy(alpha = 0.16f))
                    )
                    Image(
                        painter = painterResource(id = session.profile.avatarResId),
                        contentDescription = session.profile.name,
                        modifier = Modifier
                            .size(156.dp)
                            .clip(CircleShape)
                            .border(3.dp, RosePrimary, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = session.profile.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (session.connected) "HD ऑडियो कॉल चालू • $formattedTimer" else "रिंग जा रही है...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = RosePrimaryLight
                )
            }
        }

        // Bottom Area: Live Message Preview + Low-Balance Alert + Call Control Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .widthIn(max = 580.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Latest message preview banner (tap to open in-call chat)
            val latestMsg = chatMessages.lastOrNull()
            if (latestMsg != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenChat)
                        .testTag("in_call_latest_message_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            tint = RosePrimaryLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (latestMsg.senderIsMe) "आप: ${latestMsg.text}" else "${session.profile.name}: ${latestMsg.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "खोलें",
                            style = MaterialTheme.typography.labelSmall,
                            color = RosePrimaryLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Low-Balance In-Call Recharge Card
            AnimatedVisibility(visible = session.lowBalanceAlert && !session.incomingHostCall) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("in_call_low_balance_banner"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E1706)),
                    border = BorderStroke(1.5.dp, GoldCoin)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = GoldCoin,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "कॉइन खत्म हो गए — कॉल जारी है",
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldCoin
                            )
                            Text(
                                text = "बिना कॉल काटे अभी नया रिचार्ज करें।",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onOpenRecharge,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("in_call_recharge_banner_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldCoin,
                                contentColor = Color(0xFF1F1400)
                            )
                        ) {
                            Text("रिचार्ज करें", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Live status pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isVideo) {
                    CallStatusPill(
                        text = if (!session.cameraEnabled) "कैमरा बंद"
                        else if (session.isFrontCamera) "फ्रंट कैमरा ON" else "बैक कैमरा ON"
                    )
                }
                if (!session.micEnabled) {
                    CallStatusPill(text = "माइक बंद")
                }
                CallStatusPill(
                    text = if (session.speakerEnabled) "आवाज़ ON" else "आवाज़ OFF"
                )
            }

            // Bottom Control Dock: Camera, Flip Front/Back, Mic, Speaker, Message, Disconnect
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = VelvetSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallControlButton(
                        icon = if (session.cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        label = "कैमरा",
                        active = isVideo && session.cameraEnabled,
                        enabled = isVideo,
                        testTag = "toggle_camera_button",
                        onClick = onToggleCamera
                    )

                    if (isVideo) {
                        CallControlButton(
                            icon = Icons.Rounded.Cameraswitch,
                            label = if (session.isFrontCamera) "आगे/पीछे" else "फ्रंट",
                            active = true,
                            enabled = true,
                            testTag = "flip_camera_button",
                            onClick = onToggleCameraLens
                        )
                    }

                    CallControlButton(
                        icon = if (session.micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        label = "माइक",
                        active = session.micEnabled,
                        enabled = true,
                        testTag = "toggle_mic_button",
                        onClick = onToggleMic
                    )

                    CallControlButton(
                        icon = if (session.speakerEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.Hearing,
                        label = "आवाज़",
                        active = session.speakerEnabled,
                        enabled = true,
                        testTag = "toggle_speaker_button",
                        onClick = onToggleSpeaker
                    )

                    CallControlButton(
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        label = "मैसेज",
                        active = true,
                        enabled = true,
                        testTag = "in_call_chat_button",
                        onClick = onOpenChat
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(CrimsonEndCall)
                                .clickable(onClick = onEndCall)
                                .testTag("end_call_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "कॉल काटें",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "काटें",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFCA5A5)
                        )
                    }
                }
            }
        }
    }

    // In-Call Live Chat Sheet
    if (session.isChatOpen) {
        ChatConversationSheet(
            profile = session.profile,
            messages = chatMessages,
            isInCall = true,
            coinBalance = userCoinBalance,
            freeMessageUsed = freeMessageUsed,
            isBusy = isBusy,
            onSendMessage = onSendChatMessage,
            onRechargeStarterPack = { onRechargePack(VaaniRepository.videoStarterPack) },
            onDismiss = onCloseChat
        )
    }

    // In-Call Instant Recharge Sheet
    if (session.inCallRechargeOpen && !session.incomingHostCall) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseRecharge,
            sheetState = sheetState,
            containerColor = VelvetSurface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (session.lowBalanceAlert) {
                                "कॉइन समाप्त — नया रिचार्ज करें"
                            } else {
                                "कॉल के दौरान कॉइन रिचार्ज करें"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldCoin
                        )
                        Text(
                            text = "आपकी कॉल चालू रहेगी • अतिरिक्त समय: ${session.extraRatePerMinute} कॉइन/मिनट",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = GoldCoin,
                            strokeWidth = 2.5.dp
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(VaaniRepository.rechargePacks, key = { it.id }) { pack ->
                        InCallRechargePackRow(
                            pack = pack,
                            enabled = !isBusy,
                            onClick = { onRechargePack(pack) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPipContainer(
    session: ActiveCallSession,
    hasCameraPermission: Boolean,
    onSwapView: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(104.dp)
            .height(142.dp)
            .clickable(onClick = onSwapView),
        shape = RoundedCornerShape(18.dp),
        color = VelvetSurfaceElevated,
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.34f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (session.swapCameraView) {
                Image(
                    painter = painterResource(id = session.profile.avatarResId),
                    contentDescription = session.profile.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else if (session.cameraEnabled && hasCameraPermission) {
                CameraPreviewBox(isFrontCamera = session.isFrontCamera)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (!session.cameraEnabled) Icons.Rounded.VideocamOff else Icons.Rounded.Person,
                        contentDescription = "कैमरा बंद",
                        tint = RosePrimaryLight,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (!session.cameraEnabled) "कैमरा बंद" else "अनुमति दें",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Swap view badge in PiP corner
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.68f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = "व्यू बदलें",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewBox(isFrontCamera: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraAvailable by remember { mutableStateOf(true) }

    if (!cameraAvailable) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(VelvetSurfaceElevated)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = "कैमरा चालू",
                tint = EmeraldOnline,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isFrontCamera) "फ्रंट कैमरा ON" else "बैक कैमरा ON",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldOnline,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, previewView, isFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                boundProvider = provider
                val preferred = if (isFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                val fallback = if (isFrontCamera) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                }
                val selector = when {
                    provider.hasCamera(preferred) -> preferred
                    provider.hasCamera(fallback) -> fallback
                    else -> null
                }
                if (selector == null) {
                    cameraAvailable = false
                } else {
                    cameraAvailable = true
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                }
            } catch (e: Exception) {
                Log.w("CameraPreview", "CameraX preview unavailable: ${e.message}")
                cameraAvailable = false
            }
        }, executor)

        onDispose {
            try {
                boundProvider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun InCallRechargePackRow(
    pack: RechargePack,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val formattedPrice = remember(pack.priceInr) {
        val inLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()
        NumberFormat.getIntegerInstance(inLocale).format(pack.priceInr)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("in_call_pack_${pack.id}")
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (pack.highlighted) VelvetSurfaceBright else VelvetSurfaceElevated
        ),
        border = BorderStroke(
            width = if (pack.highlighted) 1.5.dp else 1.dp,
            color = if (pack.highlighted) GoldCoin else VelvetOutline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                tint = GoldCoin,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${pack.coins} कॉइन",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = pack.badge ?: pack.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (pack.highlighted) GoldCoin else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (pack.highlighted) GoldCoin else RosePrimary
            ) {
                Text(
                    text = "₹$formattedPrice",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (pack.highlighted) Color(0xFF1F1400) else Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor = when {
        !enabled -> Color.White.copy(alpha = 0.08f)
        active -> Color.White.copy(alpha = 0.18f)
        else -> RosePrimary.copy(alpha = 0.28f)
    }
    val iconColor = when {
        !enabled -> Color.White.copy(alpha = 0.35f)
        active -> Color.White
        else -> RosePrimaryLight
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(
                    width = 1.dp,
                    color = if (enabled) Color.White.copy(alpha = 0.2f) else Color.Transparent,
                    shape = CircleShape
                )
                .clickable(enabled = enabled, onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.45f)
        )
    }
}

@Composable
private fun CallStatusPill(text: String) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
