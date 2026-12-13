package com.openwrt.manager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.openwrt.manager.data.ModemStatusInfo
import com.openwrt.manager.data.NetworkInterfaceInfo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModemScreen(
    modemStatus: ModemStatusInfo,
    interfaces: List<NetworkInterfaceInfo>,
    isLoading: Boolean,
    onRefreshModem: () -> Unit,
    onRestartModemManager: () -> Unit,
    onRestartNetwork: () -> Unit,
    onLockBands: (List<String>) -> Unit,
    onLockBts: (port: String, earfcn: String, pci: String, unlock: Boolean) -> Unit
) {
    val availableBands = listOf(
        "B1" to "eutran-1",
        "B3" to "eutran-3",
        "B5" to "eutran-5",
        "B8" to "eutran-8",
        "B40" to "eutran-40"
    )
    val selectedBands = remember { mutableStateListOf<String>() }
    var atPort by remember { mutableStateOf("/dev/ttyUSB2") }
    var earfcn by remember { mutableStateOf("") }
    var pci by remember { mutableStateOf("") }

    val wanInterfaces = interfaces.filter {
        it.name.contains("wan", ignoreCase = true) ||
            it.device.contains("wwan", ignoreCase = true) ||
            it.device.contains("usb", ignoreCase = true) ||
            it.device.contains("rndis", ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRefreshModem,
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cek Status Modem")
            }
            OutlinedButton(
                onClick = onRestartModemManager,
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text("Restart MM")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Modem Rakitan (DW5821e / mmcli)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = modemStatus.mmcliList.ifBlank { "Tekan 'Cek Status Modem' untuk memindai." },
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall
                )
                if (modemStatus.mmcliDetail.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = modemStatus.mmcliDetail,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("SMS Masuk (DW5821e)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                if (modemStatus.smsList.isEmpty()) {
                    Text(
                        "Belum ada SMS atau tekan 'Cek Status Modem' untuk memuat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    modemStatus.smsList.forEach { sms ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Dari: ${sms.sender} (${sms.timestamp})",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = sms.text.ifBlank { "(Pesan kosong)" },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("HP Tethering / ADB (Realme C2)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = modemStatus.adbDevices.ifBlank { "Tekan 'Cek Status Modem' untuk cek ADB." },
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Interface WAN / USB", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                if (wanInterfaces.isEmpty()) {
                    Text("Belum ada interface WAN/USB terdeteksi.", style = MaterialTheme.typography.bodySmall)
                } else {
                    wanInterfaces.forEach { iface ->
                        Text(
                            text = "${iface.name.uppercase()} [${if (iface.isUp) "UP" else "DOWN"}] • ${iface.ipAddress} (${iface.device})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRestartNetwork,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Restart Network / WAN")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Lock Band LTE (DW5821e)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableBands.forEach { (label, bandId) ->
                        val isSelected = selectedBands.contains(bandId)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedBands.remove(bandId) else selectedBands.add(bandId)
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onLockBands(selectedBands.toList()) },
                        enabled = !isLoading && selectedBands.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Lock Band")
                    }
                    OutlinedButton(
                        onClick = {
                            selectedBands.clear()
                            onLockBands(emptyList())
                        },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Auto (Unlock)")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Lock BTS (EARFCN & PCI)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = atPort,
                    onValueChange = { atPort = it },
                    label = { Text("Port AT (contoh: /dev/ttyUSB2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = earfcn,
                        onValueChange = { earfcn = it },
                        label = { Text("EARFCN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pci,
                        onValueChange = { pci = it },
                        label = { Text("PCI") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onLockBts(atPort, earfcn.trim(), pci.trim(), false) },
                        enabled = !isLoading && earfcn.isNotBlank() && pci.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Lock BTS")
                    }
                    OutlinedButton(
                        onClick = { onLockBts(atPort, "", "", true) },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Unlock BTS")
                    }
                }
            }
        }
    }
}
