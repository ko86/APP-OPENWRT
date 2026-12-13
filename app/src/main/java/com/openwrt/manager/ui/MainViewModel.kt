package com.openwrt.manager.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openwrt.manager.data.DhcpClientInfo
import com.openwrt.manager.data.ModemStatusInfo
import com.openwrt.manager.data.NetworkInterfaceInfo
import com.openwrt.manager.data.OpenWrtUbusClient
import com.openwrt.manager.data.RouterBoardInfo
import com.openwrt.manager.data.RouterSystemInfo
import com.openwrt.manager.data.WifiConfigInfo
import kotlinx.coroutines.launch

data class MainUiState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val host: String = "192.168.1.1",
    val username: String = "root",
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val boardInfo: RouterBoardInfo = RouterBoardInfo(),
    val systemInfo: RouterSystemInfo = RouterSystemInfo(),
    val interfaces: List<NetworkInterfaceInfo> = emptyList(),
    val clients: List<DhcpClientInfo> = emptyList(),
    val wifiConfigs: List<WifiConfigInfo> = emptyList(),
    val modemStatus: ModemStatusInfo = ModemStatusInfo(),
    val systemLogs: String = ""
)

class MainViewModel : ViewModel() {
    private val client = OpenWrtUbusClient()

    var uiState by mutableStateOf(MainUiState())
        private set

    fun clearMessages() {
        uiState = uiState.copy(errorMessage = null, statusMessage = null)
    }

    fun login(host: String, username: String, password: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, statusMessage = null)
            val result = client.login(host, username, password)
            result.onSuccess {
                uiState = uiState.copy(
                    isLoggedIn = true,
                    isLoading = false,
                    host = host.trim(),
                    username = username.trim()
                )
                refreshAll()
            }.onFailure { err ->
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Gagal terhubung ke OpenWrt"
                )
            }
        }
    }

    fun logout() {
        uiState = MainUiState(host = uiState.host, username = uiState.username)
    }

    fun refreshAll() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            val boardRes = client.getBoardInfo()
            val sysRes = client.getSystemInfo()
            val ifaceRes = client.getInterfaces()
            val clientsRes = client.getDhcpClients()
            val wifiRes = client.getWifiConfigs()

            val firstError = listOf(boardRes, sysRes, ifaceRes, clientsRes, wifiRes)
                .firstOrNull { it.isFailure }
                ?.exceptionOrNull()
                ?.message

            uiState = uiState.copy(
                isLoading = false,
                boardInfo = boardRes.getOrDefault(uiState.boardInfo),
                systemInfo = sysRes.getOrDefault(uiState.systemInfo),
                interfaces = ifaceRes.getOrDefault(uiState.interfaces),
                clients = clientsRes.getOrDefault(uiState.clients),
                wifiConfigs = wifiRes.getOrDefault(uiState.wifiConfigs),
                errorMessage = firstError
            )
        }
    }

    fun updateWifi(sectionName: String, ssid: String, key: String, disabled: Boolean) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, statusMessage = null)
            client.updateWifiConfig(sectionName, ssid, key, disabled)
                .onSuccess {
                    uiState = uiState.copy(
                        isLoading = false,
                        statusMessage = "Pengaturan WiFi disimpan & diterapkan"
                    )
                    refreshAll()
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal menyimpan WiFi"
                    )
                }
        }
    }

    fun rebootRouter() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, statusMessage = null)
            client.rebootRouter()
                .onSuccess {
                    uiState = uiState.copy(
                        isLoading = false,
                        statusMessage = "Perintah reboot dikirim ke router"
                    )
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal reboot router"
                    )
                }
        }
    }

    fun restartService(serviceName: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, statusMessage = null)
            client.restartService(serviceName)
                .onSuccess {
                    uiState = uiState.copy(
                        isLoading = false,
                        statusMessage = "Service $serviceName berhasil di-restart"
                    )
                    refreshAll()
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal restart $serviceName"
                    )
                }
        }
    }

    fun loadLogs() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            client.getSystemLogs()
                .onSuccess { logs ->
                    uiState = uiState.copy(isLoading = false, systemLogs = logs)
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal membaca log"
                    )
                }
        }
    }

    fun loadModemStatus() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            client.getModemStatus()
                .onSuccess { modem ->
                    uiState = uiState.copy(isLoading = false, modemStatus = modem)
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal membaca status modem"
                    )
                }
        }
    }

    fun lockModemBands(bands: List<String>) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, statusMessage = null)
            client.setModemBands(bands)
                .onSuccess {
                    val label = if (bands.isEmpty()) "Auto (Unlock)" else bands.joinToString(", ")
                    uiState = uiState.copy(
                        isLoading = false,
                        statusMessage = "Lock Band diterapkan: $label"
                    )
                    loadModemStatus()
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal mengatur Lock Band"
                    )
                }
        }
    }

    fun lockBts(port: String, earfcn: String, pci: String, unlock: Boolean) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, statusMessage = null)
            val atCmd = if (unlock) {
                "AT+QNWLOCK=\"common/4g\",0"
            } else {
                "AT+QNWLOCK=\"common/4g\",1,$earfcn,$pci"
            }
            client.sendAtCommand(port, atCmd)
                .onSuccess {
                    uiState = uiState.copy(
                        isLoading = false,
                        statusMessage = if (unlock) "Lock BTS dibuka (Auto)" else "Perintah Lock BTS dikirim (EARFCN $earfcn, PCI $pci)"
                    )
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal mengirim perintah Lock BTS"
                    )
                }
        }
    }

    fun releaseRam() {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, statusMessage = null)
            client.releaseRam()
                .onSuccess {
                    uiState = uiState.copy(isLoading = false, statusMessage = "RAM cache berhasil dibersihkan")
                    refreshAll()
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal membersihkan RAM"
                    )
                }
        }
    }

    fun saveNetworkInterface(
        name: String,
        proto: String,
        device: String,
        ipaddr: String,
        netmask: String,
        gateway: String
    ) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null, statusMessage = null)
            client.saveNetworkInterface(name, proto, device, ipaddr, netmask, gateway)
                .onSuccess {
                    uiState = uiState.copy(
                        isLoading = false,
                        statusMessage = "Interface '$name' disimpan & network di-reload"
                    )
                    refreshAll()
                }
                .onFailure { err ->
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Gagal menyimpan interface"
                    )
                }
        }
    }
}
