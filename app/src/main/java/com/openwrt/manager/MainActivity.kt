package com.openwrt.manager

import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.openwrt.manager.ui.screens.LuciWebView
import com.openwrt.manager.ui.theme.OpenWrtManagerTheme
import kotlinx.coroutines.launch

data class ArgonMenuItem(
    val title: String,
    val path: String,
    val icon: ImageVector,
    val section: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenWrtManagerTheme {
                ArgonHybridApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArgonHybridApp() {
    val menuItems = remember {
        listOf(
            ArgonMenuItem("Overview", "/cgi-bin/luci/admin/status/overview", Icons.Default.Dashboard, "STATUS"),
            ArgonMenuItem("Realtime Graphs", "/cgi-bin/luci/admin/status/realtime", Icons.Default.ShowChart, "STATUS"),
            ArgonMenuItem("AndroModem", "/cgi-bin/luci/admin/status/andromodem", Icons.Default.CellTower, "MODEM"),
            ArgonMenuItem("5G Modem", "/cgi-bin/luci/admin/modem/5gmodem", Icons.Default.CellTower, "MODEM"),
            ArgonMenuItem("Interfaces", "/cgi-bin/luci/admin/network/network", Icons.Default.Lan, "NETWORK"),
            ArgonMenuItem("Wireless", "/cgi-bin/luci/admin/network/wireless", Icons.Default.Wifi, "NETWORK"),
            ArgonMenuItem("DHCP & DNS", "/cgi-bin/luci/admin/network/dhcp", Icons.Default.Router, "NETWORK"),
            ArgonMenuItem("Terminal", "/cgi-bin/luci/admin/services/ttyd", Icons.Default.Settings, "SYSTEM"),
            ArgonMenuItem("Release RAM", "/cgi-bin/luci/admin/status/release_ram", Icons.Default.Memory, "SYSTEM"),
            ArgonMenuItem("System", "/cgi-bin/luci/admin/system/system", Icons.Default.Settings, "SYSTEM"),
            ArgonMenuItem("Reboot", "/cgi-bin/luci/admin/system/reboot", Icons.Default.PowerSettingsNew, "SYSTEM")
        )
    }

    var routerHost by remember { mutableStateOf("http://192.168.1.1") }
    var selectedMenu by remember { mutableStateOf(menuItems.first()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var showHostDialog by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    if (showHostDialog) {
        var hostInput by remember { mutableStateOf(routerHost) }
        AlertDialog(
            onDismissRequest = { showHostDialog = false },
            title = { Text("Alamat Router OpenWrt") },
            text = {
                OutlinedTextField(
                    value = hostInput,
                    onValueChange = { hostInput = it },
                    label = { Text("URL / IP (contoh: http://192.168.1.1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = hostInput.trim().removeSuffix("/")
                    routerHost = if (clean.startsWith("http")) clean else "http://$clean"
                    showHostDialog = false
                }) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showHostDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "OpenWrt Argon",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    Text(
                        text = routerHost,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()

                    var lastSection = ""
                    menuItems.forEach { item ->
                        if (item.section != lastSection) {
                            lastSection = item.section
                            Text(
                                text = item.section,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp)
                            )
                        }
                        NavigationDrawerItem(
                            label = { Text(item.title) },
                            selected = selectedMenu.path == item.path,
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            onClick = {
                                selectedMenu = item
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    title = { Text(selectedMenu.title) },
                    actions = {
                        IconButton(onClick = { refreshTrigger++ }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                        }
                        IconButton(onClick = { showHostDialog = true }) {
                            Icon(Icons.Default.Router, contentDescription = "Ganti IP")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                LuciWebView(
                    url = "$routerHost${selectedMenu.path}",
                    refreshTrigger = refreshTrigger,
                    onWebViewCreated = { webViewRef = it }
                )
            }
        }
    }
}
