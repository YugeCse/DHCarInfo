package com.car.dh.ui.screen.base

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.car.dh.ui.screen.component.appwidget.AirControlAppWidget
import com.car.dh.ui.screen.component.appwidget.CarControlAppWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Glance Widget 刷新入口。
 *
 * 开机延迟与重试交给 WorkManager；这里仅负责检查桌面绑定状态并刷新已绑定的组件。
 */
object WidgetBootUpdater {

    private val refreshMutex = Mutex()

    /**
     * 刷新当前已绑定的所有 Widget。
     *
     * 返回 true 表示至少存在一个已绑定的 Widget 且更新请求已提交；
     * 返回 false 表示桌面尚未恢复绑定，调用方可稍后重试。
     */
    suspend fun updateBoundWidgets(context: Context): Boolean = refreshMutex.withLock {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)

        val airIds = manager.getAppWidgetIds(
            ComponentName(appContext, AirControlAppWidget::class.java)
        )
        val carIds = manager.getAppWidgetIds(
            ComponentName(appContext, CarControlAppWidget::class.java)
        )

        if (airIds.isEmpty() && carIds.isEmpty()) return@withLock false

        CarDataBusDataObserver.notifyDataChanged()

        // 分别更新，避免某一类 Widget 的异常阻断另一类。
        var succeeded = true
        if (airIds.isNotEmpty()) {
            succeeded = updateSafely { AirControlAppWidget.updateAll() } && succeeded
        }
        if (carIds.isNotEmpty()) {
            succeeded = updateSafely { CarControlAppWidget.updateAll() } && succeeded
        }

        succeeded
    }

    private suspend fun updateSafely(block: suspend () -> Unit): Boolean {
        return try {
            block()
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
    }
}
