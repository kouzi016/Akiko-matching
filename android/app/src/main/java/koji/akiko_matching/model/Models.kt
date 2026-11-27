package koji.akiko_matching.model

import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/** iOS の UUID().uuidString と同じ大文字表記の UUID を作る */
fun newUUID(): String = UUID.randomUUID().toString().uppercase()

/** Firestore のドキュメント ID として iOS と揃えるため UUID は常に大文字に正規化する */
fun normalizeUUID(value: String): String = value.uppercase()

enum class AppAppearance(val rawValue: String) {
    LIGHT("ライト"),
    DARK("ダーク");

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.rawValue == raw }
    }
}

// MARK: - ジャンル

enum class EventGenre(val rawValue: String, val icon: String) {
    STUDY("勉強", "book.fill"),
    PLAY("遊び", "gamecontroller.fill"),
    MEALS("食事", "fork.knife"),
    ROMANCE("恋愛", "heart.fill");

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.rawValue == raw }
    }
}

// MARK: - キャンパス

enum class Campus(val rawValue: String, val shortName: String, val centerLat: Double, val centerLon: Double) {
    HIGASHI_HIROSHIMA("東広島キャンパス", "東広島", 34.405, 132.715),
    KASUMI("霞キャンパス", "霞", 34.380, 132.478),
    HIGASHI_SENDA("東千田キャンパス", "東千田", 34.381, 132.457);

    /** マップのキャンパスショートカットでの表示範囲 */
    val defaultMapSpanMeters: Double
        get() = if (this == HIGASHI_HIROSHIMA) 2200.0 else 900.0

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.rawValue == raw }
    }
}

private fun jpFormatter(pattern: String) = SimpleDateFormat(pattern, Locale.JAPAN)

sealed class EventDateFilter {
    data object Today : EventDateFilter()
    data class Specific(val date: Date) : EventDateFilter()
    data object All : EventDateFilter()

    val label: String
        get() = when (this) {
            Today -> "本日"
            is Specific -> jpFormatter("M/d(E)").format(date)
            All -> "すべての日付"
        }
}

enum class EventAvailabilityFilter(val rawValue: String) {
    MATCHING("空きコマ一致"),
    ALL("すべて")
}

sealed class EventCampusFilter {
    data object MyCampus : EventCampusFilter()
    data class ForCampus(val campus: Campus) : EventCampusFilter()
    data object All : EventCampusFilter()

    val id: String
        get() = when (this) {
            MyCampus -> "myCampus"
            is ForCampus -> campus.rawValue
            All -> "all"
        }

    fun label(): String = when (this) {
        MyCampus -> "自分のキャンパス"
        is ForCampus -> campus.shortName
        All -> "すべて"
    }
}

// MARK: - MBTI

enum class MBTI {
    INTJ, INTP, ENTJ, ENTP,
    INFJ, INFP, ENFJ, ENFP,
    ISTJ, ISFJ, ESTJ, ESFJ,
    ISTP, ISFP, ESTP, ESFP;

    val rawValue: String get() = name

    // 簡易的な相性判定
    fun isHighlyCompatible(other: MBTI?): Boolean {
        if (other == null) return false
        val partners = when (this) {
            INTJ -> listOf(ESFJ, ENTP, INFJ)
            INTP -> listOf(ENTJ, ESTJ, ENFJ)
            ENTJ -> listOf(INTP, ISFJ, ISTP)
            ENTP -> listOf(INFJ, INTJ, ISFP)
            INFJ -> listOf(ENTP, ENFP, ENTJ)
            INFP -> listOf(ENFJ, ENTJ, ESTP)
            ENFJ -> listOf(INTP, ISTJ, ISFP)
            ENFP -> listOf(ISTP, INFJ, ESFP)
            ISTJ -> listOf(ESFJ, ESTJ, ENFJ)
            ISFJ -> listOf(ENTJ, ESFJ, ESTP)
            ESTJ -> listOf(ISTJ, INTP, ISFP)
            ESFJ -> listOf(ISFJ, ISTJ, INTJ)
            ISTP -> listOf(ENFP, ENTJ, ESTP)
            ISFP -> listOf(ENTP, ENFJ, ESTJ)
            ESTP -> listOf(ISFJ, ISTJ, INFP)
            ESFP -> listOf(ENFP, ISTJ, ENTJ)
        }
        return other in partners
    }

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.name == raw }
    }
}

