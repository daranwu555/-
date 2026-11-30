# 畫面渲染

用 [Paparazzi](https://github.com/cashapp/paparazzi) 在電腦上渲染 App 版面（深色與淺色、推算與分析頁），不需要手機或模擬器。

```bash
echo "sdk.dir=$ANDROID_HOME" > local.properties
gradle recordPaparazziDebug
```

截圖輸出到 `src/test/snapshots/images/`。需要 JDK 17 以上、Android SDK platform 34 與網路（下載 Gradle 外掛與 layoutlib）。
