package com.voicefinance.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {

    private var pendingAction: (() -> Unit)? = null
    private var pendingResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            METHOD_CHANNEL
        ).setMethodCallHandler { call, result ->
            when (call.method) {
                "startWakeWordService" -> {
                    ensurePermissionsAndRun(result) {
                        WakeWordForegroundService.startService(this)
                    }
                }

                "stopWakeWordService" -> {
                    WakeWordForegroundService.stopService(this)
                    result.success(null)
                }

                "recordCommandNow" -> {
                    ensurePermissionsAndRun(result) {
                        WakeWordForegroundService.recordNow(this)
                    }
                }

                "showResultNotification" -> {
                    val title = call.argument<String>("title") ?: "SaldoVoz"
                    val message = call.argument<String>("message") ?: ""
                    WakeWordForegroundService.showFeedbackNotification(this, title, message)
                    result.success(null)
                }

                "getCurrentStatus" -> {
                    result.success(WakeWordForegroundService.currentStatusMap())
                }

                else -> result.notImplemented()
            }
        }

        EventChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            EVENT_CHANNEL
        ).setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {
                WakeWordForegroundService.eventListener = { payload ->
                    events?.success(payload)
                }
                events?.success(WakeWordForegroundService.currentStatusMap())
            }

            override fun onCancel(arguments: Any?) {
                WakeWordForegroundService.eventListener = null
            }
        })
    }

    private fun ensurePermissionsAndRun(result: MethodChannel.Result, action: () -> Unit) {
        val missing = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            missing.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (missing.isEmpty()) {
            action()
            result.success(true)
        } else {
            pendingAction = action
            pendingResult = result
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), PERMISSION_REQUEST_CODE)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            val audioGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            val callback = pendingAction
            val methodResult = pendingResult
            pendingAction = null
            pendingResult = null

            if (audioGranted) {
                callback?.invoke()
                methodResult?.success(true)
            } else {
                methodResult?.success(false)
            }
        }
    }

    companion object {
        private const val METHOD_CHANNEL = "com.voicefinance.app/wake_word_methods"
        private const val EVENT_CHANNEL = "com.voicefinance.app/wake_word_events"
        private const val PERMISSION_REQUEST_CODE = 4201
    }
}
