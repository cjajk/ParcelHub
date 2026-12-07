package com.cjajk.parcelhub.widget

import android.app.Activity
import android.os.Bundle
import com.cjajk.parcelhub.util.DeepLinks

/**
 * 桌面小组件的点击中转页。
 *
 * 以前小部件直接发广播、在 BroadcastReceiver 里 startActivity，
 * Android 10+ 会拦掉后台启动，表现出来就是「点了没反应 / 报错」。
 * 改成点小部件先打开这个透明 Activity（天然处于前台），再由它去跳目标 App。
 */
class WidgetJumpActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val platform = intent.getStringExtra(ParcelHubWidgetProvider.EXTRA_PLATFORM) ?: ""
        when (platform) {
            ParcelHubWidgetProvider.PLATFORM_ID_CODE -> DeepLinks.openIdCode(this)
            ParcelHubWidgetProvider.PLATFORM_CAINIAO -> DeepLinks.openAlipayCainiao(this)
            ParcelHubWidgetProvider.PLATFORM_TAOBAO -> DeepLinks.openTaobaoIdentity(this)
            ParcelHubWidgetProvider.PLATFORM_PDD -> DeepLinks.openPddPickup(this)
            ParcelHubWidgetProvider.PLATFORM_SF -> DeepLinks.openSf(this)
            ParcelHubWidgetProvider.PLATFORM_JD -> DeepLinks.openJd(this)
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
