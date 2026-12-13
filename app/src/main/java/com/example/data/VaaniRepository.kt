package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.R
import com.example.data.local.CallRecordEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CoinTransactionEntity
import com.example.data.local.UserAccountEntity
import com.example.data.local.VaaniDatabase
import com.example.data.local.WithdrawalRequestEntity
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

class VaaniRepository(
    private val db: VaaniDatabase
) {
    private val dao = db.vaaniDao()

    private suspend fun ensureAccountLocked(): UserAccountEntity {
        return dao.getUserAccountOnce() ?: UserAccountEntity().also {
            dao.upsertUserAccount(it)
        }
    }

    suspend fun ensureInitialized() {
        db.withTransaction {
            ensureAccountLocked()
        }
    }

    fun observeUserAccount(): Flow<UserAccount> =
        dao.observeUserAccount()
            .onStart { ensureInitialized() }
            .map { entity -> (entity ?: UserAccountEntity()).toDomain() }

    fun observeCallHistory(): Flow<List<CallRecord>> =
        dao.observeCallHistory().map { list -> list.map { it.toDomain() } }

    fun observeCoinTransactions(): Flow<List<CoinTransaction>> =
        dao.observeCoinTransactions().map { list -> list.map { it.toDomain() } }

    fun observeWithdrawals(): Flow<List<WithdrawalRequest>> =
        dao.observeWithdrawals().map { list -> list.map { it.toDomain() } }

    fun observeChatMessagesByProfile(): Flow<Map<String, List<ChatMessage>>> =
        dao.observeAllChatMessages().map { list ->
            list.map { it.toDomain() }.groupBy { it.profileId }
        }

    suspend fun sendUserChatMessage(
        profileId: String,
        text: String,
        inPaidCall: Boolean
    ): Result<Boolean> {
        return try {
            val clean = text.trim().take(400)
            require(clean.isNotEmpty()) { "खाली संदेश नहीं भेजा जा सकता।" }
            val usedFreeMessageNow = db.withTransaction {
                val current = ensureAccountLocked()
                val hasStarterCoins = current.coinBalance >= VIDEO_INITIAL_BUNDLE_COINS
                val hasFreeMessage = !current.freeMessageUsed

                if (!hasFreeMessage && !hasStarterCoins && !inPaidCall) {
                    throw InsufficientCoinsException(
                        "आपका 1 फ्री मैसेज पूरा हो चुका है। आगे मैसेज भेजने के लिए ₹120 (100 कॉइन) होना ज़रूरी है।"
                    )
                }

                val now = System.currentTimeMillis()
                val consumingFree = hasFreeMessage && !hasStarterCoins && !inPaidCall
                if (consumingFree) {
                    dao.upsertUserAccount(
                        current.copy(
                            freeMessageUsed = true,
                            updatedAtMillis = now
                        )
                    )
                }

                dao.insertChatMessage(
                    ChatMessageEntity(
                        id = UUID.randomUUID().toString(),
                        profileId = profileId.take(64),
                        senderIsMe = true,
                        text = clean,
                        createdAtMillis = now
                    )
                )
                consumingFree
            }
            Result.success(usedFreeMessageNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun savePartnerChatMessage(
        profileId: String,
        text: String
    ): Result<Unit> {
        return try {
            val clean = text.trim().take(400)
            require(clean.isNotEmpty()) { "खाली संदेश नहीं भेजा जा सकता।" }
            dao.insertChatMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    profileId = profileId.take(64),
                    senderIsMe = false,
                    text = clean,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(displayName: String): Result<Unit> {
        return try {
            val cleanName = displayName.trim().take(40)
            require(cleanName.length >= 2) { "कृपया कम से कम 2 अक्षरों का नाम लिखें।" }
            db.withTransaction {
                val current = ensureAccountLocked()
                dao.upsertUserAccount(
                    current.copy(
                        displayName = cleanName,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveHostProfile(
        displayName: String,
        city: String,
        languages: String,
        bio: String,
        videoRate: Long,
        audioRate: Long,
        photoPath: String,
        online: Boolean
    ): Result<Unit> {
        return try {
            val cleanName = displayName.trim().take(40)
            require(cleanName.length >= 2) { "कृपया कम से कम 2 अक्षरों का नाम लिखें।" }
            val cleanCity = city.trim().take(40)
            require(cleanCity.isNotEmpty()) { "कृपया अपना शहर लिखें।" }
            val cleanLang = languages.trim().take(60).ifBlank { "हिंदी" }
            val cleanBio = bio.trim().take(240)
            val safeVideoRate = videoRate.coerceIn(10L, 500L)
            val safeAudioRate = audioRate.coerceIn(10L, 500L)
            val safePhoto = photoPath.take(300)

            db.withTransaction {
                val current = ensureAccountLocked()
                dao.upsertUserAccount(
                    current.copy(
                        hostAccountActive = true,
                        hostOnline = online,
                        displayName = cleanName,
                        hostCity = cleanCity,
                        hostLanguages = cleanLang,
                        hostBio = cleanBio,
                        hostVideoRate = safeVideoRate,
                        hostAudioRate = safeAudioRate,
                        hostPhotoPath = safePhoto,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setHostOnline(online: Boolean): Result<Unit> {
        return try {
            db.withTransaction {
                val current = ensureAccountLocked()
                dao.upsertUserAccount(
                    current.copy(
                        hostOnline = online,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun creditHostCallCoins(
        callerName: String,
        callType: CallType,
        coinsToCredit: Long,
        incrementCallCount: Boolean
    ): Result<Long> {
        return try {
            require(coinsToCredit in 1L..5000L) { "कमाई कॉइन सीमा 1..5000 होनी चाहिए।" }
            val updatedEarned = db.withTransaction {
                val current = ensureAccountLocked()
                val now = System.currentTimeMillis()
                val newEarned = current.earnedCoins + coinsToCredit
                val newTotalEarned = current.totalEarnedCoins + coinsToCredit
                val newCalls = if (incrementCallCount) current.totalCallsReceived + 1L else current.totalCallsReceived

                dao.upsertUserAccount(
                    current.copy(
                        earnedCoins = newEarned,
                        totalEarnedCoins = newTotalEarned,
                        totalCallsReceived = newCalls,
                        updatedAtMillis = now
                    )
                )
                dao.insertCoinTransaction(
                    CoinTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        packTitle = "कमाई: ${callerName.take(22)} • ${callType.labelHi}",
                        amountInr = (coinsToCredit * COINS_TO_PAISE_RATE) / 100L,
                        coinsDelta = coinsToCredit,
                        txType = "CALL_EARN",
                        createdAtMillis = now
                    )
                )
                newEarned
            }
            Result.success(updatedEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun linkBankAccount(
        holderName: String,
        bankName: String,
        accountNumber: String,
        ifscCode: String,
        upiId: String
    ): Result<Unit> {
        return try {
            val cleanHolder = holderName.trim().take(60)
            val cleanBank = bankName.trim().take(60)
            val cleanAccount = accountNumber.filter { it.isDigit() }.take(20)
            val cleanIfsc = ifscCode.trim().uppercase().take(11)
            val cleanUpi = upiId.trim().take(80)

            require(cleanHolder.length >= 2) { "कृपया खाता धारक का पूरा नाम दर्ज करें।" }
            require(cleanBank.length >= 2) { "कृपया बैंक का नाम दर्ज करें (जैसे SBI, HDFC)।" }
            require(cleanAccount.length in 9..20) { "कृपया सही बैंक खाता नंबर (9 से 20 अंक) दर्ज करें।" }
            require(cleanIfsc.length == 11) { "कृपया 11 अंकों का सही IFSC कोड दर्ज करें।" }
            if (cleanUpi.isNotBlank()) {
                require(cleanUpi.contains("@") && cleanUpi.length >= 5) { "कृपया सही UPI ID दर्ज करें या खाली छोड़ें।" }
            }

            db.withTransaction {
                val current = ensureAccountLocked()
                dao.upsertUserAccount(
                    current.copy(
                        bankAccountLinked = true,
                        bankHolderName = cleanHolder,
                        bankName = cleanBank,
                        bankAccountNumber = cleanAccount,
                        bankIfscCode = cleanIfsc,
                        payoutUpiId = cleanUpi,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        coinsToWithdraw: Long
    ): Result<Unit> {
        return try {
            require(coinsToWithdraw >= MIN_WITHDRAWAL_COINS) {
                "न्यूनतम निकासी सीमा $MIN_WITHDRAWAL_COINS कॉइन है।"
            }

            val amountInr = (coinsToWithdraw * COINS_TO_PAISE_RATE) / 100L
            require(amountInr >= 80L) { "निकासी राशि कम से कम ₹80 होनी चाहिए।" }

            db.withTransaction {
                val current = ensureAccountLocked()
                if (!current.bankAccountLinked || current.bankAccountNumber.length < 9) {
                    throw IllegalStateException("पैसे निकालने से पहले ऊपर अपना बैंक खाता लिंक करें।")
                }
                if (current.earnedCoins < coinsToWithdraw) {
                    throw InsufficientCoinsException("निकासी के लिए पर्याप्त कमाई कॉइन नहीं हैं।")
                }
                val now = System.currentTimeMillis()
                val maskedAccount = "•••• ${current.bankAccountNumber.takeLast(4)}"
                dao.upsertUserAccount(
                    current.copy(
                        earnedCoins = current.earnedCoins - coinsToWithdraw,
                        updatedAtMillis = now
                    )
                )
                dao.insertWithdrawal(
                    WithdrawalRequestEntity(
                        id = UUID.randomUUID().toString(),
                        coinsWithdrawn = coinsToWithdraw,
                        amountInr = amountInr,
                        bankName = current.bankName,
                        accountNumberMasked = maskedAccount,
                        ifscCode = current.bankIfscCode,
                        upiId = current.payoutUpiId,
                        accountHolderName = current.bankHolderName,
                        status = "PROCESSING",
                        createdAtMillis = now
                    )
                )
                dao.insertCoinTransaction(
                    CoinTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        packTitle = "बैंक निकासी • ${current.bankName} ($maskedAccount)",
                        amountInr = amountInr,
                        coinsDelta = -coinsToWithdraw,
                        txType = "WITHDRAWAL",
                        createdAtMillis = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rechargeCoins(pack: RechargePack): Result<Unit> {
        return try {
            require(pack.coins in 1L..10000L) { "अमान्य कॉइन पैक।" }
            db.withTransaction {
                val current = ensureAccountLocked()
                val now = System.currentTimeMillis()
                dao.upsertUserAccount(
                    current.copy(
                        coinBalance = current.coinBalance + pack.coins,
                        updatedAtMillis = now
                    )
                )
                dao.insertCoinTransaction(
                    CoinTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        packTitle = pack.title,
                        amountInr = pack.priceInr,
                        coinsDelta = pack.coins,
                        txType = "RECHARGE",
                        createdAtMillis = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deductCallCoins(
        profileName: String,
        callType: CallType,
        coinsToDeduct: Long
    ): Result<Long> {
        return try {
            require(coinsToDeduct > 0L) { "कॉइन कटौती 0 से अधिक होनी चाहिए।" }
            val updatedBalance = db.withTransaction {
                val current = ensureAccountLocked()
                if (current.coinBalance < coinsToDeduct) {
                    throw InsufficientCoinsException("कॉइन बैलेंस पर्याप्त नहीं है।")
                }
                val newBalance = current.coinBalance - coinsToDeduct
                val now = System.currentTimeMillis()
                dao.upsertUserAccount(
                    current.copy(
                        coinBalance = newBalance,
                        updatedAtMillis = now
                    )
                )
                dao.insertCoinTransaction(
                    CoinTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        packTitle = "${profileName.take(25)} • ${callType.labelHi}",
                        amountInr = 0L,
                        coinsDelta = -coinsToDeduct,
                        txType = "CALL_SPEND",
                        createdAtMillis = now
                    )
                )
                newBalance
            }
            Result.success(updatedBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logCallRecord(
        profile: GirlProfile,
        callType: CallType,
        status: String,
        direction: CallDirection,
        durationSeconds: Long,
        coinsSpent: Long,
        coinsEarned: Long,
        ratePerMinute: Long
    ): Result<Unit> {
        return try {
            dao.insertCallRecord(
                CallRecordEntity(
                    id = UUID.randomUUID().toString(),
                    profileId = profile.id.take(64),
                    profileName = profile.name.take(40),
                    callType = callType.code,
                    status = status,
                    direction = direction.code,
                    durationSeconds = durationSeconds.coerceAtLeast(0L),
                    coinsSpent = coinsSpent.coerceAtLeast(0L),
                    coinsEarned = coinsEarned.coerceAtLeast(0L),
                    ratePerMinute = ratePerMinute.coerceAtLeast(1L),
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCallRecord(callId: String): Result<Unit> {
        return try {
            require(callId.isNotBlank()) { "Call ID cannot be blank" }
            dao.deleteCallRecordById(callId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun copyPickedImageToAppStorage(
        context: Context,
        uri: Uri,
        fileNamePrefix: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val destFile = File(context.filesDir, "${fileNamePrefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("चयनित फ़ोटो पढ़ी नहीं जा सकी।")
            Result.success(destFile.absolutePath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun UserAccountEntity.toDomain() = UserAccount(
        id = "local_user",
        displayName = displayName,
        coinBalance = coinBalance,
        hostAccountActive = hostAccountActive,
        hostOnline = hostOnline,
        hostCity = hostCity,
        hostLanguages = hostLanguages,
        hostBio = hostBio,
        hostVideoRate = hostVideoRate,
        hostAudioRate = hostAudioRate,
        hostPhotoPath = hostPhotoPath,
        earnedCoins = earnedCoins,
        totalEarnedCoins = totalEarnedCoins,
        totalCallsReceived = totalCallsReceived,
        bankAccountLinked = bankAccountLinked,
        bankHolderName = bankHolderName,
        bankName = bankName,
        bankAccountNumber = bankAccountNumber,
        bankIfscCode = bankIfscCode,
        payoutUpiId = payoutUpiId,
        freeMessageUsed = freeMessageUsed,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    private fun CallRecordEntity.toDomain() = CallRecord(
        id = id,
        profileId = profileId,
        profileName = profileName,
        callType = callType,
        status = status,
        direction = direction,
        durationSeconds = durationSeconds,
        coinsSpent = coinsSpent,
        coinsEarned = coinsEarned,
        ratePerMinute = ratePerMinute,
        createdAtMillis = createdAtMillis
    )

    private fun CoinTransactionEntity.toDomain() = CoinTransaction(
        id = id,
        packTitle = packTitle,
        amountInr = amountInr,
        coinsDelta = coinsDelta,
        txType = txType,
        createdAtMillis = createdAtMillis
    )

    private fun WithdrawalRequestEntity.toDomain() = WithdrawalRequest(
        id = id,
        coinsWithdrawn = coinsWithdrawn,
        amountInr = amountInr,
        bankName = bankName,
        accountNumberMasked = accountNumberMasked,
        ifscCode = ifscCode,
        upiId = upiId,
        accountHolderName = accountHolderName,
        status = status,
        createdAtMillis = createdAtMillis
    )

    private fun ChatMessageEntity.toDomain() = ChatMessage(
        id = id,
        profileId = profileId,
        senderIsMe = senderIsMe,
        text = text,
        createdAtMillis = createdAtMillis
    )

    companion object {
        const val MIN_WITHDRAWAL_COINS = 100L
        const val COINS_TO_PAISE_RATE = 80L

        const val VIDEO_STARTER_PRICE_INR = 120L
        const val VIDEO_INITIAL_BUNDLE_COINS = 100L
        const val VIDEO_INITIAL_BUNDLE_SECONDS = 300L
        const val VIDEO_EXTRA_COINS_PER_MIN = 20L

        val videoStarterPack = RechargePack(
            id = "pack_120_starter",
            title = "5-मिनट वीडियो कॉल पैक (100 कॉइन)",
            coins = 100L,
            priceInr = 120L,
            badge = "₹120 • शुरुआती 5 मिनट",
            highlighted = true
        )

        val curatedProfiles: List<GirlProfile> = listOf(
            GirlProfile(
                id = "ananya",
                name = "अनन्या शर्मा",
                age = 24,
                city = "जयपुर",
                languages = "हिंदी • English",
                bio = "ट्रैवल, म्यूज़िक और देर शाम की कॉफी बातें। शुरुआती 5 मिनट ₹120 (100 कॉइन) से लाइव वीडियो कॉल।",
                online = true,
                videoCoinsPerMin = 20L,
                audioCoinsPerMin = 20L,
                rating = "4.9",
                avatarResId = R.drawable.img_profile_ananya
            ),
            GirlProfile(
                id = "priya",
                name = "प्रिया वर्मा",
                age = 25,
                city = "लखनऊ",
                languages = "हिंदी • अवधी",
                bio = "किताबें, कविताएँ और सुकून भरी दोस्ती की बातें। साफ़ आवाज़ व स्पष्ट हिंदी में बातचीत।",
                online = true,
                videoCoinsPerMin = 20L,
                audioCoinsPerMin = 20L,
                rating = "4.8",
                avatarResId = R.drawable.img_profile_priya
            ),
            GirlProfile(
                id = "meera",
                name = "मीरा नायर",
                age = 26,
                city = "मुंबई",
                languages = "हिंदी • मराठी • English",
                bio = "सिनेमा, मूड-लिफ्टिंग गपशप और शहर की कहानियाँ। अभी ब्रेक पर हैं।",
                online = false,
                videoCoinsPerMin = 20L,
                audioCoinsPerMin = 20L,
                rating = "4.9",
                avatarResId = R.drawable.img_profile_meera
            ),
            GirlProfile(
                id = "kavya",
                name = "काव्या पटेल",
                age = 23,
                city = "अहमदाबाद",
                languages = "हिंदी • गुजराती",
                bio = "डांस, फ़ैशन और मुस्कुराहट भरी लाइव वीडियो व ऑडियो कॉल।",
                online = true,
                videoCoinsPerMin = 20L,
                audioCoinsPerMin = 20L,
                rating = "4.7",
                avatarResId = R.drawable.img_profile_kavya
            )
        )

        val sampleIncomingCallers: List<IncomingCallRequest> = listOf(
            IncomingCallRequest(
                callerId = "caller_arjun",
                callerName = "अर्जुन मेहता",
                callerCity = "दिल्ली",
                callType = CallType.VIDEO,
                ratePerMinute = 20L,
                callerAvatarResId = R.drawable.img_profile_ananya
            ),
            IncomingCallRequest(
                callerId = "caller_rohan",
                callerName = "रोहन सिंह",
                callerCity = "पुणे",
                callType = CallType.VIDEO,
                ratePerMinute = 20L,
                callerAvatarResId = R.drawable.img_profile_kavya
            ),
            IncomingCallRequest(
                callerId = "caller_kabir",
                callerName = "कबीर खान",
                callerCity = "बेंगलुरु",
                callType = CallType.AUDIO,
                ratePerMinute = 20L,
                callerAvatarResId = R.drawable.img_profile_priya
            )
        )

        val rechargePacks: List<RechargePack> = listOf(
            videoStarterPack,
            RechargePack(
                id = "pack_100",
                title = "रिचार्ज पैक (100 कॉइन)",
                coins = 100L,
                priceInr = 220L,
                badge = "बेसिक रिचार्ज"
            ),
            RechargePack(
                id = "pack_200",
                title = "रिचार्ज पैक (200 कॉइन)",
                coins = 200L,
                priceInr = 440L,
                badge = "स्टैंडर्ड रिचार्ज"
            ),
            RechargePack(
                id = "pack_300",
                title = "रिचार्ज पैक (300 कॉइन)",
                coins = 300L,
                priceInr = 660L,
                badge = "पॉपुलर पैक"
            ),
            RechargePack(
                id = "pack_500",
                title = "रिचार्ज पैक (500 कॉइन)",
                coins = 500L,
                priceInr = 1100L,
                badge = "बेस्ट वैल्यू"
            ),
            RechargePack(
                id = "pack_1000",
                title = "रिचार्ज पैक (1000 कॉइन)",
                coins = 1000L,
                priceInr = 2200L,
                badge = "मेगा पैक"
            )
        )
    }
}

class InsufficientCoinsException(message: String) : Exception(message)
