package com.openwrt.manager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openwrt.manager.ui.MainViewModel
import com.openwrt.manager.ui.screens.ClientsScreen
import com.openwrt.manager.ui.screens.DashboardScreen
import com.openwrt.manager.ui.screens.LoginScreen
import com.openwrt.manager.ui.screens.ModemScreen
import com.openwrt.manager.ui.screens.NetworkScreen
import com.openwrt.manager.ui.screens.SystemScreen
import com.openwrt.manager.ui.theme.OpenWrtManagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenWrtManagerTheme {
                OpenWrtApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenWrtApp(vm: MainViewModel = viewModel()) {
    val state = vm.uiState
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.errorMessage, state.statusMessage) {
        val msg = state.statusMessage ?: state.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearMessages()
        }
    }

    if (!state.isLoggedIn) {
        LoginScreen(
            defaultHost = state.host,
            defaultUsername = state.username,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onLogin = { host, user, pass -> vm.login(host, user, pass) }
        )
        return
    }

    val tabs = listOf(
        "Dashboard" to Icons.Default.Dashboard,
        "Perangkat" to Icons.Default.Devices,
        "Network" to Icons.Default.Wifi,
        "Modem" to Icons.Default.CellTower,
        "Sistem" to Icons.Default.Settings
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("OpenWrt: ${state.boardInfo.hostname}") },
                actions = {
                    IconButton(onClick = { vm.refreshAll() }, enabled = !state.isLoading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, (title, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = title) },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DashboardScreen(state = state)
                1 -> ClientsScreen(clients = state.clients)
                2 -> NetworkScreen(
                    interfaces = state.interfaces,
                    wifiConfigs = state.wifiConfigs,
                    isLoading = state.isLoading,
                    onSaveWifi = { sec, ssid, key, disabled ->
                        vm.updateWifi(sec, ssid, key, disabled)
                    }
                )
                3 -> ModemScreen(
                    modemStatus = state.modemStatus,
                    interfaces = state.interfaces,
                    isLoading = state.isLoading,
                    onRefreshModem = { vm.loadModemStatus() },
                    onRestartModemManager = { vm.restartService("modemmanager") },
                    onRestartNetwork = { vm.restartService("network") },
                    onLockBands = { bands -> vm.lockModemBands(bands) },
                    onLockBts = { port, earfcn, pci, unlock -> vm.lockBts(port, earfcn, pci, unlock) }
                )
                4 -> SystemScreen(
                    systemLogs = state.systemLogs,
                    isLoading = state.isLoading,
                    onRestartService = { vm.restartService(it) },
                    onReboot = { vm.rebootRouter() },
                    onLoadLogs = { vm.loadLogs() },
                    onLogout = { vm.logout() }
                )
            }
        }
    }
}
