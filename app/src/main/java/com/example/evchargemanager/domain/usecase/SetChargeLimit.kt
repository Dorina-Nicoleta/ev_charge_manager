package com.example.evchargemanager.domain.usecase

import com.example.evchargemanager.domain.repository.VehicleEnergyRepository

class SetChargeLimit(
    private val repository: VehicleEnergyRepository
) {
    suspend operator fun invoke(limit: Int): Result<Unit> {
        // validate charge limit (between 50 and 100)
        if (limit < 50 || limit > 100) {
            return Result.failure(IllegalArgumentException("Limit must be between 50 and 100"))
        }
        return repository.setChargeLimit(limit)
    }
}