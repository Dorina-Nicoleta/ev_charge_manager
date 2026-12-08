package com.example.evchargemanager.domain.usecase

import com.example.evchargemanager.domain.repository.VehicleEnergyRepository

class StopCharging(
    private val repository: VehicleEnergyRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return repository.stopCharging()
    }
}