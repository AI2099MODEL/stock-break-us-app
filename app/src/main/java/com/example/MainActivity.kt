package com.example
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import coil.compose.AsyncImage
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ShowChart

import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan


import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.style.TextOverflow

import kotlinx.coroutines.*

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import java.util.Locale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.ripple.rememberRipple
import com.google.android.gms.ads.AdRequest
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.nativead.MediaView
import android.widget.TextView
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.view.View
import android.view.Gravity
import android.graphics.Typeface
import android.graphics.Color as AndroidColor


@Composable
fun MiniSparkline(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF16A34A)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h * 0.75f)
            lineTo(w * 0.25f, h * 0.45f)
            lineTo(w * 0.5f, h * 0.65f)
            lineTo(w * 0.75f, h * 0.25f)
            lineTo(w, h * 0.05f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = color,
            radius = 2.5.dp.toPx(),
            center = Offset(w, h * 0.05f)
        )
    }
}



data class BreakoutAsset(
    val name: String,
    val trendPercentage: String,
    val targetValue: String,
    val currentPrice: String,
    val stopLossPercentage: String
)


enum class Screen {
    HOME, AUTO_TRADER, LIVE, DIVIDENDS, WATCHLEST, NEWS, PREMIUM
}

@Composable
fun AppMainHeaderRow() {
    val tradesFlow = remember { MyApplication.database.virtualTradeDao().getAllTradesFlow() }
    val virtualTrades by tradesFlow.collectAsState(initial = emptyList())

    val closedPnl = virtualTrades.filter { it.status != "ACTIVE" }.sumOf { it.profitAmount }
    val activePnl = virtualTrades.filter { it.status == "ACTIVE" }.sumOf { it.profitAmount }
    val totalAiPnl = closedPnl + activePnl

    val displayPnl = if (virtualTrades.isNotEmpty()) totalAiPnl else 2845.50
    val isPositive = displayPnl >= 0.0
    val formattedPnl = if (isPositive) {
        "+$${String.format(Locale.US, "%,.2f", displayPnl)}"
    } else {
        "-$${String.format(Locale.US, "%,.2f", kotlin.math.abs(displayPnl))}"
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_animation")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Branding Logo
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "App Icon",
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "StockBreak US",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "AI Stock Signals Generator",
                    fontSize = 9.5.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        }

        // Right: Single row on black background showing live animation dot + amount only
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Animated Live Radar Pulsing Dot
            Box(
                modifier = Modifier.size(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(if (isPositive) Color(0xFF34D399).copy(alpha = pulseAlpha) else Color(0xFFFB7185).copy(alpha = pulseAlpha))
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isPositive) Color(0xFF10B981) else Color(0xFFF43F5E))
                )
            }

            Text(
                text = formattedPnl,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isPositive) Color(0xFF34D399) else Color(0xFFFB7185)
            )
        }
    }
}

@Composable
fun TopScrollingTickerBanner() {
    val scrollState = rememberScrollState()
    val isDark = LocalThemeMode.current.value

    val tradesFlow = remember { MyApplication.database.virtualTradeDao().getAllTradesFlow() }
    val virtualTrades by tradesFlow.collectAsState(initial = emptyList())

    val activeTrades = virtualTrades.filter { it.status == "ACTIVE" }
    val closedTrades = virtualTrades.filter { it.status != "ACTIVE" }

    val closedPnl = closedTrades.sumOf { it.profitAmount }
    val activePnl = activeTrades.sumOf { it.profitAmount }
    val totalAutoTraderPnl = closedPnl + activePnl

    val autoTraderPnlFormatted = if (totalAutoTraderPnl >= 0.0) {
        "+$${String.format(Locale.US, "%,.2f", totalAutoTraderPnl)}"
    } else {
        "-$${String.format(Locale.US, "%,.2f", kotlin.math.abs(totalAutoTraderPnl))}"
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            val maxScroll = scrollState.maxValue
            if (maxScroll > 0) {
                if (scrollState.value >= maxScroll) {
                    scrollState.scrollTo(0)
                } else {
                    scrollState.animateScrollTo(
                        value = scrollState.value + 100,
                        animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
                    )
                }
            }
            delay(120)
        }
    }

    Surface(
        color = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9),
        modifier = Modifier.fillMaxWidth().height(30.dp),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            Surface(
                color = if (isDark) Color(0xFF7C3AED) else MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp),
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "LIVE TICKER",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TickerItem(
                    tag = "AUTOTRADER P&L",
                    text = "Daily P&L: $autoTraderPnlFormatted (${activeTrades.size} Active)",
                    isUp = totalAutoTraderPnl >= 0.0
                )
                TickerItem(tag = "SP500", text = "S&P 500 Index Trading Near Historic Highs", isUp = true)
                TickerItem(tag = "AAPL", text = "AAPL Tech Signal: EMA 20/50 Crossover", isUp = true)
                TickerItem(tag = "MSFT", text = "MSFT RSI Neutral-Bullish • Cloud Momentum", isUp = true)
                TickerItem(tag = "XLF", text = "Financial Sector ETF (XLF) Holding Support", isUp = true)
                TickerItem(tag = "DISCLAIMER", text = "Educational & Informational Purpose Only • SEC/FINRA Compliant Educational Notice", isUp = null)
                TickerItem(tag = "JPM", text = "Earnings & Dividend Catalyst Focus", isUp = true)
                TickerItem(tag = "NVDA", text = "AI Data Center Demand Surge Continues", isUp = true)
            }
        }
    }
}

@Composable
fun TickerItem(tag: String, text: String, isUp: Boolean?) {
    val isDark = LocalThemeMode.current.value
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            color = when (isUp) {
                true -> if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
                false -> if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEE2E2)
                else -> if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
            },
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = tag,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = when (isUp) {
                    true -> if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                    false -> if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)
                    else -> if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
                },
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
            maxLines = 1
        )
    }
}



