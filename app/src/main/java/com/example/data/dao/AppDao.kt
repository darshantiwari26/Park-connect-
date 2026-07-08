package com.example.data.dao

import androidx.room.*
import com.example.data.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // --- USER QUERIES ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    suspend fun getUserById(userId: String): User?

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun observeUserById(userId: String): Flow<User?>

    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    fun observeActiveUser(): Flow<User?>

    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    suspend fun getActiveUser(): User?

    @Query("UPDATE users SET isLoggedIn = 0")
    suspend fun logoutAllUsers()


    // --- VEHICLE QUERIES ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: Vehicle)

    @Query("DELETE FROM vehicles WHERE vehicleId = :vehicleId")
    suspend fun deleteVehicleById(vehicleId: String)

    @Query("SELECT * FROM vehicles WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    fun observeVehiclesByOwner(ownerId: String): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles WHERE UPPER(registrationNumber) = UPPER(:regNumber) LIMIT 1")
    suspend fun getVehicleByNumber(regNumber: String): Vehicle?

    @Query("SELECT * FROM vehicles ORDER BY createdAt DESC")
    fun observeAllVehicles(): Flow<List<Vehicle>>


    // --- PARKING REQUESTS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: ParkingRequest)

    @Query("SELECT * FROM parking_requests WHERE requestId = :requestId LIMIT 1")
    suspend fun getRequestById(requestId: String): ParkingRequest?

    @Query("SELECT * FROM parking_requests WHERE requestId = :requestId LIMIT 1")
    fun observeRequestById(requestId: String): Flow<ParkingRequest?>

    @Query("SELECT * FROM parking_requests WHERE requesterId = :requesterId ORDER BY createdAt DESC")
    fun observeRequestsByRequester(requesterId: String): Flow<List<ParkingRequest>>

    @Query("SELECT * FROM parking_requests WHERE vehicleOwnerId = :ownerId ORDER BY createdAt DESC")
    fun observeRequestsByOwner(ownerId: String): Flow<List<ParkingRequest>>

    @Query("SELECT * FROM parking_requests ORDER BY createdAt DESC")
    fun observeAllRequests(): Flow<List<ParkingRequest>>


    // --- CHAT MESSAGES ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessage)

    @Query("SELECT * FROM chat_messages WHERE requestId = :requestId ORDER BY timestamp ASC")
    fun observeMessagesForRequest(requestId: String): Flow<List<ChatMessage>>

    @Query("UPDATE chat_messages SET isRead = 1 WHERE requestId = :requestId AND senderId != :viewerId")
    suspend fun markMessagesAsRead(requestId: String, viewerId: String)


    // --- NOTIFICATIONS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotification)

    @Query("SELECT * FROM app_notifications WHERE userId = :userId ORDER BY timestamp DESC")
    fun observeNotificationsForUser(userId: String): Flow<List<AppNotification>>

    @Query("UPDATE app_notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markNotificationsAsRead(userId: String)
}
