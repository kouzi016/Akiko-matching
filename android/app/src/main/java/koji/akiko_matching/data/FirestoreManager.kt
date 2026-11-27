package koji.akiko_matching.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.newUUID
import java.util.Date

class AppError(message: String) : Exception(message)

object FirestoreManager {
    private const val TAG = "FirestoreManager"
    private val db get() = FirebaseFirestore.getInstance()
    private var eventsListener: ListenerRegistration? = null

    // MARK: - イベント管理

    fun listenToEvents(completion: (List<MatchEvent>, List<MatchEvent>) -> Unit) {
        // 小規模アプリのため全件取得してクライアント側でフィルタリング・ソートする
        eventsListener?.remove()
        eventsListener = db.collection("events").addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Error fetching events", error)
                return@addSnapshotListener
            }
            snapshot ?: return@addSnapshotListener

            val now = Date()
            val events = mutableListOf<MatchEvent>()
            for (doc in snapshot.documents) {
                val event = doc.data?.let { FirestoreCodec.decodeEvent(it) }
                if (event == null) {
                    Log.w(TAG, "Failed to decode event ${doc.id}")
                    continue
                }
                if (event.expireAt != null && event.expireAt < now) continue
                events.add(event)
            }

            // 新規追加されたイベントを特定
            val added = snapshot.documentChanges
                .filter { it.type == DocumentChange.Type.ADDED }
                .mapNotNull { FirestoreCodec.decodeEvent(it.document.data) }
                .filter { it.expireAt == null || it.expireAt >= now }

            completion(events, added)
        }
    }

    fun stopListening() {
        eventsListener?.remove()
        eventsListener = null
    }

    fun postEvent(event: MatchEvent, completion: (Exception?) -> Unit) {
        db.collection("events").document(event.id).set(FirestoreCodec.encodeEvent(event))
        // iOS 版と同様、オフラインでも即座にローカル反映されるので書き込み完了を待たずに成功扱いにする
        completion(null)
    }

    fun updateEvent(event: MatchEvent, completion: (Exception?) -> Unit) {
        // IDが同じであれば set で上書き更新される
        postEvent(event, completion)
    }

    fun deleteEvent(eventId: String, completion: (Exception?) -> Unit) {
        db.collection("events").document(eventId).delete()
            .addOnFailureListener { completion(it) }
            .addOnSuccessListener {
                // 関連するチャットスレッドも削除する
                db.collection("chat_threads")
                    .whereEqualTo("eventId", eventId)
                    .get()
                    .addOnCompleteListener { task ->
                        task.result?.documents?.forEach { it.reference.delete() }
                        completion(null)
                    }
            }
    }

    // MARK: - イベント参加

    fun joinEvent(eventId: String, completion: (Exception?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return completion(AppError("ログインしていません"))

        val ref = db.collection("events").document(eventId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            val event = snapshot.data?.let { FirestoreCodec.decodeEvent(it) }
                ?: throw FirebaseFirestoreException("イベントが見つかりません", FirebaseFirestoreException.Code.NOT_FOUND)

            if (event.participantIDs.contains(uid)) return@runTransaction null

            if (event.isFull) {
                throw FirebaseFirestoreException("イベントはすでに満員です", FirebaseFirestoreException.Code.FAILED_PRECONDITION)
            }

            val updated = event.participantIDs + uid
            transaction.update(ref, mapOf(
                "currentParticipants" to updated.size,
                "participantIDs" to updated
            ))
            null
        }.addOnCompleteListener { completion(it.exception) }
    }

    fun leaveEvent(eventId: String, completion: (Exception?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return completion(AppError("ログインしていません"))

        val ref = db.collection("events").document(eventId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            val event = snapshot.data?.let { FirestoreCodec.decodeEvent(it) }
                ?: throw FirebaseFirestoreException("イベントが見つかりません", FirebaseFirestoreException.Code.NOT_FOUND)

            if (!event.participantIDs.contains(uid)) return@runTransaction null

            val updated = event.participantIDs.filter { it != uid }
            transaction.update(ref, mapOf(
                "currentParticipants" to updated.size,
                "participantIDs" to updated
            ))
            null
        }.addOnCompleteListener { completion(it.exception) }
    }

    // MARK: - 通報

    fun submitUserReport(reportedUserId: String, reason: String, completion: (Exception?) -> Unit) {
        val reporterId = FirebaseAuth.getInstance().currentUser?.uid
            ?: return completion(AppError("ログインしていません"))

        val trimmed = reason.trim()
        if (trimmed.isEmpty()) return completion(AppError("通報理由を入力してください"))

        val reportId = newUUID()
        db.collection("user_reports").document(reportId).set(mapOf(
            "id" to reportId,
            "reporterId" to reporterId,
            "reportedUserId" to reportedUserId,
            "reason" to trimmed,
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp()
        )).addOnCompleteListener { completion(it.exception) }
    }
}
