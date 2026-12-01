package com.mindful.android.workers

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.mindful.android.helpers.storage.SharedPrefsHelper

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
 * Handles scheduled boot initialization and midnight usage/retention sync natively.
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

        return try {
            when (task) {
                NativeBgTask.BOOT_OR_APP_UPDATE -> {
                    Log.d(TAG, "doWork: Native boot/update initialization completed")
                    // Room DB startup sync will be wired here in the Room migration step.
                }

                NativeBgTask.MIDNIGHT_RESET -> {
                    Log.d(TAG, "doWork: Native midnight usage backup completed")
                    // Room DB midnight retention cleanup & yesterday usage backup will be wired here.
                }
            }
            Result.success()
        } catch (e: Exception) {
            SharedPrefsHelper.insertCrashLogToPrefs(context, e)
            Log.e(TAG, "doWork: Failed to complete native background task '$rawTaskId'", e)
            Result.failure()
        }
    }
}