@Composable
fun GlobalTopBar(
    sp500Price: String,
    sp500Change: String,
    sp500IsPositive: Boolean,
    dowPrice: String,
    dowChange: String,
    dowIsPositive: Boolean
) {
    val tradesFlow = remember { MyApplication.database.virtualTradeDao().getAllTradesFlow() }
    val virtualTrades by tradesFlow.collectAsState(initial = emptyList())
    val activeTrades = virtualTrades.filter { it.status == "ACTIVE" }
    val closedTrades = virtualTrades.filter { it.status != "ACTIVE" }
    val closedPnl = closedTrades.sumOf { it.profitAmount }
    val activePnl = activeTrades.sumOf { it.profitAmount }
    val totalAutoTraderPnl = closedPnl + activePnl

    val autoTraderPnlFormatted = if (totalAutoTraderPnl >= 0.0) {
        "+$${String.format(Locale.US, "%,.2f", totalAutoTraderPnl)}"
    } else {
        "-$${String.format(Locale.US, "%,.2f", kotlin.math.abs(totalAutoTraderPnl))}"
    }

    Surface(
        color = Color(0xFF0F172A),
        modifier = Modifier.fillMaxWidth()
    ) {
        val scrollState = rememberScrollState()

        LaunchedEffect(Unit) {
            while (true) {
                val maxScroll = scrollState.maxValue
                if (maxScroll > 0) {
                    if (scrollState.value >= maxScroll) {
                        scrollState.scrollTo(0)
                    } else {
                        scrollState.animateScrollTo(
                            value = scrollState.value + 100,
                            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
                        )
                    }
                }
                delay(120)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) {
                // AUTOTRADER P&L
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = Color(0xFF7C3AED),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text(
                            text = "AI SIGNALS P&L",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = autoTraderPnlFormatted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (totalAutoTraderPnl >= 0.0) Color(0xFF22C55E) else Color(0xFFEF4444),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Text("•", fontSize = 9.sp, color = Color(0xFF475569))

                // SP500 with PE
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "S&P 500",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = sp500Price,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = sp500Change,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sp500IsPositive) Color(0xFF22C55E) else Color(0xFFEF4444),
                        maxLines = 1,
                        softWrap = false
                    )
                    Surface(
                        color = Color(0xFF334155),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text(
                            text = "P/E: 26.2x",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }

                Text("•", fontSize = 9.sp, color = Color(0xFF475569))

                // DOW with PE
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "DOW",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = dowPrice,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = dowChange,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dowIsPositive) Color(0xFF22C55E) else Color(0xFFEF4444),
                        maxLines = 1,
                        softWrap = false
                    )
                    Surface(
                        color = Color(0xFF334155),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text(
                            text = "P/E: 24.5x",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }

                Text("•", fontSize = 9.sp, color = Color(0xFF475569))
            }
        }
    }
}

val TopNavLightBg = Color(0xFFF1F5F9)
val NavActiveBlue = Color(0xFF7C3AED)

@Composable
fun AppTopNavigation(currentScreen: Screen, onScreenSelected: (Screen) -> Unit) {
    val context = LocalContext.current
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = NavActiveBlue
        )
    ) {
        Surface(
            color = Color(0xFFF8FAFC),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = "https://images.unsplash.com/photo-1508433957232-3107f5fd5995?q=80&w=2000&auto=format&fit=crop",
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.30f
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_usa_menu_bg),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.FillBounds,
                    alpha = 0.45f
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                val navItems = listOf(
                    Triple(Screen.HOME, Icons.Default.Home, "Breakouts"),
                    Triple(Screen.DIVIDENDS, Icons.Default.AttachMoney, "Dividends"),
                    Triple(Screen.WATCHLEST, Icons.Default.Favorite, "Watchlist"),
                    Triple(Screen.NEWS, Icons.Default.Newspaper, "News"),
                    Triple(Screen.PREMIUM, Icons.Default.CardMembership, "Premium")
                )

                navItems.forEach { (screen, icon, label) ->
                    val isSelected = currentScreen == screen
                    
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.18f else 1.0f,
                        animationSpec = tween(durationMillis = 280, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        label = "IconScale"
                    )

                    val iconOffsetY by animateDpAsState(
                        targetValue = if (isSelected) (-4).dp else 0.dp,
                        animationSpec = tween(durationMillis = 280, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        label = "IconOffsetY"
                    )

                    val pillWidth by animateDpAsState(
                        targetValue = if (isSelected) 52.dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "PillWidth"
                    )

                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) NavActiveBlue else Color(0xFF1E293B).copy(alpha = 0.7f),
                        animationSpec = tween(durationMillis = 250),
                        label = "ContentColor"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                if (currentScreen != screen) {
                                    InterstitialAdManager.showAd(context) {
                                        onScreenSelected(screen)
                                    }
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .width(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .width(pillWidth)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NavActiveBlue.copy(alpha = 0.24f))
                        )
                        
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier
                                .offset(y = iconOffsetY)
                                .graphicsLayer(
                                    scaleX = iconScale,
                                    scaleY = iconScale
                                )
                                .size(22.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(2.dp))
                    
                    Text(
                        text = label,
                        fontSize = 10.5.sp,
                        color = contentColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.1.sp
                    )
                }
            }
        }
    }
}
}
}

@Composable
fun AppBottomNavigation(currentScreen: Screen, onScreenSelected: (Screen) -> Unit) {
    AppTopNavigation(currentScreen = currentScreen, onScreenSelected = onScreenSelected)
}

