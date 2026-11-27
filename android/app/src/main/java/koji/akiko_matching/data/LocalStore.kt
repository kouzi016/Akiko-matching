package koji.akiko_matching.data

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

/**
 * iOS の UserDefaults 相当。Firestore 用のマップ表現を JSON に変換して保存する。
 * Timestamp は {"__ts": ミリ秒} として保存する。
 */
object LocalStore {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences("app_store", Context.MODE_PRIVATE)
    }

    fun getBool(key: String, default: Boolean = false) = prefs.getBoolean(key, default)
    fun setBool(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()

    fun getString(key: String): String? = prefs.getString(key, null)
    fun setString(key: String, value: String) = prefs.edit().putString(key, value).apply()

    fun getStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun setStringList(key: String, value: Collection<String>) {
        prefs.edit().putString(key, JSONArray(value.toList()).toString()).apply()
    }

    fun getMap(key: String): Map<String, Any?>? {
        val raw = prefs.getString(key, null) ?: return null
        return try {
            @Suppress("UNCHECKED_CAST")
            fromJson(JSONObject(raw)) as Map<String, Any?>
        } catch (e: Exception) {
            null
        }
    }

    fun setMap(key: String, value: Map<String, Any?>) {
        prefs.edit().putString(key, toJson(value).toString()).apply()
    }

    fun getMapList(key: String): List<Map<String, Any?>> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            @Suppress("UNCHECKED_CAST")
            (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) as Map<String, Any?> }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun setMapList(key: String, value: List<Map<String, Any?>>) {
        prefs.edit().putString(key, JSONArray(value.map { toJson(it) }).toString()).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun toJson(value: Any?): Any = when (value) {
        null -> JSONObject.NULL
        is Map<*, *> -> JSONObject().apply { value.forEach { (k, v) -> put(k.toString(), toJson(v)) } }
        is List<*> -> JSONArray().apply { value.forEach { put(toJson(it)) } }
        is Timestamp -> JSONObject().put("__ts", value.toDate().time)
        is Date -> JSONObject().put("__ts", value.time)
        else -> value
    }

    private fun fromJson(value: Any?): Any? = when (value) {
        null, JSONObject.NULL -> null
        is JSONObject -> {
            if (value.length() == 1 && value.has("__ts")) {
                Timestamp(Date(value.getLong("__ts")))
            } else {
                value.keys().asSequence().associateWith { fromJson(value.get(it)) }
            }
        }
        is JSONArray -> (0 until value.length()).map { fromJson(value.get(it)) }
        else -> value
    }
}
