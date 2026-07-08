package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.ParkConnectRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiState<out T> {
    object Idle : UiState<Nothing>
    object Loading : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class ParkConnectViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ParkConnectRepository(application)

    // --- Theme Preference ---
    private val sharedPrefs = application.getSharedPreferences("parkconnect_prefs", android.content.Context.MODE_PRIVATE)
    val themePreference = MutableStateFlow(sharedPrefs.getString("theme_pref", "system") ?: "system")

    fun setThemePreference(theme: String) {
        themePreference.value = theme
        sharedPrefs.edit().putString("theme_pref", theme).apply()
    }

    // --- Active Session & Session User ---
    val currentSession: StateFlow<SessionEntity?> = repository.currentSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentUser: StateFlow<UserEntity?> = repository.getActiveUserFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Auth Screen States ---
    val loginCountryCode = MutableStateFlow("+91")
    val loginMobile = MutableStateFlow("")
    val loginOtp = MutableStateFlow("")
    val regName = MutableStateFlow("")
    val regEmail = MutableStateFlow("")
    val isSignUpMode = MutableStateFlow(false)
    val authState = MutableStateFlow<UiState<String>>(UiState.Idle) // Success holds the sent OTP

    // --- My Vehicles Flow ---
    val myVehicles: StateFlow<List<VehicleEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getMyVehicles(user.userId) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- All Registered Vehicles (for scan simulator target list) ---
    val allVehicles: StateFlow<List<VehicleEntity>> = repository.getAllVehicles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Vehicle Search Screen ---
    val searchQuery = MutableStateFlow("")
    val searchState = MutableStateFlow<UiState<VehicleEntity?>>(UiState.Idle)

    // --- Create Alert Request ---
    val selectedIssueCategory = MutableStateFlow("Vehicle Blocking Exit")
    val initialMessageText = MutableStateFlow("Hi, you have parked your vehicle such that it blocks my exit. Please assist as soon as possible.")
    val createRequestState = MutableStateFlow<UiState<RequestEntity>>(UiState.Idle)

    // --- Active Conversations & Alerts ---
    val activeRequests: StateFlow<List<RequestEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getMyActiveRequests(user.userId) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Notifications ---
    val notifications: StateFlow<List<NotificationEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getNotifications(user.userId) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getUnreadNotificationCount(user.userId) else flowOf(0)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // --- Chat Room Screen ---
    val activeChatId = MutableStateFlow<String?>(null)
    val chatMessageText = MutableStateFlow("")
    
    val activeChatMessages: StateFlow<List<ChatMessageEntity>> = activeChatId
        .flatMapLatest { id ->
            if (id != null) repository.getChatMessages(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeChatRequest = MutableStateFlow<RequestEntity?>(null)
    val activeChatRequest: StateFlow<RequestEntity?> = _activeChatRequest.asStateFlow()

    private val _activeCounterpartUser = MutableStateFlow<UserEntity?>(null)
    val activeCounterpartUser: StateFlow<UserEntity?> = _activeCounterpartUser.asStateFlow()

    // --- QR Code ---
    private val _qrBitmaps = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val qrBitmaps = _qrBitmaps.asStateFlow()

    // --- Setup and Init ---
    init {
        // Run daily/init auto cleanup task
        viewModelScope.launch {
            repository.runAutoExpirationCheck()
        }
    }

    // --- Auth Actions ---
    fun setMobile(mobile: String) {
        loginMobile.value = mobile
    }

    fun setOtp(otp: String) {
        loginOtp.value = otp
    }

    fun sendVerificationCode() {
        if (isSignUpMode.value) {
            if (regName.value.isBlank()) {
                authState.value = UiState.Error("Please enter your Full Name")
                return
            }
            if (regEmail.value.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(regEmail.value).matches()) {
                authState.value = UiState.Error("Please enter a valid email address")
                return
            }
        }
        val length = loginMobile.value.length
        if (loginMobile.value.isBlank() || length !in 7..10) {
            authState.value = UiState.Error("Please enter a valid mobile number (7 to 10 digits)")
            return
        }
        viewModelScope.launch {
            authState.value = UiState.Loading
            try {
                val fullMobile = "${loginCountryCode.value} ${loginMobile.value}"
                val otp = repository.sendOtp(fullMobile)
                authState.value = UiState.Success(otp)
            } catch (e: Exception) {
                authState.value = UiState.Error(e.localizedMessage ?: "Failed to send code")
            }
        }
    }

    fun verifyCode() {
        val state = authState.value
        val expectedOtp = if (state is UiState.Success) state.data else "123456"
        
        viewModelScope.launch {
            authState.value = UiState.Loading
            try {
                val fullMobile = "${loginCountryCode.value} ${loginMobile.value}"
                val success = repository.verifyOtp(
                    mobileNumber = fullMobile,
                    enteredOtp = loginOtp.value,
                    expectedOtp = expectedOtp,
                    fullName = if (isSignUpMode.value) regName.value else "",
                    email = if (isSignUpMode.value) regEmail.value else ""
                )
                if (success) {
                    authState.value = UiState.Idle
                    // Clear inputs
                    loginMobile.value = ""
                    loginOtp.value = ""
                    regName.value = ""
                    regEmail.value = ""
                    isSignUpMode.value = false
                } else {
                    authState.value = UiState.Error("Invalid verification code. Try again.")
                }
            } catch (e: Exception) {
                authState.value = UiState.Error(e.localizedMessage ?: "Failed to verify code")
            }
        }
    }

    fun resetAuthState() {
        authState.value = UiState.Idle
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }

    // --- Vehicle Actions ---
    fun registerVehicle(regNo: String, type: String, model: String, color: String, onComplete: (Boolean, String) -> Unit) {
        if (regNo.isBlank()) {
            onComplete(false, "Registration number is required")
            return
        }
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val success = repository.registerVehicle(user.userId, regNo, type, model, color)
            if (success) {
                onComplete(true, "Vehicle registered successfully")
            } else {
                onComplete(false, "This vehicle is already registered by another owner.")
            }
        }
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            repository.deleteVehicle(vehicle)
        }
    }

    // --- Vehicle Search Action ---
    fun searchVehicle(regNo: String) {
        if (regNo.isBlank()) {
            searchState.value = UiState.Error("Please enter a vehicle registration number")
            return
        }
        viewModelScope.launch {
            searchState.value = UiState.Loading
            try {
                val vehicle = repository.searchVehicleByNumber(regNo)
                searchState.value = UiState.Success(vehicle)
            } catch (e: Exception) {
                searchState.value = UiState.Error(e.localizedMessage ?: "Search failed")
            }
        }
    }

    fun resetSearch() {
        searchState.value = UiState.Idle
        searchQuery.value = ""
    }

    // --- Create request ---
    fun selectCategory(category: String) {
        selectedIssueCategory.value = category
        // Update default message based on category
        initialMessageText.value = when (category) {
            "Vehicle Blocking Exit" -> "Hi, you have parked your vehicle such that it blocks my exit. Please assist as soon as possible."
            "Wrong Parking" -> "Hello, your vehicle appears to be parked in an incorrect or unauthorized spot. Please review."
            "Emergency" -> "Urgent: There is an emergency regarding your vehicle. Please contact me immediately."
            "Lights Left On" -> "Hi, the lights of your vehicle are left turned on. You might want to switch them off to prevent battery drain."
            else -> "Hello, I noticed an issue with your vehicle. Please check."
        }
    }

    fun submitAlertRequest(onComplete: (String) -> Unit) {
        val user = currentUser.value ?: return
        val search = searchState.value
        val targetReg = if (search is UiState.Success) {
            search.data?.registrationNumber ?: searchQuery.value
        } else {
            searchQuery.value
        }

        viewModelScope.launch {
            createRequestState.value = UiState.Loading
            try {
                val request = repository.createParkingRequest(
                    requesterId = user.userId,
                    vehicleNumber = targetReg,
                    issueCategory = selectedIssueCategory.value,
                    initialMessage = initialMessageText.value
                )
                if (request != null) {
                    createRequestState.value = UiState.Success(request)
                    onComplete(request.requestId)
                } else {
                    createRequestState.value = UiState.Error("Failed to file parking request")
                }
            } catch (e: Exception) {
                createRequestState.value = UiState.Error(e.localizedMessage ?: "Failed to file request")
            }
        }
    }

    fun resetCreateRequestState() {
        createRequestState.value = UiState.Idle
    }

    // --- Chat Room Actions ---
    fun openChatRoom(requestId: String) {
        activeChatId.value = requestId
        chatMessageText.value = ""
        viewModelScope.launch {
            val req = repository.db.dao().getRequestById(requestId)
            _activeChatRequest.value = req
            
            val activeUser = currentUser.value
            if (req != null && activeUser != null) {
                // Determine counterpart user details
                val otherId = if (activeUser.userId == req.requesterId) req.vehicleOwnerId else req.requesterId
                if (otherId != null) {
                    _activeCounterpartUser.value = repository.getUser(otherId)
                } else {
                    _activeCounterpartUser.value = null
                }
                
                // Clear unread receipts for messages in this chat from the other side
                repository.db.dao().markChatMessagesAsRead(requestId, activeUser.userId)
            }
        }
    }

    fun sendChatMessage() {
        val text = chatMessageText.value
        if (text.isBlank()) return
        
        val req = activeChatRequest.value ?: return
        val activeUser = currentUser.value ?: return
        val senderType = if (activeUser.userId == req.requesterId) "REQUESTER" else "OWNER"

        viewModelScope.launch {
            repository.sendMessage(
                chatId = req.requestId,
                senderId = activeUser.userId,
                senderType = senderType,
                text = text
            )
            chatMessageText.value = ""
        }
    }

    fun sendSimulatedMessage(chatId: String, senderId: String, senderType: String, text: String) {
        viewModelScope.launch {
            repository.sendMessage(
                chatId = chatId,
                senderId = senderId,
                senderType = senderType,
                text = text
            )
        }
    }

    fun resolveAlertRequest(rating: Float? = null) {
        val req = activeChatRequest.value ?: return
        viewModelScope.launch {
            repository.markRequestResolved(req.requestId, rating)
            // Refresh
            _activeChatRequest.value = repository.db.dao().getRequestById(req.requestId)
        }
    }

    fun reportAbuse(description: String) {
        val req = activeChatRequest.value ?: return
        viewModelScope.launch {
            repository.submitAbuseReport(req.requestId, description)
            _activeChatRequest.value = repository.db.dao().getRequestById(req.requestId)
        }
    }

    // --- Session / Simulator switching ---
    fun switchAccountForDemo(mobileNumber: String) {
        viewModelScope.launch {
            // Check if user exists or register first
            var targetUser = repository.db.dao().getUserByMobile(mobileNumber)
            if (targetUser == null) {
                val newId = "user_" + UUID.randomUUID().toString().take(8)
                targetUser = UserEntity(
                    userId = newId,
                    mobileNumber = mobileNumber,
                    createdAt = System.currentTimeMillis()
                )
                repository.db.dao().insertUser(targetUser)
            }
            
            val currentSession = repository.db.dao().getSession()
            val primaryId = currentSession?.primaryUserId
            
            // Switch session
            repository.db.dao().insertSession(
                SessionEntity(
                    activeUserId = targetUser.userId,
                    primaryUserId = primaryId,
                    mockOtpSent = null
                )
            )
            
            // Reset state
            resetAuthState()
            resetSearch()
        }
    }

    fun toggleDemoMode() {
        viewModelScope.launch {
            val session = repository.db.dao().getSession()
            val primaryId = session?.primaryUserId
            
            if (primaryId != null) {
                // If we are currently logged in as the primary user, switch to the simulated driver (sender)
                if (session.activeUserId == primaryId) {
                    val simMobile = "+91 9999999999"
                    var simUser = repository.db.dao().getUserByMobile(simMobile)
                    if (simUser == null) {
                        simUser = UserEntity(
                            userId = "simulated_driver",
                            mobileNumber = simMobile,
                            fullName = "Simulated Driver",
                            email = "sim@parkconnect.com",
                            createdAt = System.currentTimeMillis()
                        )
                        repository.db.dao().insertUser(simUser)
                    }
                    repository.db.dao().insertSession(
                        SessionEntity(
                            activeUserId = simUser.userId,
                            primaryUserId = primaryId,
                            mockOtpSent = null
                        )
                    )
                } else {
                    // Switch back to the primary user
                    repository.db.dao().insertSession(
                        SessionEntity(
                            activeUserId = primaryId,
                            primaryUserId = primaryId,
                            mockOtpSent = null
                        )
                    )
                }
            } else {
                // Fallback if no primary user is logged in yet: switch between the two default demo numbers
                val currentActive = session?.activeUserId
                val ownerNum = "+91 9999999999"
                val senderNum = "+91 8888888888"
                
                val currentActiveUser = currentActive?.let { repository.db.dao().getUserById(it) }
                val targetMobile = if (currentActiveUser?.mobileNumber == ownerNum) senderNum else ownerNum
                
                var targetUser = repository.db.dao().getUserByMobile(targetMobile)
                if (targetUser == null) {
                    targetUser = UserEntity(
                        userId = if (targetMobile == ownerNum) "owner_demo" else "sender_demo",
                        mobileNumber = targetMobile,
                        fullName = if (targetMobile == ownerNum) "Demo Owner" else "Demo Sender",
                        email = if (targetMobile == ownerNum) "owner@demo.com" else "sender@demo.com",
                        createdAt = System.currentTimeMillis()
                    )
                    repository.db.dao().insertUser(targetUser)
                }
                repository.db.dao().insertSession(
                    SessionEntity(
                        activeUserId = targetUser.userId,
                        primaryUserId = null,
                        mockOtpSent = null
                    )
                )
            }
            resetAuthState()
            resetSearch()
        }
    }

    // --- QR Code Bitmap Cache ---
    fun getQrCodeForVehicle(regNo: String): Bitmap {
        val current = _qrBitmaps.value
        if (current.containsKey(regNo)) {
            return current[regNo]!!
        }
        val bitmap = repository.generateQrCodeBitmap(regNo)
        _qrBitmaps.value = current + (regNo to bitmap)
        return bitmap
    }

    fun markNotificationsRead() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.markAllNotificationsAsRead(user.userId)
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.db.dao().deleteNotificationById(id)
        }
    }
}
