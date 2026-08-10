package com.example

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AutoTraderTabContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val db = MyApplication.database
    val scope = rememberCoroutineScope()
    val tradesFlow = remember { db.virtualTradeDao().getAllTradesFlow() }
    val logsFlow = remember { db.profitLogDao().getAllLogsFlow() }

    val virtualTrades by tradesFlow.collectAsState(initial = emptyList())
    val profitLogs by logsFlow.collectAsState(initial = emptyList())
    val liveEngineLogs by MarketEngine.engineLogs.collectAsState()
    val isPaused by MarketEngine.isPausedForUserConfirmation.collectAsState()
    val promptMessage by MarketEngine.confirmationPromptMessage.collectAsState()

    var marketTimeText by remember { mutableStateOf(getMarketCloseCountdownText()) }

    LaunchedEffect(Unit) {
        var cycleCounter = 0
        while (isActive) {
            marketTimeText = getMarketCloseCountdownText()
            if (cycleCounter % 15 == 0) { // Execute engine cycle every 15 seconds instead of every 1 second
                try {
                    withContext(Dispatchers.IO) {
                        MarketEngine.runEngineCycle(context)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            cycleCounter++
            delay(1000) // Update countdown timer every second
        }
    }

    val activeTrades = virtualTrades.filter { it.status == "ACTIVE" }
    val closedTrades = virtualTrades.filter { it.status != "ACTIVE" }

    // Metrics calculations
    val totalClosed = closedTrades
    val profitBookedCount = totalClosed.count { it.status == "PROFIT_BOOKED" || it.profitAmount > 0 }
    val winRate = if (totalClosed.isNotEmpty()) (profitBookedCount.toDouble() / totalClosed.size * 100).toInt() else 0
    val netProfit = totalClosed.sumOf { it.profitAmount }
    
    val netInvested = activeTrades.sumOf { it.allocatedAmount }
    val totalInvestedClosed = totalClosed.sumOf { it.allocatedAmount }
    val netProfitPercent = if (totalInvestedClosed > 0) (netProfit / totalInvestedClosed) * 100.0 else 0.0

    var subTab by remember { mutableStateOf("ACTIVE") } // "ACTIVE", "CLOSED", "PERFORMANCE"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Subtabs Selector & Reset Trades action
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Active Tab
                    val isActiveSel = subTab == "ACTIVE"
                    Surface(
                        onClick = { subTab = "ACTIVE" },
                        modifier = Modifier.weight(1.05f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActiveSel) Color(0xFFEDE9FE) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (isActiveSel) Color(0xFFC084FC) else Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                modifier = Modifier.size(10.5.dp),
                                tint = if (isActiveSel) Color(0xFF7C3AED) else Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Active (${activeTrades.size})",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isActiveSel) Color(0xFF7C3AED) else Color(0xFF64748B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Closed Tab - Increased weight to 1.35f to comfortably display "Closed (XX)" without truncation
                    val isClosedSel = subTab == "CLOSED"
                    Surface(
                        onClick = { subTab = "CLOSED" },
                        modifier = Modifier.weight(1.35f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isClosedSel) Color(0xFFEDE9FE) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (isClosedSel) Color(0xFFC084FC) else Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.size(10.5.dp),
                                tint = if (isClosedSel) Color(0xFF7C3AED) else Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Closed (${closedTrades.size})",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isClosedSel) Color(0xFF7C3AED) else Color(0xFF64748B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Logs Tab
                    val isPerfSel = subTab == "PERFORMANCE"
                    Surface(
                        onClick = { subTab = "PERFORMANCE" },
                        modifier = Modifier.weight(0.80f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPerfSel) Color(0xFFEDE9FE) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (isPerfSel) Color(0xFFC084FC) else Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                modifier = Modifier.size(10.5.dp),
                                tint = if (isPerfSel) Color(0xFF7C3AED) else Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Logs",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPerfSel) Color(0xFF7C3AED) else Color(0xFF64748B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Market Time Left Badge - Reduced weight to 0.90f
                    Surface(
                        modifier = Modifier.weight(0.90f),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(10.5.dp),
                                tint = Color(0xFF2563EB)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = marketTimeText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Tab Specific Contents
        if (subTab == "ACTIVE") {
            if (activeTrades.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.AutoGraph, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Active Trades Right Now", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("The automated system scans for breakouts and initiates virtual trades automatically during market hours starting at 9:30 AM.", fontSize = 11.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                item {
                    val investedAmount = activeTrades.sumOf { it.allocatedAmount }
                    val runningPnl = activeTrades.sumOf { it.profitAmount }
                    val realisedPnl = closedTrades.sumOf { it.profitAmount }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Invested", fontSize = 9.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$${String.format("%,.0f", investedAmount)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }
                            Divider(
                                modifier = Modifier
                                    .height(24.dp)
                                    .width(1.dp),
                                color = Color(0xFFE2E8F0)
                            )
                            Column(
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Running P&L", fontSize = 9.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(2.dp))
                                val rColor = if (runningPnl >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                                Text(
                                    text = "${if (runningPnl >= 0) "+" else ""}$${String.format("%,.2f", runningPnl)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = rColor
                                )
                            }
                            Divider(
                                modifier = Modifier
                                    .height(24.dp)
                                    .width(1.dp),
                                color = Color(0xFFE2E8F0)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text("Realised P&L", fontSize = 9.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(2.dp))
                                val pColor = if (realisedPnl >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                                Text(
                                    text = "${if (realisedPnl >= 0) "+" else ""}$${String.format("%,.2f", realisedPnl)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = pColor
                                )
                            }
                        }
                    }
                }
                items(activeTrades, key = { it.id }) { trade ->
                    ActiveTradeCardItem(trade = trade)
                }
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF475569))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Automated Market Close Protocol (3:15 PM - 4:00 PM EST)",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "• Last 45 Mins (3:15 PM): Books options in profit & shifts scanner capital into BTST equity stocks (no new option entries).\n• Last 5 Mins (3:55 PM): Auto closes ALL remaining option positions to eliminate overnight option decay risk.",
                                fontSize = 9.5.sp,
                                color = Color(0xFF64748B),
                                lineHeight = 13.5.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Disclaimer: Pursuant to U.S. Government and SEC policies, active virtual trades and automated algorithmic signals are provided strictly for educational and informational purposes. Trading involves substantial risk.",
                            fontSize = 9.5.sp,
                            color = Color(0xFF64748B),
                            lineHeight = 13.sp,
                            modifier = Modifier.padding(10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (subTab == "CLOSED") {
            if (closedTrades.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.HistoryToggleOff, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Trades Closed Yet", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                        }
                    }
                }
            } else {
                items(closedTrades, key = { it.id }) { trade ->
                    ClosedTradeCardItem(trade = trade)
                }
            }
        } else if (subTab == "PERFORMANCE") {
            // Header for Real-time Engine Activity Logs
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFF7C3AED))
                            Text("Real-Time AI Engine Live Logs", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFDCFCE7),
                            border = BorderStroke(1.dp, Color(0xFF86EFAC))
                        ) {
                            Text(
                                text = "LIVE STREAM",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF166534),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (liveEngineLogs.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Memory, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Engine Active & Scanning", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Live signal scans, breakout entries, profit bookings, and auto option square-offs will be logged here in real time.", fontSize = 10.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                items(liveEngineLogs) { logText ->
                    EngineLogCardItem(logText = logText)
                }
            }

            if (profitLogs.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Daily Aggregated P&L Reports", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                }
                items(profitLogs, key = { it.id }) { log ->
                    PerformanceLogCardItem(log = log)
                }
            }
        }

        // Metrics Summary Grid (2x2) at bottom above disclaimer
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Row 1: Net Profit & Win Rate
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Net Profit Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Net Profit / Loss", fontSize = 9.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "$${String.format("%,.2f", netProfit)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (netProfit >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "${if (netProfit >= 0) "+" else ""}${String.format("%.2f", netProfitPercent)}%",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (netProfit >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                            )
                        }
                    }

                    // Win Rate Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Win Rate", fontSize = 9.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "$winRate%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (winRate >= 50) Color(0xFF7C3AED) else Color(0xFF1E293B)
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "$profitBookedCount Wins / ${totalClosed.size} Trades",
                                fontSize = 9.sp,
                                color = Color(0xFF64748B),
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }

                // Row 2: Net Invested & Closed Trades
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Net Invested Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Net Invested", fontSize = 9.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "$${String.format("%,.2f", netInvested)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Active exposure",
                                fontSize = 9.sp,
                                color = Color(0xFF94A3B8),
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    // Closed Trades
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Closed Trades", fontSize = 9.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "${totalClosed.size} Trades",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1E293B)
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Total virtual completed",
                                fontSize = 9.sp,
                                color = Color(0xFF94A3B8),
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }

                // Aligned active status below metrics row in small font
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF16A34A))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Auto Trading Status: Active",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF16A34A)
                    )
                }
            }
        }

        // SEC / FINRA US Regulatory Disclaimer card at the bottom of AutoTrader page
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "SEC / FINRA Disclaimer: Pursuant to U.S. SEC and FINRA policy guidelines, all trade recommendations, automated algorithmic signals, virtual trades, strategies, and content displayed here are strictly for educational and informational purposes only. Not a SEC-registered investment advisor or broker-dealer. Paper trading / virtual trading involves no real financial risk, but actual trading of U.S. equities and options carries substantial risk of loss. Please consult a qualified financial advisor before making any investment decisions.",
                    fontSize = 9.5.sp,
                    color = Color(0xFF64748B),
                    lineHeight = 13.sp,
                    modifier = Modifier.padding(10.dp),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ActiveTradeCardItem(trade: VirtualTrade) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(trade.ticker, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                    Text(trade.name, fontSize = 11.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                val pColor = if (trade.profitPercent >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$${String.format("%.2f", trade.currentPrice)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1E293B)
                    )
                    Text(
                        text = "${if (trade.profitPercent >= 0) "+" else ""}${String.format("%.2f", trade.profitPercent)}% ($${String.format("%.0f", trade.profitAmount)})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = pColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("ENTRY", fontSize = 9.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Text("$${String.format("%.2f", trade.entryPrice)}", fontSize = 11.sp, color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("STOP LOSS", fontSize = 9.sp, color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    Text("$${String.format("%.2f", trade.stopLoss)}", fontSize = 11.sp, color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("TARGET (2%)", fontSize = 9.sp, color = Color(0xFF16A34A), fontWeight = FontWeight.Bold)
                    Text("$${String.format("%.2f", trade.targetPrice)}", fontSize = 11.sp, color = Color(0xFF16A34A), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val lowerSL = trade.stopLoss
            val upperTarget = trade.targetPrice
            val totalSpan = upperTarget - lowerSL
            val pctVal = if (totalSpan > 0) ((trade.currentPrice - lowerSL) / totalSpan).toFloat() else 0.5f
            val boundedPct = pctVal.coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFE2E8F0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(boundedPct)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFFEF4444), Color(0xFFFFD166), Color(0xFF22C55E))
                            )
                        )
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Trailing SL Bound", fontSize = 8.5.sp, color = Color(0xFF94A3B8))
                Text("Target Peak (2%)", fontSize = 8.5.sp, color = Color(0xFF94A3B8))
            }
        }
    }
}

