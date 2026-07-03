import Foundation
import MapKit

enum CampusFacilityType: String, CaseIterable {
    case faculty = "学部棟"
    case cafeteria = "食堂"
    case shop = "ショップ"
    case library = "図書館"
    case gym = "体育館"
    case ground = "グラウンド・競技場"
    case support = "支援・交流施設"
    case hall = "ホール"
    case other = "その他"
}

struct CampusFacility: Identifiable, Hashable {
    let id = UUID()
    let name: String
    let type: CampusFacilityType
    let campus: CampusType
    let latitude: Double
    let longitude: Double
    let businessHours: String?
    let note: String?
    
    var coordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(latitude: latitude, longitude: longitude)
    }
}

enum CampusType: String {
    case higashiHiroshima = "東広島キャンパス"
    case kasumi = "霞キャンパス"
    case higashiSenda = "東千田キャンパス"
}

struct CampusData {
    static let facilities: [CampusFacility] = [
        // 東広島キャンパス - 食堂 (座標: NAVITIME verified)
        CampusFacility(name: "北1食堂(理食)", type: .cafeteria, campus: .higashiHiroshima, latitude: 34.403139, longitude: 132.714286, businessHours: "08:00〜19:30", note: nil),
        CampusFacility(name: "北1レストラン", type: .cafeteria, campus: .higashiHiroshima, latitude: 34.403200, longitude: 132.714350, businessHours: "11:00〜14:30", note: nil),
        CampusFacility(name: "東食堂(工食)", type: .cafeteria, campus: .higashiHiroshima, latitude: 34.401460, longitude: 132.713630, businessHours: "11:00〜19:00", note: "朝食(8時～)は北1、西2食堂をご利用ください"), // ユーザー指定座標
        CampusFacility(name: "大学会館食堂", type: .cafeteria, campus: .higashiHiroshima, latitude: 34.398030, longitude: 132.712974, businessHours: "11:00〜20:30", note: "朝食(8時～)は北１、西2食堂をご利用ください"),
        CampusFacility(name: "西2食堂(総食)", type: .cafeteria, campus: .higashiHiroshima, latitude: 34.398290, longitude: 132.711320, businessHours: "08:00〜19:00", note: nil),
        CampusFacility(name: "北2食堂(教食)", type: .cafeteria, campus: .higashiHiroshima, latitude: 34.402671, longitude: 132.711574, businessHours: "10:00〜13:30", note: "朝食(8時～)は北1、西2食堂をご利用ください"),
        CampusFacility(name: "BBB", type: .cafeteria, campus: .higashiHiroshima, latitude: 34.402700, longitude: 132.711600, businessHours: "10:00〜13:00", note: "パンがなくなり次第、閉店時間より前に閉店することがあります"), // 北2食堂と重ならないよう少しずらす
        CampusFacility(name: "マーメイドカフェ", type: .cafeteria, campus: .higashiHiroshima, latitude: 34.403600, longitude: 132.713420, businessHours: nil, note: nil),
        
        // 霞キャンパス
        CampusFacility(name: "広島大学病院", type: .other, campus: .kasumi, latitude: 34.379680, longitude: 132.477940, businessHours: nil, note: nil),
        CampusFacility(name: "凌雲棟", type: .other, campus: .kasumi, latitude: 34.380390, longitude: 132.480760, businessHours: nil, note: nil),
        CampusFacility(name: "薬学部", type: .faculty, campus: .kasumi, latitude: 34.381540, longitude: 132.478890, businessHours: nil, note: nil),
        CampusFacility(name: "歯学部", type: .faculty, campus: .kasumi, latitude: 34.380660, longitude: 132.478610, businessHours: nil, note: nil),
        CampusFacility(name: "医学部", type: .faculty, campus: .kasumi, latitude: 34.380870, longitude: 132.479670, businessHours: nil, note: nil),
        CampusFacility(name: "ヴィオラダイニング(2F)", type: .cafeteria, campus: .kasumi, latitude: 34.380970, longitude: 132.479080, businessHours: "08:00〜20:00", note: nil),
        CampusFacility(name: "ヴィオラショップ(1F)", type: .shop, campus: .kasumi, latitude: 34.380970, longitude: 132.478870, businessHours: "08:30〜18:00", note: nil),
        CampusFacility(name: "霞体育館", type: .gym, campus: .kasumi, latitude: 34.381990, longitude: 132.480520, businessHours: nil, note: nil),
        CampusFacility(name: "霞図書館", type: .library, campus: .kasumi, latitude: 34.381010, longitude: 132.480660, businessHours: "08:30〜22:00", note: nil),
        
        // 学部棟 (東広島) (座標: NAVITIME verified)
        CampusFacility(name: "総合科学部棟", type: .faculty, campus: .higashiHiroshima, latitude: 34.399545, longitude: 132.710756, businessHours: nil, note: nil),
        CampusFacility(name: "文学部棟", type: .faculty, campus: .higashiHiroshima, latitude: 34.403649, longitude: 132.712465, businessHours: nil, note: nil),
        CampusFacility(name: "教育学部棟", type: .faculty, campus: .higashiHiroshima, latitude: 34.403465, longitude: 132.711280, businessHours: nil, note: nil),
        CampusFacility(name: "経済学部棟", type: .faculty, campus: .higashiHiroshima, latitude: 34.404156, longitude: 132.713699, businessHours: nil, note: nil),
        CampusFacility(name: "理学部棟", type: .faculty, campus: .higashiHiroshima, latitude: 34.404204, longitude: 132.715299, businessHours: nil, note: nil),
        CampusFacility(name: "工学部棟", type: .faculty, campus: .higashiHiroshima, latitude: 34.400677, longitude: 132.713677, businessHours: nil, note: nil),
        CampusFacility(name: "生物生産学部棟", type: .faculty, campus: .higashiHiroshima, latitude: 34.397999, longitude: 132.715330, businessHours: nil, note: nil),
        CampusFacility(name: "情報科学部棟", type: .faculty, campus: .higashiHiroshima, latitude: 34.401740, longitude: 132.714550, businessHours: nil, note: nil), // ユーザー指定座標
        
        // 東千田キャンパス
        CampusFacility(name: "A棟", type: .other, campus: .higashiSenda, latitude: 34.380490, longitude: 132.457230, businessHours: nil, note: nil),
        CampusFacility(name: "古体育館(A棟6F)", type: .gym, campus: .higashiSenda, latitude: 34.380490, longitude: 132.457230, businessHours: nil, note: nil),
        CampusFacility(name: "B棟", type: .other, campus: .higashiSenda, latitude: 34.380410, longitude: 132.456800, businessHours: nil, note: nil),
        CampusFacility(name: "C棟", type: .other, campus: .higashiSenda, latitude: 34.380060, longitude: 132.456990, businessHours: nil, note: nil),
        CampusFacility(name: "慎思棟(L棟)", type: .other, campus: .higashiSenda, latitude: 34.380720, longitude: 132.457530, businessHours: nil, note: nil),
        CampusFacility(name: "新体育館(L棟6F)", type: .gym, campus: .higashiSenda, latitude: 34.380720, longitude: 132.457530, businessHours: nil, note: nil),
        CampusFacility(name: "S棟", type: .other, campus: .higashiSenda, latitude: 34.380330, longitude: 132.457680, businessHours: nil, note: nil),
        CampusFacility(name: "東千田未来創生センター", type: .support, campus: .higashiSenda, latitude: 34.381040, longitude: 132.457260, businessHours: nil, note: nil),
        CampusFacility(name: "プナナダイニング", type: .cafeteria, campus: .higashiSenda, latitude: 34.380720, longitude: 132.457530, businessHours: "11:00〜19:45", note: "14～16時は一時閉店します"),
        CampusFacility(name: "プナナショップ", type: .shop, campus: .higashiSenda, latitude: 34.380720, longitude: 132.457530, businessHours: "10:00〜18:00", note: "PCヘルプデスクは電話でお問い合わせください。082-254-1406 10時～17時"),
        
        // 図書館 (座標: NAVITIME verified)
        CampusFacility(name: "中央図書館", type: .library, campus: .higashiHiroshima, latitude: 34.402993, longitude: 132.7134426, businessHours: "08:30〜22:00", note: "休業期間などは時間が異なります"),
        CampusFacility(name: "西図書館", type: .library, campus: .higashiHiroshima, latitude: 34.3986295, longitude: 132.7107418, businessHours: "08:30〜22:00", note: nil),
        CampusFacility(name: "東図書館", type: .library, campus: .higashiHiroshima, latitude: 34.3986738, longitude: 132.713891, businessHours: "08:30〜22:00", note: nil),
        
        // 体育館 (座標: キャンパスマップ準拠)
        CampusFacility(name: "西体育館", type: .gym, campus: .higashiHiroshima, latitude: 34.399600, longitude: 132.709500, businessHours: nil, note: nil),
        CampusFacility(name: "東体育館", type: .gym, campus: .higashiHiroshima, latitude: 34.3987657, longitude: 132.7153078, businessHours: nil, note: nil),
        CampusFacility(name: "北体育館", type: .gym, campus: .higashiHiroshima, latitude: 34.4046876, longitude: 132.7103247, businessHours: nil, note: nil),
        
        // グラウンド・競技場
        CampusFacility(name: "西グラウンド", type: .ground, campus: .higashiHiroshima, latitude: 34.400400, longitude: 132.709360, businessHours: nil, note: nil),
        CampusFacility(name: "北グラウンド", type: .ground, campus: .higashiHiroshima, latitude: 34.404560, longitude: 132.709760, businessHours: nil, note: nil),
        CampusFacility(name: "陸上競技場", type: .ground, campus: .higashiHiroshima, latitude: 34.394390, longitude: 132.711340, businessHours: nil, note: nil),
        CampusFacility(name: "南グラウンド", type: .ground, campus: .higashiHiroshima, latitude: 34.394980, longitude: 132.714610, businessHours: nil, note: nil),
        
        // 支援・交流施設など
        CampusFacility(name: "MIRAI CREA", type: .support, campus: .higashiHiroshima, latitude: 34.397890, longitude: 132.713760, businessHours: nil, note: "広島大学 ミライクリエ"),
        CampusFacility(name: "学生プラザ", type: .support, campus: .higashiHiroshima, latitude: 34.400599, longitude: 132.711085, businessHours: nil, note: nil),
        CampusFacility(name: "サタケメモリアルホール", type: .hall, campus: .higashiHiroshima, latitude: 34.402890, longitude: 132.712310, businessHours: nil, note: nil),
        CampusFacility(name: "教科書センター", type: .library, campus: .higashiHiroshima, latitude: 34.401050, longitude: 132.711570, businessHours: nil, note: nil),
    ]
}
