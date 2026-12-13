package com.example.ui.earnings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PhoneCallback
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CoinTransaction
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.data.VaaniRepository
import com.example.data.WithdrawalRequest
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldCoinContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.VelvetOutline
import com.example.ui.theme.VelvetSurface
import com.example.ui.theme.VelvetSurfaceBright
import com.example.ui.theme.VelvetSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EarningsScreen(
    account: UserAccount,
    transactionsState: UiState<List<CoinTransaction>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    isBusy: Boolean,
    onLinkBankAccount: (
        holderName: String,
        bankName: String,
        accountNumber: String,
        ifscCode: String,
        upiId: String
    ) -> Unit,
    onRequestWithdrawal: (coins: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val earningTransactions = remember(transactionsState) {
        (transactionsState as? UiState.Success)?.data
            ?.filter { it.txType == "CALL_EARN" }
            .orEmpty()
    }
    val withdrawals = remember(withdrawalsState) {
        (withdrawalsState as? UiState.Success)?.data.orEmpty()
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
            // 1. Earnings Wallet & Breakdown Card (कमाई का हिसाब)
            item {
                EarningsSummaryHeroCard(account = account)
            }

            // 2. Link Bank Account Card (खाता लिंक करें)
            item {
                BankAccountLinkCard(
                    account = account,
                    isBusy = isBusy,
                    onLinkBankAccount = onLinkBankAccount
                )
            }

            // 3. Withdraw Money Card (पैसे निकालें)
            item {
                WithdrawalCard(
                    account = account,
                    isBusy = isBusy,
                    onRequestWithdrawal = onRequestWithdrawal
                )
            }

            // 4. Withdrawal History
            if (withdrawals.isNotEmpty()) {
                item {
                    Text(
                        text = "निकासी (Withdrawal) हिस्ट्री",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(withdrawals, key = { it.id }) { wd ->
                    WithdrawalHistoryRow(wd = wd)
                }
            }

            // 5. Per-Call Earnings Ledger (हर कॉल पर कमाई का हिसाब)
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "हर कॉल पर कमाई का हिसाब",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (earningTransactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = VelvetSurface,
                        border = BorderStroke(1.dp, VelvetOutline)
                    ) {
                        Text(
                            text = "अभी तक कोई कॉल कमाई दर्ज नहीं हुई है। 'होस्ट' टैब से ऑनलाइन होकर वीडियो/ऑडियो कॉल रिसीव करें।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(earningTransactions, key = { it.id }) { tx ->
                    CallEarningLedgerRow(tx = tx)
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun EarningsSummaryHeroCard(account: UserAccount) {
    val withdrawableInr = (account.earnedCoins * VaaniRepository.COINS_TO_PAISE_RATE) / 100L
    val lifetimeInr = (account.totalEarnedCoins * VaaniRepository.COINS_TO_PAISE_RATE) / 100L

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, EmeraldOnline.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = VelvetSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0D2B1B),
                            VelvetSurfaceElevated,
                            Color(0xFF28132B)
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "कमाई वॉलेट (निकासी योग्य)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF86EFAC)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = GoldCoin,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${account.earnedCoins} कॉइन",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            modifier = Modifier.testTag("earned_coins_balance_text")
                        )
                    }
                    Text(
                        text = "लगभग ₹$withdrawableInr (100 कॉइन = ₹80)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD1FAE5)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPill(
                    icon = Icons.Rounded.CurrencyRupee,
                    label = "कुल कमाई",
                    value = "${account.totalEarnedCoins} कॉइन (₹$lifetimeInr)",
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    icon = Icons.Rounded.PhoneCallback,
                    label = "रिसीव कॉल",
                    value = "${account.totalCallsReceived} कॉल",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.28f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, color = Color.White)
        }
    }
}

@Composable
private fun BankAccountLinkCard(
    account: UserAccount,
    isBusy: Boolean,
    onLinkBankAccount: (
        holderName: String,
        bankName: String,
        accountNumber: String,
        ifscCode: String,
        upiId: String
    ) -> Unit
) {
    var expandedEdit by rememberSaveable(account.bankAccountLinked) {
        mutableStateOf(!account.bankAccountLinked)
    }
    var holderName by rememberSaveable(account.bankHolderName) {
        mutableStateOf(account.bankHolderName.ifBlank { account.displayName })
    }
    var bankName by rememberSaveable(account.bankName) {
        mutableStateOf(account.bankName)
    }
    var accountNumber by rememberSaveable(account.bankAccountNumber) {
        mutableStateOf(account.bankAccountNumber)
    }
    var ifscCode by rememberSaveable(account.bankIfscCode) {
        mutableStateOf(account.bankIfscCode)
    }
    var upiId by rememberSaveable(account.payoutUpiId) {
        mutableStateOf(account.payoutUpiId)
    }
    var formError by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VelvetSurface),
        border = BorderStroke(
            1.dp,
            if (account.bankAccountLinked) EmeraldOnline.copy(alpha = 0.5f) else GoldCoin.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (account.bankAccountLinked) Icons.Rounded.CheckCircle else Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = if (account.bankAccountLinked) EmeraldOnline else GoldCoin,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "बैंक खाता लिंक करें",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (account.bankAccountLinked) EmeraldContainer else GoldCoinContainer
                ) {
                    Text(
                        text = if (account.bankAccountLinked) "खाता लिंक है" else "लिंक बाकी",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (account.bankAccountLinked) Color(0xFF86EFAC) else GoldCoin,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("bank_link_status_badge")
                    )
                }
            }

            if (account.bankAccountLinked && !expandedEdit) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VelvetSurfaceElevated
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${account.bankName} • •••• ${account.bankAccountNumber.takeLast(4)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "खाता धारक: ${account.bankHolderName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "IFSC: ${account.bankIfscCode}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldOnline
                        )
                        if (account.payoutUpiId.isNotBlank()) {
                            Text(
                                text = "UPI: ${account.payoutUpiId}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF86EFAC)
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { expandedEdit = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("edit_bank_account_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("खाता बदलें")
                }
            } else {
                Text(
                    text = "पैसे सीधे अपने बैंक खाते में निकालने के लिए नीचे बैंक खाता लिंक करें।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = holderName,
                    onValueChange = {
                        holderName = it.take(60)
                        formError = null
                    },
                    label = { Text("खाता धारक का नाम") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_holder_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RosePrimary,
                        unfocusedBorderColor = VelvetOutline,
                        focusedContainerColor = VelvetSurfaceElevated,
                        unfocusedContainerColor = VelvetSurfaceElevated
                    )
                )

                OutlinedTextField(
                    value = bankName,
                    onValueChange = {
                        bankName = it.take(60)
                        formError = null
                    },
                    label = { Text("बैंक का नाम") },
                    placeholder = { Text("जैसे: State Bank of India, HDFC") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_name_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RosePrimary,
                        unfocusedBorderColor = VelvetOutline,
                        focusedContainerColor = VelvetSurfaceElevated,
                        unfocusedContainerColor = VelvetSurfaceElevated
                    )
                )

                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = {
                        accountNumber = it.filter { c -> c.isDigit() }.take(20)
                        formError = null
                    },
                    label = { Text("बैंक खाता नंबर") },
                    placeholder = { Text("9 से 20 अंक") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_account_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RosePrimary,
                        unfocusedBorderColor = VelvetOutline,
                        focusedContainerColor = VelvetSurfaceElevated,
                        unfocusedContainerColor = VelvetSurfaceElevated
                    )
                )

                OutlinedTextField(
                    value = ifscCode,
                    onValueChange = {
                        ifscCode = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(11)
                        formError = null
                    },
                    label = { Text("IFSC कोड") },
                    placeholder = { Text("SBIN0001234") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_ifsc_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RosePrimary,
                        unfocusedBorderColor = VelvetOutline,
                        focusedContainerColor = VelvetSurfaceElevated,
                        unfocusedContainerColor = VelvetSurfaceElevated
                    )
                )

                OutlinedTextField(
                    value = upiId,
                    onValueChange = {
                        upiId = it.take(80)
                        formError = null
                    },
                    label = { Text("UPI ID (वैकल्पिक)") },
                    placeholder = { Text("yourname@upi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_upi_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RosePrimary,
                        unfocusedBorderColor = VelvetOutline,
                        focusedContainerColor = VelvetSurfaceElevated,
                        unfocusedContainerColor = VelvetSurfaceElevated
                    )
                )

                if (formError != null) {
                    Text(
                        text = formError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        if (holderName.trim().length < 2) {
                            formError = "कृपया खाता धारक का नाम दर्ज करें।"
                            return@Button
                        }
                        if (bankName.trim().length < 2) {
                            formError = "कृपया बैंक का नाम दर्ज करें।"
                            return@Button
                        }
                        if (accountNumber.length < 9) {
                            formError = "कृपया कम से कम 9 अंकों का सही खाता नंबर दर्ज करें।"
                            return@Button
                        }
                        if (ifscCode.length != 11) {
                            formError = "कृपया 11 अंकों का सही IFSC कोड दर्ज करें।"
                            return@Button
                        }
                        if (upiId.isNotBlank() && !upiId.contains("@")) {
                            formError = "कृपया सही UPI ID दर्ज करें या खाली छोड़ें।"
                            return@Button
                        }
                        expandedEdit = false
                        onLinkBankAccount(holderName, bankName, accountNumber, ifscCode, upiId)
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("link_bank_account_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline, contentColor = Color(0xFF032310))
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("खाता लिंक करें", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun WithdrawalCard(
    account: UserAccount,
    isBusy: Boolean,
    onRequestWithdrawal: (coins: Long) -> Unit
) {
    var coinsInput by rememberSaveable { mutableStateOf("100") }
    var wdError by remember { mutableStateOf<String?>(null) }

    val parsedCoins = coinsInput.toLongOrNull() ?: 0L
    val estimatedInr = (parsedCoins * VaaniRepository.COINS_TO_PAISE_RATE) / 100L

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VelvetSurface),
        border = BorderStroke(1.dp, VelvetOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CurrencyRupee,
                    contentDescription = null,
                    tint = RosePrimaryLight,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "पैसे निकालें",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!account.bankAccountLinked) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldCoinContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "पैसे निकालने से पहले ऊपर अपना बैंक खाता लिंक करें।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldCoin
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = EmeraldOnline, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "खाता: ${account.bankName} (•••• ${account.bankAccountNumber.takeLast(4)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF86EFAC)
                        )
                    }
                }
            }

            // Quick amount chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(100L, 250L, 500L).forEach { preset ->
                    FilterChip(
                        selected = parsedCoins == preset,
                        onClick = {
                            coinsInput = preset.toString()
                            wdError = null
                        },
                        label = { Text("$preset कॉइन") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = VelvetSurfaceElevated,
                            selectedContainerColor = VelvetSurfaceBright,
                            selectedLabelColor = GoldCoin
                        )
                    )
                }
                if (account.earnedCoins >= VaaniRepository.MIN_WITHDRAWAL_COINS) {
                    FilterChip(
                        selected = parsedCoins == account.earnedCoins,
                        onClick = {
                            coinsInput = account.earnedCoins.toString()
                            wdError = null
                        },
                        label = { Text("सभी") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = VelvetSurfaceElevated,
                            selectedContainerColor = VelvetSurfaceBright,
                            selectedLabelColor = GoldCoin
                        )
                    )
                }
            }

            OutlinedTextField(
                value = coinsInput,
                onValueChange = {
                    coinsInput = it.filter { c -> c.isDigit() }.take(6)
                    wdError = null
                },
                label = { Text("निकासी कॉइन (न्यूनतम 100)") },
                suffix = {
                    Text(
                        text = "= ₹$estimatedInr",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldOnline
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_coins_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RosePrimary,
                    unfocusedBorderColor = VelvetOutline,
                    focusedContainerColor = VelvetSurfaceElevated,
                    unfocusedContainerColor = VelvetSurfaceElevated
                )
            )

            if (wdError != null) {
                Text(
                    text = wdError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    if (!account.bankAccountLinked) {
                        wdError = "कृपया पहले ऊपर अपना बैंक खाता लिंक करें।"
                        return@Button
                    }
                    if (parsedCoins < VaaniRepository.MIN_WITHDRAWAL_COINS) {
                        wdError = "न्यूनतम निकासी 100 कॉइन है।"
                        return@Button
                    }
                    if (parsedCoins > account.earnedCoins) {
                        wdError = "आपके पास केवल ${account.earnedCoins} कमाई कॉइन उपलब्ध हैं।"
                        return@Button
                    }
                    onRequestWithdrawal(parsedCoins)
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("withdraw_submit_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldCoin,
                    contentColor = Color(0xFF1F1400)
                )
            ) {
                Text(
                    text = "₹$estimatedInr बैंक खाते में निकालें",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WithdrawalHistoryRow(wd: WithdrawalRequest) {
    val formattedDate = remember(wd.createdAtMillis) {
        val date = if (wd.createdAtMillis > 0L) Date(wd.createdAtMillis) else Date()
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
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "₹${wd.amountInr} निकासी (${wd.coinsWithdrawn} कॉइन)",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                Text(
                    text = "${wd.bankName} (${wd.accountNumberMasked}) • $formattedDate",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = CircleShape,
                color = GoldCoinContainer
            ) {
                Text(
                    text = if (wd.status == "COMPLETED") "सफल" else "प्रोसेसिंग",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldCoin,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CallEarningLedgerRow(tx: CoinTransaction) {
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
                text = "+${tx.coinsDelta} कॉइन",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldOnline
            )
        }
    }
}
