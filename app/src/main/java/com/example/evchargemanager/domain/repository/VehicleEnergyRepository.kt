package com.example.evchargemanager.domain.repository

import com.example.evchargemanager.domain.model.ChargingStatus
import kotlinx.coroutines.flow.Flow

interface VehicleEnergyRepository {
    fun observeChargingStatus(): Flow<ChargingStatus>
    suspend fun setChargeLimit(limit: Int): Result<Unit>
    suspend fun stopCharging(): Result<Unit>
    suspend fun interruptCharging(): Result<Unit>
    suspend fun resumeCharging(): Result<Unit>
}