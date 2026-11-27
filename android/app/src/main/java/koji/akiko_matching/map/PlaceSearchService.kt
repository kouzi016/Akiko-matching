package koji.akiko_matching.map

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.cos

/** MKMapItem 相当の検索結果 */
data class MapPlace(
    val id: String,
    val name: String?,
    val latitude: Double,
    val longitude: Double,
    /** placemark.title 相当（住所） */
    val address: String?,
    val phoneNumber: String?,
    val url: String?
)

/** MKCoordinateRegion 相当 */
data class MapRegion(
    val centerLat: Double,
    val centerLon: Double,
    val latitudeDelta: Double,
    val longitudeDelta: Double
) {
    val south get() = centerLat - latitudeDelta / 2
    val north get() = centerLat + latitudeDelta / 2
    val west get() = centerLon - longitudeDelta / 2
    val east get() = centerLon + longitudeDelta / 2

    fun contains(lat: Double, lon: Double) =
        kotlin.math.abs(lat - centerLat) <= latitudeDelta / 2 && kotlin.math.abs(lon - centerLon) <= longitudeDelta / 2

    companion object {
        /** MKCoordinateRegion(center:latitudinalMeters:longitudinalMeters:) */
        fun meters(lat: Double, lon: Double, latMeters: Double, lonMeters: Double = latMeters): MapRegion {
            val latDelta = latMeters / 111_000.0
            val lonDelta = lonMeters / (111_000.0 * cos(Math.toRadians(lat)))
            return MapRegion(lat, lon, latDelta, lonDelta)
        }
    }
}

/**
 * MKLocalSearch の代替。OpenStreetMap のデータを無料 API で検索する。
 * - カテゴリ・名前検索: Overpass API（表示範囲内）
 * - 見つからない場合の住所・地名検索: Nominatim（範囲限定）
 */
