import Foundation
import SwiftUI
import FirebaseAuth
import FirebaseFirestore

@Observable
@MainActor
final class AppStore {
    nonisolated static let localUserId = "local-user"

    private enum Keys {
        static let profile = "userProfile"
        static let freePeriods = "freePeriods"
        static let userEvents = "userPostedEvents"
        static let chatThreads = "chatThreadsV2"
        static let hiddenChatThreadIDs = "hiddenChatThreadIDs"
        static let joinedOpenChatSlots = "joinedOpenChatSlots"
        static let hasCompletedOnboarding = "hasCompletedOnboarding"
        static let lastReadAt = "lastReadAt"
        static let blockedUserIDs = "blockedUserIDs"
        static let mutedChatThreadIDs = "mutedChatThreadIDs"
        static let pinnedChatThreadIDs = "pinnedChatThreadIDs"
        static let appAppearance = "appAppearance"
    }

    var profile: UserProfile {
        didSet { 
            save(profile, key: Keys.profile) 
            UserService.shared.saveProfile(profile) { error in
                if let error = error {
                    print("Failed to sync profile to Firestore: \(error)")
                }
            }
        }
    }

    var freePeriods: Set<FreePeriod> {
        didSet { 
            save(Array(freePeriods), key: Keys.freePeriods)
            syncStatsToProfile()
        }
    }

    private(set) var userPostedEvents: [MatchEvent] {
        didSet { save(userPostedEvents, key: Keys.userEvents) }
    }

    var chatThreads: [ChatThread] {
        didSet { save(chatThreads, key: Keys.chatThreads) }
    }

    private var hiddenChatThreadIDs: Set<UUID> {
        didSet {
            let ids = hiddenChatThreadIDs.map(\.uuidString)
            UserDefaults.standard.set(ids, forKey: Keys.hiddenChatThreadIDs)
        }
    }

    private var mutedChatThreadIDs: Set<UUID> {
        didSet {
            let ids = mutedChatThreadIDs.map(\.uuidString)
            UserDefaults.standard.set(ids, forKey: Keys.mutedChatThreadIDs)
        }
    }

    private var pinnedChatThreadIDs: Set<UUID> {
        didSet {
            let ids = pinnedChatThreadIDs.map(\.uuidString)
            UserDefaults.standard.set(ids, forKey: Keys.pinnedChatThreadIDs)
        }
    }
    
    private(set) var blockedUserIDs: Set<String> {
        didSet { 
            UserDefaults.standard.set(Array(blockedUserIDs), forKey: Keys.blockedUserIDs)
            syncBlocksToFirestore()
        }
    }
    
    // Navigation State
    var selectedTab: Int = 0
    var selectedMapLat: Double? = nil
    var selectedMapLon: Double? = nil
    var homeScrollToTopTrigger = UUID()
    var recruitingScrollToTopTrigger = UUID()
    
    private(set) var blockedByIDs: Set<String> = []

    var lastReadAt: [UUID: Date] {
        didSet {
            let dict = Dictionary(uniqueKeysWithValues: lastReadAt.map { ($0.key.uuidString, $0.value) })
            save(dict, key: Keys.lastReadAt)
        }
    }

    var appAppearance: AppAppearance {
        didSet { UserDefaults.standard.set(appAppearance.rawValue, forKey: Keys.appAppearance) }
    }
    
    var totalUnreadCount: Int {
        visibleChatThreads().reduce(0) { total, thread in
            total + unreadCount(for: thread)
        }
    }

    private(set) var joinedOpenChatSlotIDs: Set<String> {
        didSet { 
            save(Array(joinedOpenChatSlotIDs), key: Keys.joinedOpenChatSlots)
            syncStatsToProfile()
        }
    }

    var hasCompletedOnboarding: Bool {
        didSet { UserDefaults.standard.set(hasCompletedOnboarding, forKey: Keys.hasCompletedOnboarding) }
    }

    var isTabBarHidden: Bool = false
    
