# EVChargeManager

Android application built with Jetpack Compose for managing electric vehicle charging via Eclipse KUKSA Databroker using the VAL v2 gRPC API.



The app reads vehicle signals (SOC, power, consumption, speed) and sends commands to actuators (charge limit, stop/start charging). It includes a local simulation that increases SOC by 0.5% every 2 seconds until the configured charge limit is reached.



## Project Structure

text

EVChargeManager/

├── app/src/main/

│   ├── java/com/example/evchargemanager/

│   │   ├── app/                    # Application + MainActivity

│   │   ├── car/                    # CarPropertyFlows, KuksaValClient, KuksaValue

│   │   ├── data/repository/        # VehicleEnergyRepositoryImpl

│   │   ├── domain/

│   │   │   ├── model/              # ChargingStatus, ChargeSession, ChargeSchedule

│   │   │   ├── repository/         # VehicleEnergyRepository, SessionHistoryRepository

│   │   │   └── usecase/            # ObserveCharging, SetChargeLimit, StopCharging, InterruptCharging, ResumeCharging

│   │   └── ui/charging/            # ChargingViewModel, ChargingUiState, ChargingScreen, dialogs/

│   ├── proto/kuksa/val/v2/         # types.proto, val.proto

│   └── res/drawable/               # electric\_car.png, electric\_car2.png

├── demo-vss.json                   # Custom VSS model

└── README.md



## Screens \& Dialogs

The application is built entirely with Compose (single-activity architecture, MainActivity → ChargingScreen). It includes the following screens and dialogs:



### Main screen — ChargingScreen

Displays the current charging session with:



**Header (top-left):** dynamic status text — Charging, Charging Stopped, Charging Interrupted, Charging Complete



**Remaining time (top-left, visible only while charging):** X min remaining + to reach Y%



**SOC percentage (center):** current battery level (e.g. 62%)



**Primary action button (top-right):**



**Stop Charging**  — visible while charging



**Start Charging** — visible when charging is stopped



**Vehicle image (center):** electric\_car while charging, electric\_car2 when idle



**Time to empty (below the vehicle image, visible only when not charging):** X min until empty



**Statistics row:** Charging Power, Energy Added, Time Remaining, Estimated Range



**Charge Limit card:** current limit + clickable to open ChargeLimitDialog



**Scheduled Charging card:** current schedule + clickable to open ScheduledChargingDialog



**Charging Session card:** Session Started, Duration (HH:mm), Energy Added, Average Power



#### Dialogs

**Dialog**	                        **Trigger**	                                **Purpose**

**ChargeLimitDialog**	        Tap Charge Limit card	                Set the maximum charge level (50–100%)

**ScheduledChargingDialog**	        Tap Scheduled Charging card	        Enable/disable scheduled charging (time + days)

**StopChargingDialog**	        Tap Stop Charging button	        Confirm stopping the current session

**ChargingInterruptedDialog**	InterruptCharging = true from Kuksa	Inform about an external interruption; option to resume

**ChargingCompleteDialog**	        CurrentSOC >= ChargeLimit	        Inform that the battery reached the target SOC



**Reusable components**

**StatItem** — icon + value + label (statistics row)

**SessionRow** — label + value row (session card)

SessionRow and StatItem are used across multiple cards for a consistent layout.

#### 

#### **VSS Signals**

**Signal**	                            **Type**	        **Direction**	**Purpose**

Vehicle.Battery.CurrentSOC	    sensor (float)	Read/Write	Battery percentage

Vehicle.Battery.Capacity	    sensor (float)	Read	        Battery capacity (kWh)

Vehicle.Battery.Consumption	    sensor (float)	Read	        Consumption (kWh/100km)

Vehicle.Battery.EnergyAdded	    sensor (float)	Read/Write	Energy added (kWh)

Vehicle.Charging.IsCharging	    sensor (bool)	Read/Write	Charging state

Vehicle.Charging.ChargingPower	    sensor (float)	Read/Write	Charging power (kW)

Vehicle.Charging.ChargeLimit	    actuator (float)	Write	        Charge limit (%)

Vehicle.Charging.StopCharging	    actuator (bool)	Write	        Stop command

Vehicle.Charging.StartCharging	    actuator (bool)	Write	        Start command

Vehicle.Charging.InterruptCharging  actuator (bool)	Read	        External interrupt

Vehicle.Speed	                    sensor (float)	Read	        Vehicle speed (km/h)

Full definitions are in demo-vss.json.



#### Quick Start

**1. Start Databroker (WSL terminal 1)**

bash

docker run -it --rm --name kuksa-databroker --net=host \\

&#x20; -v /mnt/c/Users/mater/Desktop/EVChargeManager/demo-vss.json:/vss/demo-vss.json:ro \\

&#x20; ghcr.io/eclipse-kuksa/kuksa-databroker:latest \\

&#x20; --insecure --vss /vss/demo-vss.json

Expected output:



text

INFO databroker: Populating metadata from file '/vss/demo-vss.json'

INFO databroker::grpc::server: Listening on 0.0.0.0:55555



**2. Start Kuksa CLI (WSL terminal 2)**

bash

docker run -it --rm --net=host ghcr.io/eclipse-kuksa/kuksa-databroker-cli:latest



**3. Publish initial signals**

bash

publish Vehicle.Battery.CurrentSOC 62

publish Vehicle.Battery.Capacity 75

publish Vehicle.Battery.Consumption 15

publish Vehicle.Battery.EnergyAdded 28

publish Vehicle.Charging.IsCharging true

publish Vehicle.Charging.ChargingPower 125

publish Vehicle.Charging.ChargeLimit 80

publish Vehicle.Charging.InterruptCharging false

publish Vehicle.Speed 90



**4. Run the Android app**

In Android Studio:



Select the automotive emulator (Automotive\_1408x792).



Press Run (Shift + F10).



The app connects to 10.0.2.2:55555 and displays the battery state.



#### How It Works



**Data flow**



Kuksa Databroker (WSL, :55555)

&#x20;     ▲ gRPC (VAL v2)

&#x20;     │

KuksaValClient (getValue / publishValue / actuate)

&#x20;     │

CarPropertyFlows (2s polling + SOC simulation +0.5%)

&#x20;     │ Flow<ChargingStatus>

ObserveCharging (UseCase)

&#x20;     │

ChargingViewModel (remainingTime, range, duration)

&#x20;     │ StateFlow<ChargingUiState>

ChargingScreen (Jetpack Compose)

Charging simulation

CarPropertyFlows reads CurrentSOC and IsCharging from Databroker.



When IsCharging = true and CurrentSOC < ChargeLimit:



Increases SOC by +0.5% every 2 seconds.



Publishes CurrentSOC and EnergyAdded back to Databroker.



When CurrentSOC >= ChargeLimit:



Publishes IsCharging = false and ChargingPower = 0.0.



Shows the "Charging Complete" dialog. — visible when charging is stopped





