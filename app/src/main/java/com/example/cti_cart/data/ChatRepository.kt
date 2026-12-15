package com.example.cti_cart.data

import android.util.Log
import com.example.cti_cart.model.ChatMessage
import com.example.cti_cart.model.ChatSummary
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

/**
 * chats/{chatId}  (chatId = "{rfqId}_{supplierId}", created when a supplier taps "Interested")
 *   legacy fields : rfqId, buyerId, supplierId, createdAt
 *   added fields  : participants[], partName, buyerName, supplierName,
 *                   lastMessage, lastMessageAt, lastSenderId, lastRead{uid: millis}
 * chats/{chatId}/messages/{id} : senderId, message, timestamp (server timestamp) — unchanged.
 */
object ChatRepository {

    private val db get() = FirebaseRepository.firestore
    private val uid get() = FirebaseRepository.auth.currentUser?.uid

    private fun millis(v: Any?): Long = when (v) {
        is Number -> v.toLong()
        is Timestamp -> v.toDate().time
        else -> 0L
    }

    fun summaryFrom(doc: DocumentSnapshot): ChatSummary {
        val me = uid ?: ""
        @Suppress("UNCHECKED_CAST")
        val lastRead = doc.get("lastRead") as? Map<String, Any?> ?: emptyMap()
        return ChatSummary(
            id = doc.id,
            rfqId = doc.getString("rfqId") ?: "",
            buyerId = doc.getString("buyerId") ?: "",
            supplierId = doc.getString("supplierId") ?: "",
            buyerName = doc.getString("buyerName") ?: "",
            supplierName = doc.getString("supplierName") ?: "",
            partName = doc.getString("partName") ?: "",
            lastMessage = doc.getString("lastMessage") ?: "",
            lastMessageAt = millis(doc.get("lastMessageAt")),
            lastSenderId = doc.getString("lastSenderId") ?: "",
            myLastRead = millis(lastRead[me]),
            createdAt = millis(doc.get("createdAt")),
            legacy = doc.get("lastMessageAt") == null
        )
    }

    /** Current user's display name (company name, else profile name). */
    fun loadMyName(onResult: (String) -> Unit) {
        val me = uid
        if (me == null) { onResult(""); return }
        db.collection("users").document(me).get()
            .addOnSuccessListener { d ->
                @Suppress("UNCHECKED_CAST")
                val company = d.get("company") as? Map<String, Any?> ?: emptyMap()
                val name = (company["companyName"] as? String)?.takeIf { it.isNotBlank() }
                    ?: d.getString("companyName")?.takeIf { it.isNotBlank() }
                    ?: d.getString("name") ?: ""
                onResult(name)
            }
            .addOnFailureListener { onResult("") }
    }

    /**
     * Every chat the current user is part of. Uses two single-field queries (buyerId == me,
     * supplierId == me) so it works for old chats too and needs no composite index; results are
     * merged and sorted client-side. Older chats missing partName / lastMessage are filled from
     * the RFQ and the newest message (read-only, best effort, capped at 40 lookups).
     */
    fun listMyChats(onResult: (List<ChatSummary>) -> Unit, onFailure: (Exception) -> Unit) {
        val me = uid
        if (me == null) { onFailure(Exception("User not logged in")); return }

        val found = LinkedHashMap<String, ChatSummary>()
        var pending = 2
        var lastError: Exception? = null
        var anyOk = false

        fun finish() {
            if (--pending > 0) return
            if (!anyOk) { onFailure(lastError ?: Exception("Couldn't load chats")); return }
            enrich(found.values.toList()) { list ->
                onResult(list.sortedByDescending { it.sortTime })
            }
        }
        for (field in listOf("buyerId", "supplierId")) {
            db.collection("chats").whereEqualTo(field, me).get()
                .addOnSuccessListener { snap ->
                    anyOk = true
                    snap.documents.forEach { found[it.id] = summaryFrom(it) }
                    finish()
                }
                .addOnFailureListener { e ->
                    Log.w("ChatRepository", "chat query on $field failed", e)
                    lastError = e
                    finish()
                }
        }
    }

    private fun enrich(list: List<ChatSummary>, done: (List<ChatSummary>) -> Unit) {
        val work = list.filter { it.partName.isBlank() || it.lastMessageAt == 0L }.take(40)
        if (work.isEmpty()) { done(list); return }
        val result = list.associateBy { it.id }.toMutableMap()
        var left = work.size * 2
        fun tick() { if (--left == 0) done(result.values.toList()) }
        for (chat in work) {
            if (chat.partName.isBlank() && chat.rfqId.isNotBlank()) {
                db.collection("rfqs").document(chat.rfqId).get()
                    .addOnSuccessListener { r ->
                        val part = r.getString("partName") ?: ""
                        if (part.isNotBlank()) result[chat.id] = result.getValue(chat.id).copy(partName = part)
                        tick()
                    }
                    .addOnFailureListener { tick() }
            } else tick()
            if (chat.lastMessageAt == 0L) {
                db.collection("chats").document(chat.id).collection("messages")
                    .orderBy("timestamp", Query.Direction.DESCENDING).limit(1).get()
                    .addOnSuccessListener { m ->
                        val d = m.documents.firstOrNull()
                        if (d != null) {
                            result[chat.id] = result.getValue(chat.id).copy(
                                lastMessage = d.getString("message") ?: "",
                                lastMessageAt = millis(d.get("timestamp")),
                                lastSenderId = d.getString("senderId") ?: ""
                            )
                        }
                        tick()
                    }
                    .addOnFailureListener { tick() }
            } else tick()
        }
    }

