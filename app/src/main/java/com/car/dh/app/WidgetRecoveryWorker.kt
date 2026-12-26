package com.car.dh.app

import android.content.Context
import androidx.work.CoroutineWorker
import kotlinx.coroutines.CancellationException
import androidx.work.WorkerParameters
import com.car.dh.ui.screen.base.WidgetBootUpdater

/**
 * 在桌面完成 Widget 重新绑定后，重新提交 Glance 内容。
 * 无绑定 ID 或更新失败时由 WorkManager 按退避策略重试。
 */
class WidgetRecoveryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            if (WidgetBootUpdater.updateBoundWidgets(applicationContext)) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
