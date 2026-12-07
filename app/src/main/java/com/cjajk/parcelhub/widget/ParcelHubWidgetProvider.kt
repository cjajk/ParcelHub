package com.cjajk.parcelhub.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.cjajk.parcelhub.R

class ParcelHubWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_OPEN_PLATFORM = "com.cjajk.parcelhub.OPEN_PLATFORM"
        const val EXTRA_PLATFORM = "platform"

        const val PLATFORM_ID_CODE = "idcode"
        const val PLATFORM_CAINIAO = "cainiao"
        const val PLATFORM_TAOBAO = "taobao"
        const val PLATFORM_PDD = "pdd"
        const val PLATFORM_SF = "sf"
        const val PLATFORM_JD = "jd"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_entry)

            views.setOnClickPendingIntent(
                R.id.widget_cainiao,
                buildOpenIntent(context, PLATFORM_CAINIAO, appWidgetId)
            )
            views.setOnClickPendingIntent(
                R.id.widget_taobao,
                buildOpenIntent(context, PLATFORM_TAOBAO, appWidgetId)
            )
            views.setOnClickPendingIntent(
                R.id.widget_pdd,
                buildOpenIntent(context, PLATFORM_PDD, appWidgetId)
            )
            views.setOnClickPendingIntent(
                R.id.widget_sf,
                buildOpenIntent(context, PLATFORM_SF, appWidgetId)
            )
            views.setOnClickPendingIntent(
                R.id.widget_jd,
                buildOpenIntent(context, PLATFORM_JD, appWidgetId)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    /**
     * 用 getActivity 而不是 getBroadcast：
     * 后台广播里 startActivity 会被系统拦掉，表现就是点了没反应。
     * 这里先打开透明中转页，由它在前台再去跳目标 App。
     */
    private fun buildOpenIntent(context: Context, platform: String, widgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetJumpActivity::class.java).apply {
            action = ACTION_OPEN_PLATFORM
            putExtra(EXTRA_PLATFORM, platform)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            platform.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