// MARK: - 学部

enum class Faculty(val rawValue: String) {
    INTEGRATED_SCIENCES("総合科学部"),
    LITERATURE("文学部"),
    EDUCATION("教育学部"),
    LAW("法学部"),
    ECONOMICS("経済学部"),
    SCIENCE("理学部"),
    MEDICINE("医学部"),
    DENTISTRY("歯学部"),
    PHARMACY("薬学部"),
    ENGINEERING("工学部"),
    BIOPRODUCTION("生物生産学部"),
    INFORMATICS("情報科学部"),

    // 大学院
    GRAD_HUMANITIES_SOCIAL_SCIENCES("人間社会科学研究科"),
    GRAD_ADVANCED_SCIENCE_ENGINEERING("先進理工系科学研究科"),
    GRAD_INTEGRATED_LIFE_SCIENCES("統合生命科学研究科"),
    GRAD_BIOMEDICAL_HEALTH_SCIENCES("医系科学研究科"),
    GRAD_SMART_SOCIETY("スマート社会実践科学環"),
    GRAD_OTHER("その他（大学院）");

    companion object {
        fun from(departmentName: String?) = entries.firstOrNull { it.rawValue == departmentName }
    }
}

// MARK: - 学年

enum class AcademicYear(val rawValue: String) {
    B1("学部1年"), B2("学部2年"), B3("学部3年"), B4("学部4年"),
    M1("修士1年"), M2("修士2年"),
    D1("博士1年"), D2("博士2年"), D3("博士3年"),
    OTHER("その他");

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.rawValue == raw }
    }
}

// MARK: - 曜日（月〜金）。rawValue は iOS の Calendar.weekday と同じ（日曜=1）

enum class Weekday(val rawValue: Int, val shortName: String, val fullName: String, val englishName: String) {
    MONDAY(2, "月", "月曜日", "Monday"),
    TUESDAY(3, "火", "火曜日", "Tuesday"),
    WEDNESDAY(4, "水", "水曜日", "Wednesday"),
    THURSDAY(5, "木", "木曜日", "Thursday"),
    FRIDAY(6, "金", "金曜日", "Friday");

    companion object {
        fun fromRaw(raw: Int?) = entries.firstOrNull { it.rawValue == raw }

        fun from(date: Date = Date()): Weekday? {
            val cal = Calendar.getInstance().apply { time = date }
            return fromRaw(cal.get(Calendar.DAY_OF_WEEK))
        }
    }
}

// MARK: - 空きコマ

data class FreePeriod(val weekday: Weekday, val period: Int) {
    val id: String get() = "${weekday.rawValue}-$period"
}

// MARK: - オープンチャット枠（空きコマ単位）

data class OpenChatSlot(val weekday: Weekday, val period: Int) {
    constructor(freePeriod: FreePeriod) : this(freePeriod.weekday, freePeriod.period)

    val id: String get() = "${weekday.rawValue}-$period"
    val displayTitle: String get() = "${weekday.fullName} ${period}限"
    val shortTitle: String get() = "${weekday.shortName}${period}限"
}

data class NotificationSettings(
    val notifyAllPosts: Boolean = false,
    val notifySameDayFreePeriod: Boolean = true,
    val notifyGuerrillaIfFree: Boolean = true
)

// MARK: - プロフィール

data class UserProfile(
    val nickname: String = "",
    val department: String = "",
    val academicYear: AcademicYear? = null,
    val campus: Campus? = null,
    val mbti: MBTI? = null,
    val bio: String = "",
    val profileImageFilename: String? = null,

    // 統計と公開設定
    val freePeriodsCount: Int? = null,
    val joinedChatsCount: Int? = null,
    val isFreePeriodsPublic: Boolean? = null,
    val publicFreePeriods: List<OpenChatSlot>? = null,

    // 通知設定
    val notificationSettings: NotificationSettings? = null
) {
    val faculty: Faculty? get() = Faculty.from(department)

    val isComplete: Boolean get() = nickname.isNotBlank() && campus != null

    companion object {
        val empty = UserProfile(notificationSettings = NotificationSettings())
    }
}

// MARK: - 募集イベント

