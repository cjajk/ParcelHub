package com.cjajk.parcelhub

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cjajk.parcelhub.data.PackageRecord
import com.cjajk.parcelhub.data.PackageStore
import com.cjajk.parcelhub.data.SmsParser
import com.cjajk.parcelhub.data.UnrecognizedStore
import com.cjajk.parcelhub.ui.screen.MainScreen
import com.cjajk.parcelhub.ui.theme.ParcelHubTheme
import com.cjajk.parcelhub.ui.viewmodel.MainViewModel
import com.cjajk.parcelhub.widget.PickupWidget
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.READ_SMS] == true) {
            backscanSmsIfNeeded()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val perms = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val need = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (need.isNotEmpty()) {
            permLauncher.launch(need.toTypedArray())
        } else {
            backscanSmsIfNeeded()
        }

        setContent {
            ParcelHubTheme {
                val vm: MainViewModel = viewModel()
                MainScreen(vm)
            }
        }
    }

    /**
     * 首次启动回扫最近 7 天的取件短信。
     * 只有真正读完并写入成功才记"已回扫"，读取异常时下次启动还会再试，
     * 不会因为一次失败就永久放弃历史短信。
     */
    private fun backscanSmsIfNeeded() {
        val sp = getSharedPreferences("parcel_hub", Context.MODE_PRIVATE)
        if (sp.getBoolean(KEY_BACKSCANNED, false)) return
        thread {
            val parsed = mutableListOf<PackageRecord>()
            var success = false
            try {
                val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
                val cursor = contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY),
                    "${Telephony.Sms.DATE} > ?",
                    arrayOf(weekAgo.toString()),
                    "${Telephony.Sms.DATE} DESC"
                )
                cursor?.use { c ->
                    val addrIdx = c.getColumnIndex(Telephony.Sms.ADDRESS)
                    val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
                    while (c.moveToNext()) {
                        val sender = if (addrIdx >= 0) c.getString(addrIdx) ?: "" else ""
                        val body = if (bodyIdx >= 0) c.getString(bodyIdx) ?: "" else ""
                        if (body.isBlank()) continue
                        val result = SmsParser.parseDetailed(sender, body)
                        val record = result.record
                        if (record != null) parsed.add(record)
                        else if (result.reason != "不是快递短信" && result.reason != "内容过短") {
                            UnrecognizedStore(this@MainActivity).add(sender, body, result.reason)
                        }
                    }
                }
                success = true
            } catch (t: Throwable) {
                if (BuildConfig.DEBUG) Log.e("MainActivity", "回扫短信失败", t)
            }

            if (parsed.isNotEmpty()) {
                // 批量写入，只触发一次磁盘写
                PackageStore(this@MainActivity).addAll(parsed)
                PickupWidget.refresh(this@MainActivity)
            }
            if (success) {
                sp.edit().putBoolean(KEY_BACKSCANNED, true).apply()
            }
            if (parsed.isNotEmpty()) {
                runOnUiThread {
                    Toast.makeText(this, "已回扫最近7天短信，导入 ${parsed.size} 条", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    companion object {
        private const val KEY_BACKSCANNED = "sms_backscanned"
    }
}