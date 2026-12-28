package com.studentlab.wifisecurity

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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

private val Ink=Color(0xFF080B12)
private val Panel=Color(0xFF121A28)
private val Cyan=Color(0xFF36D9F5)
private val Gold=Color(0xFFFFC857)
data class NetworkInfo(val name:String,val security:String,val signal:Int)

class MainActivity:ComponentActivity(){
 private lateinit var wifi:WifiManager
 private val permissions=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){ startScan() }
 private val receiver=object:BroadcastReceiver(){ override fun onReceive(c:Context?,i:Intent?){ } }
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  wifi=applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
  registerReceiver(receiver,IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION))
  setContent { MaterialTheme(colorScheme=darkColorScheme(primary=Cyan,secondary=Gold,background=Ink,surface=Panel)){
   Dashboard(onScan={requestScanPermissions()},read={readNetworks()},wifiOn={wifi.isWifiEnabled})
  } }
 }
 private fun requestScanPermissions(){
  val needed=buildList {
   if(ContextCompat.checkSelfPermission(this@MainActivity,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) add(Manifest.permission.ACCESS_FINE_LOCATION)
   if(Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(this@MainActivity,Manifest.permission.NEARBY_WIFI_DEVICES)!=PackageManager.PERMISSION_GRANTED) add(Manifest.permission.NEARBY_WIFI_DEVICES)
  }
  if(needed.isEmpty()) startScan() else permissions.launch(needed.toTypedArray())
 }
 private fun startScan(){ try{wifi.startScan()}catch(_:SecurityException){} }
 private fun readNetworks():List<NetworkInfo> = try{
  wifi.scanResults.orEmpty().map { r ->
   val c=r.capabilities.orEmpty()
   val s=when { c.contains("WPA3")->"WPA3"; c.contains("WPA2")->"WPA2"; c.contains("WPA")->"WPA"; c.contains("WEP")->"WEP (outdated)"; else->"Open network" }
   NetworkInfo(r.SSID.ifBlank{"Hidden network"},s,r.level)
  }.distinctBy{it.name}.sortedByDescending{it.signal}
 }catch(_:SecurityException){emptyList()}
 override fun onDestroy(){try{unregisterReceiver(receiver)}catch(_:Exception){};super.onDestroy()}
}

@Composable private fun Dashboard(onScan:()->Unit,read:()->List<NetworkInfo>,wifiOn:()->Boolean){
 var networks by remember{mutableStateOf(emptyList<NetworkInfo>())}
 var status by remember{mutableStateOf("Scan to view nearby networks' broadcast security details.")}
 Column(Modifier.fillMaxSize().background(Ink).padding(20.dp)){
  Text("STUDENT LAB",color=Cyan,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp)
  Spacer(Modifier.height(8.dp))
  Text("WiFi Security\nTester",color=Color.White,fontSize=30.sp,fontWeight=FontWeight.ExtraBold,lineHeight=34.sp)
  Text("Learn. Inspect. Secure.",color=Color.LightGray,fontSize=14.sp)
  Spacer(Modifier.height(20.dp))
  Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
   Tile("LAB MODE","Learning",Icons.Default.Security,Modifier.weight(1f))
   Tile("WI-FI",if(wifiOn())"Enabled" else "Disabled",Icons.Default.NetworkWifi,Modifier.weight(1f))
  }
  Spacer(Modifier.height(16.dp))
  Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(22.dp)){
   Column(Modifier.padding(18.dp)){
    Text("Nearby network scanner",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text("Shows network name, signal and advertised security type only. No connection or password testing.",color=Color.LightGray,fontSize=13.sp)
    Spacer(Modifier.height(12.dp))
    Button(onClick={onScan();networks=read();status="Scan requested. Android may limit scan frequency."},modifier=Modifier.fillMaxWidth()){
     Icon(Icons.Default.NetworkWifi,contentDescription=null);Spacer(Modifier.width(8.dp));Text("Scan nearby Wi-Fi")
    }
    Text(status,color=Gold,fontSize=12.sp,modifier=Modifier.padding(top=8.dp))
   }
  }
  Spacer(Modifier.height(16.dp))
  Text("DISCOVERED NETWORKS (${networks.size})",color=Cyan,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
  Spacer(Modifier.height(8.dp))
  if(networks.isEmpty()) Text("No results yet. Grant permission and scan again.",color=Color.LightGray,fontSize=13.sp)
  else LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){
   items(networks){n->Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(15.dp)){
    Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f)){Text(n.name,color=Color.White,fontWeight=FontWeight.SemiBold);Text(n.security,color=if(n.security=="Open network"||n.security.startsWith("WEP"))Gold else Cyan,fontSize=12.sp)}
     Text("${n.signal} dBm",color=Color.LightGray,fontSize=12.sp)
    }
   }}
  }
  Spacer(Modifier.height(8.dp))
  Text("Educational use only • No password attacks • No unauthorized access",color=Color.Gray,fontSize=10.sp)
 }
}
@Composable private fun Tile(title:String,value:String,icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier=Modifier){
 Card(modifier=modifier,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp)){
  Column(Modifier.padding(14.dp)){Icon(icon,contentDescription=null,tint=Cyan);Spacer(Modifier.height(8.dp));Text(title,color=Color.Gray,fontSize=10.sp,fontWeight=FontWeight.Bold);Text(value,color=Color.White,fontWeight=FontWeight.Bold,fontSize=14.sp)}
 }
}