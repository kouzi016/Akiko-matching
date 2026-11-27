package koji.akiko_matching.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import koji.akiko_matching.model.AcademicYear
import koji.akiko_matching.model.Campus
import koji.akiko_matching.model.ChatMessage
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.ChatThreadKind
import koji.akiko_matching.model.DateUtil
import koji.akiko_matching.model.EventGenre
import koji.akiko_matching.model.Faculty
import koji.akiko_matching.model.MBTI
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.NotificationSettings
import koji.akiko_matching.model.OpenChatSlot
import koji.akiko_matching.model.UserProfile
import koji.akiko_matching.model.Weekday
import koji.akiko_matching.model.normalizeUUID
import java.util.Calendar
import java.util.Date

data class DemoSeedResult(val eventCount: Int, val chatThreadCount: Int, val profileCount: Int, val profileWarning: String?)

data class DemoDeleteResult(val eventCount: Int, val chatThreadCount: Int, val profileCount: Int, val profileWarning: String?)

/** 発表用デモデータ（iOS 版と同じ固定 ID で投入・削除する） */
object DemoDataSeeder {
    private data class DemoHost(
        val id: String,
        val nickname: String,
        val faculty: Faculty,
        val academicYear: AcademicYear,
        val campus: Campus,
        val mbti: MBTI,
        val bio: String,
        val publicFreePeriods: List<OpenChatSlot>
    )

    private data class DemoEventSpec(
        val id: String,
        val hostIndex: Int,
        val participantHostIndexes: List<Int>,
        val campus: Campus,
        val weekday: Weekday,
        val periods: List<Int>,
        val genres: List<EventGenre>,
        val description: String,
        val maxParticipants: Int,
        val isGuerrilla: Boolean,
        val locationName: String,
        val latitude: Double,
        val longitude: Double
    )

