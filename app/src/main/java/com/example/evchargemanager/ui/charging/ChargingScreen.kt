package com.example.evchargemanager.ui.charging

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.evchargemanager.R
import com.example.evchargemanager.ui.charging.dialogs.*
import com.example.evchargemanager.ui.components.SessionRow
import com.example.evchargemanager.ui.components.StatItem

@Composable
fun ChargingScreen(
    uiState: ChargingUiState,
    onSetChargeLimit: (Int) -> Unit,
    onSetSchedule: (Boolean, String, List<String>) -> Unit,
    onStopCharging: () -> Unit,
    //onInterruptCharging: () -> Unit,
    onResumeCharging: () -> Unit,
    onDismissInterrupted: () -> Unit,
    onDismissChargingComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showChargeLimitDialog by remember { mutableStateOf(false) }
    var showScheduledDialog by remember { mutableStateOf(false) }
    var showStopDialog by remember { mutableStateOf(false) }
    //var showInterruptDialog by remember { mutableStateOf(false) }
    //var showChargingCompleteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE9EEF2))
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {

        val statusText = when {
            uiState.currentSoc >= uiState.targetSoc -> "Charging Complete"
            uiState.showInterruptedDialog -> "Charging Interrupted"
            uiState.isStoppedByUser -> "Charging Stopped"
            else -> "Charging"
        }

        // 1. CHARGING INFORMATION
        Row(
            modifier = Modifier.fillMaxWidth().weight(1.4f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(statusText, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFF202830))
                if (uiState.isCharging) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        "${uiState.timeRemainingMin} min remaining",
                        fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF202830)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "to reach ${uiState.targetSoc}%",
                        fontSize = 14.sp, color = Color(0xFF697782)
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                Text("${uiState.currentSoc}", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color(0xFF202830))
                Text("%", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFF202830))
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Top
            ) {
                if (uiState.isCharging) {
                    Button(
                        onClick = { showStopDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD4DAE0),
                            contentColor = Color(0xFF202830)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.width(200.dp).height(40.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Stop Charging", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Button(
                        onClick = { onResumeCharging() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD4DAE0),
                            contentColor = Color(0xFF202830)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.width(200.dp).height(40.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Start Charging", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // 2. IMAGE
        Image(
            painter = painterResource(
                id = if (uiState.isCharging) R.drawable.electric_car else R.drawable.electric_car_2),
            contentDescription = "Electric car charging",
            modifier = Modifier.fillMaxWidth().weight(2.6f),
            contentScale = ContentScale.Fit
        )

        // 3. STATISTICS
        Row(
            modifier = Modifier.fillMaxWidth().weight(0.6f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem("${uiState.powerKw.toInt()} kW", "Charging Power", Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(32.dp), color = Color(0xFFCCD3DA))
            StatItem("+${uiState.energyAddedKwh.toInt()} kWh", "Energy Added", Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(32.dp), color = Color(0xFFCCD3DA))
            StatItem(    "${formatMinutesToHhMm(uiState.timeToEmptyMin)}", "Time Remaining", Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(32.dp), color = Color(0xFFCCD3DA))
            StatItem("${uiState.estimatedRangeKm} km", "Estimated Range ⓘ", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 4. BOTTOM CARDS
        Row(
            modifier = Modifier.fillMaxWidth().weight(1.8f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // CARD 1
            Card(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FB))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showChargeLimitDialog = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Charge Limit", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Set the maximum charge level", fontSize = 11.sp, color = Color.Gray)
                        }
                        Text("${uiState.targetSoc}%", fontSize = 14.sp)
                        Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(20.dp))
                    }

                    HorizontalDivider(color = Color(0xFFE0E5E9))

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showScheduledDialog = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Scheduled Charging", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Charge during off-peak hours", fontSize = 11.sp, color = Color.Gray)
                        }
                        Text(
                            text = if (uiState.scheduledChargingEnabled) uiState.scheduledTime else "Off",
                            fontSize = 14.sp
                        )
                        Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // CARD 2
            Card(
                modifier = Modifier.weight(1.1f).fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FB))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.ShowChart, null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Charging Session", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(20.dp))
                    }
                    HorizontalDivider(color = Color(0xFFE0E5E9))
                    Spacer(modifier = Modifier.height(4.dp))
                    SessionRow("Session Started", uiState.sessionStartTime)
                    Spacer(modifier = Modifier.height(2.dp))
                    SessionRow("Duration", formatMinutesToHhMm(uiState.sessionDurationMin))
                    Spacer(modifier = Modifier.height(2.dp))
                    SessionRow("Energy Added", "${uiState.energyAddedKwh.toInt()} kWh")
                    Spacer(modifier = Modifier.height(2.dp))
                    SessionRow("Average Power", "${uiState.powerKw.toInt()} kW")
                }
            }
        }
    }

    // DIALOGS
    if (showChargeLimitDialog) {
        ChargeLimitDialog(
            onDismiss = { showChargeLimitDialog = false },
            onSave = { percent ->
                onSetChargeLimit(percent.toInt())
                showChargeLimitDialog = false
            }
        )
    }

    if (showScheduledDialog) {
        ScheduledChargingDialog(
            onDismiss = { showScheduledDialog = false },
            onSave = { enabled, time, selectedDays ->
                onSetSchedule(enabled, time, selectedDays)
                showScheduledDialog = false
            }
        )
    }

    if (showStopDialog) {
        StopChargingDialog(
            onDismiss = { showStopDialog = false },
            onConfirm = {
                onStopCharging()
                showStopDialog = false
            }
        )
    }

    if (uiState.showInterruptedDialog) {
        ChargingInterruptedDialog(
            onDismiss = { onDismissInterrupted() },
            onConfirm = { onResumeCharging() }
        )
    }

    if (uiState.showChargingCompleteDialog) {
        ChargingCompleteDialog(
            onDismiss = { onDismissChargingComplete() },
            onConfirm = { onDismissChargingComplete() }
        )
    }

}
private fun formatMinutesToHhMm(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return "%02d:%02d".format(hours, minutes)
}

@Preview(widthDp = 1408, heightDp = 792)
@Composable
fun ChargingScreenPreview() {
    ChargingScreen(
        uiState = ChargingUiState(),
        onSetChargeLimit = {},
        onSetSchedule = { _, _, _ -> },
        //onInterruptCharging = {},
        onResumeCharging = {},
        onStopCharging = {},
        onDismissInterrupted = {},
        onDismissChargingComplete = {}
    )
}

