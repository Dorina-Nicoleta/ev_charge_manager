package com.example.evchargemanager.car

import com.example.evchargemanager.domain.model.ChargingStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
//import kotlin.time.Duration.Companion.milliseconds
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlin.time.Duration.Companion.seconds

class CarPropertyFlows(
    private val kuksaClient: KuksaValClient
) {

    companion object {
        private const val TAG = "CarPropertyFlows"
        private const val POLLING_INTERVAL = 2L
    }

    private var isInterrupted = false
    private var lastInterruptRequested = false
    private var lastSimulationTime = System.currentTimeMillis()

    fun observeChargingStatus(): Flow<ChargingStatus> = flow {

        while (true) {
            try {
                val currentSoc = kuksaClient.getNumber("Vehicle.Battery.CurrentSOC")
                val capacity = kuksaClient.getNumber("Vehicle.Battery.Capacity")
                val consumption = kuksaClient.getNumber("Vehicle.Battery.Consumption")
                val energyAdded = kuksaClient.getNumber("Vehicle.Battery.EnergyAdded")
                val isChargingFromKuksa = kuksaClient.getBoolean("Vehicle.Charging.IsCharging")
                val powerKw = kuksaClient.getNumber("Vehicle.Charging.ChargingPower")
                val speed = kuksaClient.getNumber("Vehicle.Speed")
                val interruptRequested = kuksaClient.getBoolean("Vehicle.Charging.InterruptCharging") ?: false
                val chargeLimit = kuksaClient.getNumber("Vehicle.Charging.ChargeLimit") ?: 80.0

                Log.d(TAG, "CurrentSOC = $currentSoc")
                Log.d(TAG, "Capacity = $capacity")
                Log.d(TAG, "Consumption = $consumption")
                Log.d(TAG, "EnergyAdded = $energyAdded")
                Log.d(TAG, "IsCharging = $isChargingFromKuksa")
                Log.d(TAG, "ChargingPower = $powerKw")
                Log.d(TAG, "Speed = $speed")
                Log.d(TAG, "ChargeLimit = $chargeLimit")
                Log.d(TAG, "InterruptCharging = $interruptRequested")
                Log.d(TAG, "IsInterrupted (local) = $isInterrupted")

                // detect transition False -> True
                if (interruptRequested && !lastInterruptRequested) {
                    isInterrupted = true
                    Log.i(TAG, "Interrupt signal received from Databroker (transition)")
                }
                lastInterruptRequested = interruptRequested

                val effectiveIsCharging = if (isInterrupted) false else (isChargingFromKuksa ?: false)
                val effectivePowerKw = if (isInterrupted) 0.0 else (powerKw ?: 0.0)

                // --- Simulare creștere SOC când încarcă ---
                val now = System.currentTimeMillis()
                val elapsedSeconds = (now - lastSimulationTime) / 1000.0


                if (
                    effectiveIsCharging &&
                    effectivePowerKw > 0.0 &&
                    currentSoc != null &&
                    capacity != null &&
                    capacity > 0.0
                ) {
                    if (currentSoc < chargeLimit) {
                        val newSoc = (currentSoc + 1.0).coerceAtMost(chargeLimit)
                        // Energy added for +1% SOC
                        val energyAddedForOnePercent = capacity / 100.0
                        val newEnergy = (energyAdded ?: 0.0) + energyAddedForOnePercent

                        kuksaClient.publishValue(
                            "Vehicle.Battery.CurrentSOC",
                            KuksaValue.NumberValue(newSoc)
                        )
                        kuksaClient.publishValue(
                            "Vehicle.Battery.EnergyAdded",
                            KuksaValue.NumberValue(newEnergy)
                        )

                        Log.d(TAG, "Simulated SOC: $currentSoc -> $newSoc (limit $chargeLimit)")
                    } else {
                        // Am atins limita — oprim încărcarea automat
                        Log.i(TAG, "Charge limit reached ($currentSoc >= $chargeLimit). Stopping charging.")
                        kuksaClient.publishValue(
                            "Vehicle.Charging.IsCharging",
                            KuksaValue.BooleanValue(false)
                        )
                        kuksaClient.publishValue(
                            "Vehicle.Charging.ChargingPower",
                            KuksaValue.NumberValue(0.0)
                        )
                    }
                }
                lastSimulationTime = now

                if (
                    currentSoc != null &&
                    isChargingFromKuksa != null &&
                    powerKw != null &&
                    energyAdded != null
                ) {
                    emit(
                        ChargingStatus(
                            isCharging = effectiveIsCharging,
                            currentSoc = currentSoc,
                            targetSoc = 0.0,
                            powerKw = effectivePowerKw,
                            energyAddedKwh = energyAdded,
                            estimatedTimeMin = 0,
                            errorReason = if (isInterrupted) "InterruptCharging signal received" else null,
                            batteryCapacityKwh = capacity ?: 0.0,
                            consumptionKwhPer100Km = consumption ?: 0.0,
                            speedKmh = speed ?: 0.0
                        )
                    )
                } else {
                    Log.w(TAG,"Some KUKSA signals do not have available values.")
                }

            } catch (e: Exception) {
                Log.e(TAG,"Error reading KUKSA data",e)
            }

            delay(POLLING_INTERVAL.seconds)
        }
    }.flowOn(Dispatchers.IO)

    suspend fun setChargeLimit(limit: Int) {
        val success = kuksaClient.publishValue(
            "Vehicle.Charging.ChargeLimit",
            KuksaValue.NumberValue(limit.toDouble())
        )
        if (!success) {
            throw IllegalStateException("Nu s-a putut seta ChargeLimit în Kuksa.")
        }
        Log.i(TAG, "ChargeLimit published as $limit to Kuksa")

        // Dacă noua limită e mai mare decât SOC-ul curent, reia încărcarea
        val currentSoc = kuksaClient.getNumber("Vehicle.Battery.CurrentSOC") ?: 0.0
        if (limit > currentSoc) {
            kuksaClient.publishValue("Vehicle.Charging.IsCharging", KuksaValue.BooleanValue(true))
            kuksaClient.publishValue("Vehicle.Charging.ChargingPower", KuksaValue.NumberValue(125.0))
            Log.i(TAG, "Charging resumed because new limit ($limit) > currentSoc ($currentSoc)")
        }
    }

    suspend fun stopCharging() {
        val success = kuksaClient.publishValue(
            "Vehicle.Charging.IsCharging",
            KuksaValue.BooleanValue(false)
        )
        if (!success) {
            throw IllegalStateException("Nu s-a putut opri încărcarea în Kuksa.")
        }
    }

    suspend fun interruptCharging() {
        kuksaClient.actuate(
            "Vehicle.Charging.InterruptCharging",
            KuksaValue.BooleanValue(true)
        )
        kuksaClient.publishValue(
            "Vehicle.Charging.IsCharging",
            KuksaValue.BooleanValue(false)
        )
        Log.i(TAG, "InterruptCharging sent + IsCharging published as false")
    }

    suspend fun resumeCharging() {
        try {
            kuksaClient.actuate(
                "Vehicle.Charging.StartCharging",
                KuksaValue.BooleanValue(true)
            )
        } catch (e: Exception) {
            Log.w(TAG, "Actuate StartCharging failed (expected without provider): ${e.message}")
        }
        val success = kuksaClient.publishValue(
            "Vehicle.Charging.IsCharging",
            KuksaValue.BooleanValue(true)
        )
        if (!success) {
            throw IllegalStateException("Nu s-a putut relua încărcarea în Kuksa.")
        }
        isInterrupted = false
        Log.i(TAG, "IsCharging published as true to Kuksa")
    }
}

/**
 * CarPropertyFlows — data from the car
 *
 * NOW: fake data (simulation).
 */
/*class CarPropertyFlows {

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
}*/