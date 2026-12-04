package com.expenseinterceptor.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.expenseinterceptor.R
import com.expenseinterceptor.domain.model.DateRanges
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.domain.usecase.ExpenseSummary
import com.expenseinterceptor.ui.main.MainActivity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Home-screen widget showing what was spent this month. It is redrawn every half hour and each time
 * the app is left, so it follows new transactions without any background work of its own.
 *
 * Dependencies come from a Hilt entry point, as in the SMS receiver.
 */
class ExpenseWidgetProvider : AppWidgetProvider() {

  @EntryPoint
  @InstallIn(SingletonComponent::class)
  interface Dependencies {
    fun repository(): ExpenseRepository

    fun ranges(): DateRanges
  }

  override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
    val deps =
      EntryPointAccessors.fromApplication(context.applicationContext, Dependencies::class.java)
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val range = deps.ranges().currentMonth()
        val spent = ExpenseSummary.of(deps.repository().list(range)).spent
        val open =
          PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        val views =
          RemoteViews(context.packageName, R.layout.widget_spent).apply {
            setTextViewText(R.id.widget_month, deps.ranges().title(range))
            setTextViewText(R.id.widget_amount, spent.format())
            setOnClickPendingIntent(R.id.widget_root, open)
          }
        manager.updateAppWidget(ids, views)
      } finally {
        pending?.finish()
      }
    }
  }

  companion object {
    /** Asks every placed widget to redraw. Does nothing when none is on the home screen. */
    fun refresh(context: Context) {
      val ids =
        AppWidgetManager.getInstance(context)
          .getAppWidgetIds(ComponentName(context, ExpenseWidgetProvider::class.java))
      if (ids.isEmpty()) return
      context.sendBroadcast(
        Intent(context, ExpenseWidgetProvider::class.java)
          .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
          .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
      )
    }
  }
}
