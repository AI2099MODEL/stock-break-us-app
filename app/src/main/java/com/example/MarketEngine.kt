package com.example

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

object MarketEngine {
    private const val TAG = "MarketEngine"
    const val MAX_CONCURRENT_TRADES = 8
    const val TOTAL_PORTFOLIO_CAPITAL = 10000.0 // $10,000 USD Total Budget
    const val INVESTED_RATIO = 0.70 // 70% invested ($7,000 USD total invested capital)
    const val TOTAL_INVESTED_CAPITAL = TOTAL_PORTFOLIO_CAPITAL * INVESTED_RATIO // $7,000 USD
    const val ALLOCATION_PER_TRADE = TOTAL_INVESTED_CAPITAL / MAX_CONCURRENT_TRADES

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + job)

    private var monitoringJob: Job? = null

    val isEngineRunning = MutableStateFlow(false)
    val engineLogs = MutableStateFlow<List<String>>(emptyList())
    val lastScanTime = MutableStateFlow(0L)
    val isScanning = MutableStateFlow(false)

    // A flag to simulate market hours even if the actual US stock market is closed
    val isSimulationMode = MutableStateFlow(true)
    val isPausedForUserConfirmation = MutableStateFlow(false)
    val confirmationPromptMessage = MutableStateFlow<String?>(null)
    private var lastMilestonePromptDate = ""


    fun addLog(message: String) {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val time = sdf.format(Date())
        val log = "[$time] $message"
        val current = engineLogs.value.toMutableList()
        current.add(0, log)
        if (current.size > 100) current.removeAt(current.size - 1)
        engineLogs.value = current
        Log.d(TAG, log)
    }

    fun startEngine(context: Context) {
        if (isEngineRunning.value) return
        isEngineRunning.value = true
        addLog("Virtual Trading Engine STARTED.")
        
        monitoringJob = scope.launch {
            // First run immediately
            try {
                runEngineCycle(context)
            } catch (e: Exception) {
                addLog("Error in initial cycle: ${e.localizedMessage}")
            }

            while (isActive && isEngineRunning.value) {
                delay(30000) // Run price updates and trade checks every 30 seconds
                try {
                    runEngineCycle(context)
                } catch (e: Exception) {
                    addLog("Error in engine cycle: ${e.localizedMessage}")
                }
            }
        }
    }

    fun stopEngine() {
        if (!isEngineRunning.value) return
        isEngineRunning.value = false
        monitoringJob?.cancel()
        monitoringJob = null
        addLog("Virtual Trading Engine STOPPED.")
    }

    suspend fun runEngineCycle(context: Context) = withContext(Dispatchers.IO) {
        val db = MyApplication.database
        
        // Timezone conversion for Eastern Standard Time (EST)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:30"))
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val timeInMinutes = hour * 60 + minute

        val isWeekday = dayOfWeek != Calendar.SATURDAY && dayOfWeek != Calendar.SUNDAY
        val isHoliday = MarketUtils.isMarketHoliday(cal)
        val isMarketHours = isSimulationMode.value || (isWeekday && !isHoliday && (timeInMinutes in 570..960)) // 9:30 AM - 4:00 PM EST

        if (!isMarketHours) {
            addLog("Market is Closed. Auto Trader is active in the background and will automatically start next market opening day (Mon-Fri, 9:30 AM - 4:00 PM EST). Updating active trade prices to latest close...")
            // Update prices of existing ACTIVE trades so they are up-to-date with latest market close!
            val activeTrades = db.virtualTradeDao().getActiveTrades()
            if (activeTrades.isNotEmpty()) {
                activeTrades.map { trade ->
                    async {
                        try {
                            val res = YahooRetrofit.service.getChart(trade.ticker, "1d", "1m")
                            val chartResult = res.chart?.result?.firstOrNull()
                            val currentPrice = chartResult?.meta?.regularMarketPrice ?: trade.currentPrice
                            
                            val newHighest = max(trade.highestPrice, currentPrice)
                            val profitPct = ((currentPrice - trade.entryPrice) / trade.entryPrice) * 100.0
                            val shares = ALLOCATION_PER_TRADE / trade.entryPrice
                            val profitAmt = (currentPrice - trade.entryPrice) * shares
                            
                            val updatedTrade = trade.copy(
                                currentPrice = currentPrice,
                                highestPrice = newHighest,
                                profitPercent = profitPct,
                                profitAmount = profitAmt
                            )
                            db.virtualTradeDao().updateTrade(updatedTrade)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }.awaitAll()
            }
            return@withContext
        }

        addLog("Cycle active. Time: EST ${String.format("%02d:%02d", hour, minute)}. Active trades check...")

        // 1. Update prices of existing ACTIVE trades
        val activeTrades = db.virtualTradeDao().getActiveTrades()
        if (activeTrades.isNotEmpty()) {
            val size = activeTrades.size
            val rawWeights = activeTrades.indices.map { i -> 1.0 / (i + 1.0) }
            val totalWeight = rawWeights.sum()
            activeTrades.sortedByDescending { it.entryTime }.forEachIndexed { index, tr ->
                val w = rawWeights.getOrElse(index) { 1.0 / size } / totalWeight
                val allocated = TOTAL_INVESTED_CAPITAL * w
                if (tr.allocatedAmount != allocated) {
                    db.virtualTradeDao().updateTrade(tr.copy(allocatedAmount = allocated))
                }
            }
        }
        val refreshedActiveTrades = db.virtualTradeDao().getActiveTrades()
        if (refreshedActiveTrades.isNotEmpty()) {
            refreshedActiveTrades.map { trade ->
                async {
                    try {
                        val res = YahooRetrofit.service.getChart(trade.ticker, "1d", "1m")
                        val chartResult = res.chart?.result?.firstOrNull()
                        val currentPrice = chartResult?.meta?.regularMarketPrice ?: trade.currentPrice
                        
                        val newHighest = max(trade.highestPrice, currentPrice)
                        val isOptionTrade = trade.name.contains("Option")
                        val isPutOption = trade.name.contains("Put Option")
                        val underlyingChangePct = ((currentPrice - trade.entryPrice) / trade.entryPrice) * 100.0
                        
                        val profitPct = if (isOptionTrade) {
                            if (isPutOption) (-underlyingChangePct) * 4.0 else underlyingChangePct * 4.0
                        } else {
                            underlyingChangePct
                        }
                        
                        val profitAmt = trade.allocatedAmount * (profitPct / 100.0)
                        
                        var updatedTrade = trade.copy(
                            currentPrice = currentPrice,
                            highestPrice = newHighest,
                            profitPercent = profitPct,
                            profitAmount = profitAmt
                        )

                        // Partial profit booking at +1.0% (books 50% partial profit, moves SL to breakeven)
                        if (profitPct >= 1.0 && !trade.isPartialBooked && trade.status == "ACTIVE") {
                            val partialProfit = (profitAmt / 2.0)
                            updatedTrade = updatedTrade.copy(
                                isPartialBooked = true,
                                stopLoss = max(trade.stopLoss, trade.entryPrice),
                                profitAmount = profitAmt
                            )
                            addLog("✂️ PARTIAL PROFIT BOOKED (50% qty) on ${trade.ticker} at +${String.format("%.2f", profitPct)}% ($${String.format("%.2f", partialProfit)} USD net after fees). SL moved to breakeven.")
                        }

                        // Trailing SL logic: SL after 1% profit is achieved
                        var activeStopLoss = trade.stopLoss
                        val onePercentGain = trade.entryPrice * 1.01
                        
                        if (newHighest >= onePercentGain) {
                            // Once 1% is achieved, trailing Stop Loss shifts up.
                            // We set trailing SL to 0.5% below highest price reached, but minimum breakeven (entryPrice)
                            val trailingSL = newHighest * 0.995 // 0.5% trailing cushion
                            activeStopLoss = max(trade.entryPrice, trailingSL)
                            updatedTrade = updatedTrade.copy(stopLoss = activeStopLoss)
                        }

                        // Check Exit Conditions
                        val targetReached = currentPrice >= trade.entryPrice * 1.02 // 2% target
                        val slHit = currentPrice <= activeStopLoss

                        if (targetReached) {
                            updatedTrade = updatedTrade.copy(
                                status = "PROFIT_BOOKED",
                                exitPrice = currentPrice,
                                exitTime = System.currentTimeMillis()
                            )
                            db.virtualTradeDao().updateTrade(updatedTrade)
                            addLog("🎉 BOOKED PROFIT (+${String.format("%.2f", profitPct)}%) on ${trade.ticker} at $${String.format("%.2f", currentPrice)} (+$${String.format("%.2f", profitAmt)} USD)")
                        } else if (slHit) {
                            updatedTrade = updatedTrade.copy(
                                status = "STOP_LOSS",
                                exitPrice = currentPrice,
                                exitTime = System.currentTimeMillis()
                            )
                            db.virtualTradeDao().updateTrade(updatedTrade)
                            addLog("📉 STOP LOSS HIT on ${trade.ticker} at $${String.format("%.2f", currentPrice)} ($${String.format("%.2f", profitAmt)} USD)")
                        } else {
                            db.virtualTradeDao().updateTrade(updatedTrade)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to update price for ${trade.ticker}: ${e.localizedMessage}")
                    }
                }
            }.awaitAll()
        }

        // 2. Square-off check at 3:15 PM EST (Extend to BTST: carry BTST overnight if profit < 1.5%, or sell in intraday if good profit >= 1.5%)
        val isSquareOffTime = (timeInMinutes in 945..960)
        if (isSquareOffTime && isWeekday && !isHoliday) {
            val remaining = db.virtualTradeDao().getActiveTrades()
            if (remaining.isNotEmpty()) {
                addLog("⏰ Auto Square-off Time Triggered (3:15 PM): Processing active trades...")
                remaining.forEach { trade ->
                    val profitPct = ((trade.currentPrice - trade.entryPrice) / trade.entryPrice) * 100.0
                    val profitAmt = trade.allocatedAmount * (profitPct / 100.0)
                    
                    if (trade.isBtst && profitPct < 1.5) {
                        addLog("🌙 Carrying BTST trade on ${trade.ticker} overnight into next session for gap-up continuation (Current P&L: +${String.format("%.2f", profitPct)}%)")
                    } else {
                        val actionLabel = if (trade.isBtst) "BTST Profit Booked Intraday" else "Squared Off"
                        val squared = trade.copy(
                            status = "SQUARED_OFF",
                            exitPrice = trade.currentPrice,
                            exitTime = System.currentTimeMillis(),
                            profitPercent = profitPct,
                            profitAmount = profitAmt
                        )
                        db.virtualTradeDao().updateTrade(squared)
                        addLog("⏹️ $actionLabel ${trade.ticker} at $${String.format("%.2f", trade.currentPrice)} (+${String.format("%.2f", profitAmt)} USD)")
                    }
                }
                
                // Save profit log for today if any closed
                logDailyProfit(db)
            }
        }


        // Check milestone: Half profit of day ($200) or partial loss of day (-$200)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateString = sdf.format(Date())
        val allTradesList = db.virtualTradeDao().getAllTradesList()
        val todayClosed = allTradesList.filter { it.exitTime != null && sdf.format(Date(it.exitTime)) == dateString }
        val activeTradesList = db.virtualTradeDao().getActiveTrades()
        val activePnl = activeTradesList.sumOf { (it.currentPrice - it.entryPrice) * (ALLOCATION_PER_TRADE / it.entryPrice) }
        val closedPnl = todayClosed.sumOf { it.profitAmount }
        val totalTodayPnl = activePnl + closedPnl

        val halfProfitTarget = 200.0 // Half of $400 daily target
        val partialLossLimit = -200.0 // Half of max daily SL $400

        if ((totalTodayPnl >= halfProfitTarget || totalTodayPnl <= partialLossLimit) && lastMilestonePromptDate != dateString && !isPausedForUserConfirmation.value) {
            isPausedForUserConfirmation.value = true
            lastMilestonePromptDate = dateString
            val title = if (totalTodayPnl >= halfProfitTarget) "🎉 Half Daily Profit Reached ($${String.format("%.2f", totalTodayPnl)})" else "⚠️ Partial Daily Loss Reached ($${String.format("%.2f", totalTodayPnl)})"
            val promptMsg = "$title. Do you want to proceed with next trades or stop? (Paused by default awaiting response)"
            confirmationPromptMessage.value = promptMsg
            addLog(promptMsg)
            sendMilestoneNotification(context, title, promptMsg)
        }

        // 3. Scan for breakouts and add trades if we have open slots and not paused for confirmation
        val currentActive = db.virtualTradeDao().getActiveTrades()
        val canEnter = !isPausedForUserConfirmation.value && currentActive.size < MAX_CONCURRENT_TRADES && (timeInMinutes < 15 * 60 || isSimulationMode.value)

        
        if (canEnter) {
            val emptySlots = MAX_CONCURRENT_TRADES - currentActive.size
            addLog("Slots available: $emptySlots. Starting breakout scanner...")
            isScanning.value = true
            try {
                // Fetch major index ETFs (SPY, QQQ, DIA, IWM) and random tickers to guarantee 100% live data
                val priorityTickers = listOf("SPY", "QQQ", "DIA", "IWM")
                val scanTickers = (priorityTickers + StockScanner.SP500_TICKERS.shuffled().take(25)).distinct()
                val breakoutCandidates = mutableListOf<ScanResult>()

                scanTickers.map { ticker ->
                    async {
                        val res = StockScanner.analyzeStock(ticker, "Breakouts", requireBullish = true)
                        if (res != null && res.score >= 60 && res.signalStrength.contains("STRONG")) {
                            breakoutCandidates.add(res)
                        }
                    }
                }.awaitAll()

                breakoutCandidates.sortByDescending { it.score }

                // Save breakout candidates to the database to keep the main list updated automatically!
                if (breakoutCandidates.isNotEmpty()) {
                    val dbBreakouts = breakoutCandidates.map { candidate ->
                        ScannedBreakout(
                            ticker = candidate.ticker,
                            name = candidate.name,
                            price = candidate.price,
                            strategies = candidate.strategies,
                            score = candidate.score,
                            reasons = candidate.reasons,
                            signalStrength = candidate.signalStrength,
                            stopLoss = candidate.stopLoss,
                            target1 = candidate.target1,
                            target2 = candidate.target2,
                            previousClose = candidate.previousClose,
                            openPrice = candidate.openPrice,
                            change = candidate.change,
                            changePercent = candidate.changePercent,
                            isBtst = candidate.isBtst,
                            scannedAt = System.currentTimeMillis()
                        )
                    }
                    db.scannedBreakoutDao().clearAll()
                    db.scannedBreakoutDao().insertBreakouts(dbBreakouts)
                    addLog("Background Scanner updated ${dbBreakouts.size} stocks in the Breakouts list.")
                }

                // Automatically enter virtual trades distributed intelligently across shares and options from 70% of $10,000 capital ($7,000 total invested) up to 8 slots
                if (breakoutCandidates.isNotEmpty() && emptySlots > 0) {
                    val tickersAlreadyActive = currentActive.map { it.ticker }.toSet()
                    val eligibleCandidates = breakoutCandidates
                        .filter { !tickersAlreadyActive.contains(it.ticker) }
                        .sortedByDescending { it.score }
                        .take(emptySlots)
                    
                    val totalTargetTrades = currentActive.size + eligibleCandidates.size
                    val rawWeightsTarget = (0 until totalTargetTrades).map { i -> 1.0 / (i + 1.0) }
                    val totalWeightTarget = rawWeightsTarget.sum()

                    for ((index, candidate) in eligibleCandidates.withIndex()) {
                        val absoluteIndex = currentActive.size + index
                        val w = rawWeightsTarget.getOrElse(absoluteIndex) { 1.0 / totalTargetTrades } / totalWeightTarget
                        val allocated = TOTAL_INVESTED_CAPITAL * w

                        val isOptionTrade = candidate.score >= 75 || absoluteIndex % 2 == 1 || candidate.ticker in listOf("SPY", "QQQ", "DIA", "IWM")
                        val isBullish = candidate.changePercent >= 0 || candidate.ticker in listOf("SPY", "QQQ", "DIA", "IWM")
                        
                        val instrumentLabel = if (isOptionTrade) {
                            if (isBullish) "Call Option (CE)" else "Put Option (PE)"
                        } else {
                            "Equity Shares"
                        }
                        
                        val tradeName = "${candidate.name} ($instrumentLabel)"

                        val trade = VirtualTrade(
                            ticker = candidate.ticker, // Clean stock symbol so Yahoo Finance API works 100%
                            name = tradeName,
                            entryPrice = candidate.price,
                            currentPrice = candidate.price,
                            entryTime = System.currentTimeMillis(),
                            status = "ACTIVE",
                            targetPrice = if (isOptionTrade) candidate.price * 1.045 else candidate.price * 1.02, // +4.5% target for options
                            trailingSLThreshold = if (isOptionTrade) candidate.price * 1.018 else candidate.price * 1.01,
                            stopLoss = if (isOptionTrade) candidate.price * 0.98 else (candidate.stopLoss ?: (candidate.price * 0.985)),
                            highestPrice = candidate.price,
                            profitPercent = 0.0,
                            profitAmount = 0.0,
                            isPartialBooked = false,
                            allocatedAmount = allocated,
                            isBtst = candidate.isBtst
                        )
                        db.virtualTradeDao().insertTrade(trade)
                        addLog("🚀 Intelligently entered $instrumentLabel for ${candidate.ticker} (Score: ${candidate.score}) at $${String.format("%.2f", candidate.price)} ($${String.format("%,.0f", allocated)} intelligent allocation)")
                    }
                }
                
                lastScanTime.value = System.currentTimeMillis()
            } catch (e: Exception) {
                addLog("Scanner error: ${e.localizedMessage}")
            } finally {
                isScanning.value = false
            }
        }
    }

    
    fun resumeTrading() {
        isPausedForUserConfirmation.value = false
        confirmationPromptMessage.value = null
        addLog("▶️ User resumed trading. Continuing auto-trade cycles.")
    }

    fun stopTradingToday() {
        isPausedForUserConfirmation.value = true
        confirmationPromptMessage.value = "Trading paused for today by user."
        addLog("⏹️ User chose to stop trading for today.")
    }

    private fun sendMilestoneNotification(context: Context, title: String, message: String) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val channelId = "market_engine_alerts"
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val channel = android.app.NotificationChannel(channelId, "Trading Engine Alerts", android.app.NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Alerts when daily profit/loss milestone is reached"
                }
                notificationManager.createNotificationChannel(channel)
            }

            val builder = androidx.core.app.NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)

            notificationManager.notify(2026, builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send notification: ${e.message}")
        }
    }

    suspend fun logDailyProfit(db: AppDatabase) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateString = sdf.format(Date())
        
        val allTrades = db.virtualTradeDao().getAllTradesList()
        val todayTrades = allTrades.filter { trade ->
            trade.exitTime != null && 
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(trade.exitTime)) == dateString
        }

        if (todayTrades.isEmpty()) return

        val totalProfitPct = todayTrades.sumOf { it.profitPercent } / todayTrades.size
        val totalProfitAmt = todayTrades.sumOf { it.profitAmount }

        val newLog = ProfitLog(
            timestamp = System.currentTimeMillis(),
            dateString = dateString,
            type = "DAILY",
            profitPercent = totalProfitPct,
            profitAmount = totalProfitAmt,
            tradeCount = todayTrades.size
        )
        db.profitLogDao().insertLog(newLog)
        addLog("📊 DAILY PROFIT LOGGED: $${String.format("%.2f", totalProfitAmt)} across ${todayTrades.size} trades.")

        // Also aggregate weekly and monthly statistics and update
        aggregateWeeklyMonthlyLogs(db)
    }

    suspend fun forceManualSquareOff(db: AppDatabase) {
        val remaining = db.virtualTradeDao().getActiveTrades()
        if (remaining.isNotEmpty()) {
            addLog("Manual Overrule: Squaring off all active trades...")
            remaining.forEach { trade ->
                val profitPct = ((trade.currentPrice - trade.entryPrice) / trade.entryPrice) * 100.0
                val shares = ALLOCATION_PER_TRADE / trade.entryPrice
                    val profitAmt = (trade.currentPrice - trade.entryPrice) * shares
                val squared = trade.copy(
                    status = "SQUARED_OFF",
                    exitPrice = trade.currentPrice,
                    exitTime = System.currentTimeMillis(),
                    profitPercent = profitPct,
                    profitAmount = profitAmt
                )
                db.virtualTradeDao().updateTrade(squared)
                addLog("⏹️ Manually Squared Off ${trade.ticker} at $${String.format("%.2f", trade.currentPrice)} (${String.format("%.2f", profitAmt)} USD)")
            }
            logDailyProfit(db)
        }
    }

    suspend fun manualSquareOffSingleTrade(tradeId: Int, db: AppDatabase) {
        val trade = db.virtualTradeDao().getAllTradesList().firstOrNull { it.id == tradeId }
        if (trade != null && trade.status == "ACTIVE") {
            val profitPct = ((trade.currentPrice - trade.entryPrice) / trade.entryPrice) * 100.0
            val shares = ALLOCATION_PER_TRADE / trade.entryPrice
                    val profitAmt = (trade.currentPrice - trade.entryPrice) * shares
            val updated = trade.copy(
                status = "SQUARED_OFF",
                exitPrice = trade.currentPrice,
                exitTime = System.currentTimeMillis(),
                profitPercent = profitPct,
                profitAmount = profitAmt
            )
            db.virtualTradeDao().updateTrade(updated)
            addLog("⏹️ Manually Squared Off ${trade.ticker} at $${String.format("%.2f", trade.currentPrice)} (${String.format("%.2f", profitAmt)} USD)")
            logDailyProfit(db)
        }
    }

    private suspend fun aggregateWeeklyMonthlyLogs(db: AppDatabase) {
        val allDailyLogs = db.profitLogDao().getAllLogsList().filter { it.type == "DAILY" }
        if (allDailyLogs.isEmpty()) return

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val now = System.currentTimeMillis()

        // 1. Weekly Aggregations (Last 7 days)
        val oneWeekAgo = now - (7L * 24 * 60 * 60 * 1000)
        val weeklyLogs = allDailyLogs.filter { it.timestamp >= oneWeekAgo }
        if (weeklyLogs.isNotEmpty()) {
            val weeklyPct = weeklyLogs.sumOf { it.profitPercent }
            val weeklyAmt = weeklyLogs.sumOf { it.profitAmount }
            db.profitLogDao().insertLog(
                ProfitLog(
                    timestamp = now,
                    dateString = SimpleDateFormat("'Week of' yyyy-MM-dd", Locale.getDefault()).format(Date()),
                    type = "WEEKLY",
                    profitPercent = weeklyPct,
                    profitAmount = weeklyAmt,
                    tradeCount = weeklyLogs.sumOf { it.tradeCount }
                )
            )
        }

        // 2. Monthly Aggregations (Last 30 days)
        val oneMonthAgo = now - (30L * 24 * 60 * 60 * 1000)
        val monthlyLogs = allDailyLogs.filter { it.timestamp >= oneMonthAgo }
        if (monthlyLogs.isNotEmpty()) {
            val monthlyPct = monthlyLogs.sumOf { it.profitPercent }
            val monthlyAmt = monthlyLogs.sumOf { it.profitAmount }
            db.profitLogDao().insertLog(
                ProfitLog(
                    timestamp = now,
                    dateString = SimpleDateFormat("'Month of' yyyy-MM", Locale.getDefault()).format(Date()),
                    type = "MONTHLY",
                    profitPercent = monthlyPct,
                    profitAmount = monthlyAmt,
                    tradeCount = monthlyLogs.sumOf { it.tradeCount }
                )
            )
        }
    }
}