    /// 通知などで外部から特定のチャットを開くための状態
    var activeChatThread: ChatThread?

    var firestoreEvents: [MatchEvent] = []

    init() {
        hasCompletedOnboarding = UserDefaults.standard.bool(forKey: Keys.hasCompletedOnboarding)
        profile = Self.load(key: Keys.profile) ?? .empty
        freePeriods = Set(Self.load(key: Keys.freePeriods) as [FreePeriod]? ?? [])
        userPostedEvents = Self.load(key: Keys.userEvents) ?? []
        chatThreads = Self.load(key: Keys.chatThreads) ?? []
        let hiddenStrings: [String] = UserDefaults.standard.stringArray(forKey: Keys.hiddenChatThreadIDs) ?? []
        hiddenChatThreadIDs = Set(hiddenStrings.compactMap { UUID(uuidString: $0) })
        let mutedStrings: [String] = UserDefaults.standard.stringArray(forKey: Keys.mutedChatThreadIDs) ?? []
        mutedChatThreadIDs = Set(mutedStrings.compactMap { UUID(uuidString: $0) })
        let pinnedStrings: [String] = UserDefaults.standard.stringArray(forKey: Keys.pinnedChatThreadIDs) ?? []
        pinnedChatThreadIDs = Set(pinnedStrings.compactMap { UUID(uuidString: $0) })
        joinedOpenChatSlotIDs = Set(UserDefaults.standard.stringArray(forKey: Keys.joinedOpenChatSlots) ?? [])
        blockedUserIDs = Set(UserDefaults.standard.stringArray(forKey: Keys.blockedUserIDs) ?? [])
        appAppearance = AppAppearance(rawValue: UserDefaults.standard.string(forKey: Keys.appAppearance) ?? "") ?? .light
        
        let readDict: [String: Date] = Self.load(key: Keys.lastReadAt) ?? [:]
        lastReadAt = Dictionary(uniqueKeysWithValues: readDict.compactMap { key, value in
            guard let uuid = UUID(uuidString: key) else { return nil }
            return (uuid, value)
        })
    }

    func setupFirestore() {
        // Firestoreからのイベント取得開始（FirebaseApp.configure() 実行後に呼ばれること）
        FirestoreManager.shared.listenToEvents { [weak self] events, addedEvents in
            guard let self = self else { return }
            self.firestoreEvents = events
            self.processAddedEventsForNotifications(addedEvents)
        }
        
        ChatManager.shared.listenToThreads(shouldNotify: { [weak self] thread in
            guard let self = self else { return true }
            return !self.isChatMuted(threadID: thread.id)
        }) { [weak self] threads in
            guard let self = self else { return }
            self.chatThreads = threads.sorted { $0.createdAt > $1.createdAt }
            self.syncJoinedOpenChatSlots(from: threads)
        }
        
        setupBlockListener()
        syncBlocksToFirestore()
    }

    private func setupBlockListener() {
        guard let uid = Auth.auth().currentUser?.uid else { return }
        Firestore.firestore().collection("user_blocks")
            .whereField("blockedId", isEqualTo: uid)
            .addSnapshotListener { [weak self] snapshot, _ in
                guard let self = self, let docs = snapshot?.documents else { return }
                let blockers = docs.compactMap { $0.data()["blockerId"] as? String }
                self.blockedByIDs = Set(blockers)
            }
    }

    private func syncBlocksToFirestore() {
        guard let uid = Auth.auth().currentUser?.uid else { return }
        let db = Firestore.firestore()
        let batch = db.batch()
        
        for blockedId in blockedUserIDs {
            let docId = "\(uid)_\(blockedId)"
            let ref = db.collection("user_blocks").document(docId)
            batch.setData([
                "blockerId": uid,
                "blockedId": blockedId,
                "timestamp": FieldValue.serverTimestamp()
            ], forDocument: ref)
        }
        
        batch.commit()
    }

    // MARK: - オンボーディング

