package com.example.data.repository

import com.example.data.dao.AppDao
import com.example.data.entity.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.util.UUID

class AppRepository(private val appDao: AppDao) {

    val activeUser: Flow<User?> = appDao.observeActiveUser()

    // Setup initial system bots/mock registered vehicles for instant usability
    suspend fun setupMockDataIfEmpty() {
        // Check if any vehicles exist
        val existing = appDao.observeAllVehicles().firstOrNull()
        if (existing.isNullOrEmpty()) {
            // Register some demo bots
            val bot1 = User("bot_city", "9876543210", "Aravind (Bot)", System.currentTimeMillis(), false)
            val bot2 = User("bot_fortuner", "9999888877", "Rajesh (Bot)", System.currentTimeMillis(), false)
            val bot3 = User("bot_i20", "8888777766", "Neha (Bot)", System.currentTimeMillis(), false)

            appDao.insertUser(bot1)
            appDao.insertUser(bot2)
            appDao.insertUser(bot3)

            appDao.insertVehicle(Vehicle("v_1", "bot_city", "KA05MT2244", "Car", "Honda City (Sedan)", "White"))
            appDao.insertVehicle(Vehicle("v_2", "bot_fortuner", "MH12AB1234", "SUV", "Toyota Fortuner", "Black"))
            appDao.insertVehicle(Vehicle("v_3", "bot_i20", "DL03CC5566", "Car", "Hyundai i20", "Red"))
        }
    }

    // --- Users ---
    suspend fun saveUser(user: User) {
        appDao.insertUser(user)
    }

    suspend fun getActiveUser(): User? = appDao.getActiveUser()

    suspend fun logout() {
        appDao.logoutAllUsers()
    }

    suspend fun getUserById(userId: String): User? = appDao.getUserById(userId)

    fun observeUserById(userId: String): Flow<User?> = appDao.observeUserById(userId)


    // --- Vehicles ---
    fun observeMyVehicles(ownerId: String): Flow<List<Vehicle>> {
        return appDao.observeVehiclesByOwner(ownerId)
    }

    suspend fun registerVehicle(vehicle: Vehicle) {
        appDao.insertVehicle(vehicle)
    }

    suspend fun deleteVehicle(vehicleId: String) {
        appDao.deleteVehicleById(vehicleId)
    }

    suspend fun findVehicleByNumber(regNumber: String): Vehicle? {
        return appDao.getVehicleByNumber(regNumber.replace(" ", "").trim().uppercase())
    }


    // --- Requests ---
    fun observeSentRequests(requesterId: String): Flow<List<ParkingRequest>> {
        return appDao.observeRequestsByRequester(requesterId)
    }

    fun observeReceivedRequests(ownerId: String): Flow<List<ParkingRequest>> {
        return appDao.observeRequestsByOwner(ownerId)
    }

    fun observeRequestById(requestId: String): Flow<ParkingRequest?> {
        return appDao.observeRequestById(requestId)
    }

    suspend fun getRequestById(requestId: String): ParkingRequest? {
        return appDao.getRequestById(requestId)
    }

    suspend fun createRequest(request: ParkingRequest) {
        appDao.insertRequest(request)

        // Generate an app notification for the owner if the owner exists in-app
        if (!request.vehicleOwnerId.isNullOrEmpty()) {
            val notification = AppNotification(
                notificationId = UUID.randomUUID().toString(),
                userId = request.vehicleOwnerId,
                title = "New Parking Alert!",
                body = "Someone sent an alert for your vehicle ${request.vehicleNumber}: ${request.issueCategory}.",
                timestamp = System.currentTimeMillis()
            )
            appDao.insertNotification(notification)

            // Trigger simulated responder if the owner is one of our system bots
            if (request.vehicleOwnerId.startsWith("bot_")) {
                simulateBotResponse(request)
            }
        }
    }

