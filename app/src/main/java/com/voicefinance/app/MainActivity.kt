package com.voicefinance.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voicefinance.app.service.VoiceWakeWordService
import com.voicefinance.app.ui.FinanceViewModel
import com.voicefinance.app.ui.screens.FinanceDashboardScreen
import com.voicefinance.app.ui.theme.VoiceFinanceTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as VoiceFinanceApplication
        val viewModelFactory = FinanceViewModel.Factory(app.database.transactionDao())

        setContent {
            VoiceFinanceTheme {
                val viewModel: FinanceViewModel = viewModel(factory = viewModelFactory)
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                var pendingRecordAfterPermission = false

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissionsMap ->
                    val audioGranted = permissionsMap[Manifest.permission.RECORD_AUDIO] == true ||
                            hasAudioPermission()
                    if (audioGranted) {
                        if (pendingRecordAfterPermission) {
                            pendingRecordAfterPermission = false
                            VoiceWakeWordService.recordNow(this@MainActivity)
                        } else {
                            VoiceWakeWordService.startService(this@MainActivity)
                        }
                    } else {
                        pendingRecordAfterPermission = false
                        Toast.makeText(
                            this@MainActivity,
                            "Se requiere permiso de micrófono para grabar movimientos por voz.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                FinanceDashboardScreen(
                    uiState = uiState,
                    onToggleVoiceService = { shouldEnable ->
                        if (shouldEnable) {
                            val missingPermissions = getMissingRequiredPermissions()
                            if (missingPermissions.isEmpty()) {
                                VoiceWakeWordService.startService(this@MainActivity)
                            } else {
                                pendingRecordAfterPermission = false
                                permissionLauncher.launch(missingPermissions.toTypedArray())
                            }
                        } else {
                            VoiceWakeWordService.stopService(this@MainActivity)
                        }
                    },
                    onRecordVoiceNow = {
                        val missingPermissions = getMissingRequiredPermissions()
                        if (missingPermissions.isEmpty()) {
                            VoiceWakeWordService.recordNow(this@MainActivity)
                        } else {
                            pendingRecordAfterPermission = true
                            permissionLauncher.launch(missingPermissions.toTypedArray())
                        }
                    },
                    onSelectDate = viewModel::selectDate,
                    onPreviousMonth = viewModel::navigateToPreviousMonth,
                    onNextMonth = viewModel::navigateToNextMonth,
                    onDeleteTransaction = viewModel::deleteTransaction,
                    onAddManualTransaction = { type, amount, category, description ->
                        viewModel.addManualTransaction(
                            type = type,
                            amount = amount,
                            category = category,
                            description = description,
                            date = uiState.selectedDate
                        )
                    }
                )
            }
        }
    }

    private fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun getMissingRequiredPermissions(): List<String> {
        val required = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            required.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return required.filter { perm ->
            ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED
        }
    }
}
