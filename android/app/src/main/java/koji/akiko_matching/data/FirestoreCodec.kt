package koji.akiko_matching.data

import com.google.firebase.Timestamp
import koji.akiko_matching.model.AcademicYear
import koji.akiko_matching.model.Campus
import koji.akiko_matching.model.ChatMessage
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.ChatThreadKind
import koji.akiko_matching.model.EventGenre
import koji.akiko_matching.model.MBTI
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.NotificationSettings
import koji.akiko_matching.model.OpenChatSlot
import koji.akiko_matching.model.UserProfile
import koji.akiko_matching.model.Weekday
import koji.akiko_matching.model.normalizeUUID
import java.util.Date

/**
 * iOS 版の Firestore.Encoder / Decoder（Swift Codable）と同じ形式で読み書きする。
 * - Optional の nil はキー自体を省略
 * - Date は Timestamp
 * - UUID は大文字の文字列
 * - enum は rawValue（Weekday は Int）
 * Swift の Decodable は非 Optional のキーが欠けると失敗するため、必須キーは必ず書き込む。
 */
object FirestoreCodec {

    // MARK: - 共通ヘルパー

    private fun Any?.asDate(): Date? = when (this) {
        is Timestamp -> toDate()
        is Date -> this
        is Number -> Date((toDouble() * 1000).toLong())
        else -> null
    }

    private fun Any?.asInt(): Int? = (this as? Number)?.toInt()
    private fun Any?.asDouble(): Double? = (this as? Number)?.toDouble()
    private fun Any?.asString(): String? = this as? String
    private fun Any?.asBool(): Boolean? = this as? Boolean

    @Suppress("UNCHECKED_CAST")
    private fun Any?.asMap(): Map<String, Any?>? = this as? Map<String, Any?>

    private fun Any?.asList(): List<Any?>? = this as? List<Any?>

    private fun MutableMap<String, Any?>.putIfNotNull(key: String, value: Any?) {
        if (value != null) put(key, value)
    }

    // MARK: - OpenChatSlot

    fun encodeSlot(slot: OpenChatSlot): Map<String, Any?> = mapOf(
        "weekday" to slot.weekday.rawValue,
        "period" to slot.period
    )

    fun decodeSlot(value: Any?): OpenChatSlot? {
        val map = value.asMap() ?: return null
        val weekday = Weekday.fromRaw(map["weekday"].asInt()) ?: return null
        val period = map["period"].asInt() ?: return null
        return OpenChatSlot(weekday, period)
    }

    // MARK: - NotificationSettings

    fun encodeNotificationSettings(s: NotificationSettings): Map<String, Any?> = mapOf(
        "notifyAllPosts" to s.notifyAllPosts,
        "notifySameDayFreePeriod" to s.notifySameDayFreePeriod,
        "notifyGuerrillaIfFree" to s.notifyGuerrillaIfFree
    )

    fun decodeNotificationSettings(value: Any?): NotificationSettings? {
        val map = value.asMap() ?: return null
        return NotificationSettings(
            notifyAllPosts = map["notifyAllPosts"].asBool() ?: false,
            notifySameDayFreePeriod = map["notifySameDayFreePeriod"].asBool() ?: true,
            notifyGuerrillaIfFree = map["notifyGuerrillaIfFree"].asBool() ?: true
        )
    }

    // MARK: - UserProfile