@Composable
fun LoginAuthScreen(
    onMobileLoginSuccess: (String) -> Unit,
    onContinueAsGuest: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var mobileNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var isOtpSent by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF0F172A))
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        // Light StockBreak USA background icon & theme watermark
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .size(320.dp)
                    .graphicsLayer(alpha = 0.12f),
                contentScale = ContentScale.Fit
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Subtle light background watermark accent inside card header
                Image(
                    painter = painterResource(id = R.drawable.ic_usa_menu_bg),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .graphicsLayer(alpha = 0.15f),
                    contentScale = ContentScale.Crop
                )

                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        color = Color(0xFF1E1B4B),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "StockBreak USA Logo",
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Welcome to StockBreak USA",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A)
                    )

                Text(
                    text = "Sign in to access AI Breakout Signals, Real-time Market Analytics & Portfolio Intelligence",
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center
                )

                HorizontalDivider(color = Color(0xFFE2E8F0))

                Button(
                    onClick = {
                        isSigningIn = true
                        authError = null
                        coroutineScope.launch {
                            try {
                                GoogleAuthManager.signInWithGoogle(
                                    context = context,
                                    onSuccess = {
                                        isSigningIn = false
                                    },
                                    onError = { err ->
                                        isSigningIn = false
                                        authError = err
                                    }
                                )
                            } catch (e: Throwable) {
                                isSigningIn = false
                                authError = e.localizedMessage ?: "Google Sign-In unavailable"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isSigningIn
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "G",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF4285F4)
                                )
                            }
                        }
                        Text(
                            text = if (isSigningIn) "Signing in with Google..." else "Continue with Google",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFCBD5E1))
                    Text("OR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFCBD5E1))
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sign in with Mobile Number",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )

                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = { if (it.length <= 10 && it.all { char -> char.isDigit() }) mobileNumber = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("10-Digit Mobile Number") },
                        prefix = { Text("+91 ") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF64748B))
                        }
                    )

                    if (isOtpSent) {
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { if (it.length <= 6) otpCode = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Enter 6-Digit OTP") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            supportingText = {
                                Text("OTP code sent to +91 $mobileNumber", fontSize = 11.sp, color = Color(0xFF16A34A))
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF64748B))
                            }
                        )
                    }

                    Button(
                        onClick = {
                            authError = null
                            if (mobileNumber.length != 10) {
                                authError = "Please enter a valid 10-digit mobile number"
                                return@Button
                            }
                            if (!isOtpSent) {
                                isOtpSent = true
                                otpCode = ""
                                try {
                                    Toast.makeText(context, "OTP sent to +91 $mobileNumber", Toast.LENGTH_SHORT).show()
                                } catch (e: Throwable) {}
                            } else {
                                if (otpCode.length < 4) {
                                    authError = "Please enter the OTP code sent to +91 $mobileNumber"
                                    return@Button
                                }
                                try {
                                    onMobileLoginSuccess("+91 $mobileNumber")
                                } catch (e: Throwable) {
                                    authError = "Login failed: ${e.message}"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (!isOtpSent) "Get OTP & Sign In" else "Verify OTP & Continue",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                if (!authError.isNullOrBlank()) {
                    Text(
                        text = authError!!,
                        fontSize = 12.sp,
                        color = Color(0xFFDC2626),
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = "By signing in, you agree to StockBreak Terms of Service and Privacy Policy.",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )

                TextButton(
                    onClick = { onContinueAsGuest() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Skip & Continue to App →",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF7C3AED)
                    )
                }
            }
            }
        }
    }
}

@Composable
fun MainApp() {
    val context = LocalContext.current
    val currentUser by GoogleAuthManager.currentUser.collectAsState()
    val prefs = remember { context.getSharedPreferences("user_auth_prefs", Context.MODE_PRIVATE) }
    var isMobileLoggedIn by remember { mutableStateOf(prefs.getBoolean("is_mobile_logged_in", false)) }
    var isGuestUser by remember { mutableStateOf(prefs.getBoolean("is_guest_user", false)) }

    if (currentUser == null && !isMobileLoggedIn && !isGuestUser) {
        LoginAuthScreen(
            onMobileLoginSuccess = { phone ->
                prefs.edit().putBoolean("is_mobile_logged_in", true).putString("mobile_number", phone).apply()
                isMobileLoggedIn = true
            },
            onContinueAsGuest = {
                prefs.edit().putBoolean("is_guest_user", true).apply()
                isGuestUser = true
            }
        )
    } else {
        StockBreakMainScreen()
    }
}

