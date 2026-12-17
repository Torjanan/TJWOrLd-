package com.torjanan.tjchatt.core

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

/**
 * Logs minimal structured diagnostics for Firestore exceptions.
 *
 * Privacy: never log uid, email, provider info, the full document path
 * (paths embed uids), or the raw exception message (which can embed paths).
 * Only the operation, top-level collection, and error code/type are kept.
 */
fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val errorInfoJson = JSONObject().apply {
        put("errorType", rootError.javaClass.simpleName)
        if (rootError is FirebaseFirestoreException) {
            put("errorCode", rootError.code.name)
        }
        put("operationType", operationType.value)
        put("collection", path?.substringBefore('/')?.takeIf { it.isNotBlank() })
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