@Composable
fun ClosedTradeCardItem(trade: VirtualTrade) {
    val exitLabel = when (trade.status) {
        "PROFIT_BOOKED" -> "PROFIT BOOKED"
        "STOP_LOSS" -> "STOP LOSS HIT"
        else -> "SQUARED OFF"
    }
    
    val badgeColor = when (trade.status) {
        "PROFIT_BOOKED" -> Color(0xFFDCFCE7)
        "STOP_LOSS" -> Color(0xFFFEE2E2)
        else -> Color(0xFFF1F5F9)
    }

    val badgeTextColor = when (trade.status) {
        "PROFIT_BOOKED" -> Color(0xFF15803D)
        "STOP_LOSS" -> Color(0xFFB91C1C)
        else -> Color(0xFF475569)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(trade.ticker, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                    Text(trade.name, fontSize = 10.5.sp, color = Color(0xFF64748B))
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(exitLabel, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = badgeTextColor)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Divider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Buy: $${String.format("%.2f", trade.entryPrice)}", fontSize = 11.sp, color = Color(0xFF64748B))
                        Text("➔", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        Text("Exit: $${String.format("%.2f", trade.exitPrice ?: trade.currentPrice)}", fontSize = 11.sp, color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    trade.exitTime?.let {
                        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                        Text("Closed: ${sdf.format(Date(it))}", fontSize = 9.5.sp, color = Color(0xFF94A3B8))
                    }
                }

                val pColor = if (trade.profitPercent >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                Text(
                    text = "${if (trade.profitPercent >= 0) "+" else ""}${String.format("%.2f", trade.profitPercent)}% ($${String.format("%,.0f", trade.profitAmount)})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = pColor
                )
            }
        }
    }
}

@Composable
fun PerformanceLogCardItem(log: ProfitLog) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when (log.type) {
                                "DAILY" -> Color(0xFFEDE9FE)
                                "WEEKLY" -> Color(0xFFE0F2FE)
                                else -> Color(0xFFFEF3C7)
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(log.type, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = when (log.type) {
                        "DAILY" -> Color(0xFF7C3AED)
                        "WEEKLY" -> Color(0xFF0284C7)
                        else -> Color(0xFFD97706)
                    })
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(log.dateString, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                Text("Aggregated over ${log.tradeCount} trades", fontSize = 10.sp, color = Color(0xFF64748B))
            }

            val pColor = if (log.profitAmount >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (log.profitAmount >= 0) "+" else ""}${String.format("%.2f", log.profitPercent)}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = pColor
                )
                Text(
                    text = "$${String.format("%,.2f", log.profitAmount)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = pColor
                )
            }
        }
    }
}

