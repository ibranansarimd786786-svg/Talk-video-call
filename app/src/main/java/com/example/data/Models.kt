package com.example.data

import androidx.annotation.DrawableRes

enum class CallType(val code: String, val labelHi: String) {
    VIDEO("VIDEO", "वीडियो कॉल"),
    AUDIO("AUDIO", "ऑडियो कॉल");

    companion object {
        fun fromCode(raw: String?): CallType =
            entries.firstOrNull { it.code == raw } ?: VIDEO
    }
}

enum class CallDirection(val code: String, val labelHi: String) {
    OUTGOING("OUTGOING", "आउटगोइंग"),
    INCOMING("INCOMING", "इनकमिंग");

    companion object {
        fun fromCode(raw: String?): CallDirection =
            entries.firstOrNull { it.code == raw } ?: OUTGOING
    }
}

enum class ProfileFilter(val labelHi: String) {
    ALL("सभी"),
    ONLINE("ऑनलाइन"),
    OFFLINE("ऑफलाइन")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class UserAccount(
    val id: String = "local_user",
    val displayName: String = "यूज़र",
    val coinBalance: Long = 0L,
    val hostAccountActive: Boolean = false,
    val hostOnline: Boolean = false,
    val hostCity: String = "",
    val hostLanguages: String = "हिंदी • English",
    val hostBio: String = "",
    val hostVideoRate: Long = 20L,
    val hostAudioRate: Long = 20L,
    val hostPhotoPath: String = "",
    val earnedCoins: Long = 0L,
    val totalEarnedCoins: Long = 0L,
    val totalCallsReceived: Long = 0L,
    val bankAccountLinked: Boolean = false,
    val bankHolderName: String = "",
    val bankName: String = "",
    val bankAccountNumber: String = "",
    val bankIfscCode: String = "",
    val payoutUpiId: String = "",
    val freeMessageUsed: Boolean = false,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class CallRecord(
    val id: String = "",
    val profileId: String = "",
    val profileName: String = "",
    val callType: String = "VIDEO",
    val status: String = "COMPLETED",
    val direction: String = "OUTGOING",
    val durationSeconds: Long = 0L,
    val coinsSpent: Long = 0L,
    val coinsEarned: Long = 0L,
    val ratePerMinute: Long = 0L,
    val createdAtMillis: Long = 0L
)

data class CoinTransaction(
    val id: String = "",
    val packTitle: String = "",
    val amountInr: Long = 0L,
    val coinsDelta: Long = 0L,
    val txType: String = "RECHARGE",
    val createdAtMillis: Long = 0L
)

data class WithdrawalRequest(
    val id: String = "",
    val coinsWithdrawn: Long = 0L,
    val amountInr: Long = 0L,
    val bankName: String = "",
    val accountNumberMasked: String = "",
    val ifscCode: String = "",
    val upiId: String = "",
    val accountHolderName: String = "",
    val status: String = "PROCESSING",
    val createdAtMillis: Long = 0L
)

data class ChatMessage(
    val id: String = "",
    val profileId: String = "",
    val senderIsMe: Boolean = true,
    val text: String = "",
    val createdAtMillis: Long = 0L
)

data class GirlProfile(
    val id: String,
    val name: String,
    val age: Int,
    val city: String,
    val languages: String,
    val bio: String,
    val online: Boolean,
    val videoCoinsPerMin: Long,
    val audioCoinsPerMin: Long,
    val rating: String,
    @DrawableRes val avatarResId: Int
)

data class RechargePack(
    val id: String,
    val title: String,
    val coins: Long,
    val priceInr: Long,
    val badge: String? = null,
    val highlighted: Boolean = false
)

data class IncomingCallRequest(
    val callerId: String,
    val callerName: String,
    val callerCity: String,
    val callType: CallType,
    val ratePerMinute: Long,
    @DrawableRes val callerAvatarResId: Int
)

enum class CallBillingPhase {
    INITIAL_BUNDLE,
    EXTRA_TIME
}

data class ActiveCallSession(
    val profile: GirlProfile,
    val callType: CallType,
    val ratePerMinute: Long,
    val connected: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val coinsSpent: Long = 0L,
    val coinsEarned: Long = 0L,
    val incomingHostCall: Boolean = false,
    val initialBundleSeconds: Long = 0L,
    val initialBundleCoins: Long = 0L,
    val extraRatePerMinute: Long = ratePerMinute,
    val lowBalanceAlert: Boolean = false,
    val unpaidExtraMinutes: Int = 0,
    val inCallRechargeOpen: Boolean = false,
    val cameraEnabled: Boolean = true,
    val isFrontCamera: Boolean = true,
    val swapCameraView: Boolean = false,
    val isChatOpen: Boolean = false,
    val latestPartnerSpeech: String? = null,
    val micEnabled: Boolean = true,
    val speakerEnabled: Boolean = true,
    val endedNotice: String? = null
) {
    val billingPhase: CallBillingPhase
        get() = if (initialBundleSeconds > 0L && elapsedSeconds < initialBundleSeconds) {
            CallBillingPhase.INITIAL_BUNDLE
        } else {
            CallBillingPhase.EXTRA_TIME
        }

    val remainingBundleSeconds: Long
        get() = (initialBundleSeconds - elapsedSeconds).coerceAtLeast(0L)
}
