package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "users")
data class User(
    @PrimaryKey val userId: String,
    val mobileNumber: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isLoggedIn: Boolean = false,
    val notifyOnNewAlert: Boolean = true,
    val notifyOnNewMessage: Boolean = true,
    val notifyOnResolve: Boolean = true
) : Serializable

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey val vehicleId: String,
    val ownerId: String,
    val registrationNumber: String, // e.g. MH12AB1234
    val vehicleType: String,        // Car, Bike, SUV, Electric, Heavy
    val brandModel: String,         // e.g. Honda City
    val color: String,              // e.g. White
    val createdAt: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "parking_requests")
data class ParkingRequest(
    @PrimaryKey val requestId: String,
    val vehicleNumber: String,
    val requesterId: String,
    val vehicleOwnerId: String?, // Null if vehicle is not yet registered in system
    val issueCategory: String,  // Blocking Exit, Wrong Parking, Emergency, Lights Left On, Other
    val description: String,
    val status: String,          // Open, Resolved, Expired
    val createdAt: Long = System.currentTimeMillis()
) : Serializable

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey val messageId: String,
    val requestId: String,       // Matches ParkingRequest.requestId
    val senderId: String,        // Sender of this message
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
) : Serializable

@Entity(tableName = "app_notifications")
data class AppNotification(
    @PrimaryKey val notificationId: String,
    val userId: String,          // Recipient user
    val title: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
) : Serializable
