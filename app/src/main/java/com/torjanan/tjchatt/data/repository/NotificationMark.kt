package com.torjanan.tjchatt.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.WriteBatch

/**
 * Sender-side notification marker writer. Firestore rules require
 * every notification create to also create
 * users/{sender}/notif_marks/{recipientId}_{notificationId} in the
 * same batch/transaction, and the marker can never be updated or
 * deleted. So once a notification has been sent for an event, the
 * sender cannot recreate it after the recipient deletes/clears it
 * (no unread-badge resurrection spam).
 */
object NotificationMark {

    fun markId(recipientId: String, notificationId: String): String =
        "${recipientId}_$notificationId"

    private fun payload(
        senderId: String,
        recipientId: String,
        notificationId: String,
        type: String,
        eventId: String
    ): Map<String, Any> = mapOf(
        "senderId" to senderId,
        "recipientId" to recipientId,
        "notificationId" to notificationId,
        "type" to type,
        "eventId" to eventId,
        "createdAt" to FieldValue.serverTimestamp()
    )

    fun addToBatch(
        db: FirebaseFirestore,
        batch: WriteBatch,
        senderId: String,
        recipientId: String,
        notificationId: String,
        type: String,
        eventId: String
    ) {
        batch.set(
            db.collection("users").document(senderId)
                .collection("notif_marks")
                .document(markId(recipientId, notificationId)),
            payload(senderId, recipientId, notificationId, type, eventId)
        )
    }

    fun addToTransaction(
        db: FirebaseFirestore,
        tx: Transaction,
        senderId: String,
        recipientId: String,
        notificationId: String,
        type: String,
        eventId: String
    ) {
        tx.set(
            db.collection("users").document(senderId)
                .collection("notif_marks")
                .document(markId(recipientId, notificationId)),
            payload(senderId, recipientId, notificationId, type, eventId)
        )
    }
}
