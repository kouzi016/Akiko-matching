import Foundation

enum AppAppearance: String, CaseIterable, Codable, Identifiable {
    case light = "ライト"
    case dark = "ダーク"

    var id: String { rawValue }
}

// MARK: - ジャンル

enum EventGenre: String, CaseIterable, Codable, Identifiable {
    case study = "勉強"
    case play = "遊び"
    case meals = "食事"
    case romance = "恋愛"

    var id: String { rawValue }

    var icon: String {
        switch self {
        case .study: "book.fill"
        case .play: "gamecontroller.fill"
        case .meals: "fork.knife"
        case .romance: "heart.fill"
        }
    }
}

// MARK: - キャンパス

enum Campus: String, CaseIterable, Codable, Identifiable, Hashable {
    case higashiHiroshima = "東広島キャンパス"
    case kasumi = "霞キャンパス"
    case higashiSenda = "東千田キャンパス"

    var id: String { rawValue }

    var shortName: String {
        switch self {
        case .higashiHiroshima: "東広島"
        case .kasumi: "霞"
        case .higashiSenda: "東千田"
        }
    }
}

enum EventDateFilter: Equatable {
    case today
    case specific(Date)
    case all

    var label: String {
        switch self {
        case .today:
            return "本日"
        case .specific(let date):
            let formatter = DateFormatter()
            formatter.locale = Locale(identifier: "ja_JP")
            formatter.dateFormat = "M/d(E)"
            return formatter.string(from: date)
        case .all:
            return "すべての日付"
        }
    }
}

enum EventAvailabilityFilter: String, CaseIterable, Identifiable {
    case matching = "空きコマ一致"
    case all = "すべて"

    var id: String { rawValue }
}

enum EventCampusFilter: Equatable, Identifiable {
    case myCampus
    case campus(Campus)
    case all

    var id: String {
        switch self {
        case .myCampus: "myCampus"
        case .campus(let campus): campus.rawValue
        case .all: "all"
        }
    }

    func label(profileCampus: Campus?) -> String {
        switch self {
        case .myCampus:
            return "自分のキャンパス"
        case .campus(let campus):
            return campus.shortName
        case .all:
            return "すべて"
        }
    }
}

// MARK: - MBTI

enum MBTI: String, CaseIterable, Codable, Identifiable {
    case intj = "INTJ", intp = "INTP", entj = "ENTJ", entp = "ENTP"
    case infj = "INFJ", infp = "INFP", enfj = "ENFJ", enfp = "ENFP"
    case istj = "ISTJ", isfj = "ISFJ", estj = "ESTJ", esfj = "ESFJ"
    case istp = "ISTP", isfp = "ISFP", estp = "ESTP", esfp = "ESFP"

    var id: String { rawValue }
    
    // 簡易的な相性判定 (同じグループや直感/感覚の組み合わせなど、今回は完全一致か一部の一致で判定)
    func isHighlyCompatible(with other: MBTI?) -> Bool {
        guard let other = other else { return false }
        switch self {
        case .intj: return other == .esfj || other == .entp || other == .infj
        case .intp: return other == .entj || other == .estj || other == .enfj
        case .entj: return other == .intp || other == .isfj || other == .istp
        case .entp: return other == .infj || other == .intj || other == .isfp
        case .infj: return other == .entp || other == .enfp || other == .entj
        case .infp: return other == .enfj || other == .entj || other == .estp
        case .enfj: return other == .intp || other == .istj || other == .isfp
        case .enfp: return other == .istp || other == .infj || other == .esfp
        case .istj: return other == .esfj || other == .estj || other == .enfj
        case .isfj: return other == .entj || other == .esfj || other == .estp
        case .estj: return other == .istj || other == .intp || other == .isfp
        case .esfj: return other == .isfj || other == .istj || other == .intj
        case .istp: return other == .enfp || other == .entj || other == .estp
        case .isfp: return other == .entp || other == .enfj || other == .estj
        case .estp: return other == .isfj || other == .istj || other == .infp
        case .esfp: return other == .enfp || other == .istj || other == .entj
        }
    }
}

// MARK: - 学部