    func completeOnboarding(
        nickname: String,
        academicYear: AcademicYear?,
        faculty: Faculty?,
        campus: Campus?,
        mbti: MBTI?,
        bio: String,
        imageData: Data?,
        freePeriods: Set<FreePeriod>,
        notificationSettings: NotificationSettings? = nil
    ) {
        profile.nickname = nickname.trimmingCharacters(in: .whitespaces)
        profile.academicYear = academicYear
        profile.department = faculty?.rawValue ?? ""
        profile.campus = campus
        profile.mbti = mbti
        profile.bio = bio.trimmingCharacters(in: .whitespacesAndNewlines)
        if let notificationSettings {
            profile.notificationSettings = notificationSettings
        }

        if let imageData {
            setProfileImage(data: imageData)
        }

        self.freePeriods = freePeriods
        hasCompletedOnboarding = true
    }

    func profileImageFilename(forHostId hostId: String) -> String? {
        if hostId == Self.localUserId {
            return profile.profileImageFilename
        }
        return nil
    }

    // MARK: - 表示名

    var myDisplayName: String {
        let n = profile.nickname.trimmingCharacters(in: .whitespaces)
        return n.isEmpty ? "あなた" : n
    }

    var myDepartment: String {
        profile.department.isEmpty ? Faculty.informatics.rawValue : profile.department
    }

    // MARK: - 全募集

    var allEvents: [MatchEvent] {
        firestoreEvents
            .filter { !blockedUserIDs.contains($0.hostId) && !blockedByIDs.contains($0.hostId) }
            .filter { isEventCurrentlyVisible($0) }
            .sorted { e1, e2 in
                if e1.isGuerrilla != e2.isGuerrilla {
                    return e1.isGuerrilla
                }
                let m1Match = e1.hostMBTI?.isHighlyCompatible(with: profile.mbti) ?? false
                let m2Match = e2.hostMBTI?.isHighlyCompatible(with: profile.mbti) ?? false
                if m1Match != m2Match {
                    return m1Match
                }
                return e1.createdAt > e2.createdAt
            }
    }

    func filteredEvents(
        genreFilter: EventGenre? = nil,
        dateFilter: EventDateFilter = .all,
        availabilityFilter: EventAvailabilityFilter = .all,
        campusFilter: EventCampusFilter = .all,
        referenceDate: Date = Date()
    ) -> [MatchEvent] {
        allEvents.filter { event in
            guard eventMatchesGenre(event, genreFilter: genreFilter) else { return false }
            guard eventMatchesDate(event, filter: dateFilter, referenceDate: referenceDate) else { return false }
            guard eventMatchesAvailability(event, filter: availabilityFilter) else { return false }
            guard eventMatchesCampus(event, filter: campusFilter) else { return false }
            return true
        }
    }

    /// ホーム用：今日の日付 × 今日登録している空きコマと一致する募集（＋ゲリラ募集）
    func eventsMatchingTodayFreeSlots(
        genreFilter: EventGenre? = nil,
        date: Date = Date()
    ) -> [MatchEvent] {
        filteredEvents(
            genreFilter: genreFilter,
            dateFilter: .today,
            availabilityFilter: .matching,
            campusFilter: .myCampus,
            referenceDate: date
        )
    }

    /// 募集中用：すべての募集をフィルタリングして返す
    func allEventsFiltered(genreFilter: EventGenre? = nil) -> [MatchEvent] {
        filteredEvents(genreFilter: genreFilter)
    }

    /// 募集中用：登録した空きコマ（全曜日）と一致する募集（＋ゲリラ募集）
    func eventsInMyFreeSlots(genreFilter: EventGenre? = nil) -> [MatchEvent] {
        filteredEvents(genreFilter: genreFilter, availabilityFilter: .matching)
    }