@Composable
fun EngineLogCardItem(logText: String) {
    val timestamp = if (logText.startsWith("[")) logText.substringAfter("[").substringBefore("]") else ""
    val rawMessage = if (logText.startsWith("[")) logText.substringAfter("] ").trim() else logText.trim()

    val isEntry = rawMessage.contains("🚀") || rawMessage.contains("Entry") || rawMessage.contains("High-Conviction")
    val isProfit = rawMessage.contains("💰") || rawMessage.contains("Profit") || rawMessage.contains("Target")
    val isSquareOff = rawMessage.contains("⏰") || rawMessage.contains("Squared Off") || rawMessage.contains("SQUARED_OFF") || rawMessage.contains("Closed")
    val isTrailing = rawMessage.contains("🔒") || rawMessage.contains("TRAILING")

    val bgColor = when {
        isEntry -> Color(0xFFFAF5FF)
        isProfit -> Color(0xFFF0FDF4)
        isSquareOff -> Color(0xFFFFF7ED)
        isTrailing -> Color(0xFFEFF6FF)
        else -> Color(0xFFF8FAFC)
    }
    val borderColor = when {
        isEntry -> Color(0xFFE9D5FF)
        isProfit -> Color(0xFFBBF7D0)
        isSquareOff -> Color(0xFFFED7AA)
        isTrailing -> Color(0xFFBFDBFE)
        else -> Color(0xFFE2E8F0)
    }
    val iconColor = when {
        isEntry -> Color(0xFF9333EA)
        isProfit -> Color(0xFF16A34A)
        isSquareOff -> Color(0xFFEA580C)
        isTrailing -> Color(0xFF2563EB)
        else -> Color(0xFF64748B)
    }
    val icon = when {
        isEntry -> Icons.Default.TrendingUp
        isProfit -> Icons.Default.MonetizationOn
        isSquareOff -> Icons.Default.Schedule
        isTrailing -> Icons.Default.Lock
        else -> Icons.Default.Memory
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.5.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(13.dp).padding(top = 2.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                if (timestamp.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rawMessage,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1E293B),
                            lineHeight = 14.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = borderColor.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = timestamp,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = iconColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = rawMessage,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E293B),
                        lineHeight = 14.5.sp
                    )
                }
            }
        }
    }
}

fun getMarketCloseCountdownText(): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("America/New_York"))
    val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val currentSecs = cal.get(Calendar.SECOND)
    val openMinutes = 9 * 60 + 30 // 09:30 EST
    val closeMinutes = 16 * 60    // 16:00 EST (4:00 PM EST)

    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY

    return if (isWeekend) {
        "Closed (Weekend)"
    } else if (currentMinutes < openMinutes) {
        val totalSecsLeft = (openMinutes - currentMinutes) * 60 - currentSecs
        if (totalSecsLeft <= 0) return "Opening..."
        val hrs = totalSecsLeft / 3600
        val mins = (totalSecsLeft % 3600) / 60
        if (hrs > 0) "${hrs}h ${mins}m to open" else "${mins}m to open"
    } else if (currentMinutes >= closeMinutes) {
        "Closed"
    } else {
        val totalSecsLeft = (closeMinutes - currentMinutes) * 60 - currentSecs
        if (totalSecsLeft <= 0) return "Closing..."
        val hrs = totalSecsLeft / 3600
        val mins = (totalSecsLeft % 3600) / 60
        if (hrs > 0) "${hrs}h ${mins}m left" else "${mins}m left"
    }
}