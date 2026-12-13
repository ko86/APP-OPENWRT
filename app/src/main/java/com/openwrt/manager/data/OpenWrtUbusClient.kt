package com.openwrt.manager.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class OpenWrtUbusClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val rpcId = AtomicInteger(1)

    @Volatile
    private var baseUrl: String = "http://192.168.1.1"

    @Volatile
    private var sessionToken: String = "00000000000000000000000000000000"

    fun configure(host: String) {
        val trimmed = host.trim().removeSuffix("/")
        baseUrl = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    suspend fun login(host: String, username: String, password: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            configure(host)
            sessionToken = "00000000000000000000000000000000"
            val params = JSONObject().apply {
                put("username", username)
                put("password", password)
            }
            val result = callUbus("session", "login", params)
            val token = result.optString("ubus_rpc_session", "")
            if (token.isBlank()) {
                error("Login gagal: token sesi kosong")
            }
            sessionToken = token
            token
        }
    }

    suspend fun getBoardInfo(): Result<RouterBoardInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val res = callUbus("system", "board", JSONObject())
            val release = res.optJSONObject("release")
            RouterBoardInfo(
                hostname = res.optString("hostname", "-"),
                model = res.optString("model", "-"),
                version = release?.optString("description", "-") ?: "-",
                kernel = res.optString("kernel", "-")
            )
        }
    }

    suspend fun getSystemInfo(): Result<RouterSystemInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val res = callUbus("system", "info", JSONObject())
            val mem = res.optJSONObject("memory") ?: JSONObject()
            val load = res.optJSONArray("load") ?: JSONArray()
            RouterSystemInfo(
                uptimeSeconds = res.optLong("uptime", 0L),
                load1 = load.optDouble(0, 0.0) / 65536.0,
                load5 = load.optDouble(1, 0.0) / 65536.0,
                load15 = load.optDouble(2, 0.0) / 65536.0,
                memTotalBytes = mem.optLong("total", 0L),
                memFreeBytes = mem.optLong("free", 0L),
                memBufferedBytes = mem.optLong("buffered", 0L),
                memCachedBytes = mem.optLong("cached", 0L)
            )
        }
    }

    suspend fun getInterfaces(): Result<List<NetworkInterfaceInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val res = callUbus("network.interface", "dump", JSONObject())
            val arr = res.optJSONArray("interface") ?: JSONArray()
            val list = mutableListOf<NetworkInterfaceInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ipv4Arr = obj.optJSONArray("ipv4-address")
                val ip = if (ipv4Arr != null && ipv4Arr.length() > 0) {
                    val ipObj = ipv4Arr.optJSONObject(0)
                    val addr = ipObj?.optString("address", "-") ?: "-"
                    val mask = ipObj?.optInt("mask", -1) ?: -1
                    if (mask > 0) "$addr/$mask" else addr
                } else {
                    "-"
                }
                list.add(
                    NetworkInterfaceInfo(
                        name = obj.optString("interface", "-"),
                        isUp = obj.optBoolean("up", false),
                        proto = obj.optString("proto", "-"),
                        ipAddress = ip,
                        device = obj.optString("l3_device", obj.optString("device", "-"))
                    )
                )
            }
            list
        }
    }

    suspend fun getDhcpClients(): Result<List<DhcpClientInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val res = callUbus("luci-rpc", "getDHCPLeases", JSONObject())
            val leases = res.optJSONArray("dhcp_leases") ?: JSONArray()
            val list = mutableListOf<DhcpClientInfo>()
            for (i in 0 until leases.length()) {
                val item = leases.optJSONObject(i) ?: continue
                val host = item.optString("hostname", "").ifBlank { "(Tanpa Nama)" }
                list.add(
                    DhcpClientInfo(
                        hostname = host,
                        ipAddress = item.optString("ipaddr", "-"),
                        macAddress = item.optString("macaddr", "-"),
                        expiresSeconds = item.optLong("expires", 0L)
                    )
                )
            }
            list
        }
    }

    suspend fun getWifiConfigs(): Result<List<WifiConfigInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val params = JSONObject().apply {
                put("config", "wireless")
                put("type", "wifi-iface")
            }
            val res = callUbus("uci", "get", params)
            val values = res.optJSONObject("values") ?: JSONObject()
            val list = mutableListOf<WifiConfigInfo>()
            val keys = values.keys()
            while (keys.hasNext()) {
                val secName = keys.next()
                val sec = values.optJSONObject(secName) ?: continue
                list.add(
                    WifiConfigInfo(
                        sectionName = secName,
                        ssid = sec.optString("ssid", "OpenWrt"),
                        key = sec.optString("key", ""),
                        encryption = sec.optString("encryption", "none"),
                        disabled = sec.optString("disabled", "0") == "1",
                        device = sec.optString("device", "radio0")
                    )
                )
            }
            list
        }
    }

    suspend fun updateWifiConfig(
        sectionName: String,
        ssid: String,
        key: String,
        disabled: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val values = JSONObject().apply {
                put("ssid", ssid)
                if (key.isNotBlank()) {
                    put("key", key)
                }
                put("disabled", if (disabled) "1" else "0")
            }
            val setParams = JSONObject().apply {
                put("config", "wireless")
                put("section", sectionName)
                put("values", values)
            }
            callUbus("uci", "set", setParams)

            val commitParams = JSONObject().apply {
                put("config", "wireless")
            }
            callUbus("uci", "commit", commitParams)

            execCommand("/sbin/wifi", listOf("reload"))
            Unit
        }
    }

    suspend fun rebootRouter(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            callUbus("system", "reboot", JSONObject())
            Unit
        }
    }

    suspend fun restartService(serviceName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            execCommand("/etc/init.d/$serviceName", listOf("restart"))
        }
    }

    suspend fun getSystemLogs(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            execCommand("/sbin/logread", listOf("-l", "50"))
        }
    }

    suspend fun getModemStatus(): Result<ModemStatusInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val mmList = runCatching { execCommand("/usr/bin/mmcli", listOf("-L")) }.getOrDefault("")
            val firstModemIndex = Regex("/Modem/(\\d+)").find(mmList)?.groupValues?.getOrNull(1)
            val mmDetail = if (firstModemIndex != null) {
                runCatching { execCommand("/usr/bin/mmcli", listOf("-m", firstModemIndex)) }.getOrDefault("")
            } else {
                ""
            }
            val adbOut = runCatching { execCommand("/usr/bin/adb", listOf("devices")) }.getOrDefault("")
            val smsList = if (firstModemIndex != null) {
                fetchModemSmsList(firstModemIndex)
            } else {
                emptyList()
            }
            ModemStatusInfo(
                mmcliList = mmList.trim(),
                mmcliDetail = mmDetail.trim(),
                adbDevices = adbOut.trim(),
                smsList = smsList
            )
        }
    }

    private fun fetchModemSmsList(modemIdx: String): List<ModemSmsInfo> {
        val listOut = runCatching {
            execCommand("/usr/bin/mmcli", listOf("-m", modemIdx, "--messaging-list-sms"))
        }.getOrDefault("")
        val smsIds = Regex("/SMS/(\\d+)").findAll(listOut).map { it.groupValues[1] }.toList()
        return smsIds.take(20).mapNotNull { smsId ->
            val detail = runCatching {
                execCommand("/usr/bin/mmcli", listOf("-s", smsId))
            }.getOrNull() ?: return@mapNotNull null
            val sender = Regex("number:\\s*(.+)").find(detail)?.groupValues?.getOrNull(1)?.trim() ?: "-"
            val text = Regex("text:\\s*(.+)").find(detail)?.groupValues?.getOrNull(1)?.trim() ?: ""
            val timestamp = Regex("timestamp:\\s*(.+)").find(detail)?.groupValues?.getOrNull(1)?.trim() ?: ""
            ModemSmsInfo(id = smsId, sender = sender, text = text, timestamp = timestamp)
        }
    }

    suspend fun releaseRam(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            execCommand("/bin/sh", listOf("-c", "sync && echo 3 > /proc/sys/vm/drop_caches"))
        }
    }

    suspend fun saveNetworkInterface(
        name: String,
        proto: String,
        device: String,
        ipaddr: String,
        netmask: String,
        gateway: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = name.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
            require(cleanName.isNotBlank()) { "Nama interface tidak valid" }

            val values = JSONObject().apply {
                put("proto", proto)
                if (device.isNotBlank()) put("device", device.trim())
                if (proto == "static") {
                    if (ipaddr.isNotBlank()) put("ipaddr", ipaddr.trim())
                    if (netmask.isNotBlank()) put("netmask", netmask.trim())
                    if (gateway.isNotBlank()) put("gateway", gateway.trim())
                }
            }

            // Ensure section exists via uci add/set
            val addCmd = "uci set network.$cleanName=interface"
            execCommand("/bin/sh", listOf("-c", addCmd))

            val setParams = JSONObject().apply {
                put("config", "network")
                put("section", cleanName)
                put("values", values)
            }
            callUbus("uci", "set", setParams)
            callUbus("uci", "commit", JSONObject().apply { put("config", "network") })
            execCommand("/etc/init.d/network", listOf("reload"))
            Unit
        }
    }

    suspend fun setModemBands(bands: List<String>): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val mmList = execCommand("/usr/bin/mmcli", listOf("-L"))
            val idx = Regex("/Modem/(\\d+)").find(mmList)?.groupValues?.getOrNull(1)
                ?: error("Modem DW5821e tidak ditemukan di mmcli")
            val bandArg = if (bands.isEmpty()) "any" else bands.joinToString("|")
            execCommand("/usr/bin/mmcli", listOf("-m", idx, "--set-current-bands=$bandArg"))
        }
    }

    suspend fun sendAtCommand(port: String, command: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safePort = port.trim().ifBlank { "/dev/ttyUSB2" }
            val cmd = "printf '%s\\r\\n' '${command.replace("'", "")}' > $safePort"
            execCommand("/bin/sh", listOf("-c", cmd))
        }
    }

    private fun execCommand(command: String, params: List<String>): String {
        val rpcParams = JSONObject().apply {
            put("command", command)
            put("params", JSONArray(params))
        }
        val res = callUbus("file", "exec", rpcParams)
        val stdout = res.optString("stdout", "")
        val stderr = res.optString("stderr", "")
        return if (stdout.isNotBlank()) stdout else stderr
    }

    private fun callUbus(namespace: String, method: String, params: JSONObject): JSONObject {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", rpcId.getAndIncrement())
            put("method", "call")
            put(
                "params",
                JSONArray().apply {
                    put(sessionToken)
                    put(namespace)
                    put(method)
                    put(params)
                }
            )
        }

        val request = Request.Builder()
            .url("$baseUrl/ubus")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}: ${response.message}")
            }
            val body = response.body?.string().orEmpty()
            val json = JSONObject(body)
            if (json.has("error")) {
                val err = json.optJSONObject("error")
                val msg = err?.optString("message", "Unknown uBus error") ?: "Unknown uBus error"
                error(msg)
            }
            val resultArr = json.optJSONArray("result")
                ?: error("Respons uBus tidak valid")
            val statusCode = resultArr.optInt(0, -1)
            if (statusCode != 0) {
                error("uBus error code $statusCode pada $namespace.$method")
            }
            return resultArr.optJSONObject(1) ?: JSONObject()
        }
    }
}
