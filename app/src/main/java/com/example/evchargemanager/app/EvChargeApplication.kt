package com.example.evchargemanager.app

import android.app.Application
import com.example.evchargemanager.car.CarPropertyFlows
import com.example.evchargemanager.data.repository.VehicleEnergyRepositoryImpl
import com.example.evchargemanager.domain.repository.VehicleEnergyRepository

class EvChargeApplication : Application() {

    lateinit var repository: VehicleEnergyRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = VehicleEnergyRepositoryImpl(CarPropertyFlows())

    }
}