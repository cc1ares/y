package com.netcombo.auth

import android.os.Bundle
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private lateinit var monitor: NetworkComboMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        monitor = NetworkComboMonitor(this)
        monitor.start()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color(0xFF070B14))) {
                AuthMonitorScreen(monitor = monitor)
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
fun AuthMonitorScreen(monitor: NetworkComboMonitor) {
    val activeConnectors by monitor.activeConnectors.collectAsState()
    val ruleStatuses by monitor.ruleStatuses.collectAsState()
    val eventLogs by monitor.eventLogs.collectAsState()
    var filterMode by remember { mutableStateOf("SEMUA") }

    val activeCount = ruleStatuses.count { it.isActive }
    val inactiveCount = ruleStatuses.count { !it.isActive }

    val filteredRules = remember(ruleStatuses, filterMode) {
        when (filterMode) {
            "AKTIF" -> ruleStatuses.filter { it.isActive }
            "TIDAK AKTIF" -> ruleStatuses.filter { !it.isActive }
            else -> ruleStatuses
        }
    }

    Scaffold(
        containerColor = Color(0xFF070B14),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("NetCombo Auth Monitor", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${activeConnectors.size} penghubung jaringan aktif",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { monitor.refreshNetworkState() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B1120),
                    titleContentColor = Color.White,
                    actionIconContentColor = Color(0xFF38BDF8)
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        title = "Kode Aktif",
                        value = activeCount.toString(),
                        accent = Color(0xFF34D399),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Tidak Aktif",
                        value = inactiveCount.toString(),
                        accent = Color(0xFFFB7185),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("SEMUA", "AKTIF", "TIDAK AKTIF")) { label ->
                        FilterChip(
                            selected = filterMode == label,
                            onClick = { filterMode = label },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
            }

            items(filteredRules, key = { it.rule.code }) { status ->
                AuthRuleCard(status)
            }

            if (eventLogs.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Riwayat Perubahan Status",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFE2E8F0)
                    )
                }
                items(eventLogs.take(15)) { log ->
                    LogItemRow(log)
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color(0xFF131C2E), RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(title, fontSize = 12.sp, color = Color(0xFF94A3B8))
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = accent)
    }
}

@Composable
private fun AuthRuleCard(status: AuthRuleStatus) {
    val accent = if (status.isActive) Color(0xFF34D399) else Color(0xFF64748B)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF131C2E), RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (status.isActive) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    status.rule.code,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
            Text(
                if (status.isActive) "AKTIF" else "TIDAK AKTIF",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (status.isActive) Color(0xFF6EE7B7) else Color(0xFF94A3B8)
            )
        }
        Text(status.rule.title, fontSize = 13.sp, color = Color(0xFFE2E8F0), fontWeight = FontWeight.Medium)
        Text(status.rule.description, fontSize = 12.sp, color = Color(0xFF94A3B8))
        Text(
            "Syarat: ${status.rule.requiredConnectors.joinToString(" + ") { it.label }}",
            fontSize = 11.sp,
            color = Color(0xFF38BDF8)
        )
    }
}

@Composable
private fun LogItemRow(log: AuthEventLog) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B1120), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("${log.code} • ${log.status}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(log.message, fontSize = 11.sp, color = Color(0xFF94A3B8))
        }
        Text(log.timestamp, fontSize = 11.sp, color = Color(0xFF64748B), fontFamily = FontFamily.Monospace)
    }
}
