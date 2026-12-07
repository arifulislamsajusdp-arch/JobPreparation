package com.example

import android.app.Application
import android.content.Intent
import android.os.Process
import android.util.Log
import kotlin.system.exitProcess

class NetVivaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        installCrashRecoveryHandler()
    }

    private fun installCrashRecoveryHandler() {
        val currentProcess = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                getProcessName()
            } else {
                ""
            }
        }.getOrDefault("")

        // Avoid catching inside the isolated crash-viewer process itself
        if (currentProcess.endsWith(":crash")) return

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                Log.e(TAG, "Uncaught exception on thread=${thread.name}", throwable)
                val summary = buildString {
                    append(throwable::class.java.simpleName)
                    val msg = throwable.localizedMessage?.trim()
                    if (!msg.isNullOrBlank()) {
                        append(": ").append(msg)
                    }
                }
                val stackTrace = Log.getStackTraceString(throwable).take(6000)

                val intent = Intent(this, CrashRecoveryActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                    putExtra(CrashRecoveryActivity.EXTRA_ERROR_TITLE, summary)
                    putExtra(CrashRecoveryActivity.EXTRA_STACK_TRACE, stackTrace)
                }
                startActivity(intent)
                Process.killProcess(Process.myPid())
                exitProcess(10)
            } catch (handlerError: Throwable) {
                Log.e(TAG, "Crash recovery launch failed", handlerError)
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    private companion object {
        const val TAG = "NetVivaApplication"
    }
}