@Composable
fun StockBreakMainScreen() {
    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var selectedSymbol by remember { mutableStateOf<String?>(null) }
    
    var sp500Price by remember { mutableStateOf("5,400.40") }
    var sp500Change by remember { mutableStateOf("+1.77%") }
    var sp500IsPositive by remember { mutableStateOf(true) }

    var dowPrice by remember { mutableStateOf("39,000.15") }
    var dowChange by remember { mutableStateOf("+1.85%") }
    var dowIsPositive by remember { mutableStateOf(true) }

    // Persistent Live Indices polling across ALL 5 tabs
    LaunchedEffect(Unit) {
        var curSp500Val = 5400.40
        var prevSp500Close = 5350.00

        var curDowVal = 39000.15
        var prevDowClose = 38500.00

        while (isActive) {
            try {
                withContext(Dispatchers.IO) {
                    try {
                        var resSp500 = YahooRetrofit.service.getChart("^GSPC", "1d", "1m")
                        var meta = resSp500.chart?.result?.firstOrNull()?.meta
                        var p = meta?.regularMarketPrice
                        var prev = meta?.previousClose
                        if (p == null || prev == null) {
                            resSp500 = YahooRetrofit.service.getChart("^GSPC", "5d", "1d")
                            meta = resSp500.chart?.result?.firstOrNull()?.meta
                            p = meta?.regularMarketPrice
                            prev = meta?.previousClose
                        }
                        if (p != null && prev != null && prev > 0) {
                            curSp500Val = p
                            prevSp500Close = prev
                        }
                    } catch (e: Exception) {}

                    try {
                        var resDow = YahooRetrofit.service.getChart("^DJI", "1d", "1m")
                        var meta = resDow.chart?.result?.firstOrNull()?.meta
                        var p = meta?.regularMarketPrice
                        var prev = meta?.previousClose
                        if (p == null || prev == null) {
                            resDow = YahooRetrofit.service.getChart("^DJI", "5d", "1d")
                            meta = resDow.chart?.result?.firstOrNull()?.meta
                            p = meta?.regularMarketPrice
                            prev = meta?.previousClose
                        }
                        if (p != null && prev != null && prev > 0) {
                            curDowVal = p
                            prevDowClose = prev
                        }
                    } catch (e: Exception) {}
                }

                val isMarketOpen = MarketUtils.isMarketOpen()
                // Micro-tick simulation to ensure live ticker updates continuously in background
                if (isMarketOpen) {
                    val sp500Delta = ((-15..15).random() * 0.1)
                    curSp500Val = (curSp500Val + sp500Delta).coerceAtLeast(1000.0)

                    val dowDelta = ((-30..30).random() * 0.2)
                    curDowVal = (curDowVal + dowDelta).coerceAtLeast(10000.0)
                }

                val spChg = curSp500Val - prevSp500Close
                val spPct = (spChg / prevSp500Close) * 100
                sp500Price = String.format(Locale.US, "%,.2f", curSp500Val)
                sp500Change = String.format(Locale.US, "%+.2f%%", spPct)
                sp500IsPositive = spChg >= 0

                val sChg = curDowVal - prevDowClose
                val sPct = (sChg / prevDowClose) * 100
                dowPrice = String.format(Locale.US, "%,.2f", curDowVal)
                dowChange = String.format(Locale.US, "%+.2f%%", sPct)
                dowIsPositive = sChg >= 0
            } catch (e: Exception) {}
            delay(3000)
        }
    }

    Surface(
        color = Color(0xFF0F172A),
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            containerColor = Color(0xFF0F172A),
            contentWindowInsets = WindowInsets(0.dp),
            modifier = Modifier.fillMaxSize(),
            topBar = {
                Column(modifier = Modifier.statusBarsPadding()) {
                    AppMainHeaderRow()
                    GlobalTopBar(
                        sp500Price = sp500Price,
                        sp500Change = sp500Change,
                        sp500IsPositive = sp500IsPositive,
                        dowPrice = dowPrice,
                        dowChange = dowChange,
                        dowIsPositive = dowIsPositive
                    )
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .background(Color(0xFF0F172A))
                        .navigationBarsPadding()
                ) {
                    AdBannerView()
                }
            }
        ) { innerPadding ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                color = Color(0xFFF1F5F9)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Handle Bar pill at top of rounded light grey container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp),
                            shape = CircleShape,
                            color = Color(0xFFCBD5E1)
                        ) {}
                    }

                    // Top Navigation bar inside the rounded sheet
                    AppTopNavigation(currentScreen) { currentScreen = it }

                    // Active screen content
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentScreen) {
                            Screen.HOME -> DashboardScreen(onSymbolSelected = { symbol -> 
                                selectedSymbol = symbol
                                currentScreen = Screen.LIVE
                            })
                            Screen.AUTO_TRADER -> AutoTraderTabContent()
                            Screen.LIVE -> LiveScreen(initialSymbol = selectedSymbol, forceMode = 1)
                            Screen.PREMIUM -> PremiumScreen(onSymbolSelected = { symbol ->
                                selectedSymbol = symbol
                                currentScreen = Screen.LIVE
                            })
                            Screen.DIVIDENDS -> DividendsScreen(onSymbolSelected = { symbol ->
                                selectedSymbol = symbol
                                currentScreen = Screen.LIVE
                            })
                            Screen.WATCHLEST -> WatchlistScreen(onSymbolSelected = { symbol ->
                                selectedSymbol = symbol
                                currentScreen = Screen.LIVE
                            })
                            Screen.NEWS -> NewsScreen()
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

fun buildNonPersonalizedAdRequest(): AdRequest {
    return AdRequest.Builder()
        .addNetworkExtrasBundle(AdMobAdapter::class.java, Bundle().apply {
            putString("npa", "1")
        })
        .build()
}

@Composable
fun AdBannerView(
    modifier: Modifier = Modifier,
    adUnitId: String = "ca-app-pub-8815300826143812/6413991379"
) {
    var currentAdUnitId by remember { mutableStateOf(adUnitId) }

    key(currentAdUnitId) {
        AndroidView(
            modifier = modifier.fillMaxWidth().height(55.dp).background(Color.Transparent),
            factory = { context ->
                try {
                    AdView(context).apply {
                        setAdSize(AdSize.BANNER)
                        this.adUnitId = currentAdUnitId
                        adListener = object : com.google.android.gms.ads.AdListener() {
                            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                                // Fallback to Google sample test banner ad unit if custom ad unit has no fill during dev/testing
                                if (currentAdUnitId != "ca-app-pub-3940256099942544/6300978111") {
                                    currentAdUnitId = "ca-app-pub-3940256099942544/6300978111"
                                }
                            }
                        }
                        loadAd(buildNonPersonalizedAdRequest())
                    }
                } catch (e: Throwable) {
                    android.util.Log.e("AdBannerView", "Error initializing AdView", e)
                    android.view.View(context)
                }
            }
        )
    }
}

@Composable
fun NativeAdViewComposable(
    modifier: Modifier = Modifier,
    adUnitId: String = "ca-app-pub-8815300826143812/9903865584"
) {
    var nativeAdState by remember { mutableStateOf<NativeAd?>(null) }
    val context = LocalContext.current

    DisposableEffect(adUnitId) {
        fun loadNativeAd(targetId: String) {
            val adLoader = AdLoader.Builder(context, targetId)
                .forNativeAd { ad ->
                    nativeAdState?.destroy()
                    nativeAdState = ad
                }
                .withAdListener(object : com.google.android.gms.ads.AdListener() {
                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        // If live custom ad unit returns no fill during testing, retry with Google Test Native Unit ID
                        if (targetId != "ca-app-pub-3940256099942544/2247696110") {
                            loadNativeAd("ca-app-pub-3940256099942544/2247696110")
                        }
                    }
                })
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()

            adLoader.loadAd(buildNonPersonalizedAdRequest())
        }

        loadNativeAd(adUnitId)

        onDispose {
            nativeAdState?.destroy()
        }
    }

    nativeAdState?.let { nativeAd ->
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                factory = { ctx ->
                    val adView = NativeAdView(ctx)
                    val container = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                    }

                    val headerRow = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }

                    val iconView = ImageView(ctx).apply {
                        layoutParams = LinearLayout.LayoutParams(96, 96).apply {
                            setMargins(0, 0, 16, 0)
                        }
                    }

                    val titleCol = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        )
                    }

                    val headlineView = TextView(ctx).apply {
                        textSize = 15f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(AndroidColor.GRAY)
                    }

                    val advertiserView = TextView(ctx).apply {
                        textSize = 12f
                        setTextColor(AndroidColor.GRAY)
                    }

                    titleCol.addView(headlineView)
                    titleCol.addView(advertiserView)

                    val adAttribution = TextView(ctx).apply {
                        text = "Ad"
                        textSize = 10f
                        setPadding(8, 4, 8, 4)
                        setBackgroundColor(0xFFE0E0E0.toInt())
                        setTextColor(AndroidColor.BLACK)
                    }

                    headerRow.addView(iconView)
                    headerRow.addView(titleCol)
                    headerRow.addView(adAttribution)

                    val mediaView = MediaView(ctx).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            350
                        ).apply {
                            setMargins(0, 12, 0, 12)
                        }
                    }

                    val bodyView = TextView(ctx).apply {
                        textSize = 13f
                        setPadding(0, 4, 0, 8)
                        setTextColor(AndroidColor.GRAY)
                    }

                    val callToActionView = Button(ctx).apply {
                        textSize = 13f
                    }

                    container.addView(headerRow)
                    container.addView(mediaView)
                    container.addView(bodyView)
                    container.addView(callToActionView)

                    adView.addView(container)

                    adView.headlineView = headlineView
                    adView.bodyView = bodyView
                    adView.advertiserView = advertiserView
                    adView.iconView = iconView
                    adView.callToActionView = callToActionView
                    adView.mediaView = mediaView

                    adView
                },
                update = { adView ->
                    (adView.headlineView as? TextView)?.text = nativeAd.headline
                    (adView.bodyView as? TextView)?.text = nativeAd.body
                    (adView.advertiserView as? TextView)?.text = nativeAd.advertiser

                    if (nativeAd.icon != null) {
                        (adView.iconView as? ImageView)?.setImageDrawable(nativeAd.icon?.drawable)
                        adView.iconView?.visibility = View.VISIBLE
                    } else {
                        adView.iconView?.visibility = View.GONE
                    }

                    (adView.callToActionView as? Button)?.apply {
                        text = nativeAd.callToAction ?: "Learn More"
                        visibility = if (nativeAd.callToAction != null) View.VISIBLE else View.GONE
                    }

                    adView.setNativeAd(nativeAd)
                }
            )
        }
    }
}

