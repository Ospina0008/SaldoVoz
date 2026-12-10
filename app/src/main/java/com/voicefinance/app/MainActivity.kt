package com.voicefinance.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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

                FinanceDashboardScreen(
                    uiState = uiState,
                    onSelectDate = viewModel::selectDate,
                    onPreviousMonth = viewModel::navigateToPreviousMonth,
                    onNextMonth = viewModel::navigateToNextMonth,
                    onDeleteTransaction = viewModel::deleteTransaction,
                    onAddTransaction = { type, amount, category, description, date ->
                        viewModel.addTransaction(
                            type = type,
                            amount = amount,
                            category = category,
                            description = description,
                            date = date
                        )
                    },
                    onUpdateTransaction = { existing, type, amount, category, description, date ->
                        viewModel.updateTransaction(
                            existing = existing,
                            type = type,
                            amount = amount,
                            category = category,
                            description = description,
                            date = date
                        )
                    }
                )
            }
        }
    }
}