    private func isEventCurrentlyVisible(_ event: MatchEvent, now: Date = Date()) -> Bool {
        if let expireAt = event.expireAt, expireAt < now {
            return false
        }

        guard !event.isGuerrilla, let eventDate = event.eventDate else {
            return true
        }

        return Calendar.current.startOfDay(for: eventDate) >= Calendar.current.startOfDay(for: now)
    }

    private func eventOccurs(_ event: MatchEvent, on date: Date) -> Bool {
        if let eventDate = event.eventDate {
            return Calendar.current.isDate(eventDate, inSameDayAs: date)
        }

        return event.weekday == Weekday.from(calendar: .current, date: date)
    }

    private func eventPeriods(_ event: MatchEvent) -> [Int] {
        event.periods.isEmpty ? [event.period] : event.periods
    }

    private func eventMatchesGenre(_ event: MatchEvent, genreFilter: EventGenre?) -> Bool {
        guard let genreFilter else { return true }
        return event.genres.contains(genreFilter)
    }

    private func eventMatchesDate(_ event: MatchEvent, filter: EventDateFilter, referenceDate: Date) -> Bool {
        if event.isGuerrilla {
            switch filter {
            case .today, .all:
                return true
            case .specific(let date):
                return Calendar.current.isDate(date, inSameDayAs: referenceDate)
            }
        }

        switch filter {
        case .today:
            return eventOccurs(event, on: referenceDate)
        case .specific(let date):
            return eventOccurs(event, on: date)
        case .all:
            return true
        }
    }

    private func eventMatchesAvailability(_ event: MatchEvent, filter: EventAvailabilityFilter) -> Bool {
        guard filter == .matching else { return true }

        if event.isGuerrilla {
            return true
        }

        guard !freePeriods.isEmpty else { return false }
        return eventPeriods(event).allSatisfy { period in
            freePeriods.contains(FreePeriod(weekday: event.weekday, period: period))
        }
    }

    private func eventMatchesCampus(_ event: MatchEvent, filter: EventCampusFilter) -> Bool {
        switch filter {
        case .myCampus:
            guard let campus = profile.campus else { return true }
            return eventCampusList(event).contains(campus)
        case .campus(let campus):
            return eventCampusList(event).contains(campus)
        case .all:
            return true
        }
    }

    private func eventCampusList(_ event: MatchEvent) -> [Campus] {
        if let campuses = event.campuses, !campuses.isEmpty {
            return campuses
        }
        return [event.campus]
    }

    // MARK: - 空きコマ

    func isFree(weekday: Weekday, period: Int) -> Bool {
        freePeriods.contains(FreePeriod(weekday: weekday, period: period))
    }

    func toggleFreePeriod(weekday: Weekday, period: Int) {
        let slot = FreePeriod(weekday: weekday, period: period)
        if freePeriods.contains(slot) {
            freePeriods.remove(slot)
            let openID = OpenChatSlot(freePeriod: slot).id
            joinedOpenChatSlotIDs.remove(openID)
        } else {
            freePeriods.insert(slot)
        }
    }

    func freePeriods(for weekday: Weekday) -> [Int] {
        freePeriods.filter { $0.weekday == weekday }.map(\.period).sorted()
    }

    // MARK: - Notifications

