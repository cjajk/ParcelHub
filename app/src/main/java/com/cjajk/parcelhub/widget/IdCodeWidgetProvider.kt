package com.cjajk.parcelhub.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.cjajk.parcelhub.R

/**
 * 1x1「身份码」小组件：点一下直接打开驿站的取件身份码，
 * 取快递时不用再进 App 一层层点。
 */
class IdCodeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_idcode)
            views.setOnClickPendingIntent(
                R.id.widget_idcode_text,
                buildOpenIntent(context, appWidgetId)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun buildOpenIntent(context: Context, widgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetJumpActivity::class.java).apply {
            action = ParcelHubWidgetProvider.ACTION_OPEN_PLATFORM
            putExtra(ParcelHubWidgetProvider.EXTRA_PLATFORM, ParcelHubWidgetProvider.PLATFORM_ID_CODE)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context,
            "idcode".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
