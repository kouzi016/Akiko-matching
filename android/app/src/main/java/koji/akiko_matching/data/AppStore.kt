package koji.akiko_matching.data

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import koji.akiko_matching.model.AcademicYear
import koji.akiko_matching.model.AppAppearance
import koji.akiko_matching.model.Campus
import koji.akiko_matching.model.ChatFilter
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.ChatThreadKind
import koji.akiko_matching.model.DateUtil
import koji.akiko_matching.model.EventAvailabilityFilter
import koji.akiko_matching.model.EventCampusFilter
import koji.akiko_matching.model.EventDateFilter
import koji.akiko_matching.model.EventGenre
import koji.akiko_matching.model.Faculty
import koji.akiko_matching.model.FreePeriod
import koji.akiko_matching.model.LOCAL_USER_ID
import koji.akiko_matching.model.MBTI
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.NotificationSettings
import koji.akiko_matching.model.OpenChatSlot
import koji.akiko_matching.model.UserProfile
import koji.akiko_matching.model.Weekday
import koji.akiko_matching.model.newUUID
import koji.akiko_matching.notify.Notifier
import java.util.Date

/** iOS 版 AppStore（@Observable）の移植。Compose の State で UI に反映する */
object AppStore {
    private const val TAG = "AppStore"

    private object Keys {
        const val PROFILE = "userProfile"
        const val FREE_PERIODS = "freePeriods"
        const val CHAT_THREADS = "chatThreadsV2"
        const val HIDDEN_CHAT_THREAD_IDS = "hiddenChatThreadIDs"
        const val JOINED_OPEN_CHAT_SLOTS = "joinedOpenChatSlots"
        const val HAS_COMPLETED_ONBOARDING = "hasCompletedOnboarding"
        const val LAST_READ_AT = "lastReadAt"
        const val BLOCKED_USER_IDS = "blockedUserIDs"
        const val MUTED_CHAT_THREAD_IDS = "mutedChatThreadIDs"
        const val PINNED_CHAT_THREAD_IDS = "pinnedChatThreadIDs"
        const val APP_APPEARANCE = "appAppearance"
        const val GUERRILLA_EFFECT_ENABLED = "isGuerrillaEffectEnabled"
        const val HIDE_GUERRILLA_EFFECT_DATE = "hideGuerrillaEffectDate"
        const val SEEN_GUERRILLA_IDS = "seenGuerrillaEffectEventIDs"
    }

    // MARK: - 永続化される状態

    private var _profile by mutableStateOf(UserProfile.empty)
    var profile: UserProfile
        get() = _profile
        set(value) {
            _profile = value
            LocalStore.setMap(Keys.PROFILE, FirestoreCodec.encodeProfile(value))
            UserService.saveProfile(value) { error ->
                if (error != null) Log.w(TAG, "Failed to sync profile to Firestore: $error")
            }
        }

    private var _freePeriods by mutableStateOf(setOf<FreePeriod>())
    var freePeriods: Set<FreePeriod>
        get() = _freePeriods
        set(value) {
            _freePeriods = value
            LocalStore.setStringList(Keys.FREE_PERIODS, value.map { it.id })
            syncStatsToProfile()
        }

    private var _chatThreads by mutableStateOf(listOf<ChatThread>())
    var chatThreads: List<ChatThread>
        get() = _chatThreads
        set(value) {
            _chatThreads = value
            LocalStore.setMapList(Keys.CHAT_THREADS, value.map { FirestoreCodec.encodeThread(it) })
        }

    private var hiddenChatThreadIDs by mutableStateOf(setOf<String>())
    private var mutedChatThreadIDs by mutableStateOf(setOf<String>())
    private var pinnedChatThreadIDs by mutableStateOf(setOf<String>())

    private var _blockedUserIDs by mutableStateOf(setOf<String>())
    val blockedUserIDs: Set<String> get() = _blockedUserIDs
    private fun setBlockedUserIDs(value: Set<String>) {
        _blockedUserIDs = value
        LocalStore.setStringList(Keys.BLOCKED_USER_IDS, value)
        syncBlocksToFirestore()
    }