    fun encodeProfile(p: UserProfile): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>(
            "nickname" to p.nickname,
            "department" to p.department,
            "bio" to p.bio
        )
        map.putIfNotNull("academicYear", p.academicYear?.rawValue)
        map.putIfNotNull("campus", p.campus?.rawValue)
        map.putIfNotNull("mbti", p.mbti?.rawValue)
        map.putIfNotNull("profileImageFilename", p.profileImageFilename)
        map.putIfNotNull("freePeriodsCount", p.freePeriodsCount)
        map.putIfNotNull("joinedChatsCount", p.joinedChatsCount)
        map.putIfNotNull("isFreePeriodsPublic", p.isFreePeriodsPublic)
        map.putIfNotNull("publicFreePeriods", p.publicFreePeriods?.map { encodeSlot(it) })
        map.putIfNotNull("notificationSettings", p.notificationSettings?.let { encodeNotificationSettings(it) })
        return map
    }

    fun decodeProfile(map: Map<String, Any?>): UserProfile? {
        val nickname = map["nickname"].asString() ?: return null
        val department = map["department"].asString() ?: return null
        val bio = map["bio"].asString() ?: return null
        return UserProfile(
            nickname = nickname,
            department = department,
            academicYear = AcademicYear.from(map["academicYear"].asString()),
            campus = Campus.from(map["campus"].asString()),
            mbti = MBTI.from(map["mbti"].asString()),
            bio = bio,
            profileImageFilename = map["profileImageFilename"].asString(),
            freePeriodsCount = map["freePeriodsCount"].asInt(),
            joinedChatsCount = map["joinedChatsCount"].asInt(),
            isFreePeriodsPublic = map["isFreePeriodsPublic"].asBool(),
            publicFreePeriods = map["publicFreePeriods"].asList()?.mapNotNull { decodeSlot(it) },
            notificationSettings = decodeNotificationSettings(map["notificationSettings"])
        )
    }

    // MARK: - MatchEvent

    fun encodeEvent(e: MatchEvent): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>(
            "id" to e.id,
            "hostId" to e.hostId,
            "hostName" to e.hostName,
            "hostDepartment" to e.hostDepartment,
            "campus" to e.campus.rawValue,
            "weekday" to e.weekday.rawValue,
            "period" to e.period,
            "periods" to e.periods,
            "genres" to e.genres.map { it.rawValue },
            "description" to e.description,
            "maxParticipants" to e.maxParticipants,
            "currentParticipants" to e.currentParticipants,
            "participantIDs" to e.participantIDs,
            "isGuerrilla" to e.isGuerrilla,
            "createdAt" to Timestamp(e.createdAt)
        )
        map.putIfNotNull("hostProfileImageFilename", e.hostProfileImageFilename)
        map.putIfNotNull("hostMBTI", e.hostMBTI?.rawValue)
        map.putIfNotNull("hostCampus", e.hostCampus?.rawValue)
        map.putIfNotNull("campuses", e.campuses?.map { it.rawValue })
        map.putIfNotNull("eventDate", e.eventDate?.let { Timestamp(it) })
        map.putIfNotNull("expireAt", e.expireAt?.let { Timestamp(it) })
        map.putIfNotNull("locationName", e.locationName)
        map.putIfNotNull("latitude", e.latitude)
        map.putIfNotNull("longitude", e.longitude)
        return map
    }

    fun decodeEvent(map: Map<String, Any?>): MatchEvent? {
        return try {
            MatchEvent(
                id = normalizeUUID(map["id"].asString() ?: return null),
                hostId = map["hostId"].asString() ?: return null,
                hostName = map["hostName"].asString() ?: return null,
                hostDepartment = map["hostDepartment"].asString() ?: return null,
                hostProfileImageFilename = map["hostProfileImageFilename"].asString(),
                hostMBTI = MBTI.from(map["hostMBTI"].asString()),
                hostCampus = Campus.from(map["hostCampus"].asString()),
                campus = Campus.from(map["campus"].asString()) ?: return null,
                campuses = map["campuses"].asList()?.mapNotNull { Campus.from(it.asString()) },
                weekday = Weekday.fromRaw(map["weekday"].asInt()) ?: return null,
                period = map["period"].asInt() ?: return null,
                periods = map["periods"].asList()?.mapNotNull { it.asInt() } ?: return null,
                genres = map["genres"].asList()?.mapNotNull { EventGenre.from(it.asString()) } ?: return null,
                description = map["description"].asString() ?: return null,
                maxParticipants = map["maxParticipants"].asInt() ?: return null,
                currentParticipants = map["currentParticipants"].asInt() ?: return null,
                participantIDs = map["participantIDs"].asList()?.mapNotNull { it.asString() } ?: return null,
                isGuerrilla = map["isGuerrilla"].asBool() ?: return null,
                createdAt = map["createdAt"].asDate() ?: return null,
                eventDate = map["eventDate"].asDate(),
                expireAt = map["expireAt"].asDate(),
                locationName = map["locationName"].asString(),
                latitude = map["latitude"].asDouble(),
                longitude = map["longitude"].asDouble()
            )
        } catch (e: Exception) {
            null
        }
    }

    // MARK: - ChatMessage

    fun encodeMessage(m: ChatMessage): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>(
            "id" to m.id,
            "text" to m.text,
            "senderId" to m.senderId,
            "senderName" to m.senderName,
            "sentAt" to Timestamp(m.sentAt)
        )
        map.putIfNotNull("isDeleted", m.isDeleted)
        return map
    }

    fun decodeMessage(value: Any?): ChatMessage? {
        val map = value.asMap() ?: return null
        return ChatMessage(
            id = normalizeUUID(map["id"].asString() ?: return null),
            text = map["text"].asString() ?: return null,
            senderId = map["senderId"].asString() ?: return null,
            senderName = map["senderName"].asString() ?: return null,
            sentAt = map["sentAt"].asDate() ?: return null,
            isDeleted = map["isDeleted"].asBool()
        )
    }

    // MARK: - ChatThread

    fun encodeThread(t: ChatThread): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>(
            "id" to t.id,
            "kind" to t.kind.rawValue,
            "participantIDs" to t.participantIDs,
            "partnerName" to t.partnerName,
            "partnerDepartment" to t.partnerDepartment,
            "subtitle" to t.subtitle,
            "messages" to t.messages.map { encodeMessage(it) },
            "createdAt" to Timestamp(t.createdAt)
        )
        map.putIfNotNull("openChatSlot", t.openChatSlot?.let { encodeSlot(it) })
        map.putIfNotNull("eventId", t.eventId)
        map.putIfNotNull("partnerMemberId", t.partnerMemberId)
        map.putIfNotNull("partnerProfileImageFilename", t.partnerProfileImageFilename)
        return map
    }

    fun decodeThread(map: Map<String, Any?>): ChatThread? {
        return ChatThread(
            id = normalizeUUID(map["id"].asString() ?: return null),
            kind = ChatThreadKind.from(map["kind"].asString()) ?: return null,
            openChatSlot = decodeSlot(map["openChatSlot"]),
            eventId = map["eventId"].asString()?.let { normalizeUUID(it) },
            participantIDs = map["participantIDs"].asList()?.mapNotNull { it.asString() } ?: return null,
            partnerMemberId = map["partnerMemberId"].asString(),
            partnerName = map["partnerName"].asString() ?: return null,
            partnerDepartment = map["partnerDepartment"].asString() ?: return null,
            partnerProfileImageFilename = map["partnerProfileImageFilename"].asString(),
            subtitle = map["subtitle"].asString() ?: return null,
            messages = map["messages"].asList()?.mapNotNull { decodeMessage(it) } ?: return null,
            createdAt = map["createdAt"].asDate() ?: return null
        )
    }
}
