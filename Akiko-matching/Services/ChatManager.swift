import Foundation
import FirebaseFirestore
import FirebaseAuth
import UserNotifications

@MainActor class ChatManager {
    static let shared = ChatManager()
    private let db = Firestore.firestore()
    
    private var threadsListener: ListenerRegistration?
    private var messagesListeners: [UUID: ListenerRegistration] = [:]
    
    private init() {}
    
    // MARK: - Threads
    
    /// スレッド一覧の購読開始
    func listenToThreads(
        shouldNotify: @escaping (ChatThread) -> Bool = { _ in true },
        completion: @escaping ([ChatThread]) -> Void
    ) {
        guard let uid = Auth.auth().currentUser?.uid else { return }
        
        threadsListener?.remove()
        threadsListener = db.collection("chat_threads")
            .whereField("participantIDs", arrayContains: uid)
            .addSnapshotListener { snapshot, error in
                if let error = error {
                    print("Error fetching threads: \(error)")
                    return
                }
                
                var threads: [ChatThread] = []
                snapshot?.documents.forEach { doc in
                    if let thread = try? doc.data(as: ChatThread.self) {
                        threads.append(thread)
                    }
                }
                
                // 新着メッセージの通知チェック
                snapshot?.documentChanges.forEach { change in
                    if change.type == .modified || change.type == .added {
                        if let thread = try? change.document.data(as: ChatThread.self),
                           let lastMessage = thread.messages.last,
                           !lastMessage.isFromMe,
                           lastMessage.sentAt > Date().addingTimeInterval(-10),
                           shouldNotify(thread) {
                            
                            let content = UNMutableNotificationContent()
                            content.title = thread.displayTitle
                            content.body = "\(lastMessage.senderName): \(lastMessage.text)"
                            content.sound = .default
                            content.categoryIdentifier = "CHAT_MESSAGE_CATEGORY"
                            content.userInfo = ["threadId": thread.id.uuidString]
                            
                            // message ID を識別子にして重複通知を防ぐ
                            let request = UNNotificationRequest(identifier: lastMessage.id.uuidString, content: content, trigger: nil)
                            UNUserNotificationCenter.current().add(request)
                        }
                    }
                }
                
                // メッセージリストはサブコレクションに保存するならここは空配列、ドキュメントに含めるならデコードされている
                DispatchQueue.main.async {
                    completion(threads)
                }
            }
    }
    
    func stopListeningToThreads() {
        threadsListener?.remove()
    }
    
    // MARK: - Create / Join
    
    /// イベントグループのチャットに参加（または作成）する
    func joinEventChat(event: MatchEvent, completion: @escaping (ChatThread?, Error?) -> Void) {
        guard let uid = Auth.auth().currentUser?.uid else { return }
        
        // すでに該当のイベントチャットがあるか確認
        db.collection("chat_threads")
            .whereField("eventId", isEqualTo: event.id.uuidString)
            .getDocuments { [weak self] snapshot, error in
                if let error = error {
                    completion(nil, error)
                    return
                }
                
                if let doc = snapshot?.documents.first, var thread = try? doc.data(as: ChatThread.self) {
                    // すでに存在する場合、自分をparticipantIDsに追加
                    if !thread.participantIDs.contains(uid) {
                        thread.participantIDs.append(uid)
                        try? doc.reference.setData(from: thread)
                    }
                    completion(thread, nil)
                } else {
                    // 新規作成
                    let newThread = ChatThread(
                        id: UUID(),
                        kind: .eventGroup,
                        openChatSlot: nil,
                        eventId: event.id,
                        participantIDs: [event.hostId, uid], // ホストと自分
                        partnerMemberId: event.hostId,
                        partnerName: event.hostName,
                        partnerDepartment: event.hostDepartment,
                        partnerProfileImageFilename: event.hostProfileImageFilename,
                        subtitle: "\(event.scheduleLabel) · \(event.primaryGenre.rawValue)",
                        messages: [],
                        createdAt: Date()
                    )
                    try? self?.db.collection("chat_threads").document(newThread.id.uuidString).setData(from: newThread)
                    completion(newThread, nil)
                }
            }
    }
    
