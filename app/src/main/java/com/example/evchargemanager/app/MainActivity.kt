package com.example.evchargemanager.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.evchargemanager.car.CarPropertyFlows
import com.example.evchargemanager.data.repository.VehicleEnergyRepositoryImpl
import com.example.evchargemanager.domain.repository.VehicleEnergyRepository
import com.example.evchargemanager.domain.usecase.InterruptCharging
import com.example.evchargemanager.domain.usecase.ObserveCharging
import com.example.evchargemanager.domain.usecase.SetChargeLimit
import com.example.evchargemanager.domain.usecase.StopCharging
import com.example.evchargemanager.ui.charging.ChargingScreen
import com.example.evchargemanager.ui.charging.ChargingViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Construim lanțul de dependențe
        val carPropertyFlows = CarPropertyFlows()
        val repository: VehicleEnergyRepository = VehicleEnergyRepositoryImpl(carPropertyFlows)

        val observeCharging = ObserveCharging(repository)
        val setChargeLimit = SetChargeLimit(repository)
        val stopCharging = StopCharging(repository)
        val interruptCharging = InterruptCharging(repository)

        // 2. Creăm factory-ul pentru ViewModel
        val viewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ChargingViewModel(
                    observeCharging = observeCharging,
                    setChargeLimitUseCase = setChargeLimit,
                    stopChargingUseCase = stopCharging,
                    interruptChargingUseCase = interruptCharging
                ) as T
            }
        }

        setContent {
            // 3. Inject factory into viewModel()
            val viewModel: ChargingViewModel = viewModel(factory = viewModelFactory)
            val uiState by viewModel.uiState.collectAsState()

            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                ChargingScreen(
                    uiState = uiState,
                    onSetChargeLimit = viewModel::setChargeLimit,
                    onSetSchedule = viewModel::setSchedule,
                    onStopCharging = viewModel::stopCharging,
                    onInterruptCharging = viewModel::interruptCharging,
                    onResumeCharging = viewModel::resumeCharging,
                    onDismissInterrupted = viewModel::dismissInterruptedDialog,
                    onDismissChargingComplete = viewModel::dismissChargingCompleteDialog,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}