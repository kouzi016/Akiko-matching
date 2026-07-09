import Foundation
import FirebaseAuth
import FirebaseFirestore

struct DemoSeedResult {
    let eventCount: Int
    let chatThreadCount: Int
    let profileCount: Int
    let profileWarning: String?

    var insertedCount: Int {
        eventCount + chatThreadCount + profileCount
    }
}

struct DemoDeleteResult {
    let eventCount: Int
    let chatThreadCount: Int
    let profileCount: Int
    let profileWarning: String?

    var deletedCount: Int {
        eventCount + chatThreadCount + profileCount
    }
}

final class DemoDataSeeder {
    static let shared = DemoDataSeeder()

    private struct DemoHost {
        let id: String
        let nickname: String
        let faculty: Faculty
        let academicYear: AcademicYear
        let campus: Campus
        let mbti: MBTI
        let bio: String
        let publicFreePeriods: [OpenChatSlot]
    }

    private struct DemoEventSpec {
        let id: UUID
        let hostIndex: Int
        let participantHostIndexes: [Int]
        let campus: Campus
        let weekday: Weekday
        let periods: [Int]
        let genres: [EventGenre]
        let description: String
        let maxParticipants: Int
        let isGuerrilla: Bool
        let locationName: String
        let latitude: Double
        let longitude: Double
    }

    private let db = Firestore.firestore()
    private let seedId = "akiko-current-db-demo"
    private let demoDate = DateComponents(
        calendar: Calendar(identifier: .gregorian),
        timeZone: .current,
        year: 2026,
        month: 7,
        day: 10
    ).date!

