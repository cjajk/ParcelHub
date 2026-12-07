package com.cjajk.parcelhub.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cjajk.parcelhub.data.PackageRecord
import com.cjajk.parcelhub.data.PackageStore
import com.cjajk.parcelhub.data.UnrecognizedSms
import com.cjajk.parcelhub.data.UnrecognizedStore
import com.cjajk.parcelhub.reminder.ReminderScheduler
import com.cjajk.parcelhub.widget.PickupWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = PackageStore(app)
    private val unrecognizedStore = UnrecognizedStore(app)

    private val _packages = MutableStateFlow<List<PackageRecord>>(emptyList())
    val packages: StateFlow<List<PackageRecord>> = _packages

    private val _unrecognized = MutableStateFlow<List<UnrecognizedSms>>(emptyList())
    val unrecognized: StateFlow<List<UnrecognizedSms>> = _unrecognized

    init {
        refresh()
        ReminderScheduler.rescheduleAll(app)
    }

    fun refresh() {
        viewModelScope.launch {
            _packages.value = store.getAll().sortedByDescending { it.timestamp }
            _unrecognized.value = unrecognizedStore.all()
            PickupWidget.refresh(getApplication())
        }
    }

    fun togglePickedUp(record: PackageRecord) {
        store.markPickedUp(record.id, !record.pickedUp)
        // 已取走就取消提醒
        if (!record.pickedUp) ReminderScheduler.cancel(getApplication(), record.id)
        refresh()
    }

    fun delete(record: PackageRecord) {
        ReminderScheduler.cancel(getApplication(), record.id)
        store.delete(record.id)
        refresh()
    }

    fun addManual(code: String, station: String, carrier: String, tailNo: String = "") {
        store.add(
            PackageRecord(
                code = code,
                station = station,
                carrier = carrier,
                tailNo = tailNo,
                rawSms = "手动添加"
            )
        )
        refresh()
    }

    /** 修改已有记录的码 / 站点，识别错了不用删掉重加 */
    fun updateRecord(record: PackageRecord, code: String, station: String) {
        store.update(record.id, code, station, record.tailNo)
        refresh()
    }

    fun setRemindAt(record: PackageRecord, timeMs: Long?) {
        // 直接按 id 更新，不再 delete + add（会改变顺序，还可能被去重逻辑拦掉）
        store.setRemindAt(record.id, timeMs)
        if (timeMs != null) {
            ReminderScheduler.schedule(getApplication(), record.copy(remindAt = timeMs))
        } else {
            ReminderScheduler.cancel(getApplication(), record.id)
        }
        refresh()
    }

    /** 把未识别短信补录成一条记录（补录成功后从列表里移除） */
    fun recoverUnrecognized(item: UnrecognizedSms, code: String, station: String, carrier: String) {
        if (code.isBlank()) return
        addManual(code.trim(), station.trim(), carrier.trim())
        unrecognizedStore.remove(item.id)
        refresh()
    }

    fun dismissUnrecognized(item: UnrecognizedSms) {
        unrecognizedStore.remove(item.id)
        refresh()
    }

    fun clearUnrecognized() {
        unrecognizedStore.clear()
        refresh()
    }
}