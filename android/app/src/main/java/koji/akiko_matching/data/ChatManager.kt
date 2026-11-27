package koji.akiko_matching.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import koji.akiko_matching.model.ChatMessage
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.ChatThreadKind
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.OpenChatSlot
import koji.akiko_matching.model.newUUID
import koji.akiko_matching.notify.Notifier
import java.util.Date

object ChatManager {
    private const val TAG = "ChatManager"
    private val db get() = FirebaseFirestore.getInstance()
    private var threadsListener: ListenerRegistration? = null

    // MARK: - Threads

    /** スレッド一覧の購読開始 */
    fun listenToThreads(
        shouldNotify: (ChatThread) -> Boolean = { true },
        completion: (List<ChatThread>) -> Unit
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        threadsListener?.remove()
        threadsListener = db.collection("chat_threads")
            .whereArrayContains("participantIDs", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Error fetching threads", error)
                    return@addSnapshotListener
                }
                snapshot ?: return@addSnapshotListener

                val threads = snapshot.documents.mapNotNull { doc -> doc.data?.let { FirestoreCodec.decodeThread(it) } }

                // 新着メッセージの通知チェック
                val threshold = Date(System.currentTimeMillis() - 10_000)
                for (change in snapshot.documentChanges) {
                    if (change.type != DocumentChange.Type.MODIFIED && change.type != DocumentChange.Type.ADDED) continue
                    val thread = FirestoreCodec.decodeThread(change.document.data) ?: continue
                    val last = thread.messages.lastOrNull() ?: continue
                    if (!last.isFromMe && last.sentAt > threshold && shouldNotify(thread)) {
                        // message ID を識別子にして重複通知を防ぐ
                        Notifier.showChatMessage(thread, last)
                    }
                }

                completion(threads)
            }
    }

    fun stopListeningToThreads() {
        threadsListener?.remove()
        threadsListener = null
    }

    // MARK: - Create / Join

    /** イベントグループのチャットに参加（または作成）する */
    fun joinEventChat(event: MatchEvent, completion: (ChatThread?, Exception?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        // すでに該当のイベントチャットがあるか確認
        db.collection("chat_threads")
            .whereEqualTo("eventId", event.id)
            .get()
            .addOnFailureListener { completion(null, it) }
            .addOnSuccessListener { snapshot ->
                val doc = snapshot.documents.firstOrNull()
                val existing = doc?.data?.let { FirestoreCodec.decodeThread(it) }
                if (doc != null && existing != null) {
                    // すでに存在する場合、自分を participantIDs に追加
                    var thread = existing
                    if (!thread.participantIDs.contains(uid)) {
                        thread = thread.copy(participantIDs = thread.participantIDs + uid)
                        doc.reference.set(FirestoreCodec.encodeThread(thread))
                    }
                    completion(thread, null)
                } else {
                    // 新規作成
                    val newThread = ChatThread(
                        id = newUUID(),
                        kind = ChatThreadKind.EVENT_GROUP,
                        openChatSlot = null,
                        eventId = event.id,
                        participantIDs = listOf(event.hostId, uid), // ホストと自分
                        partnerMemberId = event.hostId,
                        partnerName = event.hostName,
                        partnerDepartment = event.hostDepartment,
                        partnerProfileImageFilename = event.hostProfileImageFilename,
                        subtitle = "${event.scheduleLabel} · ${event.primaryGenre.rawValue}",
                        messages = emptyList(),
                        createdAt = Date()
                    )
                    db.collection("chat_threads").document(newThread.id).set(FirestoreCodec.encodeThread(newThread))
                    completion(newThread, null)
                }
            }
    }

    fun joinOpenChat(slot: OpenChatSlot, completion: (ChatThread?, Exception?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        db.collection("chat_threads")
            .whereEqualTo("kind", ChatThreadKind.GROUP.rawValue)
            .get()
            .addOnFailureListener {
                Log.w(TAG, "Error fetching open chats", it)
                completion(null, it)
            }
            .addOnSuccessListener { snapshot ->
                // 複合インデックスを避けるため、全グループスレッドを取得してローカルで枠を照合する
                val match = snapshot.documents.firstNotNullOfOrNull { doc ->
                    val thread = doc.data?.let { FirestoreCodec.decodeThread(it) }
                    if (thread != null && thread.openChatSlot == slot) doc to thread else null
                }

                if (match != null) {
                    var (doc, thread) = match
                    if (!thread.participantIDs.contains(uid)) {
                        thread = thread.copy(participantIDs = thread.participantIDs + uid)
                        doc.reference.set(FirestoreCodec.encodeThread(thread))
                    }
                    completion(thread, null)
                } else {
                    val newThread = ChatThread(
                        id = newUUID(),
                        kind = ChatThreadKind.GROUP,
                        openChatSlot = slot,
                        eventId = null,
                        participantIDs = listOf(uid),
                        partnerMemberId = null,
                        partnerName = slot.displayTitle,
                        partnerDepartment = "オープンチャット",
                        partnerProfileImageFilename = null,
                        subtitle = "同じ空きコマの学生が参加できます",
                        messages = emptyList(),
                        createdAt = Date()
                    )
                    db.collection("chat_threads").document(newThread.id).set(FirestoreCodec.encodeThread(newThread))
                    completion(newThread, null)
                }
            }
    }

    // MARK: - Messages

    fun sendMessage(threadId: String, text: String, senderName: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        val message = ChatMessage(
            id = newUUID(),
            text = text,
            senderId = uid,
            senderName = senderName,
            sentAt = Date()
        )
        // ArrayUnion を使って messages に追加する
        db.collection("chat_threads").document(threadId)
            .update("messages", FieldValue.arrayUnion(FirestoreCodec.encodeMessage(message)))
    }

    fun unsendMessage(threadId: String, messageId: String, completion: (Exception?) -> Unit = {}) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return completion(AppError("Not logged in"))

        val ref = db.collection("chat_threads").document(threadId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            val thread = snapshot.data?.let { FirestoreCodec.decodeThread(it) } ?: return@runTransaction null
            val index = thread.messages.indexOfFirst { it.id == messageId && it.senderId == uid }
            if (index >= 0) {
                val messages = thread.messages.toMutableList()
                messages[index] = messages[index].copy(isDeleted = true)
                transaction.update(ref, "messages", messages.map { FirestoreCodec.encodeMessage(it) })
            }
            null
        }.addOnCompleteListener { completion(it.exception) }
    }

    // MARK: - Leave Chat

    fun leaveChat(threadId: String, completion: (Exception?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return completion(AppError("Not logged in"))

        db.collection("chat_threads").document(threadId)
            .update("participantIDs", FieldValue.arrayRemove(uid))
            .addOnCompleteListener { completion(it.exception) }
    }
}
