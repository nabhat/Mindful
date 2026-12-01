package com.mindful.android.workers

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.mindful.android.MindfulCoreController
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.data.repository.MindfulControllerSyncTarget
import com.mindful.android.data.repository.NativeBackgroundSyncService
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.helpers.usages.AppsUsageHelper
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

enum class NativeBgTask(val taskId: String) {
    BOOT_OR_APP_UPDATE("onBootOrAppUpdate"),
    MIDNIGHT_RESET("onMidnightReset");

    companion object {
        fun fromId(taskId: String?): NativeBgTask? =
            entries.firstOrNull { it.taskId == taskId }
    }
}

/**
 * Pure-Kotlin WorkManager worker replacing the former FlutterBgExecutionWorker.
 * Handles scheduled boot initialization and midnight usage/retention sync natively via Room.
 */
class NativeBgExecutionWorker(
    private val context: Context,
    private val workerParams: WorkerParameters,
) : Worker(context, workerParams) {

    companion object {
        private const val TAG = "Mindful.NativeBgExecutionWorker"
        const val KEY_TASK_ID = "com.mindful.android.nativeTaskId"
        const val TASK_BOOT_OR_APP_UPDATE = "onBootOrAppUpdate"
        const val TASK_MIDNIGHT_RESET = "onMidnightReset"
    }

    override fun doWork(): Result {
        val rawTaskId = workerParams.inputData.getString(KEY_TASK_ID)
        val task = NativeBgTask.fromId(rawTaskId)
        if (task == null) {
            Log.w(TAG, "doWork: Unknown or null task id '$rawTaskId'")
            return Result.success()
        }

        val syncService = NativeBackgroundSyncService(
            context = context,
            database = MindfulDatabase.getInstance(context),
        )

        return try {
            when (task) {
                NativeBgTask.BOOT_OR_APP_UPDATE -> {
                    val controller = MindfulCoreController(context.applicationContext)
                    try {
                        syncService.syncOnBootOrUpdate(MindfulControllerSyncTarget(controller))
                        Log.d(TAG, "doWork: Native boot/update Room sync completed")
                    } finally {
                        controller.dispose()
                    }
                }

                NativeBgTask.MIDNIGHT_RESET -> {
                    syncService.runMidnightReset { startMs, endMs ->
                        fetchUsagesSynchronously(startMs, endMs)
                    }
                    Log.d(TAG, "doWork: Native midnight Room usage backup completed")
                }
            }
            Result.success()
        } catch (e: Exception) {
            SharedPrefsHelper.insertCrashLogToPrefs(context, e)
            Log.e(TAG, "doWork: Failed to complete native background task '$rawTaskId'", e)
            Result.failure()
        }
    }

    private fun fetchUsagesSynchronously(startMs: Long, endMs: Long): List<Map<String, Any>> {
        val latch = CountDownLatch(1)
        var captured: List<Map<String, Any>> = emptyList()
        AppsUsageHelper.getAppsUsageForInterval(
            context = context,
            startMsEpoch = startMs,
            endMsEpoch = endMs,
            onSuccess = { result ->
                captured = result
                latch.countDown()
            },
        )
        latch.await(2, TimeUnit.MINUTES)
        return captured
    }
}
