package com.example.evchargemanager.domain.model

data class ChargeSession(
    val id: String,
    val startTime: Long,
    val endTime: Long?,
    val energyAddedKwh: Double,
    val startSoc: Double,
    val endSoc: Double
)