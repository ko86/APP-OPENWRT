package com.openwrt.manager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openwrt.manager.data.NetworkInterfaceInfo
import com.openwrt.manager.data.WifiConfigInfo

@Composable
fun NetworkScreen(
    interfaces: List<NetworkInterfaceInfo>,
    wifiConfigs: List<WifiConfigInfo>,
    isLoading: Boolean,
    onSaveWifi: (sectionName: String, ssid: String, key: String, disabled: Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Interface Jaringan", style = MaterialTheme.typography.titleLarge)
        interfaces.forEach { iface ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(iface.name.uppercase(), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (iface.isUp) "UP" else "DOWN",
                            color = if (iface.isUp) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Text("IP: ${iface.ipAddress} (${iface.proto})", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Device: ${iface.device}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text("Pengaturan WiFi", style = MaterialTheme.typography.titleLarge)

        if (wifiConfigs.isEmpty()) {
            Text(
                "Tidak ada konfigurasi WiFi ditemukan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            wifiConfigs.forEach { wifi ->
                WifiConfigCard(
                    wifi = wifi,
                    isLoading = isLoading,
                    onSave = { ssid, key, disabled ->
                        onSaveWifi(wifi.sectionName, ssid, key, disabled)
                    }
                )
            }
        }
    }
}

@Composable
private fun WifiConfigCard(
    wifi: WifiConfigInfo,
    isLoading: Boolean,
    onSave: (ssid: String, key: String, disabled: Boolean) -> Unit
) {
    var ssid by remember(wifi.sectionName, wifi.ssid) { mutableStateOf(wifi.ssid) }
    var key by remember(wifi.sectionName, wifi.key) { mutableStateOf(wifi.key) }
    var disabled by remember(wifi.sectionName, wifi.disabled) { mutableStateOf(wifi.disabled) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${wifi.device} (${wifi.sectionName})", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (disabled) "Nonaktif" else "Aktif", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = !disabled, onCheckedChange = { disabled = !it })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = ssid,
                onValueChange = { ssid = it },
                label = { Text("SSID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("Password WiFi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { onSave(ssid, key, disabled) },
                enabled = !isLoading && ssid.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simpan & Terapkan WiFi")
            }
        }
    }
}
