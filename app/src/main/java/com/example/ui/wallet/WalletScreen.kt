package com.example.ui.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CoinTransaction
import com.example.data.RechargePack
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.data.VaaniRepository
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldCoinContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VelvetSurfaceBright
import com.example.ui.theme.VelvetSurfaceElevated
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalletScreen(
    account: UserAccount,
    transactionsState: UiState<List<CoinTransaction>>,
    isBusy: Boolean,
    onRechargePack: (RechargePack) -> Unit,
    onUpdateName: (name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingPack by remember { mutableStateOf<RechargePack?>(null) }
    var showEditNameDialog by remember { mutableStateOf(false) }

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
            // Balance Hero Card
            item {
                CoinBalanceHeroCard(
                    account = account,
                    onEditName = { showEditNameDialog = true }
                )
            }

            // Recharge Packs Section Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "कॉइन रिचार्ज पैक",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "₹120 = 100 कॉइन (शुरुआती 5 मिनट वीडियो कॉल) • बाद में 20 कॉइन/मि",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Recharge Packs List
            items(VaaniRepository.rechargePacks, key = { it.id }) { pack ->
                RechargePackCard(
                    pack = pack,
                    enabled = !isBusy,
                    onClick = { pendingPack = pack }
                )
            }

            // Transaction Ledger Header
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = RosePrimaryLight,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "कॉइन लेन-देन हिस्ट्री",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            when (transactionsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = GoldCoin, modifier = Modifier.size(28.dp))
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Text(
                            text = transactionsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                is UiState.Success -> {
                    if (transactionsState.data.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = VelvetSurface
                            ) {
                                Text(
                                    text = "अभी तक कोई रिचार्ज या कॉइन लेन-देन नहीं हुआ है।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(transactionsState.data, key = { it.id }) { tx ->
                            TransactionRowCard(tx = tx)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    pendingPack?.let { pack ->
        val formattedPrice = remember(pack.priceInr) { formatInr(pack.priceInr) }
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingPack = null },
            containerColor = VelvetSurfaceElevated,
            title = {
                Text(
                    text = "कॉइन रिचार्ज कन्फर्म करें",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${pack.title} चुनने पर आपके वॉलेट में ${pack.coins} कॉइन तुरंत जुड़ जाएंगे।",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "राशि: ₹$formattedPrice",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldCoin
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val selected = pack
                        pendingPack = null
                        onRechargePack(selected)
                    },
                    modifier = Modifier.testTag("confirm_recharge_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldCoin,
                        contentColor = Color(0xFF1F1400)
                    )
                ) {
                    Text("₹$formattedPrice • रिचार्ज करें")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPack = null }) {
                    Text("रद्द करें")
                }
            }
        )
    }

    if (showEditNameDialog) {
        EditNameDialog(
            initialName = account.displayName,
            onDismiss = { showEditNameDialog = false },
            onSave = { name ->
                showEditNameDialog = false
                onUpdateName(name)
            }
        )
    }
}

@Composable
private fun CoinBalanceHeroCard(
    account: UserAccount,
    onEditName: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(containerColor = VelvetSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF332106),
                            VelvetSurfaceElevated,
                            Color(0xFF2B1228)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "आपका कॉइन बैलेंस",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFE082)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = GoldCoin,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${account.coinBalance} कॉइन",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                modifier = Modifier.testTag("wallet_coin_balance_text")
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = GoldCoinContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "सक्रिय वॉलेट",
                            tint = GoldCoin,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.28f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = RosePrimaryLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                text = "लॉगिन-फ्री सक्रिय वॉलेट",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onEditName,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_name_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "नाम बदलें",
                                tint = RosePrimaryLight
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RechargePackCard(
    pack: RechargePack,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recharge_pack_${pack.id}")
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (pack.highlighted) VelvetSurfaceBright else VelvetSurface
        ),
        border = BorderStroke(
            width = if (pack.highlighted) 1.5.dp else 1.dp,
            color = if (pack.highlighted) GoldCoin else VelvetOutline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GoldCoin.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = GoldCoin,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${pack.coins} कॉइन",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (pack.badge != null) {
                    Text(
                        text = pack.badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pack.highlighted) GoldCoin else RosePrimaryLight
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (pack.highlighted) GoldCoin else RosePrimary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircle,
                        contentDescription = null,
                        tint = if (pack.highlighted) Color(0xFF1F1400) else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "₹${formatInr(pack.priceInr)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (pack.highlighted) Color(0xFF1F1400) else Color.White
                    )
                }
            }
        }
    }
}

private fun formatInr(amount: Long): String {
    val locale = Locale.Builder().setLanguage("en").setRegion("IN").build()
    return NumberFormat.getIntegerInstance(locale).format(amount)
}

@Composable
private fun TransactionRowCard(tx: CoinTransaction) {
    val isCredit = tx.coinsDelta >= 0
    val formattedDate = remember(tx.createdAtMillis) {
        val date = if (tx.createdAtMillis > 0L) Date(tx.createdAtMillis) else Date()
        val hiLocale = Locale.Builder().setLanguage("hi").setRegion("IN").build()
        SimpleDateFormat("dd MMM, hh:mm a", hiLocale).format(date)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = VelvetSurface,
        border = BorderStroke(1.dp, VelvetOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.packTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (isCredit) "+${tx.coinsDelta} कॉइन" else "${tx.coinsDelta} कॉइन",
                style = MaterialTheme.typography.titleMedium,
                color = if (isCredit) EmeraldOnline else RosePrimaryLight
            )
        }
    }
}

@Composable
private fun EditNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (name: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VelvetSurfaceElevated,
        title = { Text("अपना नाम बदलें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(40)
                        error = null
                    },
                    label = { Text("नाम") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length < 2) {
                        error = "कम से कम 2 अक्षरों का नाम लिखें।"
                        return@Button
                    }
                    onSave(name.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
            ) {
                Text("सेव करें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("रद्द करें")
            }
        }
    )
}
