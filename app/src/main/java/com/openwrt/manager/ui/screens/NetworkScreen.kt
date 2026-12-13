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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    onSaveInterface: (name: String, proto: String, device: String, ipaddr: String, netmask: String, gateway: String) -> Unit,
    onSaveWifi: (sectionName: String, ssid: String, key: String, disabled: Boolean) -> Unit
) {
    var editingInterface by remember { mutableStateOf<NetworkInterfaceInfo?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog || editingInterface != null) {
        InterfaceEditorDialog(
            initial = editingInterface,
            isLoading = isLoading,
            onDismiss = {
                showAddDialog = false
                editingInterface = null
            },
            onSave = { name, proto, device, ip, mask, gw ->
                showAddDialog = false
                editingInterface = null
                onSaveInterface(name, proto, device, ip, mask, gw)
            }
        )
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Interface Jaringan", style = MaterialTheme.typography.titleLarge)
            Button(onClick = { showAddDialog = true }, enabled = !isLoading) {
                Text("+ Tambah")
            }
        }
        interfaces.forEach { iface ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(iface.name.uppercase(), style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (iface.isUp) "UP" else "DOWN",
                                color = if (iface.isUp) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(onClick = { editingInterface = iface }) {
                                Text("Edit")
                            }
                        }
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

@Composable
private fun InterfaceEditorDialog(
    initial: NetworkInterfaceInfo?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, proto: String, device: String, ipaddr: String, netmask: String, gateway: String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var proto by remember { mutableStateOf(initial?.proto ?: "dhcp") }
    var device by remember { mutableStateOf(initial?.device ?: "eth0") }
    var ipaddr by remember { mutableStateOf(initial?.ipAddress?.substringBefore("/")?.takeIf { it != "-" } ?: "") }
    var netmask by remember { mutableStateOf("255.255.255.0") }
    var gateway by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Interface" else "Edit ${initial.name.uppercase()}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama (contoh: wan2, modem)") },
                    enabled = initial == null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = proto,
                    onValueChange = { proto = it },
                    label = { Text("Protocol (dhcp / static / modemmanager)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = device,
                    onValueChange = { device = it },
                    label = { Text("Device (contoh: eth0, usb0, wwan0)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (proto.trim().lowercase() == "static") {
                    OutlinedTextField(
                        value = ipaddr,
                        onValueChange = { ipaddr = it },
                        label = { Text("IP Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = netmask,
                        onValueChange = { netmask = it },
                        label = { Text("Netmask") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gateway,
                        onValueChange = { gateway = it },
                        label = { Text("Gateway (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, proto.trim().lowercase(), device, ipaddr, netmask, gateway) },
                enabled = !isLoading && name.isNotBlank() && proto.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
