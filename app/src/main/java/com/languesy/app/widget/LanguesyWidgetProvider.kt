package com.languesy.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.languesy.app.MainActivity
import com.languesy.app.R
import com.languesy.app.alarm.AlarmReceiver
import com.languesy.app.data.AppDatabase
import com.languesy.app.data.PrefsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LanguesyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                db.ensureSeeded(context)
                val prefs = PrefsManager(context)
                val dueCount = db.fsrsStateDao().getDueCountForLessons(
                    packId = prefs.activePackId,
                    nowMs = System.currentTimeMillis(),
                    startedLessons = prefs.startedLessons.toList()
                )
                for (widgetId in appWidgetIds) {
                    updateAppWidget(context, appWidgetManager, widgetId, dueCount)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, LanguesyWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                val db = AppDatabase.getInstance(context)
                val prefs = PrefsManager(context)
                val dueCount = db.fsrsStateDao().getDueCountForLessons(
                    packId = prefs.activePackId,
                    nowMs = System.currentTimeMillis(),
                    startedLessons = prefs.startedLessons.toList()
                )
                for (id in ids) {
                    updateAppWidget(context, manager, id, dueCount)
                }
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            dueCount: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_languesy)
            views.setTextViewText(R.id.widget_due_count, dueCount.toString())

            val reviewIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmReceiver.EXTRA_LAUNCH_DESTINATION, AlarmReceiver.DEST_REVIEW)
            }
            val reviewPi = PendingIntent.getActivity(
                context,
                4001,
                reviewIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val timerIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmReceiver.EXTRA_LAUNCH_DESTINATION, AlarmReceiver.DEST_MORNING_TIMER)
            }
            val timerPi = PendingIntent.getActivity(
                context,
                4002,
                timerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.widget_btn_review, reviewPi)
            views.setOnClickPendingIntent(R.id.widget_btn_timer, timerPi)
            views.setOnClickPendingIntent(R.id.widget_root, reviewPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
