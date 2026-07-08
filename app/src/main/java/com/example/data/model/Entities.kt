package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val userId: String,
    val mobileNumber: String,
    val fullName: String = "",
    val email: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isPushEnabled: Boolean = true,
    val isSoundEnabled: Boolean = true,
    val rating: Float = 5.0f,
    val ratingCount: Int = 1,
    val blockedUsers: String = "" // Comma-separated user IDs
)

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val vehicleId: String,
    val ownerId: String, // User ID of the owner
    val registrationNumber: String, // e.g., MH12AB1234
    val vehicleType: String, // "Car", "Bike", "SUV", "Truck"
    val modelName: String, // e.g., Honda Civic
    val color: String, // e.g., Silver
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "requests")
data class RequestEntity(
    @PrimaryKey val requestId: String,
    val vehicleNumber: String,
    val requesterId: String,
    val vehicleOwnerId: String?, // Can be null if owner is not registered yet
    val issueCategory: String, // "Vehicle Blocking Exit", "Wrong Parking", "Emergency", "Lights Left On", "Other"
    val status: String, // "OPEN", "RESOLVED", "EXPIRED"
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
    val ratingGiven: Float? = null // Rating given by requester to owner or vice versa
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val messageId: String,
    val chatId: String, // Maps to Request ID
    val senderId: String,
    val senderType: String, // "REQUESTER" or "OWNER"
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val notificationId: String,
    val userId: String,
    val title: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val requestId: String? = null
)

@Entity(tableName = "session")
data class SessionEntity(
    @PrimaryKey val sessionId: String = "current_session",
    val activeUserId: String?,
    val primaryUserId: String? = null,
    val mockOtpSent: String? = null
)