data class MatchEvent(
    val id: String,
    val hostId: String,
    val hostName: String,
    val hostDepartment: String,
    val hostProfileImageFilename: String?,
    val hostMBTI: MBTI?,
    val hostCampus: Campus? = null,
    val campus: Campus,
    val campuses: List<Campus>? = null,
    val weekday: Weekday,
    val period: Int, // 互換性のため残す（最初の1コマ目）
    val periods: List<Int> = emptyList(), // 最大2つまで保存
    val genres: List<EventGenre>,
    val description: String,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val participantIDs: List<String> = emptyList(),
    val isGuerrilla: Boolean,
    val createdAt: Date,
    val eventDate: Date? = null,
    val expireAt: Date? = null,

    // 場所情報
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val isFull: Boolean get() = currentParticipants >= maxParticipants

    val primaryGenre: EventGenre get() = genres.firstOrNull() ?: EventGenre.STUDY

    val periodLabel: String
        get() {
            if (isGuerrilla) return "今から1時間!"
            return if (periods.size > 1) {
                periods.sorted().joinToString("・") { "${it}限" }
            } else {
                "${period}限"
            }
        }

    val scheduleLabel: String
        get() {
            if (isGuerrilla) return "ゲリラ募集"
            if (eventDate != null) {
                return "${jpFormatter("M/d(E)").format(eventDate)} $periodLabel"
            }
            return "${weekday.fullName} $periodLabel"
        }

    val openChatSlot: OpenChatSlot get() = OpenChatSlot(weekday, period)
}

// MARK: - チャット

enum class ChatThreadKind(val rawValue: String) {
    GROUP("group"),
    EVENT_GROUP("eventGroup");

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.rawValue == raw }
    }
}

enum class ChatFilter(val rawValue: String) {
    ALL("すべて"),
    OPEN_CHAT("空きコマ"),
    EVENT("募集")
}

const val LOCAL_USER_ID = "local-user"

fun currentUserId(): String = FirebaseAuth.getInstance().currentUser?.uid ?: LOCAL_USER_ID

data class ChatMessage(
    val id: String = newUUID(),
    val text: String,
    val senderId: String,
    val senderName: String,
    val sentAt: Date = Date(),
    val isDeleted: Boolean? = false
) {
    val isFromMe: Boolean get() = senderId == currentUserId()
}

data class ChatThread(
    val id: String,
    val kind: ChatThreadKind,
    val openChatSlot: OpenChatSlot?,
    val eventId: String?,
    val participantIDs: List<String> = emptyList(),
    val partnerMemberId: String?,
    val partnerName: String,
    val partnerDepartment: String,
    val partnerProfileImageFilename: String?,
    val subtitle: String,
    val messages: List<ChatMessage>,
    val createdAt: Date
) {
    val displayTitle: String
        get() = when (kind) {
            ChatThreadKind.GROUP -> openChatSlot?.let { "${it.displayTitle} オープンチャット" } ?: "グループチャット"
            ChatThreadKind.EVENT_GROUP -> subtitle // イベントの募集タイトルなどを表示
        }

    val lastMessagePreview: String
        get() {
            val last = messages.lastOrNull() ?: return "グループで話しましょう"
            if (!last.isFromMe) return "${last.senderName}: ${last.text}"
            return last.text
        }

    val lastMessageDate: Date get() = messages.lastOrNull()?.sentAt ?: createdAt

    val iconName: String get() = if (kind == ChatThreadKind.GROUP) "person.3.fill" else "person.2.fill"
}

// MARK: - 日付ユーティリティ（iOS の Calendar.current 相当）

object DateUtil {
    fun startOfDay(date: Date): Date = Calendar.getInstance().apply {
        time = date
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.time

    fun isSameDay(a: Date, b: Date): Boolean = startOfDay(a) == startOfDay(b)

    fun isToday(date: Date): Boolean = isSameDay(date, Date())

    fun isYesterday(date: Date): Boolean {
        val y = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time
        return isSameDay(date, y)
    }

    fun isSameYear(a: Date, b: Date): Boolean {
        val ca = Calendar.getInstance().apply { time = a }
        val cb = Calendar.getInstance().apply { time = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR)
    }

    /** 指定日の 23:59:59 */
    fun endOfDay(date: Date): Date = Calendar.getInstance().apply {
        time = date
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 0)
    }.time

    fun format(date: Date, pattern: String): String = jpFormatter(pattern).format(date)
}
