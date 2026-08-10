package com.example

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class ScanResult(
    val ticker: String,
    val name: String,
    val price: Double,
    val strategies: String,
    val score: Int,
    val reasons: String,
    val signalStrength: String,
    val stopLoss: Double?,
    val target1: Double?,
    val target2: Double?,
    val historicalPrices: List<Double> = emptyList(),
    val previousClose: Double? = null,
    val openPrice: Double? = null,
    val change: Double = 0.0,
    val changePercent: Double = 0.0,
    val isBtst: Boolean = false
)

object StockScanner {
    val SP500_TICKERS = listOf(
        "AAPL",
        "MSFT",
        "GOOGL",
        "AMZN",
        "NVDA",
        "META",
        "TSLA",
        "JPM",
        "V",
        "UNH",
        "XOM",
        "JNJ",
        "WMT",
        "MA",
        "PG",
        "HD",
        "CVX",
        "MRK",
        "ABBV",
        "COST",
        "PEP",
        "KO",
        "BAC",
        "ADBE",
        "CRM",
        "NFLX",
        "AMD",
        "TMO",
        "MCD",
        "CSCO",
        "PFE",
        "ABT",
        "DHR",
        "NKE",
        "TXN",
        "DIS",
        "WFC",
        "PM",
        "AMAT",
        "COP",
        "QCOM",
        "IBM",
        "UNP",
        "CAT",
        "INTU",
        "GE",
        "ISRG",
        "SPGI",
        "NOW",
        "LOW",
        "T",
        "VZ",
        "PLTR",
        "COIN",
        "HOOD",
        "PYPL",
        "SQ",
        "SHOP",
        "SNOW",
        "UBER",
        "ABNB",
        "BA",
        "LMT",
        "HON",
        "UPS",
        "RTX",
        "DE",
        "BMY",
        "SBUX",
        "BKNG"
    )
    
    suspend fun analyzeStock(ticker: String, category: String, requireBullish: Boolean = true): ScanResult? = withContext(Dispatchers.IO) {
        try {
            val (period, interval) = when (category) {
                "Intraday" -> Pair("5d", "15m")
                "BTST" -> Pair("5d", "15m")
                "Weekly" -> Pair("1y", "1d")
                "Monthly" -> Pair("2y", "1d") // Yahoo doesn't reliably do 1mo for all features, 1d is safer for TA.
                else -> Pair("1y", "1d")
            }
            val response = YahooRetrofit.service.getChart(ticker, period, interval)
            val result = response.chart?.result?.firstOrNull() ?: return@withContext null
            val name = result.meta?.shortName ?: result.meta?.longName ?: ticker
            val price = result.meta?.regularMarketPrice ?: return@withContext null
            val quote = result.indicators?.quote?.firstOrNull() ?: return@withContext null
            val closes = quote.close?.filterNotNull() ?: return@withContext null
            
            val rawPrevClose = result.meta?.effectivePreviousClose ?: result.meta?.previousClose
            val previousClose = if (rawPrevClose != null && rawPrevClose > 0.0 && Math.abs(price - rawPrevClose) > 0.0001) {
                rawPrevClose
            } else if (closes.size >= 2) {
                closes[closes.size - 2]
            } else {
                rawPrevClose ?: price
            }

            val dayOpen = result.meta?.regularMarketDayOpen ?: quote.open?.filterNotNull()?.firstOrNull() ?: previousClose
            val change = price - previousClose
            val changePercent = if (previousClose > 0.0 && Math.abs(price - previousClose) > 0.0001) (change / previousClose) * 100.0 else 0.0
            
            val highs = quote.high?.filterNotNull() ?: closes
            val lows = quote.low?.filterNotNull() ?: closes
            val volumes = quote.volume?.filterNotNull() ?: List(closes.size) { 0L }
            
            if (closes.size < 30) return@withContext null
            
            val signals = mutableListOf<String>()
            val reasons = mutableListOf<String>()
            var score = 0
            
            val strategies = listOf(
                Pair(TechnicalAnalysis::rsiSignal, "RSI"),
                Pair(TechnicalAnalysis::macdSignal, "MACD"),
                Pair(TechnicalAnalysis::emaCrossover, "EMA"),
                Pair(TechnicalAnalysis::bollingerSqueeze, "Bollinger"),
                Pair(TechnicalAnalysis::smaCrossover, "SMA 50/200")
            )
            
            for ((func, name) in strategies) {
                val (sig, reason, s) = func(closes)
                if (sig) {
                    signals.add(name)
                    if (reason != null) reasons.add(reason)
                    score += s
                }
            }
            
            val (stochSig, stochReason, stochS) = TechnicalAnalysis.stochasticOscillator(highs, lows, closes)
            if (stochSig) {
                signals.add("Stochastic")
                if (stochReason != null) reasons.add(stochReason)
                score += stochS
            }
            
            val (superSig, superReason, superS) = TechnicalAnalysis.supertrendSignal(highs, lows, closes)
            if (superSig) {
                signals.add("SuperTrend")
                if (superReason != null) reasons.add(superReason)
                score += superS
            }
            
            val (volSig, volReason, volS) = TechnicalAnalysis.volumeBreakout(volumes, closes)

            if (volSig) {
                signals.add("Volume")
                if (volReason != null) reasons.add(volReason)
                score += volS
            }

            
            if (requireBullish && score == 0) return@withContext null
            
            val targets = TechnicalAnalysis.calculateTargets(highs, lows, closes, price)
            val rsiValue = TechnicalAnalysis.calculateRSI(closes)
            val vwapValue = TechnicalAnalysis.calculateVWAP(highs, lows, closes, volumes, 20)
            
            val (priceBreakSig, _, _) = TechnicalAnalysis.priceBreakout(highs, closes)
            val isGenuineBreakout = (priceBreakSig || volSig) && score >= 60 && rsiValue in 52.0..82.0
            
            val isBtstCandidate = (isGenuineBreakout || score >= 55) && (changePercent >= 0.2 || signals.contains("Volume") || signals.contains("SuperTrend") || signals.contains("RSI"))

            val strength = if (isGenuineBreakout) "STRONG BREAKOUT"
                else if (score >= 80) "STRONG BUY"
                else if (score >= 50) "BUY"
                else if (score > 0) "MILD BUY"
                else "NEUTRAL/WEAK"

            ScanResult(
                ticker = ticker,
                name = name,
                price = price,
                strategies = signals.joinToString(", ").ifEmpty { "No clear signals" },
                score = score,
                reasons = if (reasons.isEmpty()) "No significant momentum detected in this timeframe." else "• " + reasons.joinToString("\n• "),

                signalStrength = strength,
                stopLoss = targets["stop_loss"],
                target1 = targets["target_1"],
                target2 = targets["target_2"],
                historicalPrices = closes,
                previousClose = previousClose,
                openPrice = dayOpen,
                change = change,
                changePercent = changePercent,
                isBtst = isBtstCandidate
            )
            
        } catch (e: Exception) {
            null
        }
    }
    
    suspend fun scanMultiple(category: String = "Breakouts"): List<ScanResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ScanResult>()
        val chunks = SP500_TICKERS.chunked(25)
        for (chunk in chunks) {
            val deferreds = chunk.map { ticker ->
                async { analyzeStock(ticker, category, requireBullish = false) }
            }
            results.addAll(deferreds.awaitAll().filterNotNull())
            kotlinx.coroutines.delay(150) // Avoid Yahoo rate limit
        }
        // Top 15 Breakout stocks sorted by technical score & momentum
        results.sortedByDescending { it.score }.take(15)
    }
}