    var blockedByIDs by mutableStateOf(setOf<String>())
        private set

    private var lastReadAt by mutableStateOf(mapOf<String, Date>())

    private var _appAppearance by mutableStateOf(AppAppearance.LIGHT)
    var appAppearance: AppAppearance
        get() = _appAppearance
        set(value) {
            _appAppearance = value
            LocalStore.setString(Keys.APP_APPEARANCE, value.rawValue)
        }

    private var _joinedOpenChatSlotIDs by mutableStateOf(setOf<String>())
    private var joinedOpenChatSlotIDs: Set<String>
        get() = _joinedOpenChatSlotIDs
        set(value) {
            _joinedOpenChatSlotIDs = value
            LocalStore.setStringList(Keys.JOINED_OPEN_CHAT_SLOTS, value)
            syncStatsToProfile()
        }

    private var _hasCompletedOnboarding by mutableStateOf(false)
    var hasCompletedOnboarding: Boolean
        get() = _hasCompletedOnboarding
        set(value) {
            _hasCompletedOnboarding = value
            LocalStore.setBool(Keys.HAS_COMPLETED_ONBOARDING, value)
        }

    // ゲリラ確定演出（iOS の @AppStorage 相当）
    private var _isGuerrillaEffectEnabled by mutableStateOf(true)
    var isGuerrillaEffectEnabled: Boolean
        get() = _isGuerrillaEffectEnabled
        set(value) {
            _isGuerrillaEffectEnabled = value
            LocalStore.setBool(Keys.GUERRILLA_EFFECT_ENABLED, value)
        }

    private var _hideGuerrillaEffectDate by mutableStateOf("")
    var hideGuerrillaEffectDate: String
        get() = _hideGuerrillaEffectDate
        set(value) {
            _hideGuerrillaEffectDate = value
            LocalStore.setString(Keys.HIDE_GUERRILLA_EFFECT_DATE, value)
        }

    var seenGuerrillaIDs: Set<String>
        get() = LocalStore.getStringList(Keys.SEEN_GUERRILLA_IDS).toSet()
        set(value) = LocalStore.setStringList(Keys.SEEN_GUERRILLA_IDS, value)

    // MARK: - Navigation State

    var selectedTab by mutableIntStateOf(0)
    var selectedMapLat by mutableStateOf<Double?>(null)
    var selectedMapLon by mutableStateOf<Double?>(null)
    var homeScrollToTopTrigger by mutableStateOf(newUUID())
    var recruitingScrollToTopTrigger by mutableStateOf(newUUID())
    var isTabBarHidden by mutableStateOf(false)

    /** 通知などで外部から特定のチャットを開くための状態 */
    var activeChatThread by mutableStateOf<ChatThread?>(null)

    var firestoreEvents by mutableStateOf(listOf<MatchEvent>())

    private var blockListener: ListenerRegistration? = null

    val totalUnreadCount: Int
        get() = visibleChatThreads().sumOf { unreadCount(it) }

    fun load() {
        _hasCompletedOnboarding = LocalStore.getBool(Keys.HAS_COMPLETED_ONBOARDING)
        _profile = LocalStore.getMap(Keys.PROFILE)?.let { FirestoreCodec.decodeProfile(it) } ?: UserProfile.empty
        _freePeriods = LocalStore.getStringList(Keys.FREE_PERIODS).mapNotNull { parseFreePeriod(it) }.toSet()
        _chatThreads = LocalStore.getMapList(Keys.CHAT_THREADS).mapNotNull { FirestoreCodec.decodeThread(it) }
        hiddenChatThreadIDs = LocalStore.getStringList(Keys.HIDDEN_CHAT_THREAD_IDS).toSet()
        mutedChatThreadIDs = LocalStore.getStringList(Keys.MUTED_CHAT_THREAD_IDS).toSet()
        pinnedChatThreadIDs = LocalStore.getStringList(Keys.PINNED_CHAT_THREAD_IDS).toSet()
        _joinedOpenChatSlotIDs = LocalStore.getStringList(Keys.JOINED_OPEN_CHAT_SLOTS).toSet()
        _blockedUserIDs = LocalStore.getStringList(Keys.BLOCKED_USER_IDS).toSet()
        _appAppearance = AppAppearance.from(LocalStore.getString(Keys.APP_APPEARANCE)) ?: AppAppearance.LIGHT
        _isGuerrillaEffectEnabled = LocalStore.getBool(Keys.GUERRILLA_EFFECT_ENABLED, true)
        _hideGuerrillaEffectDate = LocalStore.getString(Keys.HIDE_GUERRILLA_EFFECT_DATE) ?: ""
        lastReadAt = LocalStore.getMap(Keys.LAST_READ_AT)
            ?.mapNotNull { (k, v) -> (v as? Number)?.let { k to Date(it.toLong()) } }
            ?.toMap() ?: emptyMap()
    }

