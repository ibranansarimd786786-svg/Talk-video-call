package com.example.ui.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CallType
import com.example.data.GirlProfile
import com.example.data.ProfileFilter
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.SlateOffline
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VelvetSurfaceBright
import com.example.ui.theme.VelvetSurfaceElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    profiles: List<GirlProfile>,
    selectedFilter: ProfileFilter,
    coinBalance: Long,
    onFilterChange: (ProfileFilter) -> Unit,
    onCallClick: (GirlProfile, CallType) -> Unit,
    onMessageClick: (GirlProfile) -> Unit,
    onOpenWallet: () -> Unit,
    modifier: Modifier = Modifier
) {
    var detailProfile by remember { mutableStateOf<GirlProfile?>(null) }

    val filteredProfiles = remember(profiles, selectedFilter) {
        when (selectedFilter) {
            ProfileFilter.ALL -> profiles
            ProfileFilter.ONLINE -> profiles.filter { it.online }
            ProfileFilter.OFFLINE -> profiles.filter { !it.online }
        }
    }

    val onlineCount = remember(profiles) { profiles.count { it.online } }
    val offlineCount = remember(profiles) { profiles.count { !it.online } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 840.dp -> 3
            maxWidth >= 560.dp -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Paid-only policy notice banner
            item(span = { GridItemSpan(columns) }) {
                PaidCallPolicyBanner(
                    coinBalance = coinBalance,
                    onOpenWallet = onOpenWallet
                )
            }

            // Online / Offline filter chips
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileFilterChip(
                        label = "${ProfileFilter.ALL.labelHi} (${profiles.size})",
                        selected = selectedFilter == ProfileFilter.ALL,
                        testTag = "filter_all",
                        onClick = { onFilterChange(ProfileFilter.ALL) }
                    )
                    ProfileFilterChip(
                        label = "${ProfileFilter.ONLINE.labelHi} ($onlineCount)",
                        selected = selectedFilter == ProfileFilter.ONLINE,
                        testTag = "filter_online",
                        dotColor = EmeraldOnline,
                        onClick = { onFilterChange(ProfileFilter.ONLINE) }
                    )
                    ProfileFilterChip(
                        label = "${ProfileFilter.OFFLINE.labelHi} ($offlineCount)",
                        selected = selectedFilter == ProfileFilter.OFFLINE,
                        testTag = "filter_offline",
                        dotColor = SlateOffline,
                        onClick = { onFilterChange(ProfileFilter.OFFLINE) }
                    )
                }
            }

            items(filteredProfiles, key = { it.id }) { profile ->
                GirlProfileCard(
                    profile = profile,
                    onCardClick = { detailProfile = profile },
                    onVideoCall = { onCallClick(profile, CallType.VIDEO) },
                    onAudioCall = { onCallClick(profile, CallType.AUDIO) },
                    onMessageClick = { onMessageClick(profile) }
                )
            }

            item(span = { GridItemSpan(columns) }) {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    detailProfile?.let { profile ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detailProfile = null },
            sheetState = sheetState,
            containerColor = VelvetSurface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            ProfileDetailSheetContent(
                profile = profile,
                onVideoCall = {
                    detailProfile = null
                    onCallClick(profile, CallType.VIDEO)
                },
                onAudioCall = {
                    detailProfile = null
                    onCallClick(profile, CallType.AUDIO)
                },
                onMessageClick = {
                    detailProfile = null
                    onMessageClick(profile)
                }
            )
        }
    }
}

@Composable
private fun PaidCallPolicyBanner(
    coinBalance: Long,
    onOpenWallet: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = VelvetSurfaceElevated,
        border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.32f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GoldCoin.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = GoldCoin,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "₹120 = 100 कॉइन • शुरुआती 5 मिनट वीडियो कॉल",
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldCoin
                )
                Text(
                    text = if (coinBalance < 100L) {
                        "कॉल शुरू करने के लिए कम से कम 100 कॉइन (₹120) रिचार्ज ज़रूरी है।"
                    } else {
                        "बैलेंस: $coinBalance कॉइन • 5 मिनट बाद 20 कॉइन/मि (कॉल खुद बंद नहीं होगी)"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenWallet)
                    .testTag("banner_recharge_button"),
                color = GoldCoin,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "रिचार्ज",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF1E1300),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileFilterChip(
    label: String,
    selected: Boolean,
    testTag: String,
    dotColor: Color? = null,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (dotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(text = label, style = MaterialTheme.typography.labelLarge)
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = VelvetSurface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = RosePrimary.copy(alpha = 0.2f),
            selectedLabelColor = RosePrimaryLight
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = VelvetOutline,
            selectedBorderColor = RosePrimary
        )
    )
}

