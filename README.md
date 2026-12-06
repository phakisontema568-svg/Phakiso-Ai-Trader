# Phakiso AI Trader Advanced — Android starter

Broker-independent signal scanner using a replaceable market-data adapter.

## Features in this build
- Multi-symbol scanner (user-entered symbols)
- D1/H4/H1/M15/M5 candle collection
- EMA20/EMA50, RSI(14), ATR(14), MACD, recent structure break
- Multi-timeframe score and BUY/SELL/WAIT output
- Entry, ATR-based stop, three targets, explanations
- Android app and GitHub Actions APK workflow
- Twelve Data adapter as an initial data source; signal engine is provider-independent

## Build
Upload project contents to a new GitHub repo. Enable Actions, run **Build Phakiso AI Trader APK**, then download the `Phakiso-AI-Trader-APK` artifact from the workflow run.

## Data provider
Get a Twelve Data API key and enter it inside the app. API symbol coverage, real-time entitlement, and request limits depend on the provider plan. Change the symbol list to provider-supported symbols. Never commit API keys to GitHub.

## Important honest limitations
This is an advanced **first implementation**, not a profitable/validated trading system and not a finished production-grade always-on app. It currently scans manually, does not place trades, and does not yet include scheduled background scans, push notifications, persistent signal journal, backtesting, economic calendar/news filters, order-block/FVG detection, or broker-specific spread/contract conversion. These require additional implementation and testing. Signals are probabilistic; validate with historical testing and demo trading.
