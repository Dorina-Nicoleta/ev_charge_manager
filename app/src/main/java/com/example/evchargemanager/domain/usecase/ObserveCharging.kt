package com.example.evchargemanager.domain.usecase

import com.example.evchargemanager.domain.model.ChargingStatus
import com.example.evchargemanager.domain.repository.VehicleEnergyRepository
import kotlinx.coroutines.flow.Flow

class ObserveCharging(
    private val repository: VehicleEnergyRepository
) {
    operator fun invoke(): Flow<ChargingStatus> {
        return repository.observeChargingStatus()
    }
}