@Composable
private fun GirlProfileCard(
    profile: GirlProfile,
    onCardClick: () -> Unit,
    onVideoCall: () -> Unit,
    onAudioCall: () -> Unit,
    onMessageClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_card_${profile.id}")
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VelvetSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (profile.online) RosePrimary.copy(alpha = 0.35f) else VelvetOutline
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Portrait photo with Online/Offline status pill & gradient overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
            ) {
                Image(
                    painter = painterResource(id = profile.avatarResId),
                    contentDescription = "${profile.name} की प्रोफ़ाइल फोटो",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Scrim for legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color(0xE6140B1C)
                                )
                            )
                        )
                )

                // Online / Offline pill
                StatusBadge(
                    online = profile.online,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )

                // Rating pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = GoldCoin,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = profile.rating,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }

                // Name + City overlay at bottom of photo
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "${profile.name}, ${profile.age}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = RosePrimaryLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${profile.city} • ${profile.languages}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE9DCEB),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = profile.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Coin rate pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RateTag(
                        label = "वीडियो: 100 कॉइन / 5 मि",
                        modifier = Modifier.weight(1f)
                    )
                    RateTag(
                        label = "बाद में: ${profile.videoCoinsPerMin} कॉइन/मि",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Video Call, Audio Call & Message buttons (48dp+ touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onVideoCall,
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("video_call_btn_${profile.id}"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (profile.online) RosePrimary else SlateContainer,
                            contentColor = if (profile.online) Color.White else SlateOffline
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (profile.online) "वीडियो" else "ऑफलाइन",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onAudioCall,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("audio_call_btn_${profile.id}"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (profile.online) RosePrimary.copy(alpha = 0.65f) else VelvetOutline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (profile.online) RosePrimaryLight else SlateOffline
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ऑडियो",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onMessageClick,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("chat_btn_${profile.id}"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldCoin)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "मैसेज",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadge(
    online: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (online) EmeraldContainer.copy(alpha = 0.92f) else SlateContainer.copy(alpha = 0.92f),
        border = BorderStroke(
            1.dp,
            if (online) EmeraldOnline.copy(alpha = 0.7f) else SlateOffline.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (online) EmeraldOnline else SlateOffline)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (online) "ऑनलाइन" else "ऑफलाइन",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (online) Color(0xFFBBF7D0) else SlateOffline
            )
        }
    }
}

@Composable
private fun RateTag(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = VelvetSurfaceElevated
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                tint = GoldCoin,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileDetailSheetContent(
    profile: GirlProfile,
    onVideoCall: () -> Unit,
    onAudioCall: () -> Unit,
    onMessageClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = profile.avatarResId),
                contentDescription = profile.name,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, if (profile.online) EmeraldOnline else SlateOffline, RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${profile.name}, ${profile.age}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(online = profile.online)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = RosePrimaryLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = profile.city,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = RosePrimaryLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = profile.languages,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = VelvetSurfaceElevated
        ) {
            Text(
                text = profile.bio,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = VelvetSurfaceBright
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "कॉल शुल्क (कोई फ्री वीडियो कॉल नहीं)",
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldCoin
                )
                Text(
                    text = "• वीडियो कॉल: ₹120 (100 कॉइन) में शुरुआती 5 मिनट, फिर ${profile.videoCoinsPerMin} कॉइन/मिनट",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• ऑडियो कॉल: ${profile.audioCoinsPerMin} कॉइन / मिनट",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onVideoCall,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (profile.online) RosePrimary else SlateContainer
                )
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null)
                Spacer(modifier = Modifier.width(5.dp))
                Text("वीडियो")
            }
            OutlinedButton(
                onClick = onAudioCall,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RosePrimary)
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null)
                Spacer(modifier = Modifier.width(5.dp))
                Text("ऑडियो")
            }
            OutlinedButton(
                onClick = onMessageClick,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoldCoin)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = GoldCoin)
                Spacer(modifier = Modifier.width(5.dp))
                Text("मैसेज", color = GoldCoin)
            }
        }
    }
}