object PlaceSearchService {
    private const val TAG = "PlaceSearch"
    private const val USER_AGENT = "AkikoMatching/1.0 (Android; Hiroshima University student project)"
    private val overpassEndpoints = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )

    /** Nominatim で使うカテゴリ名（英語の special phrase） */
    private fun nominatimCategory(query: String): String? = when (normalize(query)) {
        "cafe", "カフェ", "喫茶店", "coffee" -> "cafe"
        "restaurant", "レストラン", "ご飯", "ごはん", "飯", "食事", "食堂" -> "restaurant"
        "公園", "park" -> "park"
        "conveniencestore", "コンビニ" -> "convenience store"
        "bookstore", "本屋" -> "bookshop"
        "hospital", "病院" -> "hospital"
        "pharmacy", "薬局" -> "pharmacy"
        else -> null
    }

    private fun normalize(text: String) = text.lowercase()
        .replace(" ", "").replace("　", "")
        .replace("(", "").replace(")", "").replace("（", "").replace("）", "")

    /** 自然言語のカテゴリを OSM のタグ条件に変換する */
    private fun categoryFilters(query: String): List<String>? = when (normalize(query)) {
        "cafe", "カフェ", "喫茶店", "coffee" -> listOf("[\"amenity\"=\"cafe\"]")
        "restaurant", "レストラン", "ご飯", "ごはん", "飯", "食事", "食堂" ->
            listOf("[\"amenity\"~\"^(restaurant|fast_food|food_court)$\"]")
        "公園", "park" -> listOf("[\"leisure\"~\"^(park|garden|playground)$\"]")
        "conveniencestore", "コンビニ" -> listOf("[\"shop\"=\"convenience\"]")
        "bookstore", "本屋" -> listOf("[\"shop\"=\"books\"]")
        "hospital", "病院" -> listOf("[\"amenity\"~\"^(hospital|clinic)$\"]")
        "pharmacy", "薬局" -> listOf("[\"amenity\"=\"pharmacy\"]", "[\"shop\"=\"chemist\"]")
        else -> null
    }

    private fun escapeRegex(text: String): String {
        val special = "\\^$.|?*+()[]{}\""
        return buildString { text.forEach { if (special.contains(it)) append('\\'); append(it) } }
    }

    suspend fun search(query: String, region: MapRegion): List<MapPlace> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val bbox = "(${region.south},${region.west},${region.north},${region.east})"
        val filters = categoryFilters(trimmed)
        val body = if (filters != null) {
            filters.joinToString("\n") { "nwr$it$bbox;" }
        } else {
            val q = escapeRegex(trimmed)
            listOf("name", "name:ja", "brand", "name:en").joinToString("\n") { key -> "nwr[\"$key\"~\"$q\",i]$bbox;" }
        }
        val ql = "[out:json][timeout:15];\n(\n$body\n);\nout center tags 80;"

        var results = runOverpassRace(ql)
        if (results.isEmpty()) {
            // Overpass が混雑している・見つからない場合は Nominatim で検索する
            results = runNominatim(if (filters != null) nominatimCategory(trimmed) ?: trimmed else trimmed, region)
        }
        val bounded = results.filter { region.contains(it.latitude, it.longitude) && it.name != null }
        Log.d(TAG, "search '$trimmed' -> ${results.size} results, ${bounded.size} in region")
        bounded
    }

    /** 複数のミラーへ同時に問い合わせ、最初に成功した結果を使う（遅いミラーの完了は待たない） */
    private suspend fun runOverpassRace(ql: String): List<MapPlace> {
        val channel = kotlinx.coroutines.channels.Channel<List<MapPlace>?>(overpassEndpoints.size)
        val detached = kotlinx.coroutines.CoroutineScope(Dispatchers.IO)
        overpassEndpoints.forEach { endpoint ->
            detached.launch { channel.trySend(runOverpass(ql, endpoint)) }
        }
        return kotlinx.coroutines.withTimeoutOrNull(6_000) {
            var found: List<MapPlace>? = null
            var remaining = overpassEndpoints.size
            while (found == null && remaining > 0) {
                found = channel.receive()
                remaining--
            }
            found
        } ?: emptyList()
    }

    private fun runOverpass(ql: String, endpoint: String): List<MapPlace>? {
        run {
            try {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 7000
                    doOutput = true
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
                conn.outputStream.use { it.write(("data=" + URLEncoder.encode(ql, "UTF-8")).toByteArray()) }
                if (conn.responseCode != 200) {
                    Log.w(TAG, "Overpass $endpoint -> HTTP ${conn.responseCode}")
                    conn.disconnect()
                    return null
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val elements = JSONObject(text).optJSONArray("elements") ?: JSONArray()
                val list = mutableListOf<MapPlace>()
                val seen = mutableSetOf<String>()
                for (i in 0 until elements.length()) {
                    val el = elements.getJSONObject(i)
                    val tags = el.optJSONObject("tags") ?: continue
                    val lat = if (el.has("lat")) el.getDouble("lat") else el.optJSONObject("center")?.optDouble("lat") ?: continue
                    val lon = if (el.has("lon")) el.getDouble("lon") else el.optJSONObject("center")?.optDouble("lon") ?: continue
                    val name = tags.optString("name:ja").ifEmpty { tags.optString("name") }.ifEmpty { null } ?: continue
                    val key = "$name-${"%.4f".format(lat)}-${"%.4f".format(lon)}"
                    if (!seen.add(key)) continue
                    list.add(
                        MapPlace(
                            id = "${el.optString("type")}/${el.optLong("id")}",
                            name = name,
                            latitude = lat,
                            longitude = lon,
                            address = addressFromTags(tags),
                            phoneNumber = tags.optString("phone").ifEmpty { tags.optString("contact:phone") }.ifEmpty { null },
                            url = tags.optString("website").ifEmpty { tags.optString("contact:website") }.ifEmpty { null }
                        )
                    )
                }
                return list
            } catch (e: Exception) {
                Log.w(TAG, "Overpass error at $endpoint: $e")
            }
        }
        return null
    }

    private fun addressFromTags(tags: JSONObject): String? {
        tags.optString("addr:full").takeIf { it.isNotEmpty() }?.let { return it }
        val parts = listOf(
            "addr:province", "addr:city", "addr:suburb", "addr:quarter", "addr:neighbourhood",
            "addr:street", "addr:block_number", "addr:housenumber"
        ).map { tags.optString(it) }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val postcode = tags.optString("addr:postcode")
        return (if (postcode.isNotEmpty()) "〒$postcode " else "") + parts.joinToString("")
    }

    private fun runNominatim(query: String, region: MapRegion): List<MapPlace> {
        return try {
            val viewbox = "${region.west},${region.north},${region.east},${region.south}"
            val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=20&bounded=1&addressdetails=0&extratags=1" +
                "&accept-language=ja&viewbox=$viewbox&q=" + URLEncoder.encode(query, "UTF-8")
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 7000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode != 200) return emptyList()
            val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
            conn.disconnect()
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val extra = o.optJSONObject("extratags")
                val display = o.optString("display_name")
                MapPlace(
                    id = "nominatim/${o.optLong("place_id")}",
                    name = o.optString("name").ifEmpty { display.substringBefore(",") },
                    latitude = o.optString("lat").toDouble(),
                    longitude = o.optString("lon").toDouble(),
                    address = display.split(", ").reversed().drop(1).joinToString("").ifEmpty { null },
                    phoneNumber = extra?.optString("phone")?.ifEmpty { null },
                    url = extra?.optString("website")?.ifEmpty { null }
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Nominatim error: $e")
            emptyList()
        }
    }
}
