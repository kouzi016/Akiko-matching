import Foundation
import FirebaseFirestore
import FirebaseAuth

class UserService {
    static let shared = UserService()
    private let db = Firestore.firestore()
    
    private init() {}
    
    /// プロフィールをFirestoreに保存または更新
    func saveProfile(_ profile: UserProfile, completion: @escaping (Error?) -> Void) {
        guard let uid = Auth.auth().currentUser?.uid else {
            completion(NSError(domain: "UserService", code: 401, userInfo: [NSLocalizedDescriptionKey: "ログインしていません"]))
            return
        }
        
        do {
            try db.collection("users").document(uid).setData(from: profile, completion: completion)
        } catch {
            completion(error)
        }
    }
    
    /// 指定したUIDのプロフィールを取得
    func fetchProfile(uid: String, completion: @escaping (Result<UserProfile, Error>) -> Void) {
        db.collection("users").document(uid).getDocument { snapshot, error in
            if let error = error {
                completion(.failure(error))
                return
            }
            
            guard let document = snapshot, document.exists else {
                completion(.failure(NSError(domain: "UserService", code: 404, userInfo: [NSLocalizedDescriptionKey: "プロフィールが見つかりません"])))
                return
            }
            
            do {
                let profile = try document.data(as: UserProfile.self)
                completion(.success(profile))
            } catch {
                completion(.failure(error))
            }
        }
    }
}
