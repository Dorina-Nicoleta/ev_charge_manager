package com.example.evchargemanager.domain.model

data class ChargingStatus(
    val isCharging: Boolean,
    val currentSoc: Int,
    val targetSoc: Int,
    val powerKw: Double,
    val energyAddedKwh: Double,
    val estimatedTimeMin: Int,
    val errorReason: String? = null
)