enum Faculty: String, CaseIterable, Codable, Identifiable {
    case integratedSciences = "総合科学部"
    case literature = "文学部"
    case education = "教育学部"
    case law = "法学部"
    case economics = "経済学部"
    case science = "理学部"
    case medicine = "医学部"
    case dentistry = "歯学部"
    case pharmacy = "薬学部"
    case engineering = "工学部"
    case bioproduction = "生物生産学部"
    case informatics = "情報科学部"
    
    // 大学院
    case gradHumanitiesSocialSciences = "人間社会科学研究科"
    case gradAdvancedScienceEngineering = "先進理工系科学研究科"
    case gradIntegratedLifeSciences = "統合生命科学研究科"
    case gradBiomedicalHealthSciences = "医系科学研究科"
    case gradSmartSociety = "スマート社会実践科学環"
    case gradOther = "その他（大学院）"

    var id: String { rawValue }

    static func from(departmentName: String) -> Faculty? {
        allCases.first { $0.rawValue == departmentName }
    }
}

// MARK: - 学年

enum AcademicYear: String, CaseIterable, Codable, Identifiable {
    case b1 = "学部1年"
    case b2 = "学部2年"
    case b3 = "学部3年"
    case b4 = "学部4年"
    case m1 = "修士1年"
    case m2 = "修士2年"
    case d1 = "博士1年"
    case d2 = "博士2年"
    case d3 = "博士3年"
    case other = "その他"

    var id: String { rawValue }
}

// MARK: - 曜日（月〜金）

enum Weekday: Int, CaseIterable, Codable, Identifiable {
    case monday = 2
    case tuesday = 3
    case wednesday = 4
    case thursday = 5
    case friday = 6

    var id: Int { rawValue }

    var shortName: String {
        switch self {
        case .monday: "月"
        case .tuesday: "火"
        case .wednesday: "水"
        case .thursday: "木"
        case .friday: "金"
        }
    }

    var fullName: String {
        switch self {
        case .monday: "月曜日"
        case .tuesday: "火曜日"
        case .wednesday: "水曜日"
        case .thursday: "木曜日"
        case .friday: "金曜日"
        }
    }

    var englishName: String {
        switch self {
        case .monday: "Monday"
        case .tuesday: "Tuesday"
        case .wednesday: "Wednesday"
        case .thursday: "Thursday"
        case .friday: "Friday"
        }
    }

    static func from(calendar: Calendar = .current, date: Date = Date()) -> Weekday? {
        let weekday = calendar.component(.weekday, from: date)
        return Weekday(rawValue: weekday)
    }
}

// MARK: - 空きコマ

struct FreePeriod: Codable, Hashable, Identifiable {
    var weekday: Weekday
    var period: Int

    var id: String { "\(weekday.rawValue)-\(period)" }
}

// MARK: - オープンチャット枠（空きコマ単位）

struct OpenChatSlot: Codable, Hashable, Equatable, Identifiable {
    var weekday: Weekday
    var period: Int

    var id: String { "\(weekday.rawValue)-\(period)" }

    init(weekday: Weekday, period: Int) {
        self.weekday = weekday
        self.period = period
    }

    init(freePeriod: FreePeriod) {
        self.weekday = freePeriod.weekday
        self.period = freePeriod.period
    }

    var displayTitle: String { "\(weekday.fullName) \(period)限" }
    var shortTitle: String { "\(weekday.shortName)\(period)限" }
}

struct NotificationSettings: Codable, Equatable {
    var notifyAllPosts: Bool = false
    var notifySameDayFreePeriod: Bool = true
    var notifyGuerrillaIfFree: Bool = true
}

// MARK: - プロフィール

struct UserProfile: Codable {
    var nickname: String
    var department: String
    var academicYear: AcademicYear?
    var campus: Campus?
    var mbti: MBTI?
    var bio: String
    var profileImageFilename: String?
    
    // 統計と公開設定
    var freePeriodsCount: Int?
    var joinedChatsCount: Int?
    var isFreePeriodsPublic: Bool?
    var publicFreePeriods: [OpenChatSlot]?
    
    // 通知設定
    var notificationSettings: NotificationSettings?

    static let empty = UserProfile(nickname: "", department: "", academicYear: nil, campus: nil, mbti: nil, bio: "", profileImageFilename: nil, notificationSettings: NotificationSettings())

