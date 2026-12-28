package com.studentlab.wifisecurity

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NetworkWifi
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF080B12)
private val Panel = Color(0xFF121A28)
private val Cyan = Color(0xFF36D9F5)
private val Gold = Color(0xFFFFC857)

data class NetworkInfo(val name: String, val security: String, val signal: Int)
data class DemoResult(val attempts: Int, val elapsedMs: Long, val sample: String?)

class MainActivity : ComponentActivity() {
    private lateinit var wifi: WifiManager
    private var networks by mutableStateOf<List<NetworkInfo>>(emptyList())
    private var scanMessage by mutableStateOf("Grant permission, then scan for nearby networks.")
    private var scanBusy by mutableStateOf(false)

    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if (it.values.all { granted -> granted }) startWifiScan()
            else scanMessage = "Permission denied. Allow Nearby Wi-Fi / Location permission to scan."
        }

    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            scanBusy = false
            val updated = intent?.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false) ?: false
            networks = readNetworks()
            scanMessage = if (updated) "Scan updated. Select a network to inspect its advertised security."
                else "Android returned cached results or limited scanning. Showing available results."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(scanReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else {
            @Suppress("DEPRECATION")
            registerReceiver(scanReceiver, filter)
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, secondary = Gold, background = Ink, surface = Panel)) {
                Dashboard(networks, scanMessage, { wifi.isWifiEnabled }, scanBusy, ::requestScanPermissions, ::shareReport)
            }
        }
    }

    private fun shareReport(report: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "WiFi Lab Educational Security Report")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        startActivity(Intent.createChooser(send, "Share educational report"))
    }

    private fun requestScanPermissions() {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED)
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (needed.isEmpty()) startWifiScan() else permissionRequest.launch(needed.toTypedArray())
    }

    private fun startWifiScan() {
        if (!wifi.isWifiEnabled) { scanMessage = "Turn on Wi-Fi, then scan again."; return }
        val locationEnabled = if (Build.VERSION.SDK_INT >= 28) getSystemService(LocationManager::class.java).isLocationEnabled
            else {
                @Suppress("DEPRECATION")
                Settings.Secure.getInt(contentResolver, Settings.Secure.LOCATION_MODE, 0) != 0
            }
        if (!locationEnabled) { scanMessage = "Enable Android Location services; scan results may otherwise be hidden."; return }
        scanBusy = true
        scanMessage = "Requesting scan… Android controls scan frequency."
        try {
            if (!wifi.startScan()) {
                scanBusy = false
                networks = readNetworks()
                scanMessage = "Scan was throttled or unavailable. Showing cached results if present."
            }
        } catch (_: SecurityException) {
            scanBusy = false
            scanMessage = "Permission is missing. Check app permissions in Android Settings."
        } catch (_: RuntimeException) {
            scanBusy = false
            scanMessage = "Wi-Fi scan is unavailable on this device right now."
        }
    }

    @Suppress("DEPRECATION")
    private fun readNetworks(): List<NetworkInfo> = try {
        wifi.scanResults.orEmpty().map { r ->
            val c = r.capabilities.orEmpty()
            val security = when {
                c.contains("WPA3") -> "WPA3"
                c.contains("WPA2") -> "WPA2"
                c.contains("WPA") -> "WPA"
                c.contains("WEP") -> "WEP (outdated)"
                else -> "Open / unknown"
            }
            NetworkInfo(r.SSID.ifBlank { "Hidden network" }, security, r.level)
        }.distinctBy { it.name }.sortedByDescending { it.signal }
    } catch (_: SecurityException) { emptyList() }

    override fun onDestroy() {
        try { unregisterReceiver(scanReceiver) } catch (_: IllegalArgumentException) { }
        super.onDestroy()
    }
}

