package com.example.ui.call

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.GirlProfile
import com.example.data.VaaniRepository
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldCoinContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.SlateOffline
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VelvetSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatConversationSheet(
    profile: GirlProfile,
    messages: List<ChatMessage>,
    isInCall: Boolean,
    coinBalance: Long,
    freeMessageUsed: Boolean,
    isBusy: Boolean,
    onSendMessage: (String) -> Unit,
    onRechargeStarterPack: () -> Unit,
    onDismiss: () -> Unit,
    onStartVideoCall: (() -> Unit)? = null,
    onStartAudioCall: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by rememberSaveable { mutableStateOf("") }
    var lockWarning by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val unlockedByCoins = coinBalance >= VaaniRepository.VIDEO_INITIAL_BUNDLE_COINS || isInCall
    val canSendMessage = !freeMessageUsed || unlockedByCoins

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(canSendMessage) {
        if (canSendMessage) {
            lockWarning = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VelvetSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Image(
                        painter = painterResource(id = profile.avatarResId),
                        contentDescription = profile.name,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(
                                1.5.dp,
                                if (profile.online) EmeraldOnline else SlateOffline,
                                CircleShape
                            ),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(if (profile.online) EmeraldOnline else SlateOffline)
                            .border(1.5.dp, VelvetSurface, CircleShape)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = if (isInCall) {
                            "कॉल के दौरान लाइव चैट (आवाज़ व मैसेज दोनों चालू)"
                        } else if (profile.online) {
                            "ऑनलाइन • तुरंत जवाब"
                        } else {
                            "ऑफलाइन • संदेश छोड़ें"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (profile.online || isInCall) EmeraldOnline else SlateOffline
                    )
                }

                if (!isInCall && onStartVideoCall != null && onStartAudioCall != null) {
                    IconButton(
                        onClick = onStartVideoCall,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_header_video_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "वीडियो कॉल",
                            tint = RosePrimaryLight
                        )
                    }
                    IconButton(
                        onClick = onStartAudioCall,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_header_audio_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "ऑडियो कॉल",
                            tint = EmeraldOnline
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "बंद करें",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Free-message / ₹120 (100 coins) status strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (unlockedByCoins) EmeraldContainer else GoldCoinContainer,
                border = BorderStroke(
                    1.dp,
                    if (unlockedByCoins) EmeraldOnline.copy(alpha = 0.5f) else GoldCoin.copy(alpha = 0.55f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (unlockedByCoins || !freeMessageUsed) {
                            Icons.Rounded.MonetizationOn
                        } else {
                            Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        tint = if (unlockedByCoins) EmeraldOnline else GoldCoin,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isInCall -> "पेड कॉल सक्रिय • आप खुलकर मैसेज कर सकते हैं"
                            unlockedByCoins -> "₹120 (100+ कॉइन) बैलेंस उपलब्ध • मैसेज चालू हैं"
                            !freeMessageUsed -> "1 फ्री मैसेज उपलब्ध • इसके बाद ₹120 (100 कॉइन) ज़रूरी"
                            else -> "1 फ्री मैसेज पूरा हुआ • आगे मैसेज के लिए ₹120 (100 कॉइन) रिचार्ज करें"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (unlockedByCoins) Color(0xFF86EFAC) else GoldCoin,
                        modifier = Modifier.testTag("chat_allowance_banner")
                    )
                }
            }

            // Messages List
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp),
                shape = RoundedCornerShape(18.dp),
                color = VelvetSurfaceElevated,
                border = BorderStroke(1.dp, VelvetOutline)
            ) {
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (!freeMessageUsed) {
                                "${profile.name} को अपना 1 फ्री मैसेज भेजें। आगे बात करने के लिए ₹120 (100 कॉइन) चाहिए।"
                            } else {
                                "${profile.name} को अपना पहला संदेश भेजें।"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            ChatBubble(message = msg)
                        }
                    }
                }
            }

            // ₹120 (100 coins) Recharge Prompt if free message already used and coins < 100
            if (!canSendMessage) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF2E1706),
                    border = BorderStroke(1.dp, GoldCoin)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "₹120 का कॉइन (100 कॉइन) आवश्यक",
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldCoin
                            )
                            Text(
                                text = lockWarning ?: "1 फ्री मैसेज हो चुका है। अभी बैलेंस: $coinBalance कॉइन",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRechargeStarterPack,
                            enabled = !isBusy,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("chat_starter_recharge_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldCoin,
                                contentColor = Color(0xFF1F1400)
                            )
                        ) {
                            Text("₹120 रिचार्ज", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Quick Hindi tap-chips
            val quickReplies = remember {
                listOf("नमस्ते 👋", "कैसे हो?", "आवाज़ आ रही है?", "बैक कैमरा देखो")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickReplies.forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                if (canSendMessage) {
                                    lockWarning = null
                                    onSendMessage(preset)
                                } else {
                                    lockWarning = "1 फ्री मैसेज पूरा हो गया है — ₹120 (100 कॉइन) रिचार्ज करें।"
                                }
                            },
                        shape = CircleShape,
                        color = VelvetSurfaceElevated,
                        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelMedium,
                            color = RosePrimaryLight,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Message input row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(400) },
                    placeholder = {
                        Text(
                            if (canSendMessage) "मैसेज लिखें..." else "₹120 रिचार्ज करके मैसेज करें..."
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RosePrimary,
                        unfocusedBorderColor = VelvetOutline,
                        focusedContainerColor = VelvetSurfaceElevated,
                        unfocusedContainerColor = VelvetSurfaceElevated
                    )
                )

                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable(enabled = draft.isNotBlank()) {
                            if (canSendMessage) {
                                val toSend = draft.trim()
                                draft = ""
                                lockWarning = null
                                onSendMessage(toSend)
                            } else {
                                lockWarning = "आगे मैसेज भेजने के लिए ₹120 (100 कॉइन) रिचार्ज ज़रूरी है।"
                            }
                        }
                        .testTag("chat_send_button"),
                    shape = CircleShape,
                    color = if (draft.isNotBlank() && canSendMessage) RosePrimary else VelvetSurfaceElevated
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "संदेश भेजें",
                            tint = if (draft.isNotBlank() && canSendMessage) Color.White else SlateOffline,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val formattedTime = remember(message.createdAtMillis) {
        val date = if (message.createdAtMillis > 0L) Date(message.createdAtMillis) else Date()
        val hiLocale = Locale.Builder().setLanguage("hi").setRegion("IN").build()
        SimpleDateFormat("hh:mm a", hiLocale).format(date)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.senderIsMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 260.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.senderIsMe) 16.dp else 4.dp,
                bottomEnd = if (message.senderIsMe) 4.dp else 16.dp
            ),
            color = if (message.senderIsMe) RosePrimary else VelvetSurface
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    fontWeight = if (message.senderIsMe) FontWeight.Medium else FontWeight.Normal
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}