    func joinOpenChat(slot: OpenChatSlot, completion: @escaping (ChatThread?, Error?) -> Void) {
        guard let uid = Auth.auth().currentUser?.uid else { return }
        
        let slotId = slot.id
        
        db.collection("chat_threads")
            .whereField("kind", isEqualTo: ChatThreadKind.group.rawValue)
            .getDocuments { [weak self] snapshot, error in
                if let error = error {
                    print("Error fetching open chats: \(error)")
                    completion(nil, error)
                    return
                }
                
                print("Fetched \(snapshot?.documents.count ?? 0) open chats.")
                
                // Fetch all group threads and find the matching slot locally to avoid composite index and nested field issues
                let matchingDoc = snapshot?.documents.first { doc in
                    if let thread = try? doc.data(as: ChatThread.self), thread.openChatSlot == slot {
                        return true
                    }
                    return false
                }
                
                if let doc = matchingDoc, var thread = try? doc.data(as: ChatThread.self) {
                    print("Found existing open chat: \(thread.id)")
                    if !thread.participantIDs.contains(uid) {
                        thread.participantIDs.append(uid)
                        do {
                            try doc.reference.setData(from: thread)
                            print("Successfully joined existing open chat.")
                        } catch {
                            print("Error updating existing open chat: \(error)")
                        }
                    }
                    completion(thread, nil)
                } else {
                    print("Creating new open chat.")
                    let newThread = ChatThread(
                        id: UUID(),
                        kind: .group,
                        openChatSlot: slot,
                        eventId: nil,
                        participantIDs: [uid],
                        partnerMemberId: nil,
                        partnerName: slot.displayTitle,
                        partnerDepartment: "オープンチャット",
                        partnerProfileImageFilename: nil,
                        subtitle: "同じ空きコマの学生が参加できます",
                        messages: [],
                        createdAt: Date()
                    )
                    do {
                        try self?.db.collection("chat_threads").document(newThread.id.uuidString).setData(from: newThread)
                        print("Successfully created new open chat: \(newThread.id)")
                        completion(newThread, nil)
                    } catch {
                        print("Error saving new open chat: \(error)")
                        completion(nil, error)
                    }
                }
            }
    }
    
    // MARK: - Messages
    
    func sendMessage(threadId: UUID, text: String, senderName: String) {
        guard let uid = Auth.auth().currentUser?.uid else { return }
        
        let message = ChatMessage(
            id: UUID(),
            text: text,
            senderId: uid,
            senderName: senderName,
            sentAt: Date()
        )
        
        let threadRef = db.collection("chat_threads").document(threadId.uuidString)
        // ArrayUnion を使って messages に追加する
        if let data = try? Firestore.Encoder().encode(message) {
            threadRef.updateData([
                "messages": FieldValue.arrayUnion([data])
            ])
        }
    }
    
    func unsendMessage(threadId: UUID, messageId: UUID, completion: @escaping (Error?) -> Void = { _ in }) {
        guard let uid = Auth.auth().currentUser?.uid else {
            completion(NSError(domain: "ChatManager", code: 401, userInfo: [NSLocalizedDescriptionKey: "Not logged in"]))
            return
        }
        
        let threadRef = db.collection("chat_threads").document(threadId.uuidString)
        
        db.runTransaction({ (transaction, errorPointer) -> Any? in
            let docSnapshot: DocumentSnapshot
            do {
                try docSnapshot = transaction.getDocument(threadRef)
            } catch let fetchError as NSError {
                errorPointer?.pointee = fetchError
                return nil
            }
            
            guard var thread = try? docSnapshot.data(as: ChatThread.self) else { return nil }
            
            if let index = thread.messages.firstIndex(where: { $0.id == messageId && $0.senderId == uid }) {
                thread.messages[index].isDeleted = true
                
                let encodedMessages = thread.messages.compactMap { try? Firestore.Encoder().encode($0) }
                transaction.updateData(["messages": encodedMessages], forDocument: threadRef)
            }
            
            return nil
        }) { (object, error) in
            completion(error)
        }
    }
    
    // MARK: - Leave Chat
    
    func leaveChat(threadId: UUID, completion: @escaping (Error?) -> Void) {
        guard let uid = Auth.auth().currentUser?.uid else {
            completion(NSError(domain: "ChatManager", code: 401, userInfo: [NSLocalizedDescriptionKey: "Not logged in"]))
            return
        }
        
        let threadRef = db.collection("chat_threads").document(threadId.uuidString)
        threadRef.updateData([
            "participantIDs": FieldValue.arrayRemove([uid])
        ]) { error in
            completion(error)
        }
    }
}