@Composable
private fun Dashboard(
    networks: List<NetworkInfo>,
    scanMessage: String,
    wifiOn: () -> Boolean,
    scanBusy: Boolean,
    onScan: () -> Unit
) {
    var selected by remember { mutableStateOf<NetworkInfo?>(null) }
    var running by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var attempts by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<DemoResult?>(null) }
    var demoMessage by remember { mutableStateOf("Select a nearby network, then run the local demo.") }
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Text("STUDENT LAB", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        Spacer(Modifier.height(5.dp))
        Text("WiFi Security Tester", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("Learn • Inspect • Secure", color = Color.LightGray, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("LAB MODE", "Safe simulation", Icons.Default.Security, Modifier.weight(1f))
            Tile("WI-FI", if (wifiOn()) "Enabled" else "Disabled", Icons.Default.NetworkWifi, Modifier.weight(1f))
        }
        Spacer(Modifier.height(13.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(15.dp)) {
                Text("Nearby Wi-Fi scanner", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Reads network name, signal and advertised security only.", color = Color.LightGray, fontSize = 12.sp)
                Spacer(Modifier.height(9.dp))
                Button(onClick = onScan, enabled = !scanBusy, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.NetworkWifi, contentDescription = null); Spacer(Modifier.width(7.dp))
                    Text(if (scanBusy) "Scanning…" else "Scan nearby Wi-Fi")
                }
                Text(scanMessage, color = Gold, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("NETWORKS (${networks.size})", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
        if (networks.isEmpty()) Text("No results yet. Enable Wi-Fi and Location, grant permission, and scan.", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        else LazyColumn(Modifier.heightIn(max = 185.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(networks) { n ->
                val active = selected?.name == n.name
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selected = n; result = null; demoMessage = "Selected for educational inspection only." },
                    colors = CardDefaults.cardColors(containerColor = if (active) Color(0xFF203348) else Panel),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(n.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(n.security, color = if (n.security.startsWith("WEP") || n.security.startsWith("Open")) Gold else Cyan, fontSize = 11.sp)
                        }
                        Text("${n.signal} dBm", color = Color.LightGray, fontSize = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(15.dp)) {
                Text("Local password-lab simulation", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Selected: ${selected?.name ?: "No network selected"}", color = Color.LightGray, fontSize = 11.sp)
                Spacer(Modifier.height(5.dp))
                Text("Checks 23,333 generated DEMO samples against a toy verifier on this phone only. No password attempts are sent to a router; no Wi-Fi connection is made.", color = Color.LightGray, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = { progress / 23333f }, modifier = Modifier.fillMaxWidth())
                Text("$attempts / 23,333 demo samples", color = Cyan, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = {
                        if (selected == null || running) return@Button
                        job?.cancel(); running = true; progress = 0; attempts = 0; result = null
                        demoMessage = "Running local-only sample test…"
                        job = scope.launch {
                            val demo = withContext(Dispatchers.Default) {
                                val started = SystemClock.elapsedRealtime()
                                var checked = 0
                                var match: String? = null
                                val syntheticTarget = "DEMO-17249"
                                for (i in 0 until 23333) {
                                    val candidate = "DEMO-" + i.toString().padStart(5, '0')
                                    checked++
                                    if (candidate == syntheticTarget) { match = candidate; break }
                                    if (checked % 128 == 0) {
                                        withContext(Dispatchers.Main) { progress = checked; attempts = checked }
                                        delay(1)
                                    }
                                }
                                DemoResult(checked, SystemClock.elapsedRealtime() - started, match)
                            }
                            progress = demo.attempts; attempts = demo.attempts; result = demo
                            running = false
                            demoMessage = "SIMULATED RESULT ONLY — not a Wi-Fi password."
                        }
                    }, enabled = selected != null && !running, modifier = Modifier.weight(1f)) { Text("Run demo") }
                    OutlinedButton(onClick = { job?.cancel(); running = false; demoMessage = "Demo cancelled." }, enabled = running) { Text("Stop") }
                }
                Text(demoMessage, color = Gold, fontSize = 11.sp, modifier = Modifier.padding(top = 7.dp))
                result?.let { r ->
                    Text("SIMULATED MATCH: ${r.sample ?: "No match"}", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Samples: ${r.attempts} • Time: ${r.elapsedMs} ms", color = Color.LightGray, fontSize = 11.sp)
                    Text("This generated demo token cannot unlock or join any real network.", color = Color.LightGray, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val report = buildString {
                    appendLine("WIFI LAB SECURITY TESTER — EDUCATIONAL REPORT")
                    appendLine("Generated: " + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date()))
                    appendLine("Nearby networks observed: ${networks.size}")
                    appendLine()
                    networks.forEachIndexed { index, n ->
                        appendLine("${index + 1}. ${n.name}")
                        appendLine("   Advertised security: ${n.security}")
                        appendLine("   Signal: ${n.signal} dBm")
                        appendLine("   Note: broadcast information only; password not known or tested.")
                    }
                    appendLine()
                    appendLine("Selected network: ${selected?.name ?: "None"}")
                    appendLine("Simulation: local synthetic demo only; no real access point authentication or connection.")
                    appendLine("Recommendations: use WPA2-AES or WPA3, a long unique passphrase, updated router firmware, and disable WPS if not needed.")
                    appendLine("This report does not contain Wi-Fi passwords.")
                }
                onExport(report)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export educational report") }
        Text("Security note: WPA2/WPA3 are modern protections. Avoid obsolete WEP and open networks for sensitive activity.", color = Color.LightGray, fontSize = 10.sp)
    }
}

@Composable
private fun Tile(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = Cyan)
            Spacer(Modifier.height(6.dp))
            Text(title, color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
