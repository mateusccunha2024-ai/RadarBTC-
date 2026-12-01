# J.A.R.V.I.S. Speed + Stop Loss Liquidity Map

## Implemented

### Ollama / J.A.R.V.I.S.
- Ollama remains the only local LLM backend (qwen3:4b); no paid token API or DeepSeek dependency was added.
- Final answers keep JSON mode and Qwen's think mode disabled.
- Chat requests use keep_alive=30m, so Ollama retains Qwen after the request. The local API process is checked before attempting to start another ollama serve process.
- Reduced final-answer token budget from 260 to 160, fact selection from 56 to 28, fact snippets from 600 to 360 characters, and conversational history from four to two messages.
- The existing asynchronous answer path and intent-based research routing remain in place.
- Liquidity-specific questions receive the latest shared Stop Loss snapshot from the desktop map, including estimated zones and explicitly unconfirmed sweep events. Snapshots older than 90 seconds are rejected as stale.

### Stop Loss Liquidity Map
- Implemented in both Windows desktop and Android map modules.
- Estimator uses Binance 15m/1h/4h candles, local swing pivots, daily highs/lows, and proximity of public Binance/Bybit/OKX order-book levels.
- Added BUY-SIDE and SELL-SIDE zones, confidence levels, evidence counts, normalized intensity, distance to spot, and markers directly in the price ladder.
- Added controls for visibility, BUY-SIDE/SELL-SIDE, sensitivity, confidence, analysis interval, price range, and sweep events.
- Added a candle-only sweep candidate detector. Events remain explicitly unconfirmed by aggressor flow.

## Data integrity / limitations
- Public exchange feeds do not expose individual Stop Loss orders. Every zone is an estimate, never a confirmed stop order.
- The current candle model does not carry executed volume, and the new detector does not yet join aggressor-flow data to each sweep. It never marks a sweep as flow-confirmed.
- No BTC quantity is assigned to estimated stops.
- The map reuses existing Binance, Bybit and OKX book connections. Hyperliquid is not wired into this map module yet; no synthetic Hyperliquid data is shown.
- Confirmed liquidations, order-book liquidity and estimated Stop Loss zones remain separate concepts.

## Ollama measurement (indicative, not a controlled A/B test)
- Ollama: 0.40.19; qwen3:4b Q4_K_M, approximately 3.0 GB.
- One earlier short JSON test took 58.7 s.
- A later short JSON test with keep-alive took 42.92 s, with 0.01 s reported model-load time, 61 prompt tokens, 24 output tokens and approximately 2.36 generated tokens/s.
- Prompts and token counts were not identical, so these wall-clock measurements are not a valid apples-to-apples speedup claim.
- The model remained visible in /api/ps after the keep-alive request, with a future expiry. Inference throughput remains the main bottleneck on this hardware; keep-alive avoids repeated unload/reload cost but does not increase tokens per second by itself.

## Validation
- Desktop tests: 105 total, 0 failures, 2 skipped.
- Android unit tests: 6 total, 0 failures, 0 skipped.
- Android compile and debug APK: successful.
- Windows desktop runtime image and MSI packaging: successful.
- Windows MSI: desktop/build/compose/binaries/main/msi/StomperBTC-1.0.0.msi (123.8 MB).
- Android debug APK: app/build/outputs/apk/debug/app-debug.apk (196 MB).
- The MSI icon source was the existing Android launcher foreground image; a 256px ICO was generated at desktop/src/main/resources/StomperBTC.ico.
- These are validation builds, not a production release. No stable release was replaced.
