package com.example.evchargemanager.data.repository

import com.example.evchargemanager.car.CarPropertyFlows
import com.example.evchargemanager.domain.model.ChargingStatus
import com.example.evchargemanager.domain.repository.VehicleEnergyRepository
import kotlinx.coroutines.flow.Flow

class VehicleEnergyRepositoryImpl(
    private val carPropertyFlows: CarPropertyFlows
) : VehicleEnergyRepository {

    override fun observeChargingStatus(): Flow<ChargingStatus> {
        return carPropertyFlows.observeChargingStatus()
    }

    override suspend fun setChargeLimit(limit: Int): Result<Unit> = runCatching {
        carPropertyFlows.setChargeLimit(limit)
    }

    override suspend fun stopCharging(): Result<Unit> = runCatching {
        carPropertyFlows.stopCharging()
    }

    override suspend fun interruptCharging(): Result<Unit> = runCatching {  // ← NOU
        carPropertyFlows.interruptCharging()
    }

    override suspend fun resumeCharging(): Result<Unit> = runCatching {
        carPropertyFlows.resumeCharging()
    }
}