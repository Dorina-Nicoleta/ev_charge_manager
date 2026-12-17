package com.example.evchargemanager.app

import android.app.Application
import com.example.evchargemanager.car.CarPropertyFlows
import com.example.evchargemanager.car.KuksaValClient
import com.example.evchargemanager.data.repository.VehicleEnergyRepositoryImpl
import com.example.evchargemanager.domain.repository.VehicleEnergyRepository

class EvChargeApplication : Application() {

    lateinit var repository: VehicleEnergyRepository
        private set

    lateinit var kuksaClient: KuksaValClient
        private set

    override fun onCreate() {
        super.onCreate()
        kuksaClient = KuksaValClient()

        val carPropertyFlows = CarPropertyFlows(kuksaClient)

        repository = VehicleEnergyRepositoryImpl(carPropertyFlows)

    }
}