package com.coredumped.project.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.coredumped.project.MainActivity
import com.coredumped.project.R
import com.coredumped.project.common.utils.IdCardMediaHelper
import com.coredumped.project.common.utils.IdCardStore

/**
 * Android Home-Screen AppWidget displaying the student's offline Emergency ID Card
 * with photo, guardian details, 1-tap dialer button, and direct tap-to-open into My ID Card.
 */
class IdCardWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, IdCardWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                ids.forEach { id -> updateWidget(appContext, manager, id) }
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val card = IdCardStore.getIdCard(context)
            val notSet = context.getString(R.string.id_not_set_value)
            val views = RemoteViews(context.packageName, R.layout.widget_id_card)

            views.setTextViewText(R.id.widget_title_badge, context.getString(R.string.id_card_title))
            views.setTextViewText(
                R.id.widget_student_name,
                card.studentName.ifBlank { notSet }
            )
            views.setTextViewText(
                R.id.widget_guardian_name,
                "${context.getString(R.string.id_guardian_name)}: ${card.guardianName.ifBlank { notSet }}"
            )
            views.setTextViewText(
                R.id.widget_phone,
                card.phone.ifBlank { notSet }
            )
            views.setTextViewText(
                R.id.widget_address,
                card.address.ifBlank { notSet }
            )

            val bitmap = IdCardMediaHelper.loadWidgetSafeBitmap(card.photoPath)
            if (bitmap != null) {
                views.setImageViewBitmap(R.id.widget_photo, bitmap)
            } else {
                views.setImageViewResource(R.id.widget_photo, R.drawable.wear_id)
            }

            // Tap anywhere on card to open Twinkle straight into My ID Card
            val openIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, "idcard")
                // SINGLE_TOP: deliver to the running activity via onNewIntent instead of
                // finishing and recreating it (which tore down speech/music and lost screen state).
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)

            // 1-tap dialer button when an emergency phone number is configured
            val dialNumber = card.sanitizedPhoneForDial()
            if (dialNumber.isNotEmpty()) {
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNumber")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                val dialPendingIntent = PendingIntent.getActivity(
                    context,
                    appWidgetId + 10000,
                    dialIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setViewVisibility(R.id.widget_call_btn, View.VISIBLE)
                views.setTextViewText(R.id.widget_call_btn, context.getString(R.string.id_call_btn))
                views.setOnClickPendingIntent(R.id.widget_call_btn, dialPendingIntent)
            } else {
                views.setViewVisibility(R.id.widget_call_btn, View.GONE)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
