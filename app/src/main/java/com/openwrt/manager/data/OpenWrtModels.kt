package com.openwrt.manager.data

data class RouterBoardInfo(
    val hostname: String = "-",
    val model: String = "-",
    val version: String = "-",
    val kernel: String = "-"
)

data class RouterSystemInfo(
    val uptimeSeconds: Long = 0,
    val load1: Double = 0.0,
    val load5: Double = 0.0,
    val load15: Double = 0.0,
    val memTotalBytes: Long = 0,
    val memFreeBytes: Long = 0,
    val memBufferedBytes: Long = 0,
    val memCachedBytes: Long = 0
) {
    val memUsedBytes: Long
        get() = (memTotalBytes - memFreeBytes - memBufferedBytes - memCachedBytes).coerceAtLeast(0L)

    val memUsagePercent: Float
        get() = if (memTotalBytes > 0) (memUsedBytes.toFloat() / memTotalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class NetworkInterfaceInfo(
    val name: String,
    val isUp: Boolean,
    val proto: String,
    val ipAddress: String,
    val device: String,
    val rxBytes: Long = 0,
    val txBytes: Long = 0
)

data class DhcpClientInfo(
    val hostname: String,
    val ipAddress: String,
    val macAddress: String,
    val expiresSeconds: Long
)

data class WifiConfigInfo(
    val sectionName: String,
    val ssid: String,
    val key: String,
    val encryption: String,
    val disabled: Boolean,
    val device: String
)

data class ModemStatusInfo(
    val mmcliList: String = "",
    val mmcliDetail: String = "",
    val adbDevices: String = "",
    val smsList: List<ModemSmsInfo> = emptyList()
)

data class ModemSmsInfo(
    val id: String,
    val sender: String,
    val text: String,
    val timestamp: String
)