    var faculty: Faculty? {
        Faculty.from(departmentName: department)
    }

    var isComplete: Bool {
        !nickname.trimmingCharacters(in: .whitespaces).isEmpty && campus != nil
    }
}

// MARK: - 募集イベント

struct MatchEvent: Identifiable, Codable, Hashable {
    let id: UUID
    let hostId: String
    let hostName: String
    let hostDepartment: String
    let hostProfileImageFilename: String?
    let hostMBTI: MBTI?
    var hostCampus: Campus? = nil
    var campus: Campus
    var campuses: [Campus]? = nil
    var weekday: Weekday
    var period: Int // 互換性のため残す（最初の1コマ目）
    var periods: [Int] = [] // 最大2つまで保存
    var genres: [EventGenre]
    var description: String
    var maxParticipants: Int
    var currentParticipants: Int
    var participantIDs: [String] = []
    var isGuerrilla: Bool
    let createdAt: Date
    var eventDate: Date? = nil
    var expireAt: Date? = nil
    
    // 場所情報
    var locationName: String? = nil
    var latitude: Double? = nil
    var longitude: Double? = nil

    var isFull: Bool {
        currentParticipants >= maxParticipants
    }

    var primaryGenre: EventGenre {
        genres.first ?? .study
    }

    var periodLabel: String {
        if isGuerrilla { return "今から1時間!" }
        if periods.count > 1 {
            let sorted = periods.sorted()
            let strings = sorted.map { "\($0)限" }
            return strings.joined(separator: "・")
        } else {
            return "\(period)限"
        }
    }
    
    var scheduleLabel: String {
        if isGuerrilla { return "ゲリラ募集" }
        if let eventDate = eventDate {
            let formatter = DateFormatter()
            formatter.locale = Locale(identifier: "ja_JP")
            formatter.dateFormat = "M/d(E)"
            return "\(formatter.string(from: eventDate)) \(periodLabel)"
        }
        return "\(weekday.fullName) \(periodLabel)"
    }

    var openChatSlot: OpenChatSlot {
        OpenChatSlot(weekday: weekday, period: period)
    }
}

import FirebaseAuth

// MARK: - チャット

enum ChatThreadKind: String, Codable {
    case group
    case eventGroup
}

enum ChatFilter: String, CaseIterable, Identifiable {
    case all = "すべて"
    case openChat = "空きコマ"
    case event = "募集"

    var id: String { rawValue }
}

struct ChatMessage: Identifiable, Codable, Hashable {
    let id: UUID
    let text: String
    let senderId: String
    let senderName: String
    let sentAt: Date
    var isDeleted: Bool? = false

    var isFromMe: Bool {
        let currentUserId = Auth.auth().currentUser?.uid ?? "local-user"
        return senderId == currentUserId
    }

    init(id: UUID = UUID(), text: String, senderId: String, senderName: String, sentAt: Date = Date(), isDeleted: Bool? = false) {
        self.id = id
        self.text = text
        self.senderId = senderId
        self.senderName = senderName
        self.sentAt = sentAt
        self.isDeleted = isDeleted
    }
}

struct ChatThread: Identifiable, Codable, Hashable {
    let id: UUID
    let kind: ChatThreadKind
    let openChatSlot: OpenChatSlot?
    let eventId: UUID?
    var participantIDs: [String] = []
    let partnerMemberId: String?
    let partnerName: String
    let partnerDepartment: String
    let partnerProfileImageFilename: String?
    let subtitle: String
    var messages: [ChatMessage]
    let createdAt: Date

    var displayTitle: String {
        switch kind {
        case .group:
            openChatSlot.map { "\($0.displayTitle) オープンチャット" } ?? "グループチャット"
        case .eventGroup:
            subtitle // イベントの募集タイトルなどを表示
        }
    }

    var lastMessagePreview: String {
        if let last = messages.last {
            if !last.isFromMe {
                return "\(last.senderName): \(last.text)"
            }
            return last.text
        }
        return "グループで話しましょう"
    }

    var lastMessageDate: Date {
        messages.last?.sentAt ?? createdAt
    }

    var iconName: String {
        kind == .group ? "person.3.fill" : "person.2.fill"
    }
}
