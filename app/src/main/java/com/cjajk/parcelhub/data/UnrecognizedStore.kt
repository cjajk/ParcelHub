package com.cjajk.parcelhub.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class UnrecognizedSms(
    val id: Long,
    val time: Long,
    val sender: String,
    val body: String,
    val reason: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("time", time)
        put("sender", sender)
        put("body", body)
        put("reason", reason)
    }

    companion object {
        fun fromJson(o: JSONObject): UnrecognizedSms = UnrecognizedSms(
            id = o.optLong("id"),
            time = o.optLong("time"),
            sender = o.optString("sender", ""),
            body = o.optString("body", ""),
            reason = o.optString("reason", "")
        )
    }
}

/**
 * 没解析出来的快递短信先存起来，用户可以在首页手动补录，避免"短信收到了但 App 里啥都没有"。
 * 最多保留 50 条，正文只存前 300 字。
 */
class UnrecognizedStore(context: Context) {
    private val sp = context.getSharedPreferences("parcel_hub", Context.MODE_PRIVATE)

    fun all(): List<UnrecognizedSms> {
        val raw = sp.getString(KEY, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { UnrecognizedSms.fromJson(arr.getJSONObject(it)) }
        }.getOrElse { emptyList() }
    }

    fun add(sender: String, body: String, reason: String) {
        val list = all().toMutableList()
        val now = System.currentTimeMillis()
        // 同一条短信 10 分钟内不重复记录（多卡/重复下发）
        if (list.any { it.body == body && now - it.time < 10 * 60 * 1000 }) return
        list.add(0, UnrecognizedSms(now, now, sender, body.take(300), reason))
        save(list.take(50))
    }

    fun remove(id: Long) {
        save(all().filterNot { it.id == id })
    }

    fun clear() {
        save(emptyList())
    }

    private fun save(list: List<UnrecognizedSms>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp.edit().putString(KEY, arr.toString()).apply()
    }

    companion object {
        private const val KEY = "unrecognized_sms"
    }
}