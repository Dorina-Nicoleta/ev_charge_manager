package com.example.evchargemanager.domain.model

data class ChargeSchedule(
    val id: String,
    val startTime: String, // sau LocalTime
    val targetSoc: Int,
    val isActive: Boolean
)