    private func processAddedEventsForNotifications(_ addedEvents: [MatchEvent]) {
        let settings = profile.notificationSettings ?? NotificationSettings()
        let now = Date()
        
        for event in addedEvents {
            // 自分が投稿したものは通知しない
            if event.hostId == Self.localUserId { continue }
            // 投稿から1分以上経過しているもの（過去データの初回読み込み等）は通知しない
            if now.timeIntervalSince(event.createdAt) > 60 { continue }
            
            var shouldNotify = false
            var notificationBody = ""
            
            if settings.notifyAllPosts {
                shouldNotify = true
                notificationBody = "新しい募集が追加されました！"
            } else if event.isGuerrilla && settings.notifyGuerrillaIfFree {
                // ゲリラ募集 かつ 現在の時間が自分の空きコマか
                // 簡易的に「今日が自分の空き曜日か」で判定するか、より厳密に時間を判定するか
                // 今回は「今日の自分の空きコマがあるか」で判定
                if let today = Weekday.from() {
                    let myPeriodsToday = freePeriods.filter { $0.weekday == today }
                    if !myPeriodsToday.isEmpty {
                        shouldNotify = true
                        notificationBody = "ゲリラ募集があります！今すぐ参加しませんか？"
                    }
                }
            } else if settings.notifySameDayFreePeriod {
                // 今日の自分の空きコマと同じ募集か
                if let today = Weekday.from(), event.weekday == today {
                    let myPeriodsToday = freePeriods.filter { $0.weekday == today }.map(\.period)
                    let eventPeriods = event.periods.isEmpty ? [event.period] : event.periods
                    // イベントのコマのいずれかが自分の空きコマに含まれていれば通知
                    if eventPeriods.contains(where: { myPeriodsToday.contains($0) }) {
                        shouldNotify = true
                        notificationBody = "あなたの空きコマで新しい募集があります！"
                    }
                }
            }
            
            if shouldNotify {
                sendLocalNotification(for: event, body: notificationBody)
            }
        }
    }

    private func sendLocalNotification(for event: MatchEvent, body: String) {
        let content = UNMutableNotificationContent()
        content.title = event.isGuerrilla ? "🔥 ゲリラ募集" : "📅 新しい募集"
        content.body = body
        content.sound = .default
        
        // 重複通知を防ぐため event.id を識別子に
        let request = UNNotificationRequest(identifier: "event_\(event.id.uuidString)", content: content, trigger: nil)
        UNUserNotificationCenter.current().add(request)
    }

    // MARK: - 募集投稿

    func postEvent(
        eventDate: Date?,
        weekday: Weekday,
        periods: [Int],
        genres: [EventGenre],
        description: String,
        maxParticipants: Int,
        isGuerrilla: Bool,
        eventCampus: Campus? = nil,
        eventCampuses: [Campus]? = nil,
        locationName: String? = nil,
        latitude: Double? = nil,
        longitude: Double? = nil,
        completion: @escaping (Error?) -> Void = { _ in }
    ) {
        var expireAt: Date?
        if isGuerrilla {
            expireAt = Date().addingTimeInterval(60 * 60)
        } else if let eventDate = eventDate {
            // イベント日の23:59:59を期限とする
            let calendar = Calendar.current
            expireAt = calendar.date(bySettingHour: 23, minute: 59, second: 59, of: eventDate)
        }
        
        // 実際のUIDを使用する
        let uid = FirebaseAuth.Auth.auth().currentUser?.uid ?? Self.localUserId
        
        let event = MatchEvent(
            id: UUID(),
            hostId: uid,
            hostName: myDisplayName,
            hostDepartment: myDepartment,
            hostProfileImageFilename: profile.profileImageFilename,
            hostMBTI: profile.mbti,
            hostCampus: profile.campus,
            campus: eventCampus ?? profile.campus ?? .higashiHiroshima,
            campuses: eventCampuses,
            weekday: weekday,
            period: periods.first ?? 1,
            periods: periods,
            genres: genres.isEmpty ? [.study] : genres,
            description: description,
            maxParticipants: maxParticipants,
            currentParticipants: 1,
            participantIDs: [uid],
            isGuerrilla: isGuerrilla,
            createdAt: Date(),
            eventDate: eventDate,
            expireAt: expireAt,
            locationName: locationName,
            latitude: latitude,
            longitude: longitude
        )
        
        FirestoreManager.shared.postEvent(event) { error in
            if let error = error {
                print("Error posting event: \(error)")
            }
            completion(error)
        }
    }

    // MARK: - オープンチャット

    /// 参加可能な枠（自分の空きコマ）
    var joinableOpenChatSlots: [OpenChatSlot] {
        freePeriods
            .map { OpenChatSlot(freePeriod: $0) }
            .sorted { lhs, rhs in
                if lhs.weekday.rawValue != rhs.weekday.rawValue {
                    return lhs.weekday.rawValue < rhs.weekday.rawValue
                }
                return lhs.period < rhs.period
            }
    }