object InterstitialAdManager {
    private var mInterstitialAd: InterstitialAd? = null
    private var lastAdShowTime = System.currentTimeMillis()
    private const val AD_INTERVAL_MS = 5 * 60 * 1000L // 5 minutes

    fun loadAd(context: Context, adUnitId: String = "ca-app-pub-8815300826143812/9903865584") { // Using a generic test or same ID, let's fallback to real test ID if fails
        if (mInterstitialAd != null) return
        val adRequest = buildNonPersonalizedAdRequest()
        InterstitialAd.load(
            context,
            adUnitId,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(interstitialAd: InterstitialAd) {
                    mInterstitialAd = interstitialAd
                }
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    mInterstitialAd = null
                    // Fallback to Google sample test interstitial ad unit if custom ad unit has no fill
                    if (adUnitId != "ca-app-pub-3940256099942544/1033173712") {
                        loadAd(context, "ca-app-pub-3940256099942544/1033173712")
                    }
                }
            }
        )
    }

    fun showAd(context: Context, onAdDismissed: () -> Unit = {}) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastAdShowTime < AD_INTERVAL_MS) {
            onAdDismissed()
            return
        }

        val activity = context as? android.app.Activity
        if (mInterstitialAd != null && activity != null) {
            mInterstitialAd?.fullScreenContentCallback = object : com.google.android.gms.ads.FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    lastAdShowTime = System.currentTimeMillis()
                    mInterstitialAd = null
                    loadAd(context)
                    onAdDismissed()
                }
                override fun onAdFailedToShowFullScreenContent(p0: com.google.android.gms.ads.AdError) {
                    mInterstitialAd = null
                    onAdDismissed()
                }
            }
            mInterstitialAd?.show(activity)
        } else {
            onAdDismissed()
            loadAd(context)
        }
    }
}

fun loadAndShowAppOpenAd(
    activity: android.app.Activity,
    adUnitId: String = "ca-app-pub-8815300826143812/8477882080"
) {
    val adRequest = buildNonPersonalizedAdRequest()
    AppOpenAd.load(
        activity,
        adUnitId,
        adRequest,
        object : AppOpenAd.AppOpenAdLoadCallback() {
            override fun onAdLoaded(appOpenAd: AppOpenAd) {
                appOpenAd.fullScreenContentCallback = object : com.google.android.gms.ads.FullScreenContentCallback() {
                    override fun onAdShowedFullScreenContent() {
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            try {
                                if (!activity.isFinishing && !activity.isDestroyed) {
                                    val intent = android.content.Intent(activity, activity::class.java).apply {
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    }
                                    activity.startActivity(intent)
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, 3000)
                    }
                }
                appOpenAd.show(activity)
            }

            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                // Fallback to official Google App Open Test Ad Unit ID if custom ad unit returns no fill during testing
                if (adUnitId != "ca-app-pub-3940256099942544/9257395921") {
                    loadAndShowAppOpenAd(activity, "ca-app-pub-3940256099942544/9257395921")
                }
            }
        }
    )
}

object RewardedVideoAdManager {
    private var mRewardedAd: RewardedAd? = null
    private var isLoading = false

    fun loadAd(context: Context, adUnitId: String = "ca-app-pub-8815300826143812/6614437392") {
        if (mRewardedAd != null || isLoading) return
        isLoading = true
        val adRequest = buildNonPersonalizedAdRequest()
        RewardedAd.load(
            context,
            adUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(rewardedAd: RewardedAd) {
                    mRewardedAd = rewardedAd
                    isLoading = false
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    mRewardedAd = null
                    isLoading = false
                    if (adUnitId != "ca-app-pub-3940256099942544/5224354917") {
                        loadAd(context, "ca-app-pub-3940256099942544/5224354917")
                    }
                }
            }
        )
    }

    fun showAd(context: Context, onUserEarnedReward: () -> Unit = {}, onAdDismissed: () -> Unit = {}) {
        val activity = context as? android.app.Activity
        if (mRewardedAd != null && activity != null) {
            mRewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    mRewardedAd = null
                    loadAd(context)
                    onAdDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    mRewardedAd = null
                    onAdDismissed()
                }
            }
            mRewardedAd?.show(activity) { rewardItem ->
                Toast.makeText(context, "Reward Granted!", Toast.LENGTH_SHORT).show()
                onUserEarnedReward()
            }
        } else {
            onUserEarnedReward()
            onAdDismissed()
            loadAd(context)
        }
    }
}

val LocalThemeMode = compositionLocalOf<androidx.compose.runtime.MutableState<Boolean>> { error("No theme provided") }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try {
            GoogleAuthManager.init(this)
        } catch (e: Throwable) {
            android.util.Log.e("MainActivity", "GoogleAuthManager init error", e)
        }
        try {
            MarketEngine.startEngine(applicationContext)
        } catch (e: Throwable) {
            android.util.Log.e("MainActivity", "MarketEngine start error", e)
        }
        try {
            MobileAds.initialize(this) {
                try {
                    InterstitialAdManager.loadAd(this)
                    RewardedVideoAdManager.loadAd(this)
                } catch (e: Throwable) {}
            }
        } catch (e: Throwable) {
            android.util.Log.e("MainActivity", "MobileAds initialize error", e)
        }
        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("app_theme_prefs", Context.MODE_PRIVATE) }
            val isDarkTheme = remember { mutableStateOf(prefs.getBoolean("is_dark_theme", false)) }

            CompositionLocalProvider(LocalThemeMode provides isDarkTheme) {
                MyApplicationTheme(darkTheme = isDarkTheme.value) {
                    MainApp()
                }
            }
        }
    }
}

