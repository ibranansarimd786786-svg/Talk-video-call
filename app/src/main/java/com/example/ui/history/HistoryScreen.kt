package com.example.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CallRecord
import com.example.data.CallType
import com.example.data.GirlProfile
import com.example.data.UiState
import com.example.data.VaaniRepository
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VelvetSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    callHistoryState: UiState<List<CallRecord>>,
    onRedial: (GirlProfile, CallType) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onExploreProfiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profileLookup = remember { VaaniRepository.curatedProfiles.associateBy { it.id } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (callHistoryState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RosePrimary)
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = callHistoryState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is UiState.Success -> {
                val records = callHistoryState.data
                if (records.isEmpty()) {
                    EmptyCallHistoryState(onExploreProfiles = onExploreProfiles)
                } else {
                    val totalSpent = remember(records) { records.sumOf { it.coinsSpent } }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            HistorySummaryCard(
                                totalCalls = records.size,
                                totalCoinsSpent = totalSpent
                            )
                        }
                        items(records, key = { it.id }) { record ->
                            val matchedProfile = profileLookup[record.profileId]
                            CallRecordCard(
                                record = record,
                                avatarResId = matchedProfile?.avatarResId ?: R.drawable.img_profile_ananya,
                                canRedial = matchedProfile != null,
                                onRedial = {
                                    if (matchedProfile != null) {
                                        onRedial(matchedProfile, CallType.fromCode(record.callType))
                                    }
                                },
                                onDelete = { onDeleteRecord(record.id) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(12.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySummaryCard(
    totalCalls: Int,
    totalCoinsSpent: Long
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = VelvetSurfaceElevated,
        border = BorderStroke(1.dp, VelvetOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "कॉल हिस्ट्री",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "कुल $totalCalls कॉल रिकॉर्ड",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldCoin.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = GoldCoin,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$totalCoinsSpent कॉइन खर्च",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldCoin
                    )
                }
            }
        }
    }
}

@Composable
private fun CallRecordCard(
    record: CallRecord,
    avatarResId: Int,
    canRedial: Boolean,
    onRedial: () -> Unit,
    onDelete: () -> Unit
) {
    val isVideo = record.callType == CallType.VIDEO.code
    val formattedDuration = remember(record.durationSeconds) {
        val mins = record.durationSeconds / 60
        val secs = record.durationSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
    val formattedDate = remember(record.createdAtMillis) {
        val date = if (record.createdAtMillis > 0L) Date(record.createdAtMillis) else Date()
        val hiLocale = Locale.Builder().setLanguage("hi").setRegion("IN").build()
        SimpleDateFormat("dd MMM, hh:mm a", hiLocale).format(date)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("call_history_item_${record.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VelvetSurface),
        border = BorderStroke(1.dp, VelvetOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = avatarResId),
                contentDescription = record.profileName,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = record.profileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isVideo) RosePrimary.copy(alpha = 0.18f) else EmeraldContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                contentDescription = null,
                                tint = if (isVideo) RosePrimaryLight else EmeraldOnline,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isVideo) "वीडियो" else "ऑडियो",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isVideo) RosePrimaryLight else Color(0xFFBBF7D0)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$formattedDuration • $formattedDate",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isIncoming = record.direction == "INCOMING"
                    Text(
                        text = if (isIncoming) {
                            "+${record.coinsEarned} कॉइन कमाई"
                        } else if (record.coinsEarned > 0L) {
                            "-${record.coinsSpent} कॉइन • होस्ट +${record.coinsEarned}"
                        } else {
                            "-${record.coinsSpent} कॉइन खर्च"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isIncoming) EmeraldOnline else GoldCoin
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isIncoming) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = EmeraldContainer
                        ) {
                            Text(
                                text = "इनकमिंग",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF86EFAC),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (record.status == "ENDED_LOW_BALANCE") {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CrimsonContainer
                        ) {
                            Text(
                                text = "बैलेंस समाप्त",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFCA5A5),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (canRedial) {
                IconButton(
                    onClick = onRedial,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                        contentDescription = "फिर से कॉल करें",
                        tint = RosePrimaryLight
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "रिकॉर्ड हटाएं",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyCallHistoryState(onExploreProfiles: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(VelvetSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = RosePrimaryLight,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "अभी तक कोई कॉल हिस्ट्री नहीं है",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "जब आप किसी ऑनलाइन प्रोफ़ाइल से वीडियो या ऑडियो कॉल करेंगे, तो उसका पूरा विवरण यहाँ दिखेगा।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = onExploreProfiles,
            modifier = Modifier
                .height(48.dp)
                .testTag("empty_history_explore_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
        ) {
            Text("प्रोफ़ाइल देखें", style = MaterialTheme.typography.labelLarge)
        }
    }
}
