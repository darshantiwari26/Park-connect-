package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ParkConnectDao {

    // --- Users ---
    @Query("SELECT * FROM users WHERE userId = :id")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE mobileNumber = :mobileNumber")
    suspend fun getUserByMobile(mobileNumber: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)


    // --- Vehicles ---
    @Query("SELECT * FROM vehicles WHERE ownerId = :ownerId")
    fun getVehiclesByOwner(ownerId: String): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles")
    fun getAllVehiclesFlow(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE registrationNumber = :regNo LIMIT 1")
    suspend fun getVehicleByRegNo(regNo: String): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE registrationNumber LIKE '%' || :regNo || '%'")
    suspend fun searchVehicles(regNo: String): List<VehicleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity)

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)


    // --- Requests ---
    @Query("SELECT * FROM requests WHERE requesterId = :requesterId ORDER BY createdAt DESC")
    fun getSentRequests(requesterId: String): Flow<List<RequestEntity>>

    @Query("SELECT * FROM requests WHERE vehicleOwnerId = :ownerId ORDER BY createdAt DESC")
    fun getReceivedRequests(ownerId: String): Flow<List<RequestEntity>>

    @Query("SELECT * FROM requests WHERE requestId = :id")
    suspend fun getRequestById(id: String): RequestEntity?

    @Query("SELECT * FROM requests WHERE requesterId = :userId OR vehicleOwnerId = :userId ORDER BY createdAt DESC")
    fun getActiveRequestsForUser(userId: String): Flow<List<RequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: RequestEntity)

    @Update
    suspend fun updateRequest(request: RequestEntity)

    @Query("DELETE FROM requests WHERE requestId = :id")
    suspend fun deleteRequestById(id: String)


    // --- Chat Messages ---
    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY timestamp ASC")
    fun getChatMessages(chatId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY timestamp DESC LIMIT 1")
    fun getLastChatMessage(chatId: String): Flow<ChatMessageEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("UPDATE chat_messages SET isRead = 1 WHERE chatId = :chatId AND senderId != :excludeSenderId")
    suspend fun markChatMessagesAsRead(chatId: String, excludeSenderId: String)

    @Query("DELETE FROM chat_messages WHERE chatId = :chatId")
    suspend fun deleteChatMessages(chatId: String)


    // --- Notifications ---
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY timestamp DESC")
    fun getNotificationsForUser(userId: String): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND isRead = 0")
    fun getUnreadNotificationsCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsAsRead(userId: String)

    @Query("DELETE FROM notifications WHERE notificationId = :id")
    suspend fun deleteNotificationById(id: String)


    // --- Sessions ---
    @Query("SELECT * FROM session WHERE sessionId = 'current_session'")
    fun getSessionFlow(): Flow<SessionEntity?>

    @Query("SELECT * FROM session WHERE sessionId = 'current_session'")
    suspend fun getSession(): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity)

    @Query("UPDATE session SET activeUserId = :userId WHERE sessionId = 'current_session'")
    suspend fun updateSessionUserId(userId: String?)
}
