package com.example.evchargemanager.ui.charging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.evchargemanager.domain.usecase.InterruptCharging
import com.example.evchargemanager.domain.usecase.ObserveCharging
import com.example.evchargemanager.domain.usecase.SetChargeLimit
import com.example.evchargemanager.domain.usecase.StopCharging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChargingViewModel(
    private val observeCharging: ObserveCharging,
    private val setChargeLimitUseCase: SetChargeLimit,
    private val stopChargingUseCase: StopCharging,
    private val interruptChargingUseCase: InterruptCharging
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChargingUiState())
    val uiState: StateFlow<ChargingUiState> = _uiState.asStateFlow()

    private var hasShownCompleteDialog = false

    init {
        // 2.Collect data from CarPropertyFlows throw UseCase
        viewModelScope.launch {
            observeCharging().collect { status ->
                // 1. update with new data
                _uiState.update { currentState ->
                    currentState.copy(
                        currentSoc = status.currentSoc,
                        targetSoc = status.targetSoc,
                        isCharging = status.isCharging,
                        powerKw = status.powerKw,
                        energyAddedKwh = status.energyAddedKwh,
                        timeRemainingMin = status.estimatedTimeMin
                    )
                }

                if (status.errorReason != null) {
                    _uiState.update {
                        it.copy(
                            showInterruptedDialog = true,
                            interruptionReason = status.errorReason
                        )
                    }
                }

                // check if charging is complete
                if (status.currentSoc >= status.targetSoc && !status.isCharging && !hasShownCompleteDialog) {
                    _uiState.update { it.copy(showChargingCompleteDialog = true) }
                    hasShownCompleteDialog = true
                }
            }
        }
    }


    fun setChargeLimit(limit: Int) {
        viewModelScope.launch {
            // Call UseCase-ul (to validate and sent command to Repository)
            setChargeLimitUseCase(limit)
                .onSuccess {
                    _uiState.update { it.copy(targetSoc = limit) }
                    hasShownCompleteDialog = false
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message) }
                }
        }
    }

    fun setSchedule(enabled: Boolean, time: String, days: List<String>) {
        _uiState.update {
            it.copy(
                scheduledChargingEnabled = enabled,
                scheduledTime = time,
                scheduledDays = days
            )
        }
    }

    fun stopCharging() {
        viewModelScope.launch {
            // call UseCase
            stopChargingUseCase()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isCharging = false,
                            interruptionReason = null,
                            showInterruptedDialog = false,
                            errorMessage = null
                        )
                    }
                    hasShownCompleteDialog = false
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message) }
                }
        }
    }

    fun interruptCharging() {
        viewModelScope.launch {
            interruptChargingUseCase()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isCharging = false,
                            interruptionReason = "Cable disconnected",
                            showInterruptedDialog = true,
                            errorMessage = null
                        )
                    }
                    hasShownCompleteDialog = false
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message) }
                }
        }
    }

    fun resumeCharging() {
        viewModelScope.launch {
            setChargeLimitUseCase(_uiState.value.targetSoc) // restart charging
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isCharging = true,
                            interruptionReason = null,
                            showInterruptedDialog = false,
                            errorMessage = null
                        )
                    }
                    hasShownCompleteDialog = false
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message) }
                }
        }
    }

    fun dismissInterruptedDialog() {
        _uiState.update {
            it.copy(
                showInterruptedDialog = false,
                interruptionReason = null
            )
        }
    }

    fun dismissChargingCompleteDialog() {
        _uiState.update { it.copy(showChargingCompleteDialog = false) }
    }
}