package com.cunhac.btcradar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.cunhac.btcradar.data.net.Net
import com.cunhac.btcradar.data.net.arr
import com.cunhac.btcradar.data.net.dbl
import com.cunhac.btcradar.data.net.o
import com.cunhac.btcradar.data.net.obj
import com.cunhac.btcradar.desktop.AppContext
import com.cunhac.btcradar.engine.LiqSide
import com.cunhac.btcradar.engine.Venue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.Locale

/**
 * Widget da tela inicial (atualização 23). Com o app aberto (ou em segundo plano), atualiza a cada 30 s com os dados do hub:
 * preço, funding, liquidações da última hora (longs × shorts) e a leitura do fluxo. Com o app fechado, o sistema chama
 * a cada 30 min e o widget busca só preço e funding na Bybit (uma consulta leve), mantendo o resto da última leitura.
 * Toque abre o app.
 */
class RadarWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread {
            try { runCatching { refreshFromRest(context) } } finally { render(context); pending.finish() }
        }.start()
    }

    companion object {
        private const val PREFS = "radar_widget"
        private val BR = Locale.forLanguageTag("pt-BR")
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        @Volatile private var live = false

        private fun ids(c: Context) = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, RadarWidget::class.java))

        private fun save(c: Context, price: Double?, funding: Double?, liqLong: Double?, liqShort: Double?, signal: String?) {
            val e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            price?.let { e.putString("price", it.toString()) }
            funding?.let { e.putString("funding", it.toString()) }
            liqLong?.let { e.putString("liqL", it.toString()) }
            liqShort?.let { e.putString("liqS", it.toString()) }
            signal?.let { e.putString("signal", it) }
            e.putLong("time", System.currentTimeMillis()).apply()
        }

        /** App fechado: só preço e funding (uma consulta pública, sem chave). */
        private fun refreshFromRest(c: Context) {
            val t = runBlocking { Net.getJson("https://api.bybit.com/v5/market/tickers?category=linear&symbol=BTCUSDT") }.o
            val d = t.obj("result")?.arr("list")?.firstOrNull()?.o ?: return
            save(c, d.dbl("lastPrice").takeIf { it > 0 }, d.dbl("fundingRate"), null, null, null)
        }

        fun render(c: Context) {
            val ids = ids(c)
            if (ids.isEmpty()) return
            val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            fun d(k: String) = p.getString(k, null)?.toDoubleOrNull()
            val v = RemoteViews(c.packageName, R.layout.widget_radar)
            v.setTextViewText(R.id.w_price, d("price")?.let { String.format(BR, "US$ %,.0f", it) } ?: "—")
            v.setTextViewText(R.id.w_funding, d("funding")?.let { String.format(BR, "Funding %+.4f%%", it * 100) } ?: "")
            val l = d("liqL"); val s = d("liqS")
            v.setTextViewText(R.id.w_liq, if (l != null && s != null) String.format(BR, "Liq. 1h: longs %.1f · shorts %.1f BTC", l, s) else "")
            v.setTextViewText(R.id.w_signal, p.getString("signal", "") ?: "")
            val time = p.getLong("time", 0L)
            v.setTextViewText(R.id.w_time, if (time == 0L) "" else java.text.SimpleDateFormat("HH:mm", BR).format(java.util.Date(time)))
            val open = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            AppWidgetManager.getInstance(c).updateAppWidget(ids, v)
        }

        /** Enquanto o processo do app vive: dados ao vivo do hub a cada 30 s (só se houver widget na tela). */
        fun startLive(c: Context, ctx: AppContext) {
            if (live) return
            live = true
            val app = c.applicationContext
            scope.launch {
                while (true) {
                    if (ids(app).isNotEmpty()) runCatching {
                        val st = ctx.hub.state.value
                        val since = ctx.hub.liqs.since(System.currentTimeMillis() - 3_600_000L)
                        val funding = st.tickers[Venue.BINANCE]?.fundingRate ?: st.tickers[Venue.BYBIT]?.fundingRate
                        save(app, st.price, funding, since.filter { it.side == LiqSide.LONG }.sumOf { it.qtyBtc },
                            since.filter { it.side == LiqSide.SHORT }.sumOf { it.qtyBtc }, st.signals.firstOrNull()?.cls?.label ?: "")
                        render(app)
                    }
                    delay(30_000)
                }
            }
        }
    }
}
