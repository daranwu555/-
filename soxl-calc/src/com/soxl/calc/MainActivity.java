package com.soxl.calc;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.EditText;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/** 負責儲存設定與背景下載，畫面邏輯在 {@link Ui}。 */
public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private Ui ui;
    private boolean fetchingQuotes, fetchingStats;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        prefs = getSharedPreferences("soxl", MODE_PRIVATE);
        ui = new Ui(findViewById(R.id.scroll));
        if (state == null) {
            for (Map.Entry<String, EditText> e : ui.fields.entrySet()) e.getValue().setText(prefs.getString(e.getKey(), ""));
            ui.setRate(prefs.getString("rate", ""), null);
        }
        ui.twd = prefs.getBoolean("twd", true);
        ui.range95 = prefs.getBoolean("range95", false);
        ui.useBeta = prefs.getBoolean("useBeta", true);
        ui.rateManual = prefs.getBoolean("rateManual", false);
        ui.statsTab = state != null && state.getBoolean("statsTab");
        ui.setStats(Stats.load(prefs));
        ui.refreshAll();
        ui.onRefresh = () -> {
            ui.rateManual = false;
            fetchQuotes();
            fetchStats();
        };
        fetchQuotes();
        fetchStats();
    }

    @Override
    protected void onPause() {
        super.onPause();
        SharedPreferences.Editor e = prefs.edit();
        for (Map.Entry<String, EditText> f : ui.fields.entrySet()) e.putString(f.getKey(), f.getValue().getText().toString());
        e.putString("rate", ui.rate.getText().toString()).putBoolean("twd", ui.twd).putBoolean("range95", ui.range95).putBoolean("useBeta", ui.useBeta).putBoolean("rateManual", ui.rateManual).apply();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("statsTab", ui.statsTab);
    }

    private void fetchQuotes() {
        if (fetchingQuotes) return;
        fetchingQuotes = true;
        ui.setStatus("正在取得報價…");
        new Thread(() -> {
            try {
                Quotes q = Quotes.fetch();
                runOnUiThread(() -> { fetchingQuotes = false; applyQuotes(q); });
            } catch (Exception e) {
                runOnUiThread(() -> { fetchingQuotes = false; ui.setStatus("取得報價失敗 · 可手動輸入昨收"); });
            }
        }).start();
    }

    private void applyQuotes(Quotes q) {
        applyBase("fetchedSoxx", q.soxx, ui.soxxPrev, ui.soxxEst);
        applyBase("fetchedDj", q.dj, ui.djPrev, ui.djEst);
        ui.soxlPrev.setText(String.format(Locale.US, "%.2f", q.soxl));
        ui.usdPrev.setText(String.format(Locale.US, "%.2f", q.usd));
        if (q.usdTwd > 0 && !ui.rateManual) ui.setRate(String.format(Locale.US, "%.3f", q.usdTwd), "最新 · 1 美金兌台幣");
        ui.setLive(q.soxxLive, q.djLive);
        String time = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        ui.setStatus("昨收 " + q.baseDate + " · " + time + " 更新");
    }

    /** 填入昨收；昨收換了一天就清掉舊的預估值。 */
    private void applyBase(String key, double value, EditText prev, EditText est) {
        String v = String.format(Locale.US, "%.2f", value);
        if (!v.equals(prefs.getString(key, v))) est.setText("");
        prefs.edit().putString(key, v).apply();
        prev.setText(v);
    }

    private void fetchStats() {
        if (fetchingStats) return;
        fetchingStats = true;
        new Thread(() -> {
            try {
                Stats s = Stats.fetch();
                s.save(prefs);
                runOnUiThread(() -> { fetchingStats = false; ui.setStats(s); });
            } catch (Exception e) {
                runOnUiThread(() -> { fetchingStats = false; ui.setStatsError("無法下載歷史資料，請確認網路後按右上角更新。"); });
            }
        }).start();
    }
}
