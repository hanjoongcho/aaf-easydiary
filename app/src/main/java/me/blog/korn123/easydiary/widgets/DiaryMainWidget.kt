package me.blog.korn123.easydiary.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryReadingActivity
import me.blog.korn123.easydiary.activities.DiaryWritingActivity
import me.blog.korn123.easydiary.extensions.changeBitmapColor
import me.blog.korn123.easydiary.extensions.pendingIntentFlagMutable
import me.blog.korn123.easydiary.helper.DIARY_EXECUTION_MODE
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.EXECUTION_MODE_ACCESS_FROM_OUTSIDE
import me.blog.korn123.easydiary.helper.WidgetConstants
import me.blog.korn123.easydiary.services.DiaryMainWidgetService

class DiaryMainWidget : AppWidgetProvider() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.action) {
            WidgetConstants.OPEN_WRITE_PAGE -> {
                context.startActivity(
                    Intent(context, DiaryWritingActivity::class.java).apply {
                        putExtra(DIARY_EXECUTION_MODE, EXECUTION_MODE_ACCESS_FROM_OUTSIDE)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }

            WidgetConstants.OPEN_READ_PAGE -> {
                context.startActivity(
                    Intent(context, DiaryReadingActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra(DIARY_EXECUTION_MODE, EXECUTION_MODE_ACCESS_FROM_OUTSIDE)
                        // The row writes the id as a Long (DiaryMainWidgetFactory.getViewAt) and the reading
                        // screen reads it as one, so reading it as an Int here gave -1 for every row and opened
                        // the first diary instead of the tapped one (issue #436).
                        putExtra(DIARY_SEQUENCE, intent.getLongExtra(DIARY_SEQUENCE, -1L))
                    },
                )
            }

            WidgetConstants.UPDATE_WIDGET -> {
                performUpdate(context)
            }

            else -> {
                super.onReceive(context, intent)
            }
        }
    }

    /**
     * Update period in milliseconds, or 0 if the AppWidget will update itself.
     * ```
     * simple_app_widget_info.xml
     *  <appwidget-provider
     *  xmlns:android="http://schemas.android.com/apk/res/android"
     *  android:initialLayout="@layout/widget_diary_main"
     *  android:minHeight="110dp"
     *  android:minWidth="250dp"
     *  android:previewImage="@drawable/widget_preview_diary_main"
     *  android:resizeMode="horizontal|vertical"
     *  android:updatePeriodMillis="0"
     *  android:widgetCategory="home_screen">
     *  </appwidget-provider>
     * ```
     */
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        performUpdate(context)
    }

    private fun getComponentName(context: Context) = ComponentName(context, this::class.java)

    private fun performUpdate(context: Context) {
        // The icons and the toolbar are drawn by the launcher, so they are coloured here rather than by the theme:
        // a light home screen gets a light toolbar with dark icons and a dark one gets the reverse (issue #431).
        val toolbarColor = ContextCompat.getColor(context, R.color.widget_surface)
        val iconColor = ContextCompat.getColor(context, R.color.widget_icon_tint)
        val emptyTextColor = ContextCompat.getColor(context, R.color.widget_text_secondary)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach {
            RemoteViews(context.packageName, getProperLayout(context)).apply {
                setInt(R.id.widgetToolbar, "setBackgroundColor", toolbarColor)
                setImageViewBitmap(R.id.openWritePage, context.changeBitmapColor(R.drawable.ic_outline_list_alt_add, iconColor))
                setImageViewBitmap(R.id.updateWidget, context.changeBitmapColor(R.drawable.ic_update, iconColor))
                setTextColor(R.id.widget_event_list_empty, emptyTextColor)
                // The rounded card of the API 29 layout carries its own background from `bg_card_widget`, which
                // follows the day/night configuration. The plain layout below it is a flat colour that has to be
                // put on the view here, where a re-apply of the RemoteViews still reaches it.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    setInt(R.id.widgetRoot, "setBackgroundColor", ContextCompat.getColor(context, R.color.widget_background))
                }

                setupIntent(context, this, WidgetConstants.OPEN_WRITE_PAGE, R.id.openWritePage)
                setupIntent(context, this, WidgetConstants.UPDATE_WIDGET, R.id.updateWidget)

                Intent(context, DiaryMainWidgetService::class.java).apply {
                    setRemoteAdapter(R.id.diaryListView, this)
                }
                setEmptyView(R.id.diaryListView, R.id.widget_event_list_empty)

                val pendingIntent: PendingIntent =
                    Intent(
                        context,
                        DiaryMainWidget::class.java,
                    ).run {
                        action = WidgetConstants.OPEN_READ_PAGE

                        PendingIntent.getBroadcast(context, 0, this, context.pendingIntentFlagMutable())
                    }
                setPendingIntentTemplate(R.id.diaryListView, pendingIntent)
                appWidgetManager.updateAppWidget(it, this)
                appWidgetManager.notifyAppWidgetViewDataChanged(it, R.id.diaryListView)
            }
        }
    }

    private fun setupIntent(
        context: Context,
        views: RemoteViews,
        action: String,
        id: Int,
    ) {
        Intent(context, DiaryMainWidget::class.java).apply {
            this.action = action
            val pendingIntent = PendingIntent.getBroadcast(context, 0, this, context.pendingIntentFlagMutable())
            views.setOnClickPendingIntent(id, pendingIntent)
        }
    }

    private fun getProperLayout(context: Context) = R.layout.widget_diary_main

    companion object {
        /**
         * Ask the home screen widget to draw itself again, the way the refresh button of the widget does: the
         * broadcast reaches [onReceive], which runs [performUpdate] and rebinds the rows. A setting that changes what
         * the widget draws calls this, so the launcher does not keep the rows it built before the change (issue #438),
         * and so does a screen that writes, edits or deletes a diary, so the home screen follows the database it just
         * changed (issue #440).
         */
        fun requestUpdate(context: Context) {
            context.sendBroadcast(
                Intent(context, DiaryMainWidget::class.java).apply {
                    action = WidgetConstants.UPDATE_WIDGET
                },
            )
        }
    }
}