    /**
     * Live count of unread chats for the dashboard badge: ONE snapshot listener on the chats where
     * I'm the supplier (or the buyer). Uses the same rule as the Messages list dots
     * ([ChatSummary.unread]); no extra lookups. Rules only allow queries on buyerId/supplierId.
     */
    fun listenUnreadCount(asSupplier: Boolean, onChange: (Int) -> Unit): ListenerRegistration? {
        val me = uid ?: return null
        return db.collection("chats")
            .whereEqualTo(if (asSupplier) "supplierId" else "buyerId", me)
            .addSnapshotListener { snap, e ->
                if (e != null || snap == null) return@addSnapshotListener
                onChange(snap.documents.count { summaryFrom(it).unread(me) })
            }
    }

    fun listenChat(chatId: String, onChange: (ChatSummary?) -> Unit): ListenerRegistration =
        db.collection("chats").document(chatId).addSnapshotListener { doc, _ ->
            onChange(if (doc != null && doc.exists()) summaryFrom(doc) else null)
        }

    fun listenMessages(chatId: String, onChange: (List<ChatMessage>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        db.collection("chats").document(chatId).collection("messages")
            .orderBy("timestamp")
            .addSnapshotListener { value, error ->
                if (error != null) { onError(error); return@addSnapshotListener }
                onChange(
                    value?.documents?.map {
                        ChatMessage(
                            id = it.id,
                            senderId = it.getString("senderId") ?: "",
                            message = it.getString("message") ?: "",
                            // null while the server timestamp is still pending (own just-sent message)
                            timestamp = it.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                ?.toDate()?.time ?: millis(it.get("timestamp"))
                        )
                    } ?: emptyList()
                )
            }

    /** Record that the current user has read the chat up to now. */
    fun markRead(chatId: String) {
        val me = uid ?: return
        db.collection("chats").document(chatId)
            .set(mapOf("lastRead" to mapOf(me to System.currentTimeMillis())), SetOptions.merge())
            .addOnFailureListener { Log.w("ChatRepository", "markRead failed", it) }
    }

    /**
     * Send a message and keep the chat doc's list fields up to date
     * (participants, lastMessage, lastMessageAt, lastSenderId, lastRead, my display name).
     */
    fun sendMessage(
        chat: ChatSummary?,
        chatId: String,
        text: String,
        myName: String,
        onFailure: (Exception) -> Unit = {}
    ) {
        val me = uid ?: return
        val body = text.trim()
        if (body.isEmpty()) return
        val now = System.currentTimeMillis()
        db.collection("chats").document(chatId).collection("messages")
            .add(hashMapOf("senderId" to me, "message" to body, "timestamp" to FieldValue.serverTimestamp()))
            .addOnFailureListener(onFailure)

        val update = hashMapOf<String, Any>(
            "lastMessage" to body.take(200),
            "lastMessageAt" to now,
            "lastSenderId" to me,
            "lastRead" to mapOf(me to now)
        )
        if (chat != null) {
            val parts = listOf(chat.buyerId, chat.supplierId).filter { it.isNotBlank() }
            if (parts.isNotEmpty()) update["participants"] = parts
            if (me == chat.buyerId && myName.isNotBlank()) update["buyerName"] = myName
            if (me == chat.supplierId && myName.isNotBlank()) update["supplierName"] = myName
        }
        db.collection("chats").document(chatId).set(update, SetOptions.merge())
            .addOnFailureListener { Log.w("ChatRepository", "chat summary update failed", it) }
    }

    /** Add the list fields to a chat as it's created (also called for older chats when opened). */
    fun chatCreateFields(rfqId: String, buyerId: String, supplierId: String, partName: String): Map<String, Any> =
        mapOf(
            "rfqId" to rfqId,
            "buyerId" to buyerId,
            "supplierId" to supplierId,
            "participants" to listOf(buyerId, supplierId),
            "partName" to partName
        )

    /** Store my own display name on the chat so the other party sees it in their list. */
    fun saveMyNameOnChat(chatId: String, role: String) {
        loadMyName { name ->
            if (name.isBlank()) return@loadMyName
            db.collection("chats").document(chatId)
                .set(mapOf((if (role == "supplier") "supplierName" else "buyerName") to name), SetOptions.merge())
        }
    }

    /** Create the chat for an order if it doesn't exist yet (no-op when it does). */
    fun ensureChat(
        chatId: String, rfqId: String, buyerId: String, supplierId: String, partName: String,
        buyerName: String, supplierName: String, onDone: () -> Unit
    ) {
        val ref = db.collection("chats").document(chatId)
        ref.get()
            .addOnSuccessListener { d ->
                if (d.exists()) { onDone(); return@addOnSuccessListener }
                val data = HashMap(chatCreateFields(rfqId, buyerId, supplierId, partName))
                data["createdAt"] = System.currentTimeMillis()
                if (buyerName.isNotBlank()) data["buyerName"] = buyerName
                if (supplierName.isNotBlank()) data["supplierName"] = supplierName
                ref.set(data, SetOptions.merge()).addOnCompleteListener { onDone() }
            }
            .addOnFailureListener { onDone() }
    }
}
