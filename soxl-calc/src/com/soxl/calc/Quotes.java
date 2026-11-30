package com.soxl.calc;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/** 報價：昨收與匯率取自 TradingView，即時價取自 Yahoo Finance。 */
final class Quotes {
    double soxx, soxl, dj, usd, usdTwd = Double.NaN;
    /** 昨收所屬日期，例如「11/27」；開盤中為前一交易日。 */
    String baseDate;
    /** 即時價；休市或取不到時為 null。 */
    Live soxxLive, djLive;

    static final class Live {
        final double price;
        final String session;
        final long time;

        Live(double price, String session, long time) {
            this.price = price;
            this.session = session;
            this.time = time;
        }
    }

    private static final String SCAN_URL = "https://scanner.tradingview.com/global/scan";
    private static final String SCAN_BODY = "{\"symbols\":{\"tickers\":[\"NASDAQ:SOXX\",\"AMEX:SOXL\",\"AMEX:USD\",\"DJ:DJUSSC\",\"FX_IDC:USDTWD\"]},\"columns\":[\"close\",\"close[1]\",\"current_session\",\"time\"]}";

    static Quotes fetch() throws Exception {
        JSONArray data = new JSONObject(Http.post(SCAN_URL, SCAN_BODY)).getJSONArray("data");
        Quotes q = new Quotes();
        JSONArray soxxRow = null;
        for (int i = 0; i < data.length(); i++) {
            JSONObject row = data.getJSONObject(i);
            String s = row.getString("s");
            JSONArray d = row.getJSONArray("d");
            if (s.endsWith(":USDTWD")) {
                q.usdTwd = d.optDouble(0);
                continue;
            }
            double base = d.getDouble("market".equals(d.optString(2)) ? 1 : 0);
            if (s.endsWith(":SOXX")) { q.soxx = base; soxxRow = d; }
            else if (s.endsWith(":SOXL")) q.soxl = base;
            else if (s.endsWith(":USD")) q.usd = base;
            else if (s.endsWith(":DJUSSC")) q.dj = base;
        }
        if (!(q.soxx > 0 && q.soxl > 0 && q.usd > 0 && q.dj > 0) || soxxRow == null) throw new Exception("missing symbol");
        if ("market".equals(soxxRow.optString(2))) {
            q.baseDate = "前一交易日";
        } else {
            SimpleDateFormat f = new SimpleDateFormat("M/d", Locale.US);
            f.setTimeZone(TimeZone.getTimeZone("America/New_York"));
            q.baseDate = f.format(new Date(soxxRow.getLong(3) * 1000));
        }
        q.soxxLive = live("SOXX");
        q.djLive = live("%5EDJUSSC");
        return q;
    }

    /** 取 Yahoo 一分鐘 K 線（含盤前盤後）的最後一筆；超過 30 分鐘沒有成交視為休市。 */
    static Live live(String symbol) {
        try {
            JSONObject r = new JSONObject(Http.get("https://query1.finance.yahoo.com/v8/finance/chart/" + symbol + "?range=1d&interval=1m&includePrePost=true")).getJSONObject("chart").getJSONArray("result").getJSONObject(0);
            JSONObject regular = r.getJSONObject("meta").getJSONObject("currentTradingPeriod").getJSONObject("regular");
            JSONArray ts = r.getJSONArray("timestamp");
            JSONArray close = r.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close");
            for (int i = ts.length() - 1; i >= 0; i--) {
                if (close.isNull(i)) continue;
                long t = ts.getLong(i);
                if (System.currentTimeMillis() / 1000 - t > 30 * 60) return null;
                String session = t < regular.getLong("start") ? "盤前價" : t >= regular.getLong("end") ? "盤後價" : "現價";
                return new Live(close.getDouble(i), session, t);
            }
        } catch (Exception ignored) {
            // 即時價只是輔助，取不到就不顯示按鈕。
        }
        return null;
    }
}
