package com.example.evchargemanager.ui.charging

data class ChargingUiState(
    val currentSoc: Double = 62.0,
    val targetSoc: Double = 80.0,
    val timeRemainingMin: Int = 34,
    val timeToEmptyMin: Int = 50,
    val powerKw: Double = 125.0,
    val energyAddedKwh: Double = 28.0,
    val estimatedRangeKm: Int = 310,
    val sessionStartTime: String = "9:50 AM",
    val isCharging: Boolean = true,
    val scheduledChargingEnabled: Boolean = false,
    val scheduledTime: String = "11:00 PM",
    val scheduledDays: List<String> = emptyList(),
    val interruptionReason: String? = null,
    val showInterruptedDialog: Boolean = false,
    val showChargingCompleteDialog: Boolean = false,
    val isStoppedByUser: Boolean = false,
    val sessionDurationMin: Int = 0,
    val errorMessage: String? = null,
    // KUKSA connection status
    val kuksaStatus: String = "Disconnected"
)