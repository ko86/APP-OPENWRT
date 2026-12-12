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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

@Composable
fun SystemScreen(
    systemLogs: String,
    isLoading: Boolean,
    onRestartService: (String) -> Unit,
    onReboot: () -> Unit,
    onLoadLogs: () -> Unit,
    onLogout: () -> Unit
) {
    var showRebootDialog by remember { mutableStateOf(false) }

    if (showRebootDialog) {
        AlertDialog(
            onDismissRequest = { showRebootDialog = false },
            title = { Text("Konfirmasi Reboot") },
            text = { Text("Yakin ingin me-reboot router OpenWrt sekarang?") },
            confirmButton = {
                TextButton(onClick = {
                    showRebootDialog = false
                    onReboot()
                }) {
                    Text("Reboot", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRebootDialog = false }) {
                    Text("Batal")
                }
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
        Text("Kontrol Service", style = MaterialTheme.typography.titleLarge)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onRestartService("network") },
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text("Restart Network")
            }
            OutlinedButton(
                onClick = { onRestartService("firewall") },
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text("Restart Firewall")
            }
        }

        OutlinedButton(
            onClick = { onRestartService("dnsmasq") },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Restart Dnsmasq (DHCP/DNS)")
        }

        Button(
            onClick = { showRebootDialog = true },
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reboot Router")
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("System Log", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onLoadLogs, enabled = !isLoading) {
                Text("Muat Log")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = systemLogs.ifBlank { "Tekan 'Muat Log' untuk melihat 50 baris log terakhir." },
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Keluar / Ganti Router")
        }
    }
}
