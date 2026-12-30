package com.example.messaging

import android.util.Log
import com.example.R
import com.example.data.FirestoreKidzoRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class KidzoMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = Firebase.auth.currentUser?.uid ?: return
        if (token.isBlank()) return

        val databaseId = applicationContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val repository = FirestoreKidzoRepository(db = db)

        serviceScope.launch {
            runCatching {
                val role = db.collection("users").document(uid).get().await().getString("role")
                if (role == "parent") {
                    repository.registerParentFcmToken(uid, token)
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to sync refreshed FCM token", err)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val type = data["type"].orEmpty()
        if (type != "dropped" && type != "picked_up") return

        val notificationId = data["notificationId"].orEmpty()
            .ifBlank { message.messageId.orEmpty() }
            .ifBlank { "${type}_${System.currentTimeMillis()}" }
        val defaultTitle = if (type == "picked_up") "Picked Up" else "Dropped"
        val defaultBody = if (type == "picked_up") "Your child has been picked up." else "Your child has been dropped off."
        val title = message.notification?.title ?: data["title"] ?: defaultTitle
        val body = message.notification?.body ?: data["message"] ?: defaultBody
        val headline = data["headline"].orEmpty()
        val studentName = data["studentName"].orEmpty()
        val location = data["location"].orEmpty()
        val busName = data["busName"].orEmpty()
        val droppedAtMillis = data["droppedAtMillis"]?.toLongOrNull()

        KidzoNotificationHelper.showDroppedNotification(
            context = applicationContext,
            notificationId = notificationId,
            title = title,
            fallbackBody = body,
            studentName = studentName,
            location = location,
            busName = busName,
            droppedAtMillis = droppedAtMillis,
            headline = headline,
            type = type,
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "KidzoMessagingService"
    }
}
