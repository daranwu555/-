package com.soxl.calc;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** 以 Yahoo Finance 日線計算實際倍數、每日波動與推算誤差。 */
final class Stats {
    static final int WINDOW = 60;
    double betaSoxl, r2Soxl, betaUsd, r2Usd, sigmaSoxx, sigmaDj;
    /** 近 WINDOW 日、以實際 SOXX 收盤推算時的平均絕對誤差（ETF 漲跌幅的百分點）。 */
    double errSoxlNominal, errSoxlBeta, errUsdNominal, errUsdBeta;
    String asOf;

    /** 依每日漲跌計算；三個陣列長度相同、按日期排序。 */
    static Stats compute(double[] soxx, double[] soxl, double[] usd) {
        int n = soxx.length;
        if (n < 10 || soxl.length != n || usd.length != n) throw new IllegalArgumentException("need at least 10 aligned returns");
        Stats s = new Stats();
        double vx = cov(soxx, soxx);
        s.betaSoxl = cov(soxl, soxx) / vx;
        s.r2Soxl = sq(cov(soxl, soxx)) / (vx * cov(soxl, soxl));
        s.betaUsd = cov(usd, soxx) / vx;
        s.r2Usd = sq(cov(usd, soxx)) / (vx * cov(usd, usd));
        s.sigmaSoxx = Math.sqrt(vx);
        // 道瓊美國半導體指數沒有公開的歷史日線；USD 是它的兩倍，故以 USD 波動 ÷ 2 估算。
        s.sigmaDj = Math.sqrt(cov(usd, usd)) / 2;
        s.errSoxlNominal = meanAbsError(soxl, soxx, 3);
        s.errSoxlBeta = meanAbsError(soxl, soxx, s.betaSoxl);
        s.errUsdNominal = meanAbsError(usd, soxx, 2);
        s.errUsdBeta = meanAbsError(usd, soxx, s.betaUsd);
        return s;
    }

    private static double meanAbsError(double[] actual, double[] underlying, double leverage) {
        double sum = 0;
        for (int i = 0; i < actual.length; i++) sum += Math.abs(actual[i] - Calc.leveragedReturn(leverage, underlying[i]));
        return sum / actual.length;
    }

    private static double sq(double v) {
        return v * v;
    }

    /** 樣本共變異數。 */
    static double cov(double[] a, double[] b) {
        double ma = 0, mb = 0;
        for (int i = 0; i < a.length; i++) { ma += a[i]; mb += b[i]; }
        ma /= a.length;
        mb /= b.length;
        double s = 0;
        for (int i = 0; i < a.length; i++) s += (a[i] - ma) * (b[i] - mb);
        return s / (a.length - 1);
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
        Stats s = compute(x, yl, yu);
        java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        c.setTimeInMillis(days.get(days.size() - 1) * 86400000L);
        s.asOf = String.format(Locale.US, "%d/%d", c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH));
        return s;
    }

    /** 回傳「紐約當地日期序號 → 收盤價」；盤中尚未收盤的當日 K 棒會被剔除。 */
    private static TreeMap<Integer, Double> closes(String symbol) throws Exception {
        JSONObject r = new JSONObject(Http.get("https://query1.finance.yahoo.com/v8/finance/chart/" + symbol + "?range=6mo&interval=1d")).getJSONObject("chart").getJSONArray("result").getJSONObject(0);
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

    private static final String[] FIELDS = {"betaSoxl", "r2Soxl", "betaUsd", "r2Usd", "sigmaSoxx", "sigmaDj", "errSoxlNominal", "errSoxlBeta", "errUsdNominal", "errUsdBeta"};

    private double[] values() {
        return new double[] {betaSoxl, r2Soxl, betaUsd, r2Usd, sigmaSoxx, sigmaDj, errSoxlNominal, errSoxlBeta, errUsdNominal, errUsdBeta};
    }

    static Stats load(SharedPreferences p) {
        if (!p.contains("st2_asOf")) return null;
        double[] v = new double[FIELDS.length];
        for (int i = 0; i < v.length; i++) v[i] = Double.longBitsToDouble(p.getLong("st2_" + FIELDS[i], 0));
        Stats s = new Stats();
        s.betaSoxl = v[0];
        s.r2Soxl = v[1];
        s.betaUsd = v[2];
        s.r2Usd = v[3];
        s.sigmaSoxx = v[4];
        s.sigmaDj = v[5];
        s.errSoxlNominal = v[6];
        s.errSoxlBeta = v[7];
        s.errUsdNominal = v[8];
        s.errUsdBeta = v[9];
        s.asOf = p.getString("st2_asOf", "");
        return s;
    }

    void save(SharedPreferences p) {
        SharedPreferences.Editor e = p.edit();
        double[] v = values();
        for (int i = 0; i < v.length; i++) e.putLong("st2_" + FIELDS[i], Double.doubleToLongBits(v[i]));
        e.putString("st2_asOf", asOf).apply();
    }
}
