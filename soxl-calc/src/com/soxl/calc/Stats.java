package com.soxl.calc;

import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** 以 Yahoo Finance 日線資料計算實際倍數與每日波動。 */
final class Stats {
    static final int WINDOW = 60;
    double betaSoxl, r2Soxl, betaUsd, r2Usd, sigmaSoxx, sigmaDj;
    String asOf;

    static Stats load(SharedPreferences p) {
        if (!p.contains("st_asOf")) return null;
        Stats s = new Stats();
        s.betaSoxl = p.getFloat("st_betaSoxl", 3);
        s.r2Soxl = p.getFloat("st_r2Soxl", 0);
        s.betaUsd = p.getFloat("st_betaUsd", 2);
        s.r2Usd = p.getFloat("st_r2Usd", 0);
        s.sigmaSoxx = p.getFloat("st_sigmaSoxx", 0);
        s.sigmaDj = p.getFloat("st_sigmaDj", 0);
        s.asOf = p.getString("st_asOf", "");
        return s;
    }

    void save(SharedPreferences p) {
        p.edit().putFloat("st_betaSoxl", (float) betaSoxl).putFloat("st_r2Soxl", (float) r2Soxl).putFloat("st_betaUsd", (float) betaUsd).putFloat("st_r2Usd", (float) r2Usd).putFloat("st_sigmaSoxx", (float) sigmaSoxx).putFloat("st_sigmaDj", (float) sigmaDj).putString("st_asOf", asOf).apply();
    }

    static Stats fetch() throws Exception {
        TreeMap<Integer, Double> soxx = closes("SOXX"), soxl = closes("SOXL"), usd = closes("USD");
        List<Integer> days = new ArrayList<>();
        for (Integer d : soxx.keySet()) if (soxl.containsKey(d) && usd.containsKey(d)) days.add(d);
        if (days.size() < WINDOW + 1) throw new Exception("not enough history");
        days = days.subList(days.size() - WINDOW - 1, days.size());
        double[] x = new double[WINDOW], yl = new double[WINDOW], yu = new double[WINDOW];
        for (int i = 0; i < WINDOW; i++) {
            int a = days.get(i), b = days.get(i + 1);
            x[i] = soxx.get(b) / soxx.get(a) - 1;
            yl[i] = soxl.get(b) / soxl.get(a) - 1;
            yu[i] = usd.get(b) / usd.get(a) - 1;
        }
        Stats s = new Stats();
        s.betaSoxl = cov(yl, x) / cov(x, x);
        s.r2Soxl = cov(yl, x) * cov(yl, x) / (cov(x, x) * cov(yl, yl));
        s.betaUsd = cov(yu, x) / cov(x, x);
        s.r2Usd = cov(yu, x) * cov(yu, x) / (cov(x, x) * cov(yu, yu));
        s.sigmaSoxx = Math.sqrt(cov(x, x));
        // 道瓊美國半導體指數沒有公開的歷史日線，USD 是它的兩倍，故以 USD 波動 ÷ 2 估算。
        s.sigmaDj = Math.sqrt(cov(yu, yu)) / 2;
        int last = days.get(days.size() - 1);
        java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        c.setTimeInMillis(last * 86400000L);
        s.asOf = String.format(Locale.US, "%d/%d", c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH));
        return s;
    }

    /** 樣本共變異數。 */
    private static double cov(double[] a, double[] b) {
        double ma = 0, mb = 0;
        for (int i = 0; i < a.length; i++) { ma += a[i]; mb += b[i]; }
        ma /= a.length;
        mb /= b.length;
        double s = 0;
        for (int i = 0; i < a.length; i++) s += (a[i] - ma) * (b[i] - mb);
        return s / (a.length - 1);
    }

    /** 回傳「紐約當地日期序號 → 收盤價」；盤中尚未收盤的當日 K 棒會被剔除。 */
    private static TreeMap<Integer, Double> closes(String symbol) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL("https://query1.finance.yahoo.com/v8/finance/chart/" + symbol + "?range=6mo&interval=1d").openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0");
        if (conn.getResponseCode() != 200) throw new Exception("HTTP " + conn.getResponseCode());
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (InputStream in = conn.getInputStream()) {
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
        }
        JSONObject r = new JSONObject(buf.toString("UTF-8")).getJSONObject("chart").getJSONArray("result").getJSONObject(0);
        JSONObject meta = r.getJSONObject("meta");
        long offset = meta.getLong("gmtoffset");
        JSONObject regular = meta.getJSONObject("currentTradingPeriod").getJSONObject("regular");
        boolean sessionOpen = meta.getLong("regularMarketTime") < regular.getLong("end");
        JSONArray ts = r.getJSONArray("timestamp");
        JSONArray close = r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");
        TreeMap<Integer, Double> out = new TreeMap<>();
        for (int i = 0; i < ts.length(); i++) {
            if (close.isNull(i)) continue;
            long t = ts.getLong(i);
            if (sessionOpen && t >= regular.getLong("start")) continue;
            out.put((int) Math.floorDiv(t + offset, 86400L), close.getDouble(i));
        }
        return out;
    }
}
