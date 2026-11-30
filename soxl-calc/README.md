# SOXL / USD 推算

輸入 SOXX 或道瓊美國半導體指數的預估價，推算 SOXL（3 倍）與 USD（2 倍）的價格，並依投入金額換算可買股數。

## 結構

| 檔案 | 用途 |
|---|---|
| `src/com/soxl/calc/Calc.java` | 推算、預算、股數等純計算 |
| `src/com/soxl/calc/Stats.java` | 近 60 日實際倍數、波動與誤差（Yahoo Finance 日線） |
| `src/com/soxl/calc/Quotes.java` | 昨收與匯率（TradingView）、即時價（Yahoo Finance） |
| `src/com/soxl/calc/Ui.java` | 畫面顯示與互動 |
| `src/com/soxl/calc/MainActivity.java` | 儲存設定、背景下載 |
| `test/` | 不需 Android 的單元測試 |
| `render/` | 用 Paparazzi 渲染畫面截圖 |

## 建置與測試

```bash
./build.sh          # 產生 soxl-calc.apk
./test.sh           # 單元測試
./test.sh --live    # 另外連線檢查資料來源
```

`build.sh` 第一次執行時若沒有 `keystore.jks` 會自動產生新的簽章金鑰。用不同金鑰簽出的 APK 無法覆蓋安裝舊版，所以要延續既有 App，請把保存的金鑰檔放回 `soxl-calc/keystore.jks`（密碼 `android`）。金鑰不可提交到儲存庫。

## 資料來源

TradingView 與 Yahoo Finance 都是非官方介面，可能隨時變動；抓不到時可手動輸入昨收。
