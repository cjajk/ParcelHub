package com.cjajk.parcelhub.data

import android.content.Context
import org.json.JSONArray

class PackageStore(context: Context) {
    private val sp = context.getSharedPreferences("parcel_hub", Context.MODE_PRIVATE)
    private val lock = Any()

    // 内存缓存：避免每次操作都从 SP 读全量 JSON
    @Volatile
    private var cache: MutableList<PackageRecord>? = null

    private fun load(): MutableList<PackageRecord> {
        cache?.let { return it }
        val raw = sp.getString("packages", "[]") ?: "[]"
        val list = mutableListOf<PackageRecord>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                list.add(PackageRecord.fromJson(arr.getJSONObject(i)))
            }
        }
        cache = list
        return list
    }

    private fun persist() {
        val list = cache ?: return
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp.edit().putString("packages", arr.toString()).apply()
    }

    fun getAll(): MutableList<PackageRecord> = synchronized(lock) {
        load().toMutableList()
    }

    fun add(record: PackageRecord) = synchronized(lock) {
        addAll(listOf(record))
    }

    /**
     * 批量加入：只写一次磁盘。
     *
     * 去重不再用"码 + 站点"（站点是解析出来的，容易脏），改成"码 + 尾号 + 时间窗"：
     * - 两边都有尾号且相同 → 72 小时内视为同一条；
     * - 其它情况 → 6 小时内同码视为同一条；
     * - 已取件的记录不参与去重，允许下次同一个码再进来；
     * - 命中重复时用新短信刷新时间/站点/原文，不再静默丢弃。
     */
    fun addAll(records: List<PackageRecord>) = synchronized(lock) {
        val list = load()
        var changed = false
        records.forEach { record ->
            val now = record.timestamp
            val dupIdx = list.indexOfFirst { old ->
                !old.pickedUp &&
                        old.code.equals(record.code, ignoreCase = true) &&
                        withinWindow(old, record, now)
            }
            if (dupIdx >= 0) {
                val old = list[dupIdx]
                list[dupIdx] = old.copy(
                    timestamp = maxOf(old.timestamp, record.timestamp),
                    station = record.station.ifBlank { old.station },
                    carrier = record.carrier.ifBlank { old.carrier },
                    tailNo = record.tailNo.ifBlank { old.tailNo }
                )
                changed = true
                return@forEach
            }
            var r = record
            while (list.any { it.id == r.id }) {
                r = r.copy(id = r.id + 1)
            }
            list.add(0, r)
            changed = true
        }
        if (changed) persist()
    }

    private fun withinWindow(old: PackageRecord, record: PackageRecord, now: Long): Boolean {
        val diff = kotlin.math.abs(now - old.timestamp)
        val sameTail = record.tailNo.isNotBlank() && old.tailNo.isNotBlank() &&
                record.tailNo == old.tailNo
        val window = if (sameTail) 72L * 3600 * 1000 else 6L * 3600 * 1000
        return diff <= window
    }

    fun markPickedUp(id: Long, picked: Boolean) = synchronized(lock) {
        val list = load()
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0) {
            list[idx] = list[idx].copy(pickedUp = picked)
            persist()
        }
    }

    /** 编辑一条记录（码/站点/尾号），避免识别错了只能删掉 */
    fun update(id: Long, code: String, station: String, tailNo: String = "") = synchronized(lock) {
        val list = load()
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val old = list[idx]
            list[idx] = old.copy(
                code = code.ifBlank { old.code },
                station = station,
                tailNo = tailNo
            )
            persist()
        }
    }

    /** 更新提醒时间：不再用 delete + add，避免顺序变化和 id 被改 */
    fun setRemindAt(id: Long, timeMs: Long?) = synchronized(lock) {
        val list = load()
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0) {
            list[idx] = list[idx].copy(remindAt = timeMs)
            persist()
        }
    }

    fun delete(id: Long) = synchronized(lock) {
        val list = load()
        if (list.removeAll { it.id == id }) persist()
    }
}