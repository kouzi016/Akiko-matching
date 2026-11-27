package koji.akiko_matching.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import koji.akiko_matching.model.UserProfile

object UserService {
    private val db get() = FirebaseFirestore.getInstance()

    /** プロフィールを Firestore に保存または更新 */
    fun saveProfile(profile: UserProfile, completion: (Exception?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return completion(AppError("ログインしていません"))

        db.collection("users").document(uid).set(FirestoreCodec.encodeProfile(profile))
            .addOnCompleteListener { completion(it.exception) }
    }

    /** 指定した UID のプロフィールを取得 */
    fun fetchProfile(uid: String, completion: (Result<UserProfile>) -> Unit) {
        db.collection("users").document(uid).get()
            .addOnFailureListener { completion(Result.failure(it)) }
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    completion(Result.failure(AppError("プロフィールが見つかりません")))
                    return@addOnSuccessListener
                }
                val profile = doc.data?.let { FirestoreCodec.decodeProfile(it) }
                if (profile != null) {
                    completion(Result.success(profile))
                } else {
                    completion(Result.failure(AppError("データを読み取れませんでした。")))
                }
            }
    }
}
