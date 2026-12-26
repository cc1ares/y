package com.netcombo.auth

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var monitor: NetworkComboMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        monitor = NetworkComboMonitor(this)
        monitor.start()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color(0xFF070B14))) {
                VoucherPortalApp(monitor = monitor)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        monitor.stop()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherPortalApp(monitor: NetworkComboMonitor) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val portalState by monitor.portalState.collectAsState()
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var filterMode by remember { mutableStateOf("SEMUA") }
    var showAddDialog by remember { mutableStateOf(false) }

    var vouchers by remember {
        mutableStateOf(
            listOf(
                VoucherItem(1L, "VCH-2026-001", "Paket Harian 1", VoucherStatus.BELUM_AKTIF, timeFormat.format(Date())),
                VoucherItem(2L, "VCH-2026-002", "Paket Harian 2", VoucherStatus.AKTIF, timeFormat.format(Date()))
            )
        )
    }

    val activeCount = vouchers.count { it.status == VoucherStatus.AKTIF }
    val unusedCount = vouchers.count { it.status == VoucherStatus.BELUM_AKTIF }

    val filteredVouchers = remember(vouchers, filterMode) {
        when (filterMode) {
            "AKTIF" -> vouchers.filter { it.status == VoucherStatus.AKTIF }
            "BELUM" -> vouchers.filter { it.status == VoucherStatus.BELUM_AKTIF }
            "HABIS" -> vouchers.filter { it.status == VoucherStatus.KEDALUWARSA }
            else -> vouchers
        }
    }

    Scaffold(
        containerColor = Color(0xFF070B14),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Wi-Fi Voucher Monitor", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(portalState.statusText, fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                },
                actions = {
                    IconButton(onClick = { monitor.refreshNetworkState() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Cek Ulang Wi-Fi")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B1120),
                    titleContentColor = Color.White,
                    actionIconContentColor = Color(0xFF38BDF8)
                )
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = Color(0xFF06B6D4),
                    contentColor = Color(0xFF042F2E)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Voucher")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF0B1120),
                contentColor = Color(0xFF38BDF8)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Daftar Kode") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Halaman Login") }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 14.dp, bottom = 84.dp)
                ) {
                    item {
                        PortalStatusBanner(
                            portalState = portalState,
                            onOpenPortal = { selectedTab = 1 }
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryBox("Aktif", activeCount.toString(), Color(0xFF34D399), Modifier.weight(1f))
                            SummaryBox("Belum Aktif", unusedCount.toString(), Color(0xFF38BDF8), Modifier.weight(1f))
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val chips = listOf(
                                "SEMUA" to "Semua",
                                "BELUM" to "Belum Aktif",
                                "AKTIF" to "Aktif",
                                "HABIS" to "Kedaluwarsa"
                            )
                            items(chips) { (key, label) ->
                                FilterChip(
                                    selected = filterMode == key,
                                    onClick = { filterMode = key },
                                    label = { Text(label, fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    items(filteredVouchers, key = { it.id }) { item ->
                        VoucherCard(
                            item = item,
                            onCopy = {
                                clipboard.setText(AnnotatedString(item.code))
                                Toast.makeText(context, "Disalin: ${item.code}", Toast.LENGTH_SHORT).show()
                            },
                            onToggleStatus = {
                                val next = when (item.status) {
                                    VoucherStatus.BELUM_AKTIF -> VoucherStatus.AKTIF
                                    VoucherStatus.AKTIF -> VoucherStatus.KEDALUWARSA
                                    VoucherStatus.KEDALUWARSA -> VoucherStatus.BELUM_AKTIF
                                }
                                val now = timeFormat.format(Date())
                                vouchers = vouchers.map {
                                    if (it.id == item.id) it.copy(status = next, updatedAt = now) else it
                                }
                            },
                            onDelete = {
                                vouchers = vouchers.filterNot { it.id == item.id }
                            }
                        )
                    }
                }
            } else {
                PortalWebViewSection(initialUrl = portalState.portalUrl)
            }
        }
    }

    if (showAddDialog) {
        AddVoucherDialog(
            onDismiss = { showAddDialog = false },
            onSave = { code, note ->
                val cleanCode = code.trim()
                if (cleanCode.isNotEmpty()) {
                    val newItem = VoucherItem(
                        id = System.currentTimeMillis(),
                        code = cleanCode,
                        note = note.trim().ifEmpty { "Kode voucher Wi-Fi" },
                        status = VoucherStatus.BELUM_AKTIF,
                        updatedAt = timeFormat.format(Date())
                    )
                    vouchers = listOf(newItem) + vouchers
                }
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun PortalStatusBanner(portalState: WifiPortalState, onOpenPortal: () -> Unit) {
    val accent = when {
        !portalState.isWifiConnected -> Color(0xFFFB7185)
        portalState.hasCaptivePortal -> Color(0xFFFBBF24)
        else -> Color(0xFF34D399)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF131C2E), RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (portalState.isWifiConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                contentDescription = null,
                tint = accent
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (portalState.hasCaptivePortal) "Halaman Login Terdeteksi" else "Status Portal Wi-Fi",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White
                )
                Text(portalState.portalUrl, fontSize = 11.sp, color = Color(0xFF94A3B8), maxLines = 1)
            }
        }
        Button(
            onClick = onOpenPortal,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF070B14)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Buka Halaman Login Wi-Fi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SummaryBox(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color(0xFF131C2E), RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(title, fontSize = 12.sp, color = Color(0xFF94A3B8))
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = accent)
    }
}

@Composable
private fun VoucherCard(
    item: VoucherItem,
    onCopy: () -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = when (item.status) {
        VoucherStatus.AKTIF -> Color(0xFF34D399)
        VoucherStatus.BELUM_AKTIF -> Color(0xFF38BDF8)
        VoucherStatus.KEDALUWARSA -> Color(0xFF94A3B8)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF131C2E), RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (item.status == VoucherStatus.AKTIF) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(item.code, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
            }
            Text(item.status.label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
        }

        Text("${item.note} • ${item.updatedAt}", fontSize = 11.sp, color = Color(0xFF94A3B8))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Salin", fontSize = 11.sp)
            }
            Button(
                onClick = onToggleStatus,
                colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.2f), contentColor = accent),
                modifier = Modifier.weight(1.3f)
            ) {
                Text("Ubah Status", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color(0xFFFB7185))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PortalWebViewSection(initialUrl: String) {
    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B1120))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = currentUrl,
                onValueChange = { currentUrl = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = Color.White),
                placeholder = { Text("http://...", fontSize = 12.sp) }
            )
            Button(onClick = { webViewRef?.loadUrl(currentUrl) }) {
                Text("Buka", fontSize = 12.sp)
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    loadUrl(currentUrl)
                    webViewRef = this
                }
            }
        )
    }
}

@Composable
private fun AddVoucherDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var code by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kode Voucher") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Kode Kombinasi / Voucher") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(code, note) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