    private val db get() = FirebaseFirestore.getInstance()
    private const val SEED_ID = "akiko-current-db-demo"
    private val demoDate: Date = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.JULY, 10)
    }.time

    private val demoHosts = listOf(
        DemoHost("demo-akari-yamamoto", "山本あかり", Faculty.INFORMATICS, AcademicYear.B2, Campus.HIGASHI_HIROSHIMA, MBTI.ENFP, "空きコマでカフェ開拓するのが好きです。情報系の課題も一緒にできます。", listOf(OpenChatSlot(Weekday.MONDAY, 2), OpenChatSlot(Weekday.WEDNESDAY, 3), OpenChatSlot(Weekday.FRIDAY, 4))),
        DemoHost("demo-ryo-tanaka", "田中凌", Faculty.ENGINEERING, AcademicYear.B3, Campus.HIGASHI_HIROSHIMA, MBTI.ISTP, "昼休みと3限後に集まれる人を探しています。ボードゲームと散歩が好きです。", listOf(OpenChatSlot(Weekday.TUESDAY, 3), OpenChatSlot(Weekday.THURSDAY, 2), OpenChatSlot(Weekday.FRIDAY, 5))),
        DemoHost("demo-mio-sato", "佐藤みお", Faculty.EDUCATION, AcademicYear.B1, Campus.HIGASHI_HIROSHIMA, MBTI.INFJ, "初対面でも話しやすい雰囲気だと嬉しいです。図書館やカフェによくいます。", listOf(OpenChatSlot(Weekday.MONDAY, 2), OpenChatSlot(Weekday.WEDNESDAY, 3), OpenChatSlot(Weekday.THURSDAY, 4))),
        DemoHost("demo-yui-fujii", "藤井ゆい", Faculty.MEDICINE, AcademicYear.B4, Campus.KASUMI, MBTI.ISFJ, "霞キャンパスで実習の合間に話せる人を探しています。落ち着いた場所が好きです。", listOf(OpenChatSlot(Weekday.MONDAY, 3), OpenChatSlot(Weekday.WEDNESDAY, 4), OpenChatSlot(Weekday.FRIDAY, 2))),
        DemoHost("demo-kento-mori", "森健人", Faculty.PHARMACY, AcademicYear.M1, Campus.KASUMI, MBTI.INTP, "薬学部周辺で勉強会や短い休憩に参加したいです。", listOf(OpenChatSlot(Weekday.TUESDAY, 2), OpenChatSlot(Weekday.THURSDAY, 3), OpenChatSlot(Weekday.FRIDAY, 4))),
        DemoHost("demo-rina-okada", "岡田りな", Faculty.DENTISTRY, AcademicYear.B3, Campus.KASUMI, MBTI.ESFJ, "霞でランチや軽い相談ができる人とつながりたいです。", listOf(OpenChatSlot(Weekday.MONDAY, 4), OpenChatSlot(Weekday.TUESDAY, 3), OpenChatSlot(Weekday.WEDNESDAY, 2))),
        DemoHost("demo-haruto-kimura", "木村陽翔", Faculty.LAW, AcademicYear.B2, Campus.HIGASHI_SENDA, MBTI.ENTP, "東千田で授業前後に軽くご飯や雑談ができる人とつながりたいです。", listOf(OpenChatSlot(Weekday.TUESDAY, 3), OpenChatSlot(Weekday.FRIDAY, 5))),
        DemoHost("demo-sora-nakamura", "中村そら", Faculty.ECONOMICS, AcademicYear.B3, Campus.HIGASHI_SENDA, MBTI.ESTJ, "東千田キャンパス周辺で課題や資格勉強を一緒にできる人を探しています。", listOf(OpenChatSlot(Weekday.MONDAY, 5), OpenChatSlot(Weekday.WEDNESDAY, 5), OpenChatSlot(Weekday.THURSDAY, 4))),
        DemoHost("demo-nana-ishii", "石井なな", Faculty.GRAD_HUMANITIES_SOCIAL_SCIENCES, AcademicYear.M1, Campus.HIGASHI_SENDA, MBTI.INFP, "夜間授業の前後に話せる人がいたら嬉しいです。読書と散歩が好きです。", listOf(OpenChatSlot(Weekday.TUESDAY, 5), OpenChatSlot(Weekday.THURSDAY, 5), OpenChatSlot(Weekday.FRIDAY, 4))),
    )

    private val demoProfileIds get() = demoHosts.map { it.id }
    private val demoEventIds get() = demoEventSpecs.map { it.id }

    private val legacyDemoEventIds = listOf(
        "11111111-1111-4111-8111-111111111111",
        "22222222-2222-4222-8222-222222222222",
        "33333333-3333-4333-8333-333333333333",
        "44444444-4444-4444-8444-444444444444"
    ).map { normalizeUUID(it) }

    private val demoChatThreadIds = listOf(
        "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
        "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb",
        "cccccccc-cccc-4ccc-8ccc-cccccccccccc"
    ).map { normalizeUUID(it) }

    fun seed(completion: (Result<DemoSeedResult>) -> Unit) {
        if (FirebaseAuth.getInstance().currentUser == null) {
            completion(Result.failure(AppError("ログインしてからデモデータを投入してください。")))
            return
        }

        seedCoreData { core ->
            core.onFailure { completion(Result.failure(it)) }
            core.onSuccess { (events, threads) ->
                seedProfiles { profiles ->
                    profiles.onSuccess { count ->
                        completion(Result.success(DemoSeedResult(events, threads, count, null)))
                    }
                    profiles.onFailure { error ->
                        completion(Result.success(DemoSeedResult(events, threads, 0, error.localizedMessage)))
                    }
                }
            }
        }
    }

    fun deleteSeededData(completion: (Result<DemoDeleteResult>) -> Unit) {
        if (FirebaseAuth.getInstance().currentUser == null) {
            completion(Result.failure(AppError("ログインしてからデモデータを削除してください。")))
            return
        }

        deleteCoreData { core ->
            core.onFailure { completion(Result.failure(it)) }
            core.onSuccess { (events, threads) ->
                deleteProfiles { profiles ->
                    profiles.onSuccess { count ->
                        completion(Result.success(DemoDeleteResult(events, threads, count, null)))
                    }
                    profiles.onFailure { error ->
                        completion(Result.success(DemoDeleteResult(events, threads, 0, error.localizedMessage)))
                    }
                }
            }
        }
    }

    private fun deleteCoreData(completion: (Result<Pair<Int, Int>>) -> Unit) {
        val batch = db.batch()
        val eventIds = demoEventIds + legacyDemoEventIds
        eventIds.forEach { batch.delete(db.collection("events").document(it)) }
        demoChatThreadIds.forEach { batch.delete(db.collection("chat_threads").document(it)) }
        batch.commit().addOnCompleteListener { task ->
            val e = task.exception
            if (e != null) completion(Result.failure(e)) else completion(Result.success(eventIds.size to demoChatThreadIds.size))
        }
    }

    private fun deleteProfiles(completion: (Result<Int>) -> Unit) {
        val batch = db.batch()
        demoProfileIds.forEach { batch.delete(db.collection("users").document(it)) }
        batch.commit().addOnCompleteListener { task ->
            val e = task.exception
            if (e != null) completion(Result.failure(e)) else completion(Result.success(demoProfileIds.size))
        }
    }

    private fun seedCoreData(completion: (Result<Pair<Int, Int>>) -> Unit) {
        val batch = db.batch()
        val events = makeDemoEvents()
        val threads = makeDemoChatThreads(events)

        legacyDemoEventIds.forEach { batch.delete(db.collection("events").document(it)) }
        for (event in events) {
            val data = FirestoreCodec.encodeEvent(event).toMutableMap()
            data["demoSeedId"] = SEED_ID
            batch.set(db.collection("events").document(event.id), data)
        }
        for (thread in threads) {
            val data = FirestoreCodec.encodeThread(thread).toMutableMap()
            data["demoSeedId"] = SEED_ID
            batch.set(db.collection("chat_threads").document(thread.id), data)
        }

        batch.commit().addOnCompleteListener { task ->
            val e = task.exception
            if (e != null) completion(Result.failure(e)) else completion(Result.success(events.size to threads.size))
        }
    }

    private fun seedProfiles(completion: (Result<Int>) -> Unit) {
        val profiles = makeDemoProfiles()
        val batch = db.batch()
        for ((id, profile) in profiles) {
            val data = FirestoreCodec.encodeProfile(profile).toMutableMap()
            data["demoSeedId"] = SEED_ID
            batch.set(db.collection("users").document(id), data)
        }
        batch.commit().addOnCompleteListener { task ->
            val e = task.exception
            if (e != null) completion(Result.failure(e)) else completion(Result.success(profiles.size))
        }
    }

    private fun makeDemoProfiles(): List<Pair<String, UserProfile>> = demoHosts.map { host ->
        host.id to UserProfile(
            nickname = host.nickname,
            department = host.faculty.rawValue,
            academicYear = host.academicYear,
            campus = host.campus,
            mbti = host.mbti,
            bio = host.bio,
            profileImageFilename = null,
            freePeriodsCount = host.publicFreePeriods.size,
            joinedChatsCount = 3,
            isFreePeriodsPublic = true,
            publicFreePeriods = host.publicFreePeriods,
            notificationSettings = NotificationSettings()
        )
    }

    private fun makeDemoEvents(): List<MatchEvent> {
        val now = System.currentTimeMillis()
        return demoEventSpecs.mapIndexed { index, spec ->
            val host = demoHosts[spec.hostIndex]
            val eventDate = nextDate(demoDate, spec.weekday)
            val participants = (listOf(host.id) + spec.participantHostIndexes.map { demoHosts[it].id }).distinct()

            MatchEvent(
                id = spec.id,
                hostId = host.id,
                hostName = host.nickname,
                hostDepartment = host.faculty.rawValue,
                hostProfileImageFilename = null,
                hostMBTI = host.mbti,
                hostCampus = host.campus,
                campus = spec.campus,
                campuses = listOf(spec.campus),
                weekday = spec.weekday,
                period = spec.periods.firstOrNull() ?: 1,
                periods = spec.periods,
                genres = spec.genres,
                description = spec.description,
                maxParticipants = spec.maxParticipants,
                currentParticipants = participants.size,
                participantIDs = participants,
                isGuerrilla = spec.isGuerrilla,
                createdAt = Date(now - 60_000L * (12 + index * 9)),
                eventDate = eventDate,
                expireAt = DateUtil.endOfDay(eventDate),
                locationName = spec.locationName,
                latitude = spec.latitude,
                longitude = spec.longitude
            )
        }
    }

    private val demoEventSpecs: List<DemoEventSpec>
        get() = listOf(
        spec("10000000-0000-4000-8000-000000000001", 0, listOf(2), Campus.HIGASHI_HIROSHIMA, Weekday.MONDAY, listOf(2), listOf(EventGenre.STUDY), "中央図書館でSwiftの課題を一緒に進めたい", 4, false, "中央図書館", 34.402993, 132.7134426),
        spec("10000000-0000-4000-8000-000000000002", 1, listOf(), Campus.HIGASHI_HIROSHIMA, Weekday.TUESDAY, listOf(3, 4), listOf(EventGenre.PLAY), "ミライクリエでボードゲームしませんか", 5, false, "MIRAI CREA", 34.397890, 132.713760),
        spec("10000000-0000-4000-8000-000000000003", 2, listOf(0), Campus.HIGASHI_HIROSHIMA, Weekday.WEDNESDAY, listOf(3), listOf(EventGenre.MEALS), "西2食堂で昼ごはん食べながら雑談したい", 3, false, "西2食堂(総食)", 34.398290, 132.711320),
        spec("10000000-0000-4000-8000-000000000004", 1, listOf(), Campus.HIGASHI_HIROSHIMA, Weekday.THURSDAY, listOf(2), listOf(EventGenre.STUDY, EventGenre.PLAY), "工学部棟近くで研究室選びの話を聞きたい", 4, false, "工学部棟", 34.400677, 132.713677),
        spec("10000000-0000-4000-8000-000000000005", 0, listOf(), Campus.HIGASHI_HIROSHIMA, Weekday.FRIDAY, listOf(4), listOf(EventGenre.MEALS, EventGenre.ROMANCE), "マーメイドカフェで軽くお茶できる人", 2, false, "マーメイドカフェ", 34.403600, 132.713420),
        spec("10000000-0000-4000-8000-000000000006", 2, listOf(), Campus.HIGASHI_HIROSHIMA, Weekday.MONDAY, listOf(4), listOf(EventGenre.STUDY), "教育学部棟あたりでレポート会したい", 4, false, "教育学部棟", 34.403465, 132.711280),
        spec("10000000-0000-4000-8000-000000000007", 1, listOf(0), Campus.HIGASHI_HIROSHIMA, Weekday.TUESDAY, listOf(5), listOf(EventGenre.PLAY), "北体育館の近くで運動したい人募集", 6, false, "北体育館", 34.4046876, 132.7103247),
        spec("10000000-0000-4000-8000-000000000008", 0, listOf(), Campus.HIGASHI_HIROSHIMA, Weekday.WEDNESDAY, listOf(2), listOf(EventGenre.MEALS), "北1食堂で早めの昼ごはん", 3, false, "北1食堂(理食)", 34.403139, 132.714286),
        spec("10000000-0000-4000-8000-000000000009", 2, listOf(), Campus.HIGASHI_HIROSHIMA, Weekday.THURSDAY, listOf(3), listOf(EventGenre.STUDY, EventGenre.ROMANCE), "文学部棟近くで読書好きと話したい", 3, false, "文学部棟", 34.403649, 132.712465),
        spec("10000000-0000-4000-8000-000000000010", 1, listOf(), Campus.HIGASHI_HIROSHIMA, (Weekday.from() ?: Weekday.FRIDAY), listOf(4), listOf(EventGenre.MEALS, EventGenre.PLAY), "今からサタケ前で少し話せる人", 3, true, "サタケメモリアルホール", 34.402890, 132.712310),
        spec("10000000-0000-4000-8000-000000000011", 3, listOf(4), Campus.KASUMI, Weekday.MONDAY, listOf(3), listOf(EventGenre.STUDY), "霞図書館で実習記録を一緒に整理したい", 4, false, "霞図書館", 34.381010, 132.480660),
        spec("10000000-0000-4000-8000-000000000012", 4, listOf(), Campus.KASUMI, Weekday.TUESDAY, listOf(2), listOf(EventGenre.MEALS), "ヴィオラダイニングでランチできる人", 3, false, "ヴィオラダイニング(2F)", 34.380970, 132.479080),
        spec("10000000-0000-4000-8000-000000000013", 5, listOf(3), Campus.KASUMI, Weekday.WEDNESDAY, listOf(2), listOf(EventGenre.STUDY), "歯学部近くで小テスト対策したい", 4, false, "歯学部", 34.380660, 132.478610),
        spec("10000000-0000-4000-8000-000000000014", 3, listOf(), Campus.KASUMI, Weekday.THURSDAY, listOf(4), listOf(EventGenre.PLAY), "霞体育館周辺で軽く体を動かしたい", 5, false, "霞体育館", 34.381990, 132.480520),
        spec("10000000-0000-4000-8000-000000000015", 4, listOf(), Campus.KASUMI, Weekday.FRIDAY, listOf(4), listOf(EventGenre.STUDY, EventGenre.MEALS), "薬学部の近くで勉強してからご飯", 3, false, "薬学部", 34.381540, 132.478890),
        spec("10000000-0000-4000-8000-000000000016", 5, listOf(), Campus.KASUMI, Weekday.MONDAY, listOf(4), listOf(EventGenre.MEALS, EventGenre.ROMANCE), "ヴィオラショップ前で短めにお茶したい", 2, false, "ヴィオラショップ(1F)", 34.380970, 132.478870),
        spec("10000000-0000-4000-8000-000000000017", 3, listOf(5), Campus.KASUMI, Weekday.TUESDAY, listOf(3), listOf(EventGenre.STUDY), "医学部棟近くで国試の話を聞きたい", 4, false, "医学部", 34.380870, 132.479670),
        spec("10000000-0000-4000-8000-000000000018", 4, listOf(), Campus.KASUMI, Weekday.WEDNESDAY, listOf(5), listOf(EventGenre.PLAY), "凌雲棟あたりで気分転換に散歩", 4, false, "凌雲棟", 34.380390, 132.480760),
        spec("10000000-0000-4000-8000-000000000019", 5, listOf(), Campus.KASUMI, Weekday.THURSDAY, listOf(2), listOf(EventGenre.MEALS), "広島大学病院近くで昼休みに集合", 3, false, "広島大学病院", 34.379680, 132.477940),
        spec("10000000-0000-4000-8000-000000000020", 3, listOf(), Campus.KASUMI, (Weekday.from() ?: Weekday.FRIDAY), listOf(3), listOf(EventGenre.STUDY, EventGenre.PLAY), "今から霞図書館前で少し作業しませんか", 3, true, "霞図書館", 34.381010, 132.480660),
        spec("10000000-0000-4000-8000-000000000021", 6, listOf(7), Campus.HIGASHI_SENDA, Weekday.MONDAY, listOf(5), listOf(EventGenre.STUDY), "東千田未来創生センターでレポート作業", 4, false, "東千田未来創生センター", 34.381040, 132.457260),
        spec("10000000-0000-4000-8000-000000000022", 7, listOf(), Campus.HIGASHI_SENDA, Weekday.TUESDAY, listOf(5), listOf(EventGenre.MEALS), "プナナダイニングで夜ごはん前に集合", 3, false, "プナナダイニング", 34.380720, 132.457530),
        spec("10000000-0000-4000-8000-000000000023", 8, listOf(6), Campus.HIGASHI_SENDA, Weekday.WEDNESDAY, listOf(5), listOf(EventGenre.STUDY, EventGenre.ROMANCE), "A棟周辺で読書と雑談をしたい", 3, false, "A棟", 34.380490, 132.457230),
        spec("10000000-0000-4000-8000-000000000024", 6, listOf(), Campus.HIGASHI_SENDA, Weekday.THURSDAY, listOf(4), listOf(EventGenre.PLAY), "新体育館の近くで軽く運動したい", 5, false, "新体育館(L棟6F)", 34.380720, 132.457530),
        spec("10000000-0000-4000-8000-000000000025", 7, listOf(), Campus.HIGASHI_SENDA, Weekday.FRIDAY, listOf(5), listOf(EventGenre.STUDY), "B棟近くで資格勉強を一緒に", 4, false, "B棟", 34.380410, 132.456800),
        spec("10000000-0000-4000-8000-000000000026", 8, listOf(), Campus.HIGASHI_SENDA, Weekday.MONDAY, listOf(4), listOf(EventGenre.MEALS, EventGenre.PLAY), "プナナショップ前で軽く休憩", 3, false, "プナナショップ", 34.380720, 132.457530),
        spec("10000000-0000-4000-8000-000000000027", 6, listOf(), Campus.HIGASHI_SENDA, Weekday.TUESDAY, listOf(4), listOf(EventGenre.STUDY), "C棟あたりで判例読み合わせ", 4, false, "C棟", 34.380060, 132.456990),
        spec("10000000-0000-4000-8000-000000000028", 7, listOf(8), Campus.HIGASHI_SENDA, Weekday.WEDNESDAY, listOf(4), listOf(EventGenre.PLAY, EventGenre.ROMANCE), "日赤病院前駅から近いところで雑談", 3, false, "東千田キャンパス正門付近", 34.3804717, 132.4576912),
        spec("10000000-0000-4000-8000-000000000029", 8, listOf(), Campus.HIGASHI_SENDA, Weekday.THURSDAY, listOf(5), listOf(EventGenre.MEALS), "S棟近くで授業後にご飯相談", 3, false, "S棟", 34.380330, 132.457680),
        spec("10000000-0000-4000-8000-000000000030", 6, listOf(), Campus.HIGASHI_SENDA, (Weekday.from() ?: Weekday.FRIDAY), listOf(5), listOf(EventGenre.MEALS, EventGenre.PLAY), "今から東千田キャンパス内で合流できる人", 3, true, "東千田キャンパス", 34.3804717, 132.4576912),
        )

    private fun spec(
        id: String,
        hostIndex: Int,
        participantHostIndexes: List<Int>,
        campus: Campus,
        weekday: Weekday,
        periods: List<Int>,
        genres: List<EventGenre>,
        description: String,
        maxParticipants: Int,
        isGuerrilla: Boolean,
        locationName: String,
        latitude: Double,
        longitude: Double
    ) = DemoEventSpec(
        normalizeUUID(id), hostIndex, participantHostIndexes, campus, weekday, periods, genres,
        description, maxParticipants, isGuerrilla, locationName, latitude, longitude
    )

    private fun makeDemoChatThreads(events: List<MatchEvent>): List<ChatThread> {
        val now = System.currentTimeMillis()
        fun ago(minutes: Int) = Date(now - minutes * 60_000L)

        return listOf(
            ChatThread(
                id = demoChatThreadIds[0],
                kind = ChatThreadKind.GROUP,
                openChatSlot = OpenChatSlot(Weekday.MONDAY, 2),
                eventId = null,
                participantIDs = listOf("demo-akari-yamamoto", "demo-mio-sato"),
                partnerMemberId = null,
                partnerName = "月曜日 2限",
                partnerDepartment = "オープンチャット",
                partnerProfileImageFilename = null,
                subtitle = "同じ空きコマの学生が参加できます",
                messages = listOf(
                    ChatMessage(text = "月2空いてる人いますか？中央図書館あたりにいます。", senderId = "demo-akari-yamamoto", senderName = "山本あかり", sentAt = ago(48)),
                    ChatMessage(text = "います！Swiftの課題を少し進めたいです。", senderId = "demo-mio-sato", senderName = "佐藤みお", sentAt = ago(42))
                ),
                createdAt = ago(120)
            ),
            ChatThread(
                id = demoChatThreadIds[1],
                kind = ChatThreadKind.GROUP,
                openChatSlot = OpenChatSlot(Weekday.TUESDAY, 3),
                eventId = null,
                participantIDs = listOf("demo-ryo-tanaka", "demo-haruto-kimura"),
                partnerMemberId = null,
                partnerName = "火曜日 3限",
                partnerDepartment = "オープンチャット",
                partnerProfileImageFilename = null,
                subtitle = "同じ空きコマの学生が参加できます",
                messages = listOf(
                    ChatMessage(text = "火3、ミライクリエでボドゲできそうな人います？", senderId = "demo-ryo-tanaka", senderName = "田中凌", sentAt = ago(36)),
                    ChatMessage(text = "参加したいです。3限後までなら大丈夫です。", senderId = "demo-haruto-kimura", senderName = "木村陽翔", sentAt = ago(30))
                ),
                createdAt = ago(90)
            ),
            ChatThread(
                id = demoChatThreadIds[2],
                kind = ChatThreadKind.EVENT_GROUP,
                openChatSlot = null,
                eventId = events[0].id,
                participantIDs = listOf("demo-akari-yamamoto", "demo-mio-sato"),
                partnerMemberId = "demo-akari-yamamoto",
                partnerName = "山本あかり",
                partnerDepartment = Faculty.INFORMATICS.rawValue,
                partnerProfileImageFilename = null,
                subtitle = "${events[0].scheduleLabel} · ${events[0].primaryGenre.rawValue}",
                messages = listOf(
                    ChatMessage(text = "今日は中央図書館の1階で集まる予定です。", senderId = "demo-akari-yamamoto", senderName = "山本あかり", sentAt = ago(25)),
                    ChatMessage(text = "了解です。途中参加でも大丈夫ですか？", senderId = "demo-mio-sato", senderName = "佐藤みお", sentAt = ago(20)),
                    ChatMessage(text = "大丈夫です！", senderId = "demo-akari-yamamoto", senderName = "山本あかり", sentAt = ago(18))
                ),
                createdAt = ago(80)
            )
        )
    }

    /** date 以降で最初に weekday になる日（0時） */
    private fun nextDate(date: Date, weekday: Weekday): Date {
        val todayStart = DateUtil.startOfDay(date)
        val cal = Calendar.getInstance().apply { time = todayStart }
        var daysToAdd = weekday.rawValue - cal.get(Calendar.DAY_OF_WEEK)
        if (daysToAdd < 0) daysToAdd += 7
        cal.add(Calendar.DAY_OF_YEAR, daysToAdd)
        return cal.time
    }
}
