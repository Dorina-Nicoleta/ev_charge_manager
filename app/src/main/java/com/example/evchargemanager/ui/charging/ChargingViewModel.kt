package com.example.evchargemanager.ui.charging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.evchargemanager.domain.usecase.InterruptCharging
import com.example.evchargemanager.domain.usecase.ObserveCharging
import com.example.evchargemanager.domain.usecase.ResumeCharging
import com.example.evchargemanager.domain.usecase.SetChargeLimit
import com.example.evchargemanager.domain.usecase.StopCharging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.evchargemanager.car.KuksaValClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChargingViewModel(
    private val observeCharging: ObserveCharging,
    private val setChargeLimitUseCase: SetChargeLimit,
    private val stopChargingUseCase: StopCharging,
    private val interruptChargingUseCase: InterruptCharging,
    private val resumeChargingUseCase: ResumeCharging,
    private val kuksaClient: KuksaValClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChargingUiState())
    val uiState: StateFlow<ChargingUiState> = _uiState.asStateFlow()

    private var hasShownCompleteDialog = false
    private var isStoppedByUser = false
    private var sessionStartMillis: Long? = null
    private var lastKuksaIsCharging = false


    fun setChargeLimit(limit: Int) {
        // Update locally (UI responsive)
        _uiState.update { it.copy(targetSoc = limit.toDouble(), isStoppedByUser = false) }
        hasShownCompleteDialog = false

        // Send command to Kuksa (optional)
        viewModelScope.launch {
            setChargeLimitUseCase(limit)
                .onFailure { error ->
                    Log.w("ChargingViewModel", "setChargeLimit actuate failed: ${error.message}")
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
            stopChargingUseCase()
                .onSuccess {
                    isStoppedByUser = true
                    _uiState.update {
                        it.copy(
                            isCharging = false,
                            isStoppedByUser = true,
                            powerKw = 0.0,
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
            resumeChargingUseCase()
                .onSuccess {
                    isStoppedByUser = false
                    _uiState.update {
                        it.copy(
                            isCharging = true,
                            isStoppedByUser = false,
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

    fun connectToKuksa() {
        viewModelScope.launch {
            _uiState.update { it.copy(kuksaStatus = "Connecting...") }
            Log.i("KUKSA", "Connecting to 10.0.2.2:55555")

            try {
                val serverInfo = withContext(Dispatchers.IO) {
                    kuksaClient.connect(host = "10.0.2.2", port = 55555)
                }

                _uiState.update { it.copy(kuksaStatus = "Connected: $serverInfo") }
                Log.i("KUKSA", "Connection successful: $serverInfo")

                observeCharging().collect { status ->
                    // Detec Tranzition false -> true in Kuksa
                    if (status.isCharging && !lastKuksaIsCharging && isStoppedByUser) {
                        isStoppedByUser = false
                        _uiState.update { it.copy(isStoppedByUser = false) }
                        Log.i("ChargingViewModel", "Kuksa IsCharging became true - resetting isStoppedByUser")
                    }
                    lastKuksaIsCharging = status.isCharging
                    val effectiveIsCharging = if (isStoppedByUser) false else status.isCharging
                    val effectivePowerKw = if (isStoppedByUser) 0.0 else status.powerKw

                    val currentTargetSoc = _uiState.value.targetSoc

                    if (status.currentSoc < _uiState.value.targetSoc) {
                        hasShownCompleteDialog = false
                    }

                    // Remaining Time util Charging Complete
                    val remainingChargeMin = if (
                        effectiveIsCharging &&
                        status.currentSoc < currentTargetSoc
                    ) {
                        val remainingPercent = currentTargetSoc - status.currentSoc
                        (remainingPercent * 2.0).toInt().coerceAtLeast(1)
                    } else 0

                    // Session Duration
                    val sessionDurationMin = sessionStartMillis?.let { start ->
                        val now = System.currentTimeMillis()
                        ((now - start) / 1000 / 60).toInt().coerceAtLeast(0)
                    } ?: 0

                    // Remaining time until empty battery
                    val remainingDischargeMin = if (status.currentSoc > 0.0) {
                        val capacity = if (status.batteryCapacityKwh > 0.0) status.batteryCapacityKwh else 75.0
                        val consumption = if (status.consumptionKwhPer100Km > 0.0) status.consumptionKwhPer100Km else 15.0
                        val speed = if (status.speedKmh > 0.0) status.speedKmh else 60.0
                        val energyRemaining = status.currentSoc / 100.0 * capacity
                        val consumptionPerKm = consumption / 100.0
                        val hours = energyRemaining / (consumptionPerKm * speed)
                        (hours * 60).toInt().coerceAtLeast(0)
                    } else 0

                    // Estimated autonomy (km)
                    val estimatedRangeKm = if (status.consumptionKwhPer100Km > 0.0 && status.batteryCapacityKwh > 0.0) {
                        val energyRemaining = status.currentSoc / 100.0 * status.batteryCapacityKwh
                        (energyRemaining / status.consumptionKwhPer100Km * 100.0).toInt().coerceAtLeast(0)
                    } else 0

                    // Detect Start Session
                    if (effectiveIsCharging && sessionStartMillis == null) {
                        sessionStartMillis = System.currentTimeMillis()
                    }

                    val sessionStartText = sessionStartMillis?.let {
                        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(it))
                    } ?: "—"

                    val speed = if (status.speedKmh > 0.0) status.speedKmh else 90.0

                    _uiState.update { currentState ->
                        currentState.copy(
                            currentSoc = status.currentSoc,
                            isCharging = effectiveIsCharging,
                            isStoppedByUser = isStoppedByUser,
                            powerKw = effectivePowerKw,
                            energyAddedKwh = status.energyAddedKwh,
                            timeRemainingMin = remainingChargeMin,
                            timeToEmptyMin = (estimatedRangeKm / speed * 60).toInt(),
                            estimatedRangeKm = estimatedRangeKm,
                            sessionStartTime = sessionStartText,
                            sessionDurationMin = sessionDurationMin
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

                    if (
                        status.currentSoc >= _uiState.value.targetSoc &&
                        !effectiveIsCharging &&
                        !hasShownCompleteDialog
                    ) {
                        _uiState.update { it.copy(showChargingCompleteDialog = true) }
                        hasShownCompleteDialog = true
                    }
                }

            } catch (e: Exception) {
                _uiState.update { it.copy(kuksaStatus = "Error: ${e.message}") }
                Log.e("KUKSA", "Connection failed", e)
            }
        }
    }

    override fun onCleared() {
        kuksaClient.close()
        super.onCleared()
    }
}