package com.example.evchargemanager.domain.usecase


import com.example.evchargemanager.domain.repository.VehicleEnergyRepository

class InterruptCharging(
    private val repository: VehicleEnergyRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return repository.interruptCharging()
    }
}