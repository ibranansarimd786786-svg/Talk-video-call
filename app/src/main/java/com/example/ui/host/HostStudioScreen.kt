package com.example.ui.host

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneCallback
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CallType
import com.example.data.UserAccount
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
import java.io.File

@Composable
fun HostStudioScreen(
    account: UserAccount,
    isBusy: Boolean,
    onPickPhoto: (android.net.Uri, onPathReady: (String) -> Unit) -> Unit,
    onSaveHostProfile: (
        displayName: String,
        city: String,
        languages: String,
        bio: String,
        videoRate: Long,
        audioRate: Long,
        photoPath: String,
        online: Boolean
    ) -> Unit,
    onToggleOnline: (Boolean) -> Unit,
    onReceiveIncomingCall: (CallType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var displayName by rememberSaveable(account.displayName) { mutableStateOf(account.displayName) }
    var city by rememberSaveable(account.hostCity) { mutableStateOf(account.hostCity.ifBlank { "जयपुर" }) }
    var languages by rememberSaveable(account.hostLanguages) { mutableStateOf(account.hostLanguages.ifBlank { "हिंदी • English" }) }
    var bio by rememberSaveable(account.hostBio) { mutableStateOf(account.hostBio) }
    var videoRate by rememberSaveable(account.hostVideoRate) { mutableLongStateOf(account.hostVideoRate.coerceIn(10L, 500L)) }
    var audioRate by rememberSaveable(account.hostAudioRate) { mutableLongStateOf(account.hostAudioRate.coerceIn(10L, 500L)) }
    var photoPath by rememberSaveable(account.hostPhotoPath) { mutableStateOf(account.hostPhotoPath) }
    var formError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhoto(uri) { savedPath ->
                photoPath = savedPath
                if (account.hostAccountActive) {
                    onSaveHostProfile(
                        displayName.ifBlank { account.displayName },
                        city.ifBlank { "जयपुर" },
                        languages.ifBlank { "हिंदी" },
                        bio,
                        videoRate,
                        audioRate,
                        savedPath,
                        account.hostOnline
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Online / Offline Toggle & Incoming Call Receiver Panel
            item {
                HostOnlineControlCard(
                    account = account,
                    onToggleOnline = onToggleOnline,
                    onReceiveIncomingCall = onReceiveIncomingCall
                )
            }

            // 2. Host Account & Profile Photo Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = VelvetSurface),
                    border = BorderStroke(1.dp, VelvetOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Profile Photo Picker Avatar
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .background(VelvetSurfaceElevated)
                                    .border(2.dp, RosePrimary, CircleShape)
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("host_photo_picker_avatar"),
                                contentAlignment = Alignment.Center
                            ) {
                                val photoFile = remember(photoPath) {
                                    if (photoPath.isNotBlank()) File(photoPath) else null
                                }
                                if (photoFile != null && photoFile.exists()) {
                                    AsyncImage(
                                        model = photoFile,
                                        contentDescription = "आपकी प्रोफ़ाइल फ़ोटो",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = "फ़ोटो लगाएं",
                                        tint = RosePrimaryLight,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (account.hostAccountActive) "मेरा होस्ट अकाउंट" else "अपना अकाउंट बनाएं",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "अपनी प्रोफ़ाइल फ़ोटो लगाएं और प्रति मिनट कमाई दर सेट करें।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("pick_profile_photo_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.7f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (photoPath.isNotBlank()) "फ़ोटो बदलें" else "प्रोफ़ाइल फ़ोटो लगाएं")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {
                                displayName = it.take(40)
                                formError = null
                            },
                            label = { Text("प्रोफ़ाइल नाम") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = RosePrimaryLight) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("host_name_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RosePrimary,
                                unfocusedBorderColor = VelvetOutline,
                                focusedContainerColor = VelvetSurfaceElevated,
                                unfocusedContainerColor = VelvetSurfaceElevated
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = {
                                    city = it.take(40)
                                    formError = null
                                },
                                label = { Text("शहर") },
                                leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = RosePrimaryLight) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("host_city_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RosePrimary,
                                    unfocusedBorderColor = VelvetOutline,
                                    focusedContainerColor = VelvetSurfaceElevated,
                                    unfocusedContainerColor = VelvetSurfaceElevated
                                )
                            )
                            OutlinedTextField(
                                value = languages,
                                onValueChange = { languages = it.take(60) },
                                label = { Text("भाषाएं") },
                                leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, tint = RosePrimaryLight) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("host_languages_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RosePrimary,
                                    unfocusedBorderColor = VelvetOutline,
                                    focusedContainerColor = VelvetSurfaceElevated,
                                    unfocusedContainerColor = VelvetSurfaceElevated
                                )
                            )
                        }

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it.take(240) },
                            label = { Text("अपने बारे में (Bio)") },
                            placeholder = { Text("जैसे: म्यूज़िक, ट्रैवल और मज़ेदार वीडियो चैट...") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("host_bio_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RosePrimary,
                                unfocusedBorderColor = VelvetOutline,
                                focusedContainerColor = VelvetSurfaceElevated,
                                unfocusedContainerColor = VelvetSurfaceElevated
                            )
                        )

                        // Video Call Extra-Time Coin Rate Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "अतिरिक्त समय वीडियो कमाई दर (5 मिनट के बाद कॉइन / मिनट)",
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldCoin
                            )
                            Text(
                                text = "हर वीडियो कॉल के शुरुआती 5 मिनट (₹120) पर +100 कॉइन और फिर चुनी गई दर से कमाई स्वतः जुड़ेगी।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(20L, 40L, 60L, 80L).forEach { rate ->
                                    RateChip(
                                        label = "$rate",
                                        selected = videoRate == rate,
                                        modifier = Modifier.weight(1f),
                                        onClick = { videoRate = rate }
                                    )
                                }
                            }
                        }

                        // Audio Call Coin Rate Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ऑडियो कॉल कमाई दर (कॉइन / मिनट)",
                                style = MaterialTheme.typography.titleSmall,
                                color = RosePrimaryLight
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(20L, 30L, 40L, 50L).forEach { rate ->
                                    RateChip(
                                        label = "$rate",
                                        selected = audioRate == rate,
                                        modifier = Modifier.weight(1f),
                                        onClick = { audioRate = rate }
                                    )
                                }
                            }
                        }

                        if (formError != null) {
                            Text(
                                text = formError ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = {
                                if (displayName.trim().length < 2) {
                                    formError = "कृपया कम से कम 2 अक्षरों का नाम दर्ज करें।"
                                    return@Button
                                }
                                if (city.trim().isEmpty()) {
                                    formError = "कृपया अपना शहर दर्ज करें।"
                                    return@Button
                                }
                                onSaveHostProfile(
                                    displayName.trim(),
                                    city.trim(),
                                    languages.trim(),
                                    bio.trim(),
                                    videoRate,
                                    audioRate,
                                    photoPath,
                                    if (account.hostAccountActive) account.hostOnline else true
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_host_profile_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (account.hostAccountActive) "प्रोफ़ाइल अपडेट करें" else "अपना अकाउंट सक्रिय करें",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HostOnlineControlCard(
    account: UserAccount,
    onToggleOnline: (Boolean) -> Unit,
    onReceiveIncomingCall: (CallType) -> Unit
) {
    val isOnline = account.hostAccountActive && account.hostOnline

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VelvetSurface),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isOnline) EmeraldOnline.copy(alpha = 0.65f) else VelvetOutline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = if (isOnline) {
                            listOf(EmeraldContainer.copy(alpha = 0.55f), VelvetSurfaceElevated)
                        } else {
                            listOf(SlateContainer.copy(alpha = 0.6f), VelvetSurface)
                        }
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) EmeraldOnline else SlateOffline)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOnline) "आप अभी ऑनलाइन हैं" else "आप अभी ऑफलाइन हैं",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (!account.hostAccountActive) {
                            "ऑनलाइन जाने के लिए नीचे अपना होस्ट अकाउंट सक्रिय करें।"
                        } else if (isOnline) {
                            "शुरुआती 5 मिनट: +100 कॉइन • बाद में +${account.hostVideoRate} कॉइन/मि"
                        } else {
                            "ऑनलाइन स्विच चालू करने पर आप कॉल रिसीव कर पाएंगे।"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Switch(
                    checked = isOnline,
                    enabled = account.hostAccountActive,
                    onCheckedChange = onToggleOnline,
                    modifier = Modifier.testTag("host_online_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = EmeraldOnline,
                        uncheckedThumbColor = SlateOffline,
                        uncheckedTrackColor = SlateContainer
                    )
                )
            }

            if (account.hostAccountActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onReceiveIncomingCall(CallType.VIDEO) },
                        enabled = isOnline,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("receive_video_call_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldOnline,
                            contentColor = Color(0xFF032310),
                            disabledContainerColor = SlateContainer,
                            disabledContentColor = SlateOffline
                        )
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "वीडियो कॉल रिसीव",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { onReceiveIncomingCall(CallType.AUDIO) },
                        enabled = isOnline,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("receive_audio_call_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isOnline) GoldCoin else VelvetOutline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isOnline) GoldCoin else SlateOffline
                        )
                    ) {
                        Icon(Icons.Rounded.PhoneCallback, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ऑडियो कॉल रिसीव",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RateChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = GoldCoin,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = VelvetSurfaceElevated,
            selectedContainerColor = VelvetSurfaceBright,
            selectedLabelColor = GoldCoin
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = VelvetOutline,
            selectedBorderColor = GoldCoin
        )
    )
}
