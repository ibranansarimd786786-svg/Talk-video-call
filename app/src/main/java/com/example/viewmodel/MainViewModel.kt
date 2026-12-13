package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveCallSession
import com.example.data.CallDirection
import com.example.data.CallRecord
import com.example.data.CallType
import com.example.data.ChatMessage
import com.example.data.CoinTransaction
import com.example.data.GirlProfile
import com.example.data.IncomingCallRequest
import com.example.data.ProfileFilter
import com.example.data.RechargePack
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.data.VaaniRepository
import com.example.data.WithdrawalRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InsufficientCoinsPrompt(
    val profileName: String,
    val callType: CallType,
    val requiredCoins: Long,
    val currentCoins: Long
)

class MainViewModel(
    private val repository: VaaniRepository
) : ViewModel() {

    val accountState: StateFlow<UiState<UserAccount>> = repository.observeUserAccount()
        .map<UserAccount, UiState<UserAccount>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing user account", error)
            emit(UiState.Error(error.message ?: "अकाउंट लोड करने में समस्या आई।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val callHistoryState: StateFlow<UiState<List<CallRecord>>> = repository.observeCallHistory()
        .map<List<CallRecord>, UiState<List<CallRecord>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing call history", error)
            emit(UiState.Error(error.message ?: "कॉल हिस्ट्री लोड नहीं हो सकी।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<CoinTransaction>>> = repository.observeCoinTransactions()
        .map<List<CoinTransaction>, UiState<List<CoinTransaction>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing coin transactions", error)
            emit(UiState.Error(error.message ?: "कॉइन लेन-देन लोड नहीं हो सका।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> = repository.observeWithdrawals()
        .map<List<WithdrawalRequest>, UiState<List<WithdrawalRequest>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing withdrawals", error)
            emit(UiState.Error(error.message ?: "निकासी हिस्ट्री लोड नहीं हो सकी।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val chatMessagesByProfile: StateFlow<Map<String, List<ChatMessage>>> =
        repository.observeChatMessagesByProfile()
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing chat messages", error)
                emit(emptyMap())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyMap()
            )

    private val _profiles = MutableStateFlow(VaaniRepository.curatedProfiles)
    val profiles: StateFlow<List<GirlProfile>> = _profiles.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ProfileFilter.ALL)
    val selectedFilter: StateFlow<ProfileFilter> = _selectedFilter.asStateFlow()

    private val _chatTargetProfile = MutableStateFlow<GirlProfile?>(null)
    val chatTargetProfile: StateFlow<GirlProfile?> = _chatTargetProfile.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallSession?>(null)
    val activeCall: StateFlow<ActiveCallSession?> = _activeCall.asStateFlow()

    private val _incomingCall = MutableStateFlow<IncomingCallRequest?>(null)
    val incomingCall: StateFlow<IncomingCallRequest?> = _incomingCall.asStateFlow()

    private val _insufficientCoinsPrompt = MutableStateFlow<InsufficientCoinsPrompt?>(null)
    val insufficientCoinsPrompt: StateFlow<InsufficientCoinsPrompt?> = _insufficientCoinsPrompt.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var callTimerJob: Job? = null
    private var incomingCallerCursor = 0
    private var replyCursor = 0

    fun setFilter(filter: ProfileFilter) {
        _selectedFilter.value = filter
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun dismissInsufficientCoinsPrompt() {
        _insufficientCoinsPrompt.value = null
    }

    fun updateDisplayName(displayName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateDisplayName(displayName)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _statusBanner.value = "आपका नाम सफलतापूर्वक सेव हो गया!"
                },
                onFailure = { error ->
                    _statusBanner.value = error.message ?: "नाम सेव करने में त्रुटि हुई।"
                }
            )
        }
    }

    fun copyPickedImage(
        context: Context,
        uri: Uri,
        fileNamePrefix: String,
        onSavedPath: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.copyPickedImageToAppStorage(context, uri, fileNamePrefix)
            _isBusy.value = false
            result.fold(
                onSuccess = { path -> onSavedPath(path) },
                onFailure = { error ->
                    _statusBanner.value = error.message ?: "फ़ोटो सेव नहीं हो सकी।"
                }
            )
        }
    }

    fun saveHostProfile(
        displayName: String,
        city: String,
        languages: String,
        bio: String,
        videoRate: Long,
        audioRate: Long,
        photoPath: String,
        online: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveHostProfile(
                displayName = displayName,
                city = city,
                languages = languages,
                bio = bio,
                videoRate = videoRate,
                audioRate = audioRate,
                photoPath = photoPath,
                online = online
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _statusBanner.value = "आपका होस्ट अकाउंट व प्रोफ़ाइल फ़ोटो सेव हो गई!"
                },
                onFailure = { error ->
                    _statusBanner.value = error.message ?: "प्रोफ़ाइल सेव करने में त्रुटि हुई।"
                }
            )
        }
    }

    fun toggleHostOnline(online: Boolean) {
        viewModelScope.launch {
            val result = repository.setHostOnline(online)
            result.fold(
                onSuccess = {
                    _statusBanner.value = if (online) {
                        "अब आप ऑनलाइन हैं — वीडियो कॉल रिसीव कर सकते हैं।"
                    } else {
                        "अब आप ऑफलाइन हैं — कोई इनकमिंग कॉल नहीं आएगी।"
                    }
                },
                onFailure = { error ->
                    _statusBanner.value = error.message ?: "ऑनलाइन स्टेटस अपडेट नहीं हो सका।"
                }
            )
        }
    }

    fun triggerIncomingCall(callType: CallType = CallType.VIDEO) {
        if (_activeCall.value != null || _incomingCall.value != null) return
        val account = (accountState.value as? UiState.Success)?.data
        if (account == null || !account.hostAccountActive) {
            _statusBanner.value = "कॉल रिसीव करने से पहले अपना होस्ट अकाउंट बनाएं।"
            return
        }
        if (!account.hostOnline) {
            _statusBanner.value = "आप अभी ऑफलाइन हैं — कॉल रिसीव करने के लिए ऑनलाइन हों।"
            return
        }

        val callers = VaaniRepository.sampleIncomingCallers
        val base = callers[incomingCallerCursor % callers.size]
        incomingCallerCursor += 1

        val hostExtraRate = if (callType == CallType.VIDEO) {
            account.hostVideoRate.coerceAtLeast(10L)
        } else {
            account.hostAudioRate.coerceAtLeast(10L)
        }

        _incomingCall.value = base.copy(
            callType = callType,
            ratePerMinute = hostExtraRate
        )
    }

    fun acceptIncomingCall() {
        val request = _incomingCall.value ?: return
        _incomingCall.value = null

        val isVideo = request.callType == CallType.VIDEO
        val initialEarn = if (isVideo) VaaniRepository.VIDEO_INITIAL_BUNDLE_COINS else request.ratePerMinute
        val bundleSeconds = if (isVideo) VaaniRepository.VIDEO_INITIAL_BUNDLE_SECONDS else 0L
        val extraRate = request.ratePerMinute.coerceAtLeast(10L)

        viewModelScope.launch {
            _isBusy.value = true
            val creditResult = repository.creditHostCallCoins(
                callerName = request.callerName,
                callType = request.callType,
                coinsToCredit = initialEarn,
                incrementCallCount = true
            )
            _isBusy.value = false

            creditResult.fold(
                onSuccess = {
                    val callerProfile = GirlProfile(
                        id = request.callerId,
                        name = request.callerName,
                        age = 27,
                        city = request.callerCity,
                        languages = "हिंदी • English",
                        bio = if (isVideo) {
                            "इनकमिंग वीडियो कॉल • शुरुआती 5 मिनट: +$initialEarn कॉइन, फिर +$extraRate/मि"
                        } else {
                            "इनकमिंग कॉल • +$extraRate कॉइन/मिनट कमाई"
                        },
                        online = true,
                        videoCoinsPerMin = extraRate,
                        audioCoinsPerMin = extraRate,
                        rating = "5.0",
                        avatarResId = request.callerAvatarResId
                    )
                    _activeCall.value = ActiveCallSession(
                        profile = callerProfile,
                        callType = request.callType,
                        ratePerMinute = extraRate,
                        connected = true,
                        elapsedSeconds = 0L,
                        coinsSpent = 0L,
                        coinsEarned = initialEarn,
                        incomingHostCall = true,
                        initialBundleSeconds = bundleSeconds,
                        initialBundleCoins = if (isVideo) initialEarn else 0L,
                        extraRatePerMinute = extraRate,
                        cameraEnabled = isVideo,
                        isFrontCamera = true,
                        latestPartnerSpeech = "नमस्ते! मैं ${request.callerName} बोल रहा हूँ, आपसे बात करके अच्छा लगा।",
                        micEnabled = true,
                        speakerEnabled = true
                    )
                    startIncomingHostCallLoop(
                        callerName = request.callerName,
                        callType = request.callType,
                        bundleSeconds = bundleSeconds,
                        extraRate = extraRate
                    )
                },
                onFailure = { error ->
                    _statusBanner.value = error.message ?: "कॉल कनेक्ट करने में त्रुटि हुई।"
                }
            )
        }
    }

    fun declineIncomingCall() {
        val request = _incomingCall.value ?: return
        _incomingCall.value = null
        viewModelScope.launch {
            val callerProfile = GirlProfile(
                id = request.callerId,
                name = request.callerName,
                age = 27,
                city = request.callerCity,
                languages = "हिंदी",
                bio = "",
                online = true,
                videoCoinsPerMin = request.ratePerMinute,
                audioCoinsPerMin = request.ratePerMinute,
                rating = "5.0",
                avatarResId = request.callerAvatarResId
            )
            repository.logCallRecord(
                profile = callerProfile,
                callType = request.callType,
                status = "MISSED",
                direction = CallDirection.INCOMING,
                durationSeconds = 0L,
                coinsSpent = 0L,
                coinsEarned = 0L,
                ratePerMinute = request.ratePerMinute
            )
            _statusBanner.value = "${request.callerName} की कॉल अस्वीकार की गई।"
        }
    }

    fun linkBankAccount(
        holderName: String,
        bankName: String,
        accountNumber: String,
        ifscCode: String,
        upiId: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.linkBankAccount(
                holderName = holderName,
                bankName = bankName,
                accountNumber = accountNumber,
                ifscCode = ifscCode,
                upiId = upiId
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _statusBanner.value = "बैंक खाता सफलतापूर्वक लिंक हो गया! अब आप पैसे निकाल सकते हैं।"
                },
                onFailure = { error ->
                    _statusBanner.value = error.message ?: "बैंक खाता लिंक करने में त्रुटि हुई।"
                }
            )
        }
    }

    fun requestWithdrawal(coinsToWithdraw: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.requestWithdrawal(coinsToWithdraw)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    val inr = (coinsToWithdraw * VaaniRepository.COINS_TO_PAISE_RATE) / 100L
                    _statusBanner.value = "₹$inr ($coinsToWithdraw कॉइन) आपके लिंक बैंक खाते में भेजे जा रहे हैं!"
                },
                onFailure = { error ->
                    _statusBanner.value = error.message ?: "निकासी विफल रही।"
                }
            )
        }
    }

    fun rechargeCoins(pack: RechargePack, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rechargeCoins(pack)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _statusBanner.value = "${pack.coins} कॉइन आपके वॉलेट में जुड़ गए!"
                    onSuccess()
                },
                onFailure = { error ->
                    _statusBanner.value = error.message ?: "रिचार्ज विफल रहा।"
                }
            )
        }
    }

    fun openInCallRecharge() {
        _activeCall.update { current -> current?.copy(inCallRechargeOpen = true) }
    }

    fun closeInCallRecharge() {
        _activeCall.update { current -> current?.copy(inCallRechargeOpen = false) }
    }

    fun rechargeDuringCall(pack: RechargePack) {
        viewModelScope.launch {
            _isBusy.value = true
            val rechargeResult = repository.rechargeCoins(pack)
            if (rechargeResult.isFailure) {
                _isBusy.value = false
                _statusBanner.value = rechargeResult.exceptionOrNull()?.message ?: "रिचार्ज विफल रहा।"
                return@launch
            }

            val currentSession = _activeCall.value
            if (currentSession != null && !currentSession.incomingHostCall && currentSession.lowBalanceAlert) {
                val extraRate = currentSession.extraRatePerMinute.coerceAtLeast(1L)
                val catchUpResult = repository.deductCallCoins(
                    profileName = currentSession.profile.name,
                    callType = currentSession.callType,
                    coinsToDeduct = extraRate
                )
                _isBusy.value = false
                if (catchUpResult.isSuccess) {
                    _activeCall.update {
                        it?.copy(
                            coinsSpent = it.coinsSpent + extraRate,
                            coinsEarned = it.coinsEarned + extraRate,
                            lowBalanceAlert = false,
                            unpaidExtraMinutes = 0,
                            inCallRechargeOpen = false
                        )
                    }
                } else {
                    _activeCall.update {
                        it?.copy(
                            lowBalanceAlert = false,
                            unpaidExtraMinutes = 0,
                            inCallRechargeOpen = false
                        )
                    }
                }
            } else {
                _isBusy.value = false
                _activeCall.update {
                    it?.copy(
                        lowBalanceAlert = false,
                        inCallRechargeOpen = false
                    )
                }
            }
            _statusBanner.value = "${pack.coins} कॉइन जुड़ गए — कॉल जारी है!"
        }
    }

    fun startCall(profile: GirlProfile, callType: CallType) {
        if (_activeCall.value != null) return

        // 1. Check Online / Offline status
        if (!profile.online) {
            _statusBanner.value = "${profile.name} अभी ऑफलाइन हैं — कॉल नहीं लग सकती।"
            return
        }

        val isVideo = callType == CallType.VIDEO
        val currentBalance = (accountState.value as? UiState.Success)?.data?.coinBalance ?: 0L
        val upfrontCoins = if (isVideo) {
            VaaniRepository.VIDEO_INITIAL_BUNDLE_COINS
        } else {
            profile.audioCoinsPerMin
        }
        val extraRate = if (isVideo) {
            VaaniRepository.VIDEO_EXTRA_COINS_PER_MIN
        } else {
            profile.audioCoinsPerMin
        }
        val bundleSeconds = if (isVideo) VaaniRepository.VIDEO_INITIAL_BUNDLE_SECONDS else 0L

        // 2. Strict "No Free Video/Audio Call" enforcement (Video starts at ₹120 = 100 coins = 5 min)
        if (currentBalance < upfrontCoins) {
            _insufficientCoinsPrompt.value = InsufficientCoinsPrompt(
                profileName = profile.name,
                callType = callType,
                requiredCoins = upfrontCoins,
                currentCoins = currentBalance
            )
            return
        }

        // 3. Deduct initial 100 coins (5-minute starter bundle for video) and connect
        viewModelScope.launch {
            _isBusy.value = true
            val deductResult = repository.deductCallCoins(profile.name, callType, upfrontCoins)
            _isBusy.value = false

            deductResult.fold(
                onSuccess = {
                    val session = ActiveCallSession(
                        profile = profile,
                        callType = callType,
                        ratePerMinute = extraRate,
                        connected = false,
                        elapsedSeconds = 0L,
                        coinsSpent = upfrontCoins,
                        coinsEarned = upfrontCoins,
                        incomingHostCall = false,
                        initialBundleSeconds = bundleSeconds,
                        initialBundleCoins = if (isVideo) upfrontCoins else 0L,
                        extraRatePerMinute = extraRate,
                        lowBalanceAlert = false,
                        unpaidExtraMinutes = 0,
                        inCallRechargeOpen = false,
                        cameraEnabled = isVideo,
                        isFrontCamera = true,
                        micEnabled = true,
                        speakerEnabled = true
                    )
                    _activeCall.value = session
                    startOutgoingCallLoop(
                        profile = profile,
                        callType = callType,
                        bundleSeconds = bundleSeconds,
                        extraRate = extraRate
                    )
                },
                onFailure = {
                    _insufficientCoinsPrompt.value = InsufficientCoinsPrompt(
                        profileName = profile.name,
                        callType = callType,
                        requiredCoins = upfrontCoins,
                        currentCoins = currentBalance
                    )
                }
            )
        }
    }

    private fun startOutgoingCallLoop(
        profile: GirlProfile,
        callType: CallType,
        bundleSeconds: Long,
        extraRate: Long
    ) {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            delay(1400L)
            val greeting = if (callType == CallType.VIDEO) {
                "नमस्ते! मैं ${profile.name} बोल रही हूँ। आपका वीडियो साफ दिख रहा है, बताइए कैसे हैं आप?"
            } else {
                "नमस्ते! मैं ${profile.name} बोल रही हूँ। मेरी आवाज़ साफ आ रही है ना?"
            }
            _activeCall.update { current ->
                current?.copy(
                    connected = true,
                    latestPartnerSpeech = greeting
                )
            }

            while (true) {
                delay(1000L)
                val current = _activeCall.value ?: break
                val nextElapsed = current.elapsedSeconds + 1L

                // Never auto-disconnect at 5 minutes or on low balance:
                // Call continues until user explicitly taps Disconnect.
                val shouldBillExtraMinute = if (bundleSeconds > 0L) {
                    nextElapsed > bundleSeconds && (nextElapsed - bundleSeconds - 1L) % 60L == 0L
                } else {
                    nextElapsed > 0L && nextElapsed % 60L == 0L
                }

                if (shouldBillExtraMinute) {
                    if (!current.lowBalanceAlert) {
                        val nextMinuteResult = repository.deductCallCoins(profile.name, callType, extraRate)
                        if (nextMinuteResult.isFailure) {
                            // Coins ran out: keep call active & prompt in-call recharge
                            _activeCall.update {
                                it?.copy(
                                    elapsedSeconds = nextElapsed,
                                    lowBalanceAlert = true,
                                    unpaidExtraMinutes = it.unpaidExtraMinutes + 1,
                                    inCallRechargeOpen = true
                                )
                            }
                        } else {
                            _activeCall.update {
                                it?.copy(
                                    elapsedSeconds = nextElapsed,
                                    coinsSpent = it.coinsSpent + extraRate,
                                    coinsEarned = it.coinsEarned + extraRate,
                                    lowBalanceAlert = false
                                )
                            }
                        }
                    } else {
                        _activeCall.update {
                            it?.copy(
                                elapsedSeconds = nextElapsed,
                                unpaidExtraMinutes = it.unpaidExtraMinutes + 1
                            )
                        }
                    }
                } else {
                    _activeCall.update { it?.copy(elapsedSeconds = nextElapsed) }
                }
            }
        }
    }

    private fun startIncomingHostCallLoop(
        callerName: String,
        callType: CallType,
        bundleSeconds: Long,
        extraRate: Long
    ) {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeCall.value ?: break
                val nextElapsed = current.elapsedSeconds + 1L

                // After initial 5-minute bundle (or every 60s for audio), host earnings update automatically
                val shouldCreditExtraMinute = if (bundleSeconds > 0L) {
                    nextElapsed > bundleSeconds && (nextElapsed - bundleSeconds - 1L) % 60L == 0L
                } else {
                    nextElapsed > 0L && nextElapsed % 60L == 0L
                }

                if (shouldCreditExtraMinute) {
                    val creditResult = repository.creditHostCallCoins(
                        callerName = callerName,
                        callType = callType,
                        coinsToCredit = extraRate,
                        incrementCallCount = false
                    )
                    if (creditResult.isSuccess) {
                        _activeCall.update {
                            it?.copy(
                                elapsedSeconds = nextElapsed,
                                coinsEarned = it.coinsEarned + extraRate
                            )
                        }
                    } else {
                        _activeCall.update { it?.copy(elapsedSeconds = nextElapsed) }
                    }
                } else {
                    _activeCall.update { it?.copy(elapsedSeconds = nextElapsed) }
                }
            }
        }
    }

    fun toggleCamera() {
        _activeCall.update { current ->
            if (current == null || current.callType == CallType.AUDIO) current
            else current.copy(cameraEnabled = !current.cameraEnabled)
        }
    }

    fun toggleCameraLens() {
        _activeCall.update { current ->
            if (current == null || current.callType == CallType.AUDIO) current
            else current.copy(
                cameraEnabled = true,
                isFrontCamera = !current.isFrontCamera
            )
        }
    }

    fun toggleSwapVideoView() {
        _activeCall.update { current ->
            if (current == null || current.callType == CallType.AUDIO) current
            else current.copy(swapCameraView = !current.swapCameraView)
        }
    }

    fun openInCallChat() {
        _activeCall.update { current -> current?.copy(isChatOpen = true) }
    }

    fun closeInCallChat() {
        _activeCall.update { current -> current?.copy(isChatOpen = false) }
    }

    fun openProfileChat(profile: GirlProfile) {
        _chatTargetProfile.value = profile
    }

    fun closeProfileChat() {
        _chatTargetProfile.value = null
    }

    fun sendChatMessage(
        profile: GirlProfile,
        rawText: String,
        inCall: Boolean = false
    ) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return

        val inPaidCall = inCall && (_activeCall.value?.let {
            it.incomingHostCall || it.coinsSpent >= VaaniRepository.VIDEO_INITIAL_BUNDLE_COINS
        } == true)

        viewModelScope.launch {
            val sendResult = repository.sendUserChatMessage(
                profileId = profile.id,
                text = clean,
                inPaidCall = inPaidCall
            )
            if (sendResult.isFailure) {
                _statusBanner.value = sendResult.exceptionOrNull()?.message ?: "संदेश नहीं भेजा जा सका।"
                return@launch
            }

            if (sendResult.getOrNull() == true) {
                _statusBanner.value = "आपका 1 फ्री मैसेज भेज दिया गया! आगे मैसेज के लिए ₹120 (100 कॉइन) चाहिए।"
            }

            delay(850L)
            val reply = buildPartnerReply(profile, clean)
            repository.savePartnerChatMessage(
                profileId = profile.id,
                text = reply
            )
            if (inCall && _activeCall.value?.profile?.id == profile.id) {
                _activeCall.update { current ->
                    current?.copy(latestPartnerSpeech = reply)
                }
            }
        }
    }

    private fun buildPartnerReply(profile: GirlProfile, userMessage: String): String {
        val lower = userMessage.lowercase()
        return when {
            lower.contains("कैमरा") || lower.contains("camera") || lower.contains("बैक") || lower.contains("आगे") ->
                "हाँ जी, आपका कैमरा बिल्कुल साफ दिख रहा है! आप आगे और पीछे दोनों कैमरे से दिखा सकते हैं।"
            lower.contains("आवाज़") || lower.contains("voice") || lower.contains("sound") || lower.contains("स्वर") || lower.contains("awaj") ->
                "जी हाँ, आपकी आवाज़ एकदम साफ सुनाई दे रही है। क्या मेरी आवाज़ भी आपको साफ आ रही है?"
            lower.contains("नमस्ते") || lower.contains("hello") || lower.contains("hi") || lower.contains("हलो") ->
                "नमस्ते! ${profile.city} से मैं ${profile.name} बोल रही हूँ। आपसे जुड़कर बहुत अच्छा लगा!"
            lower.contains("कैसे") || lower.contains("kaise") || lower.contains("haal") ->
                "मैं बिल्कुल ठीक हूँ! आप सुनाइए, आज आपका दिन कैसा जा रहा है?"
            lower.contains("कहाँ") || lower.contains("kaha") || lower.contains("city") ->
                "मैं अभी ${profile.city} में हूँ और आपके साथ बात करके बहुत अच्छा लग रहा है।"
            else -> {
                val options = listOf(
                    "जी बिल्कुल! आपकी बात सुनकर अच्छा लगा, बताइए और क्या हाल है?",
                    "बहुत बढ़िया! हम ऐसे ही आराम से वीडियो और मैसेज पर बात कर सकते हैं।",
                    "हाँ जी, मैं यहीं हूँ और आपकी बात ध्यान से सुन रही हूँ।"
                )
                val pick = options[replyCursor % options.size]
                replyCursor += 1
                pick
            }
        }
    }

    fun toggleMic() {
        _activeCall.update { current ->
            current?.copy(micEnabled = !current.micEnabled)
        }
    }

    fun toggleSpeaker() {
        _activeCall.update { current ->
            current?.copy(speakerEnabled = !current.speakerEnabled)
        }
    }

    fun endCall() {
        viewModelScope.launch {
            finishCallAndLog(status = "COMPLETED")
        }
    }

    private suspend fun finishCallAndLog(status: String) {
        callTimerJob?.cancel()
        callTimerJob = null
        val session = _activeCall.value ?: return
        _activeCall.value = null

        val direction = if (session.incomingHostCall) CallDirection.INCOMING else CallDirection.OUTGOING
        val result = repository.logCallRecord(
            profile = session.profile,
            callType = session.callType,
            status = status,
            direction = direction,
            durationSeconds = session.elapsedSeconds,
            coinsSpent = session.coinsSpent,
            coinsEarned = session.coinsEarned,
            ratePerMinute = session.extraRatePerMinute
        )
        if (result.isFailure) {
            _statusBanner.value = "कॉल समाप्त हुई, लेकिन हिस्ट्री सेव करने में समस्या आई।"
        } else if (session.incomingHostCall) {
            _statusBanner.value = "${session.profile.name} की कॉल समाप्त • +${session.coinsEarned} कॉइन कमाई!"
        } else {
            _statusBanner.value = "${session.profile.name} के साथ कॉल समाप्त • ${session.coinsSpent} कॉइन खर्च (होस्ट कमाई: +${session.coinsEarned})"
        }
    }

    fun deleteCallRecord(callId: String) {
        viewModelScope.launch {
            val result = repository.deleteCallRecord(callId)
            if (result.isFailure) {
                _statusBanner.value = "कॉल रिकॉर्ड हटाने में त्रुटि हुई।"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