    func isJoinedOpenChat(slot: OpenChatSlot) -> Bool {
        joinedOpenChatSlotIDs.contains(slot.id)
    }

    func joinOpenChat(slot: OpenChatSlot, completion: @escaping (ChatThread?) -> Void) {
        guard freePeriods.contains(FreePeriod(weekday: slot.weekday, period: slot.period)) else {
            completion(nil)
            return
        }
        joinedOpenChatSlotIDs.insert(slot.id)
        
        ChatManager.shared.joinOpenChat(slot: slot) { thread, error in
            completion(thread)
        }
    }

    func leaveOpenChat(slot: OpenChatSlot) {
        joinedOpenChatSlotIDs.remove(slot.id)
        if let thread = chatThreads.first(where: { $0.kind == .group && $0.openChatSlot == slot }) {
            ChatManager.shared.leaveChat(threadId: thread.id) { _ in }
            chatThreads.removeAll { $0.id == thread.id }
        }
    }

    private func syncJoinedOpenChatSlots(from threads: [ChatThread]) {
        let joinedSlots = Set(threads.compactMap { thread -> String? in
            guard thread.kind == .group else { return nil }
            return thread.openChatSlot?.id
        })

        if joinedOpenChatSlotIDs != joinedSlots {
            joinedOpenChatSlotIDs = joinedSlots
        }
    }

    // MARK: - イベントグループチャット

    func joinEventChat(for event: MatchEvent, completion: @escaping (ChatThread?) -> Void) {
        // Firestore 上で参加処理を行う
        FirestoreManager.shared.joinEvent(eventId: event.id) { error in
            if let error = error {
                print("Error joining event: \(error)")
                completion(nil)
                return
            }
            
            // チャットスレッドに参加・作成
            ChatManager.shared.joinEventChat(event: event) { thread, error in
                completion(thread)
            }
        }
    }

    // MARK: - チャット一覧

    func visibleChatThreads(filter: ChatFilter = .all) -> [ChatThread] {
        let visible = chatThreads
            .filter { !hiddenChatThreadIDs.contains($0.id) }
            .filter { thread in
                if thread.kind == .group, let slot = thread.openChatSlot {
                    return isJoinedOpenChat(slot: slot)
                }
                return true
            }
            .sorted { lhs, rhs in
                let lhsPinned = pinnedChatThreadIDs.contains(lhs.id)
                let rhsPinned = pinnedChatThreadIDs.contains(rhs.id)
                if lhsPinned != rhsPinned {
                    return lhsPinned
                }
                return lhs.lastMessageDate > rhs.lastMessageDate
            }

        switch filter {
        case .all: return visible
        case .openChat: return visible.filter { $0.kind == .group }
        case .event: return visible.filter { $0.kind == .eventGroup }
        }
    }

    func thread(with id: UUID) -> ChatThread? {
        chatThreads.first { $0.id == id }
    }

    func sendMessage(threadID: UUID, text: String) {
        guard chatThreads.contains(where: { $0.id == threadID }) else { return }
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }

        // すべてFirestore連携
        ChatManager.shared.sendMessage(threadId: threadID, text: trimmed, senderName: myDisplayName)
    }

    func unsendMessage(threadID: UUID, messageID: UUID) {
        ChatManager.shared.unsendMessage(threadId: threadID, messageId: messageID)
    }

    func hideChatThread(id: UUID) {
        hiddenChatThreadIDs.insert(id)
        pinnedChatThreadIDs.remove(id)
        mutedChatThreadIDs.remove(id)
    }

    func isChatMuted(threadID: UUID) -> Bool {
        mutedChatThreadIDs.contains(threadID)
    }

    func toggleChatMute(threadID: UUID) {
        if mutedChatThreadIDs.contains(threadID) {
            mutedChatThreadIDs.remove(threadID)
        } else {
            mutedChatThreadIDs.insert(threadID)
        }
    }

    func isChatPinned(threadID: UUID) -> Bool {
        pinnedChatThreadIDs.contains(threadID)
    }

    func toggleChatPin(threadID: UUID) {
        if pinnedChatThreadIDs.contains(threadID) {
            pinnedChatThreadIDs.remove(threadID)
        } else {
            pinnedChatThreadIDs.insert(threadID)
        }
    }
    
    func leaveChat(threadID: UUID) {
        if let thread = chatThreads.first(where: { $0.id == threadID }), let eventId = thread.eventId {
            FirestoreManager.shared.leaveEvent(eventId: eventId) { _ in }
        }
        ChatManager.shared.leaveChat(threadId: threadID) { _ in }
        chatThreads.removeAll { $0.id == threadID }
        mutedChatThreadIDs.remove(threadID)
        pinnedChatThreadIDs.remove(threadID)
    }
    
    func blockUser(id: String) {
        blockedUserIDs.insert(id)
    }

    func unblockUser(id: String) {
        blockedUserIDs.remove(id)
        if let uid = Auth.auth().currentUser?.uid {
            Firestore.firestore().collection("user_blocks")
                .document("\(uid)_\(id)").delete()
        }
    }

    func reportUser(id: String, reason: String, completion: @escaping (Error?) -> Void) {
        FirestoreManager.shared.submitUserReport(reportedUserId: id, reason: reason, completion: completion)
    }

    func markThreadAsRead(id: UUID) {
        lastReadAt[id] = Date()
    }

    func unreadCount(for thread: ChatThread) -> Int {
        let lastRead = lastReadAt[thread.id] ?? Date.distantPast
        return thread.messages.filter { !$0.isFromMe && $0.sentAt > lastRead }.count
    }

    // MARK: - プロフィール画像

    func setProfileImage(data: Data) {
        if let old = profile.profileImageFilename {
            ProfileImageStore.delete(filename: old)
        }
        profile.profileImageFilename = ProfileImageStore.save(data)
    }

    func removeProfileImage() {
        ProfileImageStore.delete(filename: profile.profileImageFilename)
        profile.profileImageFilename = nil
    }

    func profileUIImage() -> UIImage? {
        guard let name = profile.profileImageFilename else { return nil }
        return ProfileImageStore.load(filename: name)
    }

    // MARK: - Stats Sync
    
    func syncStatsToProfile() {
        var updatedProfile = profile
        updatedProfile.freePeriodsCount = freePeriods.count
        updatedProfile.joinedChatsCount = joinedOpenChatSlotIDs.count
        
        if updatedProfile.isFreePeriodsPublic == true {
            updatedProfile.publicFreePeriods = freePeriods.map { OpenChatSlot(freePeriod: $0) }
        } else {
            updatedProfile.publicFreePeriods = nil
        }
        
        profile = updatedProfile
    }

    // MARK: - Lifecycle

    private static func load<T: Decodable>(key: String) -> T? {
        guard let data = UserDefaults.standard.data(forKey: key) else { return nil }
        return try? JSONDecoder().decode(T.self, from: data)
    }

    private func save<T: Encodable>(_ value: T, key: String) {
        guard let data = try? JSONEncoder().encode(value) else { return }
        UserDefaults.standard.set(data, forKey: key)
    }

    func reset() {
        if let domain = Bundle.main.bundleIdentifier {
            UserDefaults.standard.removePersistentDomain(forName: domain)
        }
        hasCompletedOnboarding = false
        profile = .empty
        freePeriods = []
        userPostedEvents = []
        chatThreads = []
        hiddenChatThreadIDs = []
        mutedChatThreadIDs = []
        pinnedChatThreadIDs = []
        joinedOpenChatSlotIDs = []
        lastReadAt = [:]
        appAppearance = .light
        removeProfileImage()
    }
}