    suspend fun markRequestResolved(requestId: String) {
        val request = appDao.getRequestById(requestId)
        if (request != null) {
            val updated = request.copy(status = "Resolved")
            appDao.insertRequest(updated)

            // Notify parties
            val activeUser = getActiveUser()
            val recipientId = if (activeUser?.userId == request.requesterId) request.vehicleOwnerId else request.requesterId
            if (recipientId != null) {
                appDao.insertNotification(
                    AppNotification(
                        notificationId = UUID.randomUUID().toString(),
                        userId = recipientId,
                        title = "Issue Marked Resolved",
                        body = "The parking issue for vehicle ${request.vehicleNumber} has been resolved. Thank you!",
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }


    // --- Chat Messages ---
    fun observeMessages(requestId: String): Flow<List<ChatMessage>> {
        return appDao.observeMessagesForRequest(requestId)
    }

    suspend fun sendMessage(message: ChatMessage) {
        appDao.insertChatMessage(message)

        // Read receipt/Notify recipient
        val request = appDao.getRequestById(message.requestId) ?: return
        val activeUser = getActiveUser() ?: return
        val recipientId = if (activeUser.userId == request.requesterId) request.vehicleOwnerId else request.requesterId

        if (!recipientId.isNullOrEmpty()) {
            // Create notification for recipient
            appDao.insertNotification(
                AppNotification(
                    notificationId = UUID.randomUUID().toString(),
                    userId = recipientId,
                    title = "New message from ${if (activeUser.userId == request.requesterId) "Request Sender" else "Vehicle Owner"}",
                    body = message.messageText,
                    timestamp = System.currentTimeMillis()
                )
            )

            // If messaging a BOT, trigger a simulated reply!
            if (recipientId.startsWith("bot_")) {
                simulateBotChatReply(message, recipientId)
            }
        }
    }

    suspend fun markMessagesAsRead(requestId: String, viewerId: String) {
        appDao.markMessagesAsRead(requestId, viewerId)
    }


    // --- Notifications ---
    fun observeNotifications(userId: String): Flow<List<AppNotification>> {
        return appDao.observeNotificationsForUser(userId)
    }

    suspend fun markNotificationsRead(userId: String) {
        appDao.markNotificationsAsRead(userId)
    }


    // --- SIMULATION ENGINES ---
    private fun simulateBotResponse(request: ParkingRequest) {
        // Start a coroutine to reply automatically after 3 seconds
        GlobalScope.launch {
            delay(3000)

            // Auto-create initial message in the chat room representing the alert
            val messageId = UUID.randomUUID().toString()
            val botInitialMessage = ChatMessage(
                messageId = messageId,
                requestId = request.requestId,
                senderId = request.requesterId,
                messageText = "[Alert System]: ${request.issueCategory} - ${request.description.ifEmpty { "Requires immediate attention." }}",
                timestamp = System.currentTimeMillis() - 1000
            )
            appDao.insertChatMessage(botInitialMessage)

            // Bot reply
            val botReplyId = UUID.randomUUID().toString()
            val replyText = when (request.issueCategory) {
                "Vehicle Blocking Exit" -> "Oh, I am extremely sorry! I parked there temporarily. I'm rushing down right now to move my car!"
                "Wrong Parking" -> "My apologies. I will relocate the vehicle to a proper spot immediately."
                "Lights Left On" -> "Wow! Thank you so much for notifying me, I must have forgotten to switch them off. I am coming to check."
                "Emergency" -> "Understood, I am on my way to attend to this immediately!"
                else -> "Thanks for letting me know. I'll take care of it right away!"
            }

            val botReply = ChatMessage(
                botReplyId,
                request.requestId,
                request.vehicleOwnerId ?: "bot_generic",
                replyText,
                System.currentTimeMillis()
            )
            appDao.insertChatMessage(botReply)

            // Trigger notification
            appDao.insertNotification(
                AppNotification(
                    UUID.randomUUID().toString(),
                    request.requesterId,
                    "Message from Vehicle Owner",
                    replyText,
                    System.currentTimeMillis()
                )
            )
        }
    }

    private fun simulateBotChatReply(userMsg: ChatMessage, botId: String) {
        GlobalScope.launch {
            delay(2000) // Delay to feel like human typing

            val replyText = when {
                userMsg.messageText.contains("resolved", ignoreCase = true) || userMsg.messageText.contains("thank", ignoreCase = true) -> {
                    "You're welcome! Thank you for the quick and polite response. Safe driving!"
                }
                userMsg.messageText.contains("where", ignoreCase = true) -> {
                    "I am near the building reception. Moving it within a minute."
                }
                userMsg.messageText.contains("hurry", ignoreCase = true) || userMsg.messageText.contains("blocking", ignoreCase = true) -> {
                    "Really sorry for the delay! Literally walking to the vehicle now."
                }
                else -> {
                    "Got it, thanks. I appreciate the anonymous heads up through ParkConnect!"
                }
            }

            val botReply = ChatMessage(
                UUID.randomUUID().toString(),
                userMsg.requestId,
                botId,
                replyText,
                System.currentTimeMillis()
            )
            appDao.insertChatMessage(botReply)

            // Trigger notification
            appDao.insertNotification(
                AppNotification(
                    UUID.randomUUID().toString(),
                    userMsg.senderId,
                    "Message from Vehicle Owner",
                    replyText,
                    System.currentTimeMillis()
                )
            )
        }
    }
}
