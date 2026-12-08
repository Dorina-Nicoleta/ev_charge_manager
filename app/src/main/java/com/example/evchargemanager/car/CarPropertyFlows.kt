package com.example.evchargemanager.car

import com.example.evchargemanager.domain.model.ChargingStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.milliseconds
/**
 * CarPropertyFlows — data from the car
 *
 * NOW: fake data (simulation).
 */
class CarPropertyFlows {

    private var targetSoc = 80
    private var isCharging = true
    private var isStoppedByUser = false
    private var soc = 62
    private var remaining = 34
    private var energy = 28.0
    private var hasSimulatedError = false

    private val status: Flow<ChargingStatus> = flow {
        while (true) {
            // simulate interruption
            var currentErrorReason: String? = null
            if (soc == 70 && isCharging) { // Condiția de declanșare
                isCharging = false
                hasSimulatedError = true
                currentErrorReason = "Simulated cable disconnect at 70%"
            }

            emit(
                ChargingStatus(
                    isCharging = isCharging,
                    currentSoc = soc,
                    targetSoc = targetSoc,
                    powerKw = if (isCharging) 125.0 else 0.0,
                    energyAddedKwh = energy,
                    estimatedTimeMin = remaining,
                    errorReason = currentErrorReason // interruption
                )
            )
            delay(2000.milliseconds)

            if (isCharging && soc < targetSoc) {
                soc += 1
                remaining = (remaining - 1).coerceAtLeast(0)
                energy += 1.0
                if (soc >= targetSoc) isCharging = false
            }
        }
    }

    fun observeChargingStatus(): Flow<ChargingStatus> = status

    suspend fun setChargeLimit(limit: Int) {
        targetSoc = limit
        if (!isStoppedByUser && targetSoc > soc) {
            isCharging = true
            hasSimulatedError = false
        }
    }

    suspend fun stopCharging() {
        isCharging = false
        isStoppedByUser = true
    }

    suspend fun interruptCharging() {
        isCharging = false
        isStoppedByUser = false
    }
}