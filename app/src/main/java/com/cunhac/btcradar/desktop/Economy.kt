package com.cunhac.btcradar.desktop

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.cunhac.btcradar.engine.Hub
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Modo economia de bateria (atualização 24, só celular). Liga sozinho quando o app está em segundo plano, com bateria em
 * 20% ou menos (fora da tomada) ou com a economia de energia do Android ligada. Em economia: desliga as corretoras extras
 * (Hyperliquid, Coinbase e livro/fluxo da Bitget) e a tela é atualizada a cada 5 s. Binance, Bybit e OKX, liquidações e
 * alertas continuam. Volta ao normal sozinho. Pode ser desligado em Configurações ("eco.auto").
 */
object Economy {
    @Volatile var active = false; private set
    @Volatile private var foreground = true
    @Volatile private var started = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun onForeground(fg: Boolean) { foreground = fg; scope.launch { runCatching { evaluate() } } }

    fun start() {
        if (started) return
        started = true
        scope.launch { while (true) { runCatching { evaluate() }; delay(60_000) } }
    }

    private fun lowBattery(c: Context): Boolean {
        val i = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1); val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        return !plugged && level >= 0 && level * 100 / scale.coerceAtLeast(1) <= 20
    }

    @Synchronized private fun evaluate() {
        val c = Platform.app
        val saver = (c.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
        val want = SettingsStore.b("eco.auto", true) && (!foreground || saver || lowBattery(c))
        if (want == active) return
        active = want
        val hub: Hub = RadarCore.ctx.hub
        hub.setEconomy(want, normalRefreshMs = SettingsStore.i("ui.refresh", 1_500).toLong().coerceIn(500L, 3_000L))
        FileLog.info("economia de bateria: " + if (want) "ligada" else "desligada")
    }
}
