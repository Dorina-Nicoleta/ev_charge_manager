package com.example.evchargemanager.domain.model

data class ChargingStatus(
    val isCharging: Boolean,
    val currentSoc: Double,
    val targetSoc: Double,
    val powerKw: Double,
    val energyAddedKwh: Double,
    val estimatedTimeMin: Int,
    val errorReason: String? = null,
    val batteryCapacityKwh: Double = 0.0,
    val consumptionKwhPer100Km: Double = 0.0,
    val speedKmh: Double = 0.0
)