    private var demoHosts: [DemoHost] {
        [
            DemoHost(
                id: "demo-akari-yamamoto",
                nickname: "山本あかり",
                faculty: .informatics,
                academicYear: .b2,
                campus: .higashiHiroshima,
                mbti: .enfp,
                bio: "空きコマでカフェ開拓するのが好きです。情報系の課題も一緒にできます。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .monday, period: 2),
                    OpenChatSlot(weekday: .wednesday, period: 3),
                    OpenChatSlot(weekday: .friday, period: 4)
                ]
            ),
            DemoHost(
                id: "demo-ryo-tanaka",
                nickname: "田中凌",
                faculty: .engineering,
                academicYear: .b3,
                campus: .higashiHiroshima,
                mbti: .istp,
                bio: "昼休みと3限後に集まれる人を探しています。ボードゲームと散歩が好きです。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .tuesday, period: 3),
                    OpenChatSlot(weekday: .thursday, period: 2),
                    OpenChatSlot(weekday: .friday, period: 5)
                ]
            ),
            DemoHost(
                id: "demo-mio-sato",
                nickname: "佐藤みお",
                faculty: .education,
                academicYear: .b1,
                campus: .higashiHiroshima,
                mbti: .infj,
                bio: "初対面でも話しやすい雰囲気だと嬉しいです。図書館やカフェによくいます。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .monday, period: 2),
                    OpenChatSlot(weekday: .wednesday, period: 3),
                    OpenChatSlot(weekday: .thursday, period: 4)
                ]
            ),
            DemoHost(
                id: "demo-yui-fujii",
                nickname: "藤井ゆい",
                faculty: .medicine,
                academicYear: .b4,
                campus: .kasumi,
                mbti: .isfj,
                bio: "霞キャンパスで実習の合間に話せる人を探しています。落ち着いた場所が好きです。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .monday, period: 3),
                    OpenChatSlot(weekday: .wednesday, period: 4),
                    OpenChatSlot(weekday: .friday, period: 2)
                ]
            ),
            DemoHost(
                id: "demo-kento-mori",
                nickname: "森健人",
                faculty: .pharmacy,
                academicYear: .m1,
                campus: .kasumi,
                mbti: .intp,
                bio: "薬学部周辺で勉強会や短い休憩に参加したいです。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .tuesday, period: 2),
                    OpenChatSlot(weekday: .thursday, period: 3),
                    OpenChatSlot(weekday: .friday, period: 4)
                ]
            ),
            DemoHost(
                id: "demo-rina-okada",
                nickname: "岡田りな",
                faculty: .dentistry,
                academicYear: .b3,
                campus: .kasumi,
                mbti: .esfj,
                bio: "霞でランチや軽い相談ができる人とつながりたいです。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .monday, period: 4),
                    OpenChatSlot(weekday: .tuesday, period: 3),
                    OpenChatSlot(weekday: .wednesday, period: 2)
                ]
            ),
            DemoHost(
                id: "demo-haruto-kimura",
                nickname: "木村陽翔",
                faculty: .law,
                academicYear: .b2,
                campus: .higashiSenda,
                mbti: .entp,
                bio: "東千田で授業前後に軽くご飯や雑談ができる人とつながりたいです。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .tuesday, period: 3),
                    OpenChatSlot(weekday: .friday, period: 5)
                ]
            ),
            DemoHost(
                id: "demo-sora-nakamura",
                nickname: "中村そら",
                faculty: .economics,
                academicYear: .b3,
                campus: .higashiSenda,
                mbti: .estj,
                bio: "東千田キャンパス周辺で課題や資格勉強を一緒にできる人を探しています。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .monday, period: 5),
                    OpenChatSlot(weekday: .wednesday, period: 5),
                    OpenChatSlot(weekday: .thursday, period: 4)
                ]
            ),
            DemoHost(
                id: "demo-nana-ishii",
                nickname: "石井なな",
                faculty: .gradHumanitiesSocialSciences,
                academicYear: .m1,
                campus: .higashiSenda,
                mbti: .infp,
                bio: "夜間授業の前後に話せる人がいたら嬉しいです。読書と散歩が好きです。",
                publicFreePeriods: [
                    OpenChatSlot(weekday: .tuesday, period: 5),
                    OpenChatSlot(weekday: .thursday, period: 5),
                    OpenChatSlot(weekday: .friday, period: 4)
                ]
            )
        ]
    }

    private var demoProfileIds: [String] {
        demoHosts.map(\.id)
    }

    private var demoEventIds: [UUID] {
        demoEventSpecs.map(\.id)
    }

    private let legacyDemoEventIds = [
        UUID(uuidString: "11111111-1111-4111-8111-111111111111")!,
        UUID(uuidString: "22222222-2222-4222-8222-222222222222")!,
        UUID(uuidString: "33333333-3333-4333-8333-333333333333")!,
        UUID(uuidString: "44444444-4444-4444-8444-444444444444")!
    ]

    private let demoChatThreadIds = [
        UUID(uuidString: "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa")!,
        UUID(uuidString: "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb")!,
        UUID(uuidString: "cccccccc-cccc-4ccc-8ccc-cccccccccccc")!
    ]

    private init() {}

    func seed(completion: @escaping (Result<DemoSeedResult, Error>) -> Void) {
        guard Auth.auth().currentUser != nil else {
            completion(.failure(makeError(message: "ログインしてからデモデータを投入してください。")))
            return
        }

        seedCoreData { [weak self] coreResult in
            guard let self else { return }

            switch coreResult {
            case .failure(let error):
                completion(.failure(error))
            case .success(let coreCounts):
                self.seedProfiles { profileResult in
                    switch profileResult {
                    case .success(let profileCount):
                        completion(.success(DemoSeedResult(
                            eventCount: coreCounts.events,
                            chatThreadCount: coreCounts.threads,
                            profileCount: profileCount,
                            profileWarning: nil
                        )))
                    case .failure(let error):
                        completion(.success(DemoSeedResult(
                            eventCount: coreCounts.events,
                            chatThreadCount: coreCounts.threads,
                            profileCount: 0,
                            profileWarning: error.localizedDescription
                        )))
                    }
                }
            }
        }
    }

    func deleteSeededData(completion: @escaping (Result<DemoDeleteResult, Error>) -> Void) {
        guard Auth.auth().currentUser != nil else {
            completion(.failure(makeError(message: "ログインしてからデモデータを削除してください。")))
            return
        }

        deleteCoreData { [weak self] coreResult in
            guard let self else { return }

            switch coreResult {
            case .failure(let error):
                completion(.failure(error))
            case .success(let coreCounts):
                self.deleteProfiles { profileResult in
                    switch profileResult {
                    case .success(let profileCount):
                        completion(.success(DemoDeleteResult(
                            eventCount: coreCounts.events,
                            chatThreadCount: coreCounts.threads,
                            profileCount: profileCount,
                            profileWarning: nil
                        )))
                    case .failure(let error):
                        completion(.success(DemoDeleteResult(
                            eventCount: coreCounts.events,
                            chatThreadCount: coreCounts.threads,
                            profileCount: 0,
                            profileWarning: error.localizedDescription
                        )))
                    }
                }
            }
        }
    }

    private func deleteCoreData(completion: @escaping (Result<(events: Int, threads: Int), Error>) -> Void) {
        let batch = db.batch()

        let eventIds = demoEventIds + legacyDemoEventIds
        for eventId in eventIds {
            batch.deleteDocument(db.collection("events").document(eventId.uuidString))
        }

        for threadId in demoChatThreadIds {
            batch.deleteDocument(db.collection("chat_threads").document(threadId.uuidString))
        }

        batch.commit { [eventIds, threadIds = demoChatThreadIds] error in
            DispatchQueue.main.async {
                if let error {
                    completion(.failure(error))
                } else {
                    completion(.success((eventIds.count, threadIds.count)))
                }
            }
        }
    }

    private func deleteProfiles(completion: @escaping (Result<Int, Error>) -> Void) {
        let batch = db.batch()

        for profileId in demoProfileIds {
            batch.deleteDocument(db.collection("users").document(profileId))
        }

        batch.commit { [profileIds = demoProfileIds] error in
            DispatchQueue.main.async {
                if let error {
                    completion(.failure(error))
                } else {
                    completion(.success(profileIds.count))
                }
            }
        }
    }

    private func seedCoreData(completion: @escaping (Result<(events: Int, threads: Int), Error>) -> Void) {
        let batch = db.batch()
        let events = makeDemoEvents()
        let threads = makeDemoChatThreads(events: events)

        do {
            for eventId in legacyDemoEventIds {
                batch.deleteDocument(db.collection("events").document(eventId.uuidString))
            }

            for event in events {
                let ref = db.collection("events").document(event.id.uuidString)
                var data = try Firestore.Encoder().encode(event)
                data["demoSeedId"] = seedId
                batch.setData(data, forDocument: ref)
            }

            for thread in threads {
                let ref = db.collection("chat_threads").document(thread.id.uuidString)
                var data = try Firestore.Encoder().encode(thread)
                data["demoSeedId"] = seedId
                batch.setData(data, forDocument: ref)
            }
        } catch {
            completion(.failure(error))
            return
        }

        batch.commit { error in
            DispatchQueue.main.async {
                if let error {
                    completion(.failure(error))
                } else {
                    completion(.success((events.count, threads.count)))
                }
            }
        }
    }

    private func seedProfiles(completion: @escaping (Result<Int, Error>) -> Void) {
        let profiles = makeDemoProfiles()
        let batch = db.batch()

        do {
            for (id, profile) in profiles {
                let ref = db.collection("users").document(id)
                var data = try Firestore.Encoder().encode(profile)
                data["demoSeedId"] = seedId
                batch.setData(data, forDocument: ref)
            }
        } catch {
            completion(.failure(error))
            return
        }

        batch.commit { error in
            DispatchQueue.main.async {
                if let error {
                    completion(.failure(error))
                } else {
                    completion(.success(profiles.count))
                }
            }
        }
    }

    private func makeDemoProfiles() -> [(String, UserProfile)] {
        demoHosts.map { host in
            (host.id, UserProfile(
                nickname: host.nickname,
                department: host.faculty.rawValue,
                academicYear: host.academicYear,
                campus: host.campus,
                mbti: host.mbti,
                bio: host.bio,
                profileImageFilename: nil,
                freePeriodsCount: host.publicFreePeriods.count,
                joinedChatsCount: 3,
                isFreePeriodsPublic: true,
                publicFreePeriods: host.publicFreePeriods,
                notificationSettings: NotificationSettings()
            ))
        }
    }

    private func makeDemoEvents() -> [MatchEvent] {
        let now = Date()
        let hosts = demoHosts

        return demoEventSpecs.enumerated().map { index, spec in
            let host = hosts[spec.hostIndex]
            let eventDate = nextDate(onOrAfter: demoDate, for: spec.weekday)
            let participants = ([host.id] + spec.participantHostIndexes.map { hosts[$0].id })
                .removingDuplicates()

            return MatchEvent(
                id: spec.id,
                hostId: host.id,
                hostName: host.nickname,
                hostDepartment: host.faculty.rawValue,
                hostProfileImageFilename: nil,
                hostMBTI: host.mbti,
                hostCampus: host.campus,
                campus: spec.campus,
                campuses: [spec.campus],
                weekday: spec.weekday,
                period: spec.periods.first ?? 1,
                periods: spec.periods,
                genres: spec.genres,
                description: spec.description,
                maxParticipants: spec.maxParticipants,
                currentParticipants: participants.count,
                participantIDs: participants,
                isGuerrilla: spec.isGuerrilla,
                createdAt: now.addingTimeInterval(TimeInterval(-60 * (12 + index * 9))),
                eventDate: eventDate,
                expireAt: spec.isGuerrilla ? demoGuerrillaExpireAt(for: eventDate) : endOfDay(for: eventDate),
                locationName: spec.locationName,
                latitude: spec.latitude,
                longitude: spec.longitude
            )
        }
    }

    private var demoEventSpecs: [DemoEventSpec] {
        [
            spec("10000000-0000-4000-8000-000000000001", 0, [2], .higashiHiroshima, .monday, [2], [.study], "中央図書館でSwiftの課題を一緒に進めたい", 4, false, "中央図書館", 34.402993, 132.7134426),
            spec("10000000-0000-4000-8000-000000000002", 1, [], .higashiHiroshima, .tuesday, [3, 4], [.play], "ミライクリエでボードゲームしませんか", 5, false, "MIRAI CREA", 34.397890, 132.713760),
            spec("10000000-0000-4000-8000-000000000003", 2, [0], .higashiHiroshima, .wednesday, [3], [.meals], "西2食堂で昼ごはん食べながら雑談したい", 3, false, "西2食堂(総食)", 34.398290, 132.711320),
            spec("10000000-0000-4000-8000-000000000004", 1, [], .higashiHiroshima, .thursday, [2], [.study, .play], "工学部棟近くで研究室選びの話を聞きたい", 4, false, "工学部棟", 34.400677, 132.713677),
            spec("10000000-0000-4000-8000-000000000005", 0, [], .higashiHiroshima, .friday, [4], [.meals, .romance], "マーメイドカフェで軽くお茶できる人", 2, false, "マーメイドカフェ", 34.403600, 132.713420),
            spec("10000000-0000-4000-8000-000000000006", 2, [], .higashiHiroshima, .monday, [4], [.study], "教育学部棟あたりでレポート会したい", 4, false, "教育学部棟", 34.403465, 132.711280),
            spec("10000000-0000-4000-8000-000000000007", 1, [0], .higashiHiroshima, .tuesday, [5], [.play], "北体育館の近くで運動したい人募集", 6, false, "北体育館", 34.4046876, 132.7103247),
            spec("10000000-0000-4000-8000-000000000008", 0, [], .higashiHiroshima, .wednesday, [2], [.meals], "北1食堂で早めの昼ごはん", 3, false, "北1食堂(理食)", 34.403139, 132.714286),
            spec("10000000-0000-4000-8000-000000000009", 2, [], .higashiHiroshima, .thursday, [3], [.study, .romance], "文学部棟近くで読書好きと話したい", 3, false, "文学部棟", 34.403649, 132.712465),
            spec("10000000-0000-4000-8000-000000000010", 1, [], .higashiHiroshima, Weekday.from() ?? .friday, [4], [.meals, .play], "今からサタケ前で少し話せる人", 3, true, "サタケメモリアルホール", 34.402890, 132.712310),

            spec("10000000-0000-4000-8000-000000000011", 3, [4], .kasumi, .monday, [3], [.study], "霞図書館で実習記録を一緒に整理したい", 4, false, "霞図書館", 34.381010, 132.480660),
            spec("10000000-0000-4000-8000-000000000012", 4, [], .kasumi, .tuesday, [2], [.meals], "ヴィオラダイニングでランチできる人", 3, false, "ヴィオラダイニング(2F)", 34.380970, 132.479080),
            spec("10000000-0000-4000-8000-000000000013", 5, [3], .kasumi, .wednesday, [2], [.study], "歯学部近くで小テスト対策したい", 4, false, "歯学部", 34.380660, 132.478610),
            spec("10000000-0000-4000-8000-000000000014", 3, [], .kasumi, .thursday, [4], [.play], "霞体育館周辺で軽く体を動かしたい", 5, false, "霞体育館", 34.381990, 132.480520),
            spec("10000000-0000-4000-8000-000000000015", 4, [], .kasumi, .friday, [4], [.study, .meals], "薬学部の近くで勉強してからご飯", 3, false, "薬学部", 34.381540, 132.478890),
            spec("10000000-0000-4000-8000-000000000016", 5, [], .kasumi, .monday, [4], [.meals, .romance], "ヴィオラショップ前で短めにお茶したい", 2, false, "ヴィオラショップ(1F)", 34.380970, 132.478870),
            spec("10000000-0000-4000-8000-000000000017", 3, [5], .kasumi, .tuesday, [3], [.study], "医学部棟近くで国試の話を聞きたい", 4, false, "医学部", 34.380870, 132.479670),
            spec("10000000-0000-4000-8000-000000000018", 4, [], .kasumi, .wednesday, [5], [.play], "凌雲棟あたりで気分転換に散歩", 4, false, "凌雲棟", 34.380390, 132.480760),
            spec("10000000-0000-4000-8000-000000000019", 5, [], .kasumi, .thursday, [2], [.meals], "広島大学病院近くで昼休みに集合", 3, false, "広島大学病院", 34.379680, 132.477940),
            spec("10000000-0000-4000-8000-000000000020", 3, [], .kasumi, Weekday.from() ?? .friday, [3], [.study, .play], "今から霞図書館前で少し作業しませんか", 3, true, "霞図書館", 34.381010, 132.480660),

            spec("10000000-0000-4000-8000-000000000021", 6, [7], .higashiSenda, .monday, [5], [.study], "東千田未来創生センターでレポート作業", 4, false, "東千田未来創生センター", 34.381040, 132.457260),
            spec("10000000-0000-4000-8000-000000000022", 7, [], .higashiSenda, .tuesday, [5], [.meals], "プナナダイニングで夜ごはん前に集合", 3, false, "プナナダイニング", 34.380720, 132.457530),
            spec("10000000-0000-4000-8000-000000000023", 8, [6], .higashiSenda, .wednesday, [5], [.study, .romance], "A棟周辺で読書と雑談をしたい", 3, false, "A棟", 34.380490, 132.457230),
            spec("10000000-0000-4000-8000-000000000024", 6, [], .higashiSenda, .thursday, [4], [.play], "新体育館の近くで軽く運動したい", 5, false, "新体育館(L棟6F)", 34.380720, 132.457530),
            spec("10000000-0000-4000-8000-000000000025", 7, [], .higashiSenda, .friday, [5], [.study], "B棟近くで資格勉強を一緒に", 4, false, "B棟", 34.380410, 132.456800),
            spec("10000000-0000-4000-8000-000000000026", 8, [], .higashiSenda, .monday, [4], [.meals, .play], "プナナショップ前で軽く休憩", 3, false, "プナナショップ", 34.380720, 132.457530),
            spec("10000000-0000-4000-8000-000000000027", 6, [], .higashiSenda, .tuesday, [4], [.study], "C棟あたりで判例読み合わせ", 4, false, "C棟", 34.380060, 132.456990),
            spec("10000000-0000-4000-8000-000000000028", 7, [8], .higashiSenda, .wednesday, [4], [.play, .romance], "日赤病院前駅から近いところで雑談", 3, false, "東千田キャンパス正門付近", 34.3804717, 132.4576912),
            spec("10000000-0000-4000-8000-000000000029", 8, [], .higashiSenda, .thursday, [5], [.meals], "S棟近くで授業後にご飯相談", 3, false, "S棟", 34.380330, 132.457680),
            spec("10000000-0000-4000-8000-000000000030", 6, [], .higashiSenda, Weekday.from() ?? .friday, [5], [.meals, .play], "今から東千田キャンパス内で合流できる人", 3, true, "東千田キャンパス", 34.3804717, 132.4576912)
        ]
    }

    private func spec(
        _ id: String,
        _ hostIndex: Int,
        _ participantHostIndexes: [Int],
        _ campus: Campus,
        _ weekday: Weekday,
        _ periods: [Int],
        _ genres: [EventGenre],
        _ description: String,
        _ maxParticipants: Int,
        _ isGuerrilla: Bool,
        _ locationName: String,
        _ latitude: Double,
        _ longitude: Double
    ) -> DemoEventSpec {
        DemoEventSpec(
            id: UUID(uuidString: id)!,
            hostIndex: hostIndex,
            participantHostIndexes: participantHostIndexes,
            campus: campus,
            weekday: weekday,
            periods: periods,
            genres: genres,
            description: description,
            maxParticipants: maxParticipants,
            isGuerrilla: isGuerrilla,
            locationName: locationName,
            latitude: latitude,
            longitude: longitude
        )
    }

    private func makeDemoChatThreads(events: [MatchEvent]) -> [ChatThread] {
        let now = Date()

        return [
            ChatThread(
                id: demoChatThreadIds[0],
                kind: .group,
                openChatSlot: OpenChatSlot(weekday: .monday, period: 2),
                eventId: nil,
                participantIDs: ["demo-akari-yamamoto", "demo-mio-sato"],
                partnerMemberId: nil,
                partnerName: "月曜日 2限",
                partnerDepartment: "オープンチャット",
                partnerProfileImageFilename: nil,
                subtitle: "同じ空きコマの学生が参加できます",
                messages: [
                    ChatMessage(text: "月2空いてる人いますか？中央図書館あたりにいます。", senderId: "demo-akari-yamamoto", senderName: "山本あかり", sentAt: now.addingTimeInterval(-60 * 48)),
                    ChatMessage(text: "います！Swiftの課題を少し進めたいです。", senderId: "demo-mio-sato", senderName: "佐藤みお", sentAt: now.addingTimeInterval(-60 * 42))
                ],
                createdAt: now.addingTimeInterval(-60 * 120)
            ),
            ChatThread(
                id: demoChatThreadIds[1],
                kind: .group,
                openChatSlot: OpenChatSlot(weekday: .tuesday, period: 3),
                eventId: nil,
                participantIDs: ["demo-ryo-tanaka", "demo-haruto-kimura"],
                partnerMemberId: nil,
                partnerName: "火曜日 3限",
                partnerDepartment: "オープンチャット",
                partnerProfileImageFilename: nil,
                subtitle: "同じ空きコマの学生が参加できます",
                messages: [
                    ChatMessage(text: "火3、ミライクリエでボドゲできそうな人います？", senderId: "demo-ryo-tanaka", senderName: "田中凌", sentAt: now.addingTimeInterval(-60 * 36)),
                    ChatMessage(text: "参加したいです。3限後までなら大丈夫です。", senderId: "demo-haruto-kimura", senderName: "木村陽翔", sentAt: now.addingTimeInterval(-60 * 30))
                ],
                createdAt: now.addingTimeInterval(-60 * 90)
            ),
            ChatThread(
                id: demoChatThreadIds[2],
                kind: .eventGroup,
                openChatSlot: nil,
                eventId: events[0].id,
                participantIDs: ["demo-akari-yamamoto", "demo-mio-sato"],
                partnerMemberId: "demo-akari-yamamoto",
                partnerName: "山本あかり",
                partnerDepartment: Faculty.informatics.rawValue,
                partnerProfileImageFilename: nil,
                subtitle: "\(events[0].scheduleLabel) · \(events[0].primaryGenre.rawValue)",
                messages: [
                    ChatMessage(text: "今日は中央図書館の1階で集まる予定です。", senderId: "demo-akari-yamamoto", senderName: "山本あかり", sentAt: now.addingTimeInterval(-60 * 25)),
                    ChatMessage(text: "了解です。途中参加でも大丈夫ですか？", senderId: "demo-mio-sato", senderName: "佐藤みお", sentAt: now.addingTimeInterval(-60 * 20)),
                    ChatMessage(text: "大丈夫です！", senderId: "demo-akari-yamamoto", senderName: "山本あかり", sentAt: now.addingTimeInterval(-60 * 18))
                ],
                createdAt: now.addingTimeInterval(-60 * 80)
            )
        ]
    }

    private func nextDate(onOrAfter date: Date, for weekday: Weekday) -> Date {
        var calendar = Calendar(identifier: .gregorian)
        calendar.locale = Locale(identifier: "ja_JP")
        calendar.timeZone = .current

        let todayStart = calendar.startOfDay(for: date)
        let currentWeekday = calendar.component(.weekday, from: todayStart)
        var daysToAdd = weekday.rawValue - currentWeekday
        if daysToAdd < 0 {
            daysToAdd += 7
        }

        return calendar.date(byAdding: .day, value: daysToAdd, to: todayStart) ?? todayStart
    }

    private func demoGuerrillaExpireAt(for eventDate: Date) -> Date {
        var calendar = Calendar(identifier: .gregorian)
        calendar.locale = Locale(identifier: "ja_JP")
        calendar.timeZone = .current

        return calendar.date(bySettingHour: 23, minute: 59, second: 59, of: eventDate) ?? eventDate
    }

    private func endOfDay(for date: Date) -> Date {
        var calendar = Calendar(identifier: .gregorian)
        calendar.locale = Locale(identifier: "ja_JP")
        calendar.timeZone = .current

        return calendar.date(bySettingHour: 23, minute: 59, second: 59, of: date) ?? date
    }

    private func makeError(message: String) -> NSError {
        NSError(
            domain: "DemoDataSeeder",
            code: 1,
            userInfo: [NSLocalizedDescriptionKey: message]
        )
    }
}

private extension Array where Element: Hashable {
    func removingDuplicates() -> [Element] {
        var seen = Set<Element>()
        return filter { seen.insert($0).inserted }
    }
}
