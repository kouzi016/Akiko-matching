package koji.akiko_matching.model

enum class CampusFacilityType(val rawValue: String) {
    FACULTY("学部棟"),
    CAFETERIA("食堂"),
    SHOP("ショップ"),
    LIBRARY("図書館"),
    GYM("体育館"),
    GROUND("グラウンド・競技場"),
    SUPPORT("支援・交流施設"),
    HALL("ホール"),
    OTHER("その他")
}

data class CampusFacility(
    val name: String,
    val type: CampusFacilityType,
    val campus: Campus,
    val latitude: Double,
    val longitude: Double,
    val businessHours: String?,
    val note: String?,
    val id: String = newUUID()
)

object CampusData {
    val facilities: List<CampusFacility> = listOf(

        // 東広島キャンパス - 食堂 (座標: NAVITIME verified)
        CampusFacility("北1食堂(理食)", CampusFacilityType.CAFETERIA, Campus.HIGASHI_HIROSHIMA, 34.403139, 132.714286, "08:00〜19:30", null),
        CampusFacility("北1レストラン", CampusFacilityType.CAFETERIA, Campus.HIGASHI_HIROSHIMA, 34.403200, 132.714350, "11:00〜14:30", null),
        CampusFacility("東食堂(工食)", CampusFacilityType.CAFETERIA, Campus.HIGASHI_HIROSHIMA, 34.401460, 132.713630, "11:00〜19:00", "朝食(8時～)は北1、西2食堂をご利用ください"),
        CampusFacility("大学会館食堂", CampusFacilityType.CAFETERIA, Campus.HIGASHI_HIROSHIMA, 34.398030, 132.712974, "11:00〜20:30", "朝食(8時～)は北１、西2食堂をご利用ください"),
        CampusFacility("西2食堂(総食)", CampusFacilityType.CAFETERIA, Campus.HIGASHI_HIROSHIMA, 34.398290, 132.711320, "08:00〜19:00", null),
        CampusFacility("北2食堂(教食)", CampusFacilityType.CAFETERIA, Campus.HIGASHI_HIROSHIMA, 34.402671, 132.711574, "10:00〜13:30", "朝食(8時～)は北1、西2食堂をご利用ください"),
        CampusFacility("BBB", CampusFacilityType.CAFETERIA, Campus.HIGASHI_HIROSHIMA, 34.402700, 132.711600, "10:00〜13:00", "パンがなくなり次第、閉店時間より前に閉店することがあります"),
        CampusFacility("マーメイドカフェ", CampusFacilityType.CAFETERIA, Campus.HIGASHI_HIROSHIMA, 34.403600, 132.713420, null, null),

        // 霞キャンパス
        CampusFacility("広島大学病院", CampusFacilityType.OTHER, Campus.KASUMI, 34.379680, 132.477940, null, null),
        CampusFacility("凌雲棟", CampusFacilityType.OTHER, Campus.KASUMI, 34.380390, 132.480760, null, null),
        CampusFacility("薬学部", CampusFacilityType.FACULTY, Campus.KASUMI, 34.381540, 132.478890, null, null),
        CampusFacility("歯学部", CampusFacilityType.FACULTY, Campus.KASUMI, 34.380660, 132.478610, null, null),
        CampusFacility("医学部", CampusFacilityType.FACULTY, Campus.KASUMI, 34.380870, 132.479670, null, null),
        CampusFacility("ヴィオラダイニング(2F)", CampusFacilityType.CAFETERIA, Campus.KASUMI, 34.380970, 132.479080, "08:00〜20:00", null),
        CampusFacility("ヴィオラショップ(1F)", CampusFacilityType.SHOP, Campus.KASUMI, 34.380970, 132.478870, "08:30〜18:00", null),
        CampusFacility("霞体育館", CampusFacilityType.GYM, Campus.KASUMI, 34.381990, 132.480520, null, null),
        CampusFacility("霞図書館", CampusFacilityType.LIBRARY, Campus.KASUMI, 34.381010, 132.480660, "08:30〜22:00", null),

        // 学部棟 (東広島) (座標: NAVITIME verified)
        CampusFacility("総合科学部棟", CampusFacilityType.FACULTY, Campus.HIGASHI_HIROSHIMA, 34.399545, 132.710756, null, null),
        CampusFacility("文学部棟", CampusFacilityType.FACULTY, Campus.HIGASHI_HIROSHIMA, 34.403649, 132.712465, null, null),
        CampusFacility("教育学部棟", CampusFacilityType.FACULTY, Campus.HIGASHI_HIROSHIMA, 34.403465, 132.711280, null, null),
        CampusFacility("経済学部棟", CampusFacilityType.FACULTY, Campus.HIGASHI_HIROSHIMA, 34.404156, 132.713699, null, null),
        CampusFacility("理学部棟", CampusFacilityType.FACULTY, Campus.HIGASHI_HIROSHIMA, 34.404204, 132.715299, null, null),
        CampusFacility("工学部棟", CampusFacilityType.FACULTY, Campus.HIGASHI_HIROSHIMA, 34.400677, 132.713677, null, null),
        CampusFacility("生物生産学部棟", CampusFacilityType.FACULTY, Campus.HIGASHI_HIROSHIMA, 34.397999, 132.715330, null, null),
        CampusFacility("情報科学部棟", CampusFacilityType.FACULTY, Campus.HIGASHI_HIROSHIMA, 34.401740, 132.714550, null, null),

        // 東千田キャンパス
        CampusFacility("A棟", CampusFacilityType.OTHER, Campus.HIGASHI_SENDA, 34.380490, 132.457230, null, null),
        CampusFacility("古体育館(A棟6F)", CampusFacilityType.GYM, Campus.HIGASHI_SENDA, 34.380490, 132.457230, null, null),
        CampusFacility("B棟", CampusFacilityType.OTHER, Campus.HIGASHI_SENDA, 34.380410, 132.456800, null, null),
        CampusFacility("C棟", CampusFacilityType.OTHER, Campus.HIGASHI_SENDA, 34.380060, 132.456990, null, null),
        CampusFacility("慎思棟(L棟)", CampusFacilityType.OTHER, Campus.HIGASHI_SENDA, 34.380720, 132.457530, null, null),
        CampusFacility("新体育館(L棟6F)", CampusFacilityType.GYM, Campus.HIGASHI_SENDA, 34.380720, 132.457530, null, null),
        CampusFacility("S棟", CampusFacilityType.OTHER, Campus.HIGASHI_SENDA, 34.380330, 132.457680, null, null),
        CampusFacility("東千田未来創生センター", CampusFacilityType.SUPPORT, Campus.HIGASHI_SENDA, 34.381040, 132.457260, null, null),
        CampusFacility("プナナダイニング", CampusFacilityType.CAFETERIA, Campus.HIGASHI_SENDA, 34.380720, 132.457530, "11:00〜19:45", "14～16時は一時閉店します"),
        CampusFacility("プナナショップ", CampusFacilityType.SHOP, Campus.HIGASHI_SENDA, 34.380720, 132.457530, "10:00〜18:00", "PCヘルプデスクは電話でお問い合わせください。082-254-1406 10時～17時"),

        // 図書館 (座標: NAVITIME verified)
        CampusFacility("中央図書館", CampusFacilityType.LIBRARY, Campus.HIGASHI_HIROSHIMA, 34.402993, 132.7134426, "08:30〜22:00", "休業期間などは時間が異なります"),
        CampusFacility("西図書館", CampusFacilityType.LIBRARY, Campus.HIGASHI_HIROSHIMA, 34.3986295, 132.7107418, "08:30〜22:00", null),
        CampusFacility("東図書館", CampusFacilityType.LIBRARY, Campus.HIGASHI_HIROSHIMA, 34.3986738, 132.713891, "08:30〜22:00", null),

        // 体育館 (座標: キャンパスマップ準拠)
        CampusFacility("西体育館", CampusFacilityType.GYM, Campus.HIGASHI_HIROSHIMA, 34.399600, 132.709500, null, null),
        CampusFacility("東体育館", CampusFacilityType.GYM, Campus.HIGASHI_HIROSHIMA, 34.3987657, 132.7153078, null, null),
        CampusFacility("北体育館", CampusFacilityType.GYM, Campus.HIGASHI_HIROSHIMA, 34.4046876, 132.7103247, null, null),

        // グラウンド・競技場
        CampusFacility("西グラウンド", CampusFacilityType.GROUND, Campus.HIGASHI_HIROSHIMA, 34.400400, 132.709360, null, null),
        CampusFacility("北グラウンド", CampusFacilityType.GROUND, Campus.HIGASHI_HIROSHIMA, 34.404560, 132.709760, null, null),
        CampusFacility("陸上競技場", CampusFacilityType.GROUND, Campus.HIGASHI_HIROSHIMA, 34.394390, 132.711340, null, null),
        CampusFacility("南グラウンド", CampusFacilityType.GROUND, Campus.HIGASHI_HIROSHIMA, 34.394980, 132.714610, null, null),

        // 支援・交流施設など
        CampusFacility("MIRAI CREA", CampusFacilityType.SUPPORT, Campus.HIGASHI_HIROSHIMA, 34.397890, 132.713760, null, "広島大学 ミライクリエ"),
        CampusFacility("学生プラザ", CampusFacilityType.SUPPORT, Campus.HIGASHI_HIROSHIMA, 34.400599, 132.711085, null, null),
        CampusFacility("サタケメモリアルホール", CampusFacilityType.HALL, Campus.HIGASHI_HIROSHIMA, 34.402890, 132.712310, null, null),
        CampusFacility("教科書センター", CampusFacilityType.LIBRARY, Campus.HIGASHI_HIROSHIMA, 34.401050, 132.711570, null, null),
    )
}