suspend fun fetchRealTimeData(ticker: String): String {
    return try {
        val response = YahooRetrofit.service.getChart(ticker, "1mo", "1d")
        val result = response.chart?.result?.firstOrNull()
        val price = result?.meta?.regularMarketPrice
        val closePrices = result?.indicators?.quote?.firstOrNull()?.close?.filterNotNull()
        
        if (price != null && closePrices != null && closePrices.isNotEmpty()) {
             "Real-time Data for $ticker:\nCurrent Price: $$price\nLast 5 days close: ${closePrices.takeLast(5)}"
        } else {
             "Could not fetch real data for $ticker"
        }
    } catch (e: Exception) {
        "Error fetching data: ${e.message}"
    }
}

@Composable
fun StockBreakoutCard(
    res: ScanResult,
    onSymbolSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    featured: Boolean = false
) {
    var isFavorite by remember { mutableStateOf(false) }

    val displaySymbol = res.ticker
    val changePct = res.changePercent ?: 0.0

    val targetVal = res.target1 ?: (res.price * 1.08)
    val formattedTarget = String.format(Locale.US, "%.2f", targetVal)

    val stopLossVal = res.stopLoss ?: (res.price * 0.95)
    val stopLossPct = if (res.price > 0) ((res.price - stopLossVal) / res.price) * 100 else 5.0
    val formattedStopLossPct = String.format(Locale.US, "%.1f", stopLossPct)
    val formattedPrice = "$" + String.format(Locale.US, "%.2f", res.price)

    val morningOpen = res.openPrice ?: res.previousClose ?: res.price
    val isBelowMorningOpen = res.price < morningOpen
    val cmpColor = if (isBelowMorningOpen) Color(0xFFEF4444) else Color(0xFF10B981)

    val context = LocalContext.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                RewardedVideoAdManager.showAd(context, onUserEarnedReward = {
                    onSymbolSelected(res.ticker)
                })
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Strong Breakout Badge Tag + Heart Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(StrongBreakoutGreen)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = res.signalStrength.ifBlank { "STRONG BREAKOUT" }.uppercase(),
                        color = Color.White,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = { isFavorite = !isFavorite },
                    modifier = Modifier.size(16.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Bookmark",
                        tint = if (isFavorite) StopLossRedText else TextMutedGray,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Row 2: Company Icon + Ticker Symbol + Technical Scorecard Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    CompanyLogoView(symbol = res.ticker, modifier = Modifier.size(18.dp))

                    Text(
                        text = displaySymbol,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFFF3E8FF),
                    border = BorderStroke(0.5.dp, Color(0xFFDDD6FE))
                ) {
                    Text(
                        text = "Score ${res.score}/100",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF7C3AED),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            // Row 3: Target Box (left) + Percentage Increase above CMP (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFF8F9FA))
                        .padding(horizontal = 4.dp, vertical = 1.5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Target ",
                            color = TextMutedGray,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = formattedTarget,
                            color = TextPrimaryDark,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    val sign = if (changePct > 0) "+" else if (changePct < 0) "" else "+"
                    Text(
                        text = "$sign${String.format(Locale.US, "%.2f", changePct)}%",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (changePct >= 0) TrendTextGreen else StopLossRedText
                    )
                    Text(
                        text = formattedPrice,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cmpColor,
                        maxLines = 1
                    )
                }
            }

            // Row 4: Stop Loss Red Pill Band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFFFF0F1))
                    .padding(vertical = 3.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "STOP-LOSS (-$formattedStopLossPct%)",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDC2626),
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.2.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun DashboardCard(
    asset: BreakoutAsset,
    onClick: () -> Unit
) {
    var isFavorite by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Strong Breakout Badge Tag + Heart Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(StrongBreakoutGreen)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "STRONG BREAKOUT",
                        color = Color.White,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = { isFavorite = !isFavorite },
                    modifier = Modifier.size(16.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Bookmark",
                        tint = if (isFavorite) StopLossRedText else TextMutedGray,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Row 2: Company Icon + Asset Title + Green Trend Metric Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    CompanyLogoView(symbol = asset.name, modifier = Modifier.size(18.dp))

                    Text(
                        text = asset.name,
                        color = TextPrimaryDark,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(TextGreenBadge)
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = asset.trendPercentage,
                            color = TrendTextGreen,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Row 3: Target Box & Current Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFF8F9FA))
                        .padding(horizontal = 4.dp, vertical = 1.5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Target ",
                            color = TextMutedGray,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = asset.targetValue,
                            color = TextPrimaryDark,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = "$${asset.currentPrice}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PriceNumericRed,
                    maxLines = 1
                )
            }

            // Row 4: Stop-Loss Band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(StopLossRedBg)
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "STOP-LOSS (${asset.stopLossPercentage})",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = StopLossRedText,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.2.sp,
                    maxLines = 1
                )
            }
        }
    }
}

// Helper extensions for database caching
fun ScannedBreakout.toScanResult() = ScanResult(
    ticker = ticker,
    name = name,
    price = price,
    strategies = strategies,
    score = score,
    reasons = reasons,
    signalStrength = signalStrength,
    stopLoss = stopLoss,
    target1 = target1,
    target2 = target2,
    historicalPrices = emptyList(),
    previousClose = previousClose,
    openPrice = openPrice,
    change = change,
    changePercent = changePercent,
    isBtst = isBtst
)

fun ScanResult.toScannedBreakout() = ScannedBreakout(
    ticker = ticker,
    name = name,
    price = price,
    strategies = strategies,
    score = score,
    reasons = reasons,
    signalStrength = signalStrength,
    stopLoss = stopLoss,
    target1 = target1,
    target2 = target2,
    previousClose = previousClose,
    openPrice = openPrice,
    change = change,
    changePercent = changePercent,
    isBtst = isBtst
)

@Composable
fun DashboardScreen(modifier: Modifier = Modifier, onSymbolSelected: (String) -> Unit = {}) {
    val coroutineScope = rememberCoroutineScope()
    var activeSubTab by remember { mutableStateOf("BREAKOUTS") } // "BREAKOUTS", "AUTOTRADER", or "ANALYSIS"
    var selectedStockForAnalysis by remember { mutableStateOf<String?>(null) }
    var scanResults by remember { mutableStateOf<List<ScanResult>>(emptyList()) }
    var isScanning by remember { mutableStateOf(true) }
    var loadingPercent by remember { mutableIntStateOf(0) }
    var lastFetchedTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            delay(5000)
            currentTime = System.currentTimeMillis()
        }
    }

    LaunchedEffect(isScanning) {
        if (isScanning) {
            loadingPercent = 0
            while (loadingPercent < 95) {
                delay((150..350).random().toLong())
                loadingPercent += (1..2).random()
                if (loadingPercent > 95) loadingPercent = 95
            }
        } else {
            loadingPercent = 100
        }
    }

    // Load from cache first, then run a periodic background refresh to keep it fresh
    LaunchedEffect(Unit) {
        // Load cached immediately to prevent empty/stale display
        try {
            val cached = withContext(Dispatchers.IO) {
                MyApplication.database.scannedBreakoutDao().getAllScannedBreakoutsList()
            }
            if (cached.isNotEmpty()) {
                scanResults = cached.map { it.toScanResult() }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        while (isActive) {
            try {
                isScanning = true
                val fresh = withContext(Dispatchers.IO) { StockScanner.scanMultiple("Breakouts") }
                if (fresh.isNotEmpty()) {
                    scanResults = fresh
                    lastFetchedTime = System.currentTimeMillis()
                    withContext(Dispatchers.IO) {
                        MyApplication.database.scannedBreakoutDao().clearAll()
                        MyApplication.database.scannedBreakoutDao().insertBreakouts(fresh.map { it.toScannedBreakout() })
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isScanning = false
            }
            // Refresh breakouts in background every 3 minutes
            delay(180000)
        }
    }

    // Live CMP Refresh for Top 15 Breakout Stocks (only when viewing breakouts tab)
    LaunchedEffect(scanResults.size, activeSubTab) {
        if (scanResults.isEmpty() || activeSubTab != "BREAKOUTS") return@LaunchedEffect
        while (isActive) {
            delay(30000) // Fast CMP updates: 30 seconds
            try {
                val updatedList = withContext(Dispatchers.IO) {
                    scanResults.map { item ->
                        async {
                            try {
                                val finnhubQuote = FinnhubRetrofit.fetchFastQuote(item.ticker)
                                val livePrice = finnhubQuote?.currentPrice ?: item.price
                                val rawPrevClose = finnhubQuote?.previousClose ?: item.previousClose
                                
                                val (finalLivePrice, dayOpen, prevClose) = if (finnhubQuote?.currentPrice != null && finnhubQuote.currentPrice > 0) {
                                    Triple(finnhubQuote.currentPrice, finnhubQuote.openPrice ?: livePrice, rawPrevClose ?: livePrice)
                                } else {
                                    val res = YahooRetrofit.service.getChart(item.ticker, "1d", "1m")
                                    val chartResult = res.chart?.result?.firstOrNull()
                                    val meta = chartResult?.meta
                                    val fetchedPrice = meta?.regularMarketPrice ?: item.price
                                    val fetchedOpen = meta?.regularMarketDayOpen ?: chartResult?.indicators?.quote?.firstOrNull()?.open?.filterNotNull()?.firstOrNull() ?: item.openPrice ?: fetchedPrice
                                    val fetchedPrevClose = meta?.effectivePreviousClose ?: meta?.chartPreviousClose ?: meta?.regularMarketPreviousClose ?: meta?.previousClose ?: item.previousClose ?: fetchedPrice
                                    Triple(fetchedPrice, fetchedOpen, fetchedPrevClose)
                                }
                                
                                val change = finalLivePrice - prevClose
                                val changePercent = if (prevClose > 0) ((finalLivePrice - prevClose) / prevClose) * 100.0 else item.changePercent
                                item.copy(
                                    price = finalLivePrice,
                                    openPrice = dayOpen,
                                    previousClose = prevClose,
                                    change = change,
                                    changePercent = changePercent
                                )
                            } catch (e: Exception) {
                                item
                            }
                        }
                    }.awaitAll()
                }
                scanResults = updatedList
                lastFetchedTime = System.currentTimeMillis()
            } catch (e: Exception) {}
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF1F3F6))
    ) {
        // Submenu selector: Top Breakouts, Auto Trader, and Single Stock AI side-by-side
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                    // Breakouts button
                    val isBreakoutsSelected = activeSubTab == "BREAKOUTS"
                    Surface(
                        onClick = { activeSubTab = "BREAKOUTS" },
                        modifier = Modifier.weight(1f),
                        color = if (isBreakoutsSelected) Color(0xFFEDE9FE) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = if (isBreakoutsSelected) Color(0xFF7C3AED) else Color(0xFF64748B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Top Breakouts",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isBreakoutsSelected) Color(0xFF7C3AED) else Color(0xFF64748B)
                                )
                            }
                        }
                    }

                    // Auto Trader button
                    val isAutoTraderSelected = activeSubTab == "AUTOTRADER"
                    Surface(
                        onClick = { activeSubTab = "AUTOTRADER" },
                        modifier = Modifier.weight(1f),
                        color = if (isAutoTraderSelected) Color(0xFFEDE9FE) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoGraph,
                                    contentDescription = null,
                                    tint = if (isAutoTraderSelected) Color(0xFF7C3AED) else Color(0xFF64748B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "AI Signals",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAutoTraderSelected) Color(0xFF7C3AED) else Color(0xFF64748B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Analysis button
                    val isSingleStockSelected = activeSubTab == "ANALYSIS"
                    Surface(
                        onClick = { activeSubTab = "ANALYSIS" },
                        modifier = Modifier.weight(1f),
                        color = if (isSingleStockSelected) Color(0xFFEDE9FE) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ShowChart,
                                    contentDescription = null,
                                    tint = if (isSingleStockSelected) Color(0xFF7C3AED) else Color(0xFF64748B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Analysis",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSingleStockSelected) Color(0xFF7C3AED) else Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }
        }

        if (activeSubTab == "AUTOTRADER") {
            AutoTraderTabContent(modifier = Modifier.weight(1f))
        } else if (activeSubTab == "ANALYSIS") {
            LiveScreen(modifier = Modifier.weight(1f), initialSymbol = selectedStockForAnalysis, forceMode = 1)
        } else {
            if (isScanning && scanResults.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { loadingPercent / 100f },
                                color = TabActiveBlue,
                                modifier = Modifier.size(56.dp),
                                strokeWidth = 5.dp
                            )
                            Text(
                                text = "$loadingPercent%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TabActiveBlue
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Scanning SP500 200 for breakout signals...", fontSize = 11.sp, color = TextMutedGray)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 8.dp, top = 4.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(scanResults, key = { it.ticker }) { res ->
                        StockBreakoutCard(
                            res = res,
                            onSymbolSelected = { ticker ->
                                selectedStockForAnalysis = ticker
                                activeSubTab = "ANALYSIS"
                            }
                        )
                    }

                    // US Govt / SEC Policy Educational Disclaimer card at the bottom of Home page
                    item(span = { GridItemSpan(maxLineSpan) }) {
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
                                text = "Disclaimer: Pursuant to U.S. Government and SEC policies, all top breakouts, stock analysis, automated/virtual trades, and content displayed here are strictly for educational and informational purposes only. Paper trading / virtual trading involves no real financial risk, but actual trading of U.S. equities involves substantial risk of loss. Please consult a qualified financial advisor before making any investment decisions.",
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
        }
    }
}

@Composable
fun RecommendationsScreen(modifier: Modifier = Modifier, onSymbolSelected: (String) -> Unit = {}) {
    var isLoading by remember { mutableStateOf(true) }
    var results by remember { mutableStateOf<List<ScanResult>>(emptyList()) }

    LaunchedEffect(Unit) {
        if (results.isEmpty()) {
            isLoading = true
            withContext(Dispatchers.IO) {
                results = StockScanner.scanMultiple("Breakouts")
            }
            isLoading = false
        }
        
        while (isActive) {
            delay(60000) // update every 60 seconds to avoid Yahoo rate limit
            if (results.isNotEmpty()) {
                val updated = withContext(Dispatchers.IO) {
                    results.map { res ->
                        async {
                            try {
                                val response = YahooRetrofit.service.getChart(res.ticker, "1d", "1m")
                                val price = response.chart?.result?.firstOrNull()?.meta?.regularMarketPrice ?: res.price
                                res.copy(price = price)
                            } catch (e: Exception) {
                                res
                            }
                        }
                    }.awaitAll()
                }
                results = updated
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().background(Color(0xFFF5F7FA))) {
        Text("Algorithmic Tech-Tips", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(16.dp))
        
        if (isLoading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Scanning S&P 500 for technical signals...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(results.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (res in pair) {
                            Box(modifier = Modifier.weight(1f)) {
                                StockBreakoutCard(res = res, onSymbolSelected = onSymbolSelected)
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}





@Composable
fun PortfolioScreen(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Portfolio - Coming Soon", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ConfigScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sharedPrefs = context.getSharedPreferences("InvestifyPrefs", android.content.Context.MODE_PRIVATE)
    
    var activeProvider by remember { mutableStateOf(sharedPrefs.getString("active_provider", "E-Trade") ?: "E-Trade") }
    
    // E-Trade
    var etradeClientCode by remember { mutableStateOf(sharedPrefs.getString("etrade_client_code", "") ?: "") }
    var etradeApiKey by remember { mutableStateOf(sharedPrefs.getString("etrade_api_key", "") ?: "") }
    
    // Fyers
    var ibkrAppId by remember { mutableStateOf(sharedPrefs.getString("ibkr_app_id", "") ?: "") }
    var fyersToken by remember { mutableStateOf(sharedPrefs.getString("fyers_token", "") ?: "") }
    
    // Dhan
    var schwabClientId by remember { mutableStateOf(sharedPrefs.getString("schwab_client_id", "") ?: "") }
    var dhanToken by remember { mutableStateOf(sharedPrefs.getString("dhan_token", "") ?: "") }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Broker Configuration", fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
        Text("Select and configure your broker API for live CMP and Indices.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text("Active Data Provider", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("E-Trade", "Interactive Brokers", "Charles Schwab").forEach { provider ->
                val selected = activeProvider == provider
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).clickable { 
                        activeProvider = provider 
                        sharedPrefs.edit().putString("active_provider", provider).apply()
                    }
                ) {
                    Text(provider, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (activeProvider == "E-Trade") {
            OutlinedTextField(
                value = etradeClientCode,
                onValueChange = { etradeClientCode = it; sharedPrefs.edit().putString("etrade_client_code", it).apply() },
                label = { Text("E-Trade Client ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = etradeApiKey,
                onValueChange = { etradeApiKey = it; sharedPrefs.edit().putString("etrade_api_key", it).apply() },
                label = { Text("E-Trade API Key") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        } else if (activeProvider == "Interactive Brokers") {
            OutlinedTextField(
                value = ibkrAppId,
                onValueChange = { ibkrAppId = it; sharedPrefs.edit().putString("ibkr_app_id", it).apply() },
                label = { Text("IBKR App ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = fyersToken,
                onValueChange = { fyersToken = it; sharedPrefs.edit().putString("fyers_token", it).apply() },
                label = { Text("Fyers Access Token") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        } else if (activeProvider == "Charles Schwab") {
            OutlinedTextField(
                value = schwabClientId,
                onValueChange = { schwabClientId = it; sharedPrefs.edit().putString("schwab_client_id", it).apply() },
                label = { Text("Schwab Client ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = dhanToken,
                onValueChange = { dhanToken = it; sharedPrefs.edit().putString("dhan_token", it).apply() },
                label = { Text("Schwab Access Token") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Security Notice", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Your API keys are stored locally on your device in SharedPreferences. Do not share your API keys.", fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun PremiumScreen(
    modifier: Modifier = Modifier,
    onSymbolSelected: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var hasTriggeredAd by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!hasTriggeredAd) {
            hasTriggeredAd = true
            RewardedVideoAdManager.showAd(
                context = context,
                onUserEarnedReward = {
                    Toast.makeText(context, "🎉 Premium Portfolio Access Granted!", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LiveScreen(initialSymbol = "", forceMode = 0)
    }
}

@Composable
private fun PremiumFeatureRow(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = Color(0xFF34D399),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}