    private fun parseFreePeriod(id: String): FreePeriod? {
        val parts = id.split("-")
        if (parts.size != 2) return null
        val weekday = Weekday.fromRaw(parts[0].toIntOrNull()) ?: return null
        val period = parts[1].toIntOrNull() ?: return null
        return FreePeriod(weekday, period)
    }

    private fun saveIdSet(key: String, value: Set<String>) = LocalStore.setStringList(key, value)

    fun setupFirestore() {
        // Firestore からのイベント取得開始
        FirestoreManager.listenToEvents { events, added ->
            firestoreEvents = events
            processAddedEventsForNotifications(added)
        }

        ChatManager.listenToThreads(shouldNotify = { !isChatMuted(it.id) }) { threads ->
            chatThreads = threads.sortedByDescending { it.createdAt }
            syncJoinedOpenChatSlots(threads)
        }

        setupBlockListener()
        syncBlocksToFirestore()
    }

    fun stopFirestore() {
        FirestoreManager.stopListening()
        ChatManager.stopListeningToThreads()
        blockListener?.remove()
        blockListener = null
    }

    private fun setupBlockListener() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        blockListener?.remove()
        blockListener = FirebaseFirestore.getInstance().collection("user_blocks")
            .whereEqualTo("blockedId", uid)
            .addSnapshotListener { snapshot, _ ->
                val docs = snapshot?.documents ?: return@addSnapshotListener
                blockedByIDs = docs.mapNotNull { it.getString("blockerId") }.toSet()
            }
    }

    private fun syncBlocksToFirestore() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (_blockedUserIDs.isEmpty()) return
        val db = FirebaseFirestore.getInstance()
        val batch = db.batch()
        for (blockedId in _blockedUserIDs) {
            val ref = db.collection("user_blocks").document("${uid}_$blockedId")
            batch.set(ref, mapOf(
                "blockerId" to uid,
                "blockedId" to blockedId,
                "timestamp" to FieldValue.serverTimestamp()
            ))
        }
        batch.commit()
    }

    // MARK: - オンボーディング

    fun completeOnboarding(
        nickname: String,
        academicYear: AcademicYear?,
        faculty: Faculty?,
        campus: Campus?,
        mbti: MBTI?,
        bio: String,
        imageData: ByteArray?,
        freePeriods: Set<FreePeriod>,
        notificationSettings: NotificationSettings? = null
    ) {
        var p = profile.copy(
            nickname = nickname.trim(),
            academicYear = academicYear,
            department = faculty?.rawValue ?: "",
            campus = campus,
            mbti = mbti,
            bio = bio.trim()
        )
        if (notificationSettings != null) p = p.copy(notificationSettings = notificationSettings)
        profile = p

        if (imageData != null) setProfileImage(imageData)

        this.freePeriods = freePeriods
        hasCompletedOnboarding = true
    }

    // MARK: - 表示名

    val myDisplayName: String
        get() = profile.nickname.trim().ifEmpty { "あなた" }

    val myDepartment: String
        get() = profile.department.ifEmpty { Faculty.INFORMATICS.rawValue }

    // MARK: - 全募集

    val allEvents: List<MatchEvent>
        get() {
            val myMbti = profile.mbti
            return firestoreEvents
                .filter { !blockedUserIDs.contains(it.hostId) && !blockedByIDs.contains(it.hostId) }
                .filter { isEventCurrentlyVisible(it) }
                .sortedWith { e1, e2 ->
                    if (e1.isGuerrilla != e2.isGuerrilla) return@sortedWith if (e1.isGuerrilla) -1 else 1
                    val m1 = e1.hostMBTI?.isHighlyCompatible(myMbti) ?: false
                    val m2 = e2.hostMBTI?.isHighlyCompatible(myMbti) ?: false
                    if (m1 != m2) return@sortedWith if (m1) -1 else 1
                    e2.createdAt.compareTo(e1.createdAt)
                }
        }

    fun filteredEvents(
        genreFilter: EventGenre? = null,
        dateFilter: EventDateFilter = EventDateFilter.All,
        availabilityFilter: EventAvailabilityFilter = EventAvailabilityFilter.ALL,
        campusFilter: EventCampusFilter = EventCampusFilter.All,
        referenceDate: Date = Date()
    ): List<MatchEvent> = allEvents.filter { event ->
        eventMatchesGenre(event, genreFilter) &&
            eventMatchesDate(event, dateFilter, referenceDate) &&
            eventMatchesAvailability(event, availabilityFilter) &&
            eventMatchesCampus(event, campusFilter)
    }

    /** ホーム用：今日の日付 × 今日登録している空きコマと一致する募集（＋ゲリラ募集） */
    fun eventsMatchingTodayFreeSlots(genreFilter: EventGenre? = null, date: Date = Date()) = filteredEvents(
        genreFilter = genreFilter,
        dateFilter = EventDateFilter.Today,
        availabilityFilter = EventAvailabilityFilter.MATCHING,
        campusFilter = EventCampusFilter.MyCampus,
        referenceDate = date
    )

    fun isEventCurrentlyVisible(event: MatchEvent, now: Date = Date()): Boolean {
        if (event.expireAt != null && event.expireAt < now) return false
        if (event.isGuerrilla || event.eventDate == null) return true
        return DateUtil.startOfDay(event.eventDate) >= DateUtil.startOfDay(now)
    }

    private fun eventOccurs(event: MatchEvent, date: Date): Boolean {
        if (event.eventDate != null) return DateUtil.isSameDay(event.eventDate, date)
        return event.weekday == Weekday.from(date)
    }

    private fun eventPeriods(event: MatchEvent): List<Int> =
        event.periods.ifEmpty { listOf(event.period) }

    private fun eventMatchesGenre(event: MatchEvent, genreFilter: EventGenre?): Boolean =
        genreFilter == null || event.genres.contains(genreFilter)

    private fun eventMatchesDate(event: MatchEvent, filter: EventDateFilter, referenceDate: Date): Boolean {
        if (event.isGuerrilla) {
            return when (filter) {
                EventDateFilter.Today, EventDateFilter.All -> true
                is EventDateFilter.Specific -> DateUtil.isSameDay(filter.date, referenceDate)
            }
        }
        return when (filter) {
            EventDateFilter.Today -> eventOccurs(event, referenceDate)
            is EventDateFilter.Specific -> eventOccurs(event, filter.date)
            EventDateFilter.All -> true
        }
    }

    fun eventMatchesAvailability(event: MatchEvent, filter: EventAvailabilityFilter): Boolean {
        if (filter != EventAvailabilityFilter.MATCHING) return true
        if (event.isGuerrilla) return true
        if (freePeriods.isEmpty()) return false
        return eventPeriods(event).all { freePeriods.contains(FreePeriod(event.weekday, it)) }
    }

    private fun eventMatchesCampus(event: MatchEvent, filter: EventCampusFilter): Boolean = when (filter) {
        EventCampusFilter.MyCampus -> profile.campus?.let { eventCampusList(event).contains(it) } ?: true
        is EventCampusFilter.ForCampus -> eventCampusList(event).contains(filter.campus)
        EventCampusFilter.All -> true
    }

    private fun eventCampusList(event: MatchEvent): List<Campus> =
        event.campuses?.takeIf { it.isNotEmpty() } ?: listOf(event.campus)

    // MARK: - 空きコマ

    fun isFree(weekday: Weekday, period: Int) = freePeriods.contains(FreePeriod(weekday, period))

    fun toggleFreePeriod(weekday: Weekday, period: Int) {
        val slot = FreePeriod(weekday, period)
        if (freePeriods.contains(slot)) {
            freePeriods = freePeriods - slot
            joinedOpenChatSlotIDs = joinedOpenChatSlotIDs - OpenChatSlot(slot).id
        } else {
            freePeriods = freePeriods + slot
        }
    }

    fun freePeriods(weekday: Weekday): List<Int> =
        freePeriods.filter { it.weekday == weekday }.map { it.period }.sorted()

    // MARK: - Notifications

    private fun processAddedEventsForNotifications(added: List<MatchEvent>) {
        val settings = profile.notificationSettings ?: NotificationSettings()
        val now = Date()
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: LOCAL_USER_ID

        for (event in added) {
            // 自分が投稿したものは通知しない
            if (event.hostId == uid) continue
            // 投稿から1分以上経過しているもの（過去データの初回読み込み等）は通知しない
            if (now.time - event.createdAt.time > 60_000) continue

            var body: String? = null
            if (settings.notifyAllPosts) {
                body = "新しい募集が追加されました！"
            } else if (event.isGuerrilla && settings.notifyGuerrillaIfFree) {
                // 「今日の自分の空きコマがあるか」で判定
                val today = Weekday.from()
                if (today != null && freePeriods.any { it.weekday == today }) {
                    body = "ゲリラ募集があります！今すぐ参加しませんか？"
                }
            } else if (settings.notifySameDayFreePeriod) {
                // 今日の自分の空きコマと同じ募集か
                val today = Weekday.from()
                if (today != null && event.weekday == today) {
                    val myPeriods = freePeriods.filter { it.weekday == today }.map { it.period }
                    if (eventPeriods(event).any { myPeriods.contains(it) }) {
                        body = "あなたの空きコマで新しい募集があります！"
                    }
                }
            }

            if (body != null) Notifier.showEvent(event, body)
        }
    }

    // MARK: - 募集投稿

    fun postEvent(
        eventDate: Date?,
        weekday: Weekday,
        periods: List<Int>,
        genres: List<EventGenre>,
        description: String,
        maxParticipants: Int,
        isGuerrilla: Boolean,
        eventCampus: Campus? = null,
        eventCampuses: List<Campus>? = null,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        completion: (Exception?) -> Unit = {}
    ) {
        val expireAt: Date? = when {
            isGuerrilla -> Date(System.currentTimeMillis() + 60 * 60 * 1000)
            // イベント日の23:59:59を期限とする
            eventDate != null -> DateUtil.endOfDay(eventDate)
            else -> null
        }

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: LOCAL_USER_ID

        val event = MatchEvent(
            id = newUUID(),
            hostId = uid,
            hostName = myDisplayName,
            hostDepartment = myDepartment,
            hostProfileImageFilename = profile.profileImageFilename,
            hostMBTI = profile.mbti,
            hostCampus = profile.campus,
            campus = eventCampus ?: profile.campus ?: Campus.HIGASHI_HIROSHIMA,
            campuses = eventCampuses,
            weekday = weekday,
            period = periods.firstOrNull() ?: 1,
            periods = periods,
            genres = genres.ifEmpty { listOf(EventGenre.STUDY) },
            description = description,
            maxParticipants = maxParticipants,
            currentParticipants = 1,
            participantIDs = listOf(uid),
            isGuerrilla = isGuerrilla,
            createdAt = Date(),
            eventDate = eventDate,
            expireAt = expireAt,
            locationName = locationName,
            latitude = latitude,
            longitude = longitude
        )

        FirestoreManager.postEvent(event) { error ->
            if (error != null) Log.w(TAG, "Error posting event: $error")
            completion(error)
        }
    }

    // MARK: - オープンチャット

    /** 参加可能な枠（自分の空きコマ） */
    val joinableOpenChatSlots: List<OpenChatSlot>
        get() = freePeriods.map { OpenChatSlot(it) }
            .sortedWith(compareBy({ it.weekday.rawValue }, { it.period }))

    fun isJoinedOpenChat(slot: OpenChatSlot) = joinedOpenChatSlotIDs.contains(slot.id)

    fun joinOpenChat(slot: OpenChatSlot, completion: (ChatThread?) -> Unit) {
        if (!freePeriods.contains(FreePeriod(slot.weekday, slot.period))) {
            completion(null)
            return
        }
        joinedOpenChatSlotIDs = joinedOpenChatSlotIDs + slot.id
        ChatManager.joinOpenChat(slot) { thread, _ -> completion(thread) }
    }

    fun leaveOpenChat(slot: OpenChatSlot) {
        joinedOpenChatSlotIDs = joinedOpenChatSlotIDs - slot.id
        val thread = chatThreads.firstOrNull { it.kind == ChatThreadKind.GROUP && it.openChatSlot == slot }
        if (thread != null) {
            ChatManager.leaveChat(thread.id) {}
            chatThreads = chatThreads.filter { it.id != thread.id }
        }
    }

    private fun syncJoinedOpenChatSlots(threads: List<ChatThread>) {
        val joined = threads.mapNotNull { if (it.kind == ChatThreadKind.GROUP) it.openChatSlot?.id else null }.toSet()
        if (joinedOpenChatSlotIDs != joined) joinedOpenChatSlotIDs = joined
    }

    // MARK: - イベントグループチャット

    fun joinEventChat(event: MatchEvent, completion: (ChatThread?) -> Unit) {
        // Firestore 上で参加処理を行う
        FirestoreManager.joinEvent(event.id) { error ->
            if (error != null) {
                Log.w(TAG, "Error joining event: $error")
                completion(null)
                return@joinEvent
            }
            // チャットスレッドに参加・作成
            ChatManager.joinEventChat(event) { thread, _ -> completion(thread) }
        }
    }

    // MARK: - チャット一覧

    fun visibleChatThreads(filter: ChatFilter = ChatFilter.ALL): List<ChatThread> {
        val pinned = pinnedChatThreadIDs
        val visible = chatThreads
            .filter { !hiddenChatThreadIDs.contains(it.id) }
            .filter { thread ->
                val slot = thread.openChatSlot
                if (thread.kind == ChatThreadKind.GROUP && slot != null) isJoinedOpenChat(slot) else true
            }
            .sortedWith { l, r ->
                val lp = pinned.contains(l.id)
                val rp = pinned.contains(r.id)
                if (lp != rp) return@sortedWith if (lp) -1 else 1
                r.lastMessageDate.compareTo(l.lastMessageDate)
            }

        return when (filter) {
            ChatFilter.ALL -> visible
            ChatFilter.OPEN_CHAT -> visible.filter { it.kind == ChatThreadKind.GROUP }
            ChatFilter.EVENT -> visible.filter { it.kind == ChatThreadKind.EVENT_GROUP }
        }
    }

    fun thread(id: String): ChatThread? = chatThreads.firstOrNull { it.id == id }

    fun sendMessage(threadID: String, text: String) {
        if (chatThreads.none { it.id == threadID }) return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        ChatManager.sendMessage(threadID, trimmed, myDisplayName)
    }

    fun unsendMessage(threadID: String, messageID: String) {
        ChatManager.unsendMessage(threadID, messageID)
    }

    fun hideChatThread(id: String) {
        hiddenChatThreadIDs = hiddenChatThreadIDs + id
        pinnedChatThreadIDs = pinnedChatThreadIDs - id
        mutedChatThreadIDs = mutedChatThreadIDs - id
        saveIdSet(Keys.HIDDEN_CHAT_THREAD_IDS, hiddenChatThreadIDs)
        saveIdSet(Keys.PINNED_CHAT_THREAD_IDS, pinnedChatThreadIDs)
        saveIdSet(Keys.MUTED_CHAT_THREAD_IDS, mutedChatThreadIDs)
    }

    fun isChatMuted(threadID: String) = mutedChatThreadIDs.contains(threadID)

    fun toggleChatMute(threadID: String) {
        mutedChatThreadIDs = if (isChatMuted(threadID)) mutedChatThreadIDs - threadID else mutedChatThreadIDs + threadID
        saveIdSet(Keys.MUTED_CHAT_THREAD_IDS, mutedChatThreadIDs)
    }

    fun isChatPinned(threadID: String) = pinnedChatThreadIDs.contains(threadID)

    fun toggleChatPin(threadID: String) {
        pinnedChatThreadIDs = if (isChatPinned(threadID)) pinnedChatThreadIDs - threadID else pinnedChatThreadIDs + threadID
        saveIdSet(Keys.PINNED_CHAT_THREAD_IDS, pinnedChatThreadIDs)
    }

    fun leaveChat(threadID: String) {
        chatThreads.firstOrNull { it.id == threadID }?.eventId?.let { eventId ->
            FirestoreManager.leaveEvent(eventId) {}
        }
        ChatManager.leaveChat(threadID) {}
        chatThreads = chatThreads.filter { it.id != threadID }
        mutedChatThreadIDs = mutedChatThreadIDs - threadID
        pinnedChatThreadIDs = pinnedChatThreadIDs - threadID
        saveIdSet(Keys.MUTED_CHAT_THREAD_IDS, mutedChatThreadIDs)
        saveIdSet(Keys.PINNED_CHAT_THREAD_IDS, pinnedChatThreadIDs)
    }

    fun blockUser(id: String) {
        setBlockedUserIDs(blockedUserIDs + id)
    }

    fun unblockUser(id: String) {
        setBlockedUserIDs(blockedUserIDs - id)
        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
            FirebaseFirestore.getInstance().collection("user_blocks").document("${uid}_$id").delete()
        }
    }

    fun reportUser(id: String, reason: String, completion: (Exception?) -> Unit) {
        FirestoreManager.submitUserReport(id, reason, completion)
    }

    fun markThreadAsRead(id: String) {
        lastReadAt = lastReadAt + (id to Date())
        LocalStore.setMap(Keys.LAST_READ_AT, lastReadAt.mapValues { it.value.time })
    }

    fun unreadCount(thread: ChatThread): Int {
        val lastRead = lastReadAt[thread.id] ?: Date(0)
        return thread.messages.count { !it.isFromMe && it.sentAt > lastRead }
    }

    // MARK: - プロフィール画像

    fun setProfileImage(data: ByteArray) {
        profile.profileImageFilename?.let { ProfileImageStore.delete(it) }
        profile = profile.copy(profileImageFilename = ProfileImageStore.save(data))
    }

    fun removeProfileImage() {
        ProfileImageStore.delete(profile.profileImageFilename)
        profile = profile.copy(profileImageFilename = null)
    }

    // MARK: - Stats Sync

    fun syncStatsToProfile() {
        var updated = profile.copy(
            freePeriodsCount = freePeriods.size,
            joinedChatsCount = joinedOpenChatSlotIDs.size
        )
        updated = if (updated.isFreePeriodsPublic == true) {
            updated.copy(publicFreePeriods = freePeriods.map { OpenChatSlot(it) })
        } else {
            updated.copy(publicFreePeriods = null)
        }
        profile = updated
    }

    // MARK: - Lifecycle

    fun reset() {
        stopFirestore()
        LocalStore.clearAll()
        _hasCompletedOnboarding = false
        _profile = UserProfile.empty
        _freePeriods = emptySet()
        _chatThreads = emptyList()
        hiddenChatThreadIDs = emptySet()
        mutedChatThreadIDs = emptySet()
        pinnedChatThreadIDs = emptySet()
        _joinedOpenChatSlotIDs = emptySet()
        lastReadAt = emptyMap()
        _appAppearance = AppAppearance.LIGHT
        _isGuerrillaEffectEnabled = true
        _hideGuerrillaEffectDate = ""
        firestoreEvents = emptyList()
        activeChatThread = null
        selectedTab = 0
        ProfileImageStore.deleteAll()
    }
}
