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
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openwrt.manager.ui.MainUiState
import java.util.Locale

@Composable
fun DashboardScreen(state: MainUiState) {
    val sys = state.systemInfo
    val board = state.boardInfo

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InfoCard(title = "Informasi Router") {
            InfoRow("Hostname", board.hostname)
            InfoRow("Model", board.model)
            InfoRow("Firmware", board.version)
            InfoRow("Kernel", board.kernel)
            InfoRow("Uptime", formatUptime(sys.uptimeSeconds))
        }

        InfoCard(title = "Memori (RAM)") {
            val usedMb = sys.memUsedBytes / (1024.0 * 1024.0)
            val totalMb = sys.memTotalBytes / (1024.0 * 1024.0)
            Text(
                text = String.format(Locale.US, "%.1f MB / %.1f MB (%.0f%%)", usedMb, totalMb, sys.memUsagePercent * 100),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { sys.memUsagePercent },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }

        InfoCard(title = "CPU Load Average") {
            InfoRow("1 Menit", String.format(Locale.US, "%.2f", sys.load1))
            InfoRow("5 Menit", String.format(Locale.US, "%.2f", sys.load5))
            InfoRow("15 Menit", String.format(Locale.US, "%.2f", sys.load15))
        }

        InfoCard(title = "Ringkasan") {
            InfoRow("Interface Aktif", "${state.interfaces.count { it.isUp }} / ${state.interfaces.size}")
            InfoRow("Perangkat Terhubung", "${state.clients.size} client")
            InfoRow("WiFi SSID", "${state.wifiConfigs.size} konfigurasi")
        }
    }
}

@Composable
fun InfoCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatUptime(seconds: Long): String {
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val mins = (seconds % 3600) / 60
    return "${days}h ${hours}j ${mins}m"
}
