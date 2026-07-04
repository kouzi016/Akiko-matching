import Foundation
import FirebaseFirestore
import FirebaseAuth

class FirestoreManager {
    static let shared = FirestoreManager()
    private let db = Firestore.firestore()
    private var eventsListener: ListenerRegistration?
    
    private init() {}
    
    // MARK: - イベント管理
    
    func listenToEvents(completion: @escaping ([MatchEvent], [MatchEvent]) -> Void) {
        // expireAt が現在時刻より後のもの、または設定されていないものを取得
        // ※Firestoreのクエリ制約上、単純なフィルタリングやソートが複雑になるため、
        // 全件取得してからクライアント側でフィルタリング・ソートを行うのが小規模アプリでは手軽です。
        
        eventsListener = db.collection("events")
            .addSnapshotListener { snapshot, error in
                if let error = error {
                    print("Error fetching events: \(error)")
                    return
                }
                
                guard let documents = snapshot?.documents else { return }
                
                var events: [MatchEvent] = []
                var addedEvents: [MatchEvent] = []
                let now = Date()
                
                for document in documents {
                    do {
                        let event = try document.data(as: MatchEvent.self)
                        if let expireAt = event.expireAt, expireAt < now { continue }
                        events.append(event)
                    } catch {
                        print("Failed to decode event \(document.documentID): \(error)")
                    }
                }
                
                // 新規追加されたイベントを特定
                snapshot?.documentChanges.forEach { change in
                    if change.type == .added {
                        if let event = try? change.document.data(as: MatchEvent.self) {
                            if let expireAt = event.expireAt, expireAt < now { return }
                            addedEvents.append(event)
                        }
                    }
                }
                
                print("Fetched \(events.count) events from Firestore. Added: \(addedEvents.count)")
                
                DispatchQueue.main.async {
                    completion(events, addedEvents)
                }
            }
    }
    
    func stopListening() {
        eventsListener?.remove()
    }
    
    func postEvent(_ event: MatchEvent, completion: @escaping (Error?) -> Void) {
        do {
            try db.collection("events").document(event.id.uuidString).setData(from: event)
            print("Successfully posted event \(event.id)")
            completion(nil)
        } catch {
            print("Error posting event: \(error)")
            completion(error)
        }
    }
    
    func updateEvent(_ event: MatchEvent, completion: @escaping (Error?) -> Void) {
        // IDが同じであれば setData (with merge: false または 上書き) で更新されます
        postEvent(event, completion: completion)
    }
    
    func deleteEvent(eventId: UUID, completion: @escaping (Error?) -> Void) {
        db.collection("events").document(eventId.uuidString).delete { [weak self] error in
            if let error = error {
                completion(error)
                return
            }
            
            // 関連するチャットスレッドも削除する
            self?.db.collection("chat_threads")
                .whereField("eventId", isEqualTo: eventId.uuidString)
                .getDocuments { snapshot, _ in
                    snapshot?.documents.forEach { doc in
                        doc.reference.delete()
                    }
                    completion(nil)
                }
        }
    }
    
    // MARK: - イベント参加
    
    func joinEvent(eventId: UUID, completion: @escaping (Error?) -> Void) {
        guard let uid = Auth.auth().currentUser?.uid else {
            completion(NSError(domain: "FirestoreManager", code: 401, userInfo: [NSLocalizedDescriptionKey: "ログインしていません"]))
            return
        }
        
        let docRef = db.collection("events").document(eventId.uuidString)
        
        db.runTransaction({ (transaction, errorPointer) -> Any? in
            let eventDocument: DocumentSnapshot
            do {
                try eventDocument = transaction.getDocument(docRef)
            } catch let fetchError as NSError {
                errorPointer?.pointee = fetchError
                return nil
            }
            
            guard let event = try? eventDocument.data(as: MatchEvent.self) else {
                let error = NSError(domain: "FirestoreManager", code: 404, userInfo: [NSLocalizedDescriptionKey: "イベントが見つかりません"])
                errorPointer?.pointee = error
                return nil
            }
            
            if event.participantIDs.contains(uid) {
                return nil
            }

            if event.isFull {
                let error = NSError(domain: "FirestoreManager", code: 400, userInfo: [NSLocalizedDescriptionKey: "イベントはすでに満員です"])
                errorPointer?.pointee = error
                return nil
            }
            
            var updatedParticipantIDs = event.participantIDs
            updatedParticipantIDs.append(uid)
            
            transaction.updateData([
                "currentParticipants": updatedParticipantIDs.count,
                "participantIDs": updatedParticipantIDs
            ], forDocument: docRef)
            
            return nil
        }) { (object, error) in
            completion(error)
        }
    }
    
    func leaveEvent(eventId: UUID, completion: @escaping (Error?) -> Void) {
        guard let uid = Auth.auth().currentUser?.uid else {
            completion(NSError(domain: "FirestoreManager", code: 401, userInfo: [NSLocalizedDescriptionKey: "ログインしていません"]))
            return
        }
        
        let docRef = db.collection("events").document(eventId.uuidString)
        
        db.runTransaction({ (transaction, errorPointer) -> Any? in
            let eventDocument: DocumentSnapshot
            do {
                try eventDocument = transaction.getDocument(docRef)
            } catch let fetchError as NSError {
                errorPointer?.pointee = fetchError
                return nil
            }
            
            guard let event = try? eventDocument.data(as: MatchEvent.self) else {
                let error = NSError(domain: "FirestoreManager", code: 404, userInfo: [NSLocalizedDescriptionKey: "イベントが見つかりません"])
                errorPointer?.pointee = error
                return nil
            }
            
            if !event.participantIDs.contains(uid) {
                return nil
            }
            
            var updatedParticipantIDs = event.participantIDs
            updatedParticipantIDs.removeAll { $0 == uid }
            
            transaction.updateData([
                "currentParticipants": updatedParticipantIDs.count,
                "participantIDs": updatedParticipantIDs
            ], forDocument: docRef)
            
            return nil
        }) { (object, error) in
            completion(error)
        }
    }

    // MARK: - 通報

    func submitUserReport(
        reportedUserId: String,
        reason: String,
        completion: @escaping (Error?) -> Void
    ) {
        guard let reporterId = Auth.auth().currentUser?.uid else {
            completion(NSError(domain: "FirestoreManager", code: 401, userInfo: [NSLocalizedDescriptionKey: "ログインしていません"]))
            return
        }

        let trimmedReason = reason.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedReason.isEmpty else {
            completion(NSError(domain: "FirestoreManager", code: 400, userInfo: [NSLocalizedDescriptionKey: "通報理由を入力してください"]))
            return
        }

        let reportId = UUID().uuidString
        db.collection("user_reports").document(reportId).setData([
            "id": reportId,
            "reporterId": reporterId,
            "reportedUserId": reportedUserId,
            "reason": trimmedReason,
            "status": "pending",
            "createdAt": FieldValue.serverTimestamp()
        ]) { error in
            completion(error)
        }
    }
}
