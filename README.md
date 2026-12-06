# Leverage Practice (Android)

Practice crypto leverage trading with live prices and pretend money. Includes the chart, trading, Claude's analysis, and the Make Me Money bot. Stop losses, take profits, limit orders, liquidations and the bot keep running in the background with your phone locked, and you get notifications when something happens.

## Install

1. On your Android phone, download the latest app:
   **[LeveragePractice.apk](https://github.com/Samsquanch-Bin/leverage-practice-app/releases/latest/download/LeveragePractice.apk)**
2. Open the downloaded file. If Android asks, allow your browser to **install unknown apps**, then tap **Install**.
3. Open **Leverage Practice** and allow notifications.
4. Tap **Allow** on the "Allow background running" card, then choose **Allow**. This lets it keep trading while your phone is locked.

To update, download and install the newest APK the same way. Your account is kept.

## Moving your account from the browser version

In the browser version tap **Backup**, then **Copy code**. In the app tap **Backup**, paste the code under **Restore**, and tap **Restore**.

## How it works

- `app/src/main/assets/index.html` is the whole app (UI, trading engine, analysis, bot). It also works on its own in any browser.
- `TradingService` is a foreground service that keeps the app alive while there's a bot run, open position or limit order, and calls the page every few seconds so everything keeps ticking with the screen off.
- Every push to `main` builds a signed APK with GitHub Actions and publishes it under Releases.

Practice only. No real money, not financial advice.
