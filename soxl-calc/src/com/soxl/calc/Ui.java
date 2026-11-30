package com.soxl.calc;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** 畫面控制：只負責顯示與互動，不碰網路與儲存，可直接拿版面來渲染測試。 */
final class Ui {
    /** 會被記住的輸入欄位，鍵值即偏好設定名稱。 */
    final Map<String, EditText> fields = new LinkedHashMap<>();
    final EditText soxxPrev, soxlPrev, djPrev, usdPrev, soxxEst, djEst, amount, rate;
    boolean twd = true, range95, useBeta = true, statsTab, rateManual;
    Runnable onRefresh = () -> {};

    private final Context ctx;
    private final View pageCalc, pageStats, rateRow, hint;
    private final TextView status, tabCalc, tabStats, curTwd, curUsd, rateInfo, rng1, rng2;
    private final TextView result, soxlChg, soxlShares, soxlLev, resultUsdSoxx, usdSoxxChg, usdSoxxShares, usdSoxxCap, resultUsd, usdChg, usdShares;
    private final TextView soxxChg, djChg, soxxLive, djLive, rangeNote, betaNote, rowSoxlSub;
    private final TextView betaSoxl, r2Soxl, betaUsd, r2Usd, betaDj, r2Dj;
    private final TextView vSoxxLo, vSoxxHi, vSoxlLo, vSoxlHi, vUsdSLo, vUsdSHi, vDjLo, vDjHi, vUsdDLo, vUsdDHi;
    private final Switch useBetaSwitch;
    private Stats stats;
    private boolean settingRate;
    private double soxxLo = Double.NaN, soxxHi = Double.NaN, djLo = Double.NaN, djHi = Double.NaN;

    @SuppressWarnings("unchecked")
    private <T extends View> T find(View root, int id) {
        return (T) root.findViewById(id);
    }

    Ui(View root) {
        ctx = root.getContext();
        pageCalc = find(root, R.id.pageCalc);
        pageStats = find(root, R.id.pageStats);
        rateRow = find(root, R.id.rateRow);
        hint = find(root, R.id.hint);
        status = find(root, R.id.status);
        tabCalc = find(root, R.id.tabCalc);
        tabStats = find(root, R.id.tabStats);
        curTwd = find(root, R.id.curTwd);
        curUsd = find(root, R.id.curUsd);
        rateInfo = find(root, R.id.rateInfo);
        rng1 = find(root, R.id.rng1);
        rng2 = find(root, R.id.rng2);
        result = find(root, R.id.result);
        soxlChg = find(root, R.id.soxlChg);
        soxlShares = find(root, R.id.soxlShares);
        soxlLev = find(root, R.id.soxlLev);
        resultUsdSoxx = find(root, R.id.resultUsdSoxx);
        usdSoxxChg = find(root, R.id.usdSoxxChg);
        usdSoxxShares = find(root, R.id.usdSoxxShares);
        usdSoxxCap = find(root, R.id.usdSoxxCap);
        resultUsd = find(root, R.id.resultUsd);
        usdChg = find(root, R.id.usdChg);
        usdShares = find(root, R.id.usdShares);
        soxxChg = find(root, R.id.soxxChg);
        djChg = find(root, R.id.djChg);
        soxxLive = find(root, R.id.soxxLive);
        djLive = find(root, R.id.djLive);
        rangeNote = find(root, R.id.rangeNote);
        betaNote = find(root, R.id.betaNote);
        rowSoxlSub = find(root, R.id.rowSoxlSub);
        betaSoxl = find(root, R.id.betaSoxl);
        r2Soxl = find(root, R.id.r2Soxl);
        betaUsd = find(root, R.id.betaUsd);
        r2Usd = find(root, R.id.r2Usd);
        betaDj = find(root, R.id.betaDj);
        r2Dj = find(root, R.id.r2Dj);
        vSoxxLo = find(root, R.id.vSoxxLo);
        vSoxxHi = find(root, R.id.vSoxxHi);
        vSoxlLo = find(root, R.id.vSoxlLo);
        vSoxlHi = find(root, R.id.vSoxlHi);
        vUsdSLo = find(root, R.id.vUsdSLo);
        vUsdSHi = find(root, R.id.vUsdSHi);
        vDjLo = find(root, R.id.vDjLo);
        vDjHi = find(root, R.id.vDjHi);
        vUsdDLo = find(root, R.id.vUsdDLo);
        vUsdDHi = find(root, R.id.vUsdDHi);
        useBetaSwitch = find(root, R.id.useBeta);
        fields.put("soxxPrev", soxxPrev = find(root, R.id.soxxPrev));
        fields.put("soxlPrev", soxlPrev = find(root, R.id.soxlPrev));
        fields.put("djPrev", djPrev = find(root, R.id.djPrev));
        fields.put("usdPrev", usdPrev = find(root, R.id.usdPrev));
        fields.put("soxxEst", soxxEst = find(root, R.id.soxxEst));
        fields.put("djEst", djEst = find(root, R.id.djEst));
        fields.put("amount", amount = find(root, R.id.amount));
        rate = find(root, R.id.rate);

        TextWatcher w = watcher(this::calc);
        for (EditText e : fields.values()) e.addTextChangedListener(w);
        rate.addTextChangedListener(watcher(() -> {
            if (!settingRate && rate.hasFocus()) {
                rateManual = true;
                rateInfo.setText("自訂 · 1 美金兌台幣");
            }
            calc();
        }));
        find(root, R.id.refresh).setOnClickListener(v -> onRefresh.run());
        tabCalc.setOnClickListener(v -> setTab(false));
        tabStats.setOnClickListener(v -> setTab(true));
        curTwd.setOnClickListener(v -> setCurrency(true));
        curUsd.setOnClickListener(v -> setCurrency(false));
        rng1.setOnClickListener(v -> setRange(false));
        rng2.setOnClickListener(v -> setRange(true));
        find(root, R.id.soxxMinus).setOnClickListener(v -> step(soxxPrev, soxxEst, -0.005));
        find(root, R.id.soxxPlus).setOnClickListener(v -> step(soxxPrev, soxxEst, 0.005));
        find(root, R.id.djMinus).setOnClickListener(v -> step(djPrev, djEst, -0.005));
        find(root, R.id.djPlus).setOnClickListener(v -> step(djPrev, djEst, 0.005));
        find(root, R.id.applyLo).setOnClickListener(v -> applyScenario(soxxLo, djLo));
        find(root, R.id.applyHi).setOnClickListener(v -> applyScenario(soxxHi, djHi));
        useBetaSwitch.setOnCheckedChangeListener((b, on) -> { useBeta = on; calc(); });
    }

    private static TextWatcher watcher(Runnable r) {
        return new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable e) { r.run(); }
        };
    }

    /** 依目前的狀態旗標重繪全部畫面。 */
    void refreshAll() {
        useBetaSwitch.setChecked(useBeta);
        if (rateManual) rateInfo.setText("自訂 · 1 美金兌台幣");
        setTab(statsTab);
        setCurrency(twd);
        setRange(range95);
        showStats();
    }

    void setTab(boolean showStats) {
        statsTab = showStats;
        segment(tabCalc, tabStats, showStats);
        pageCalc.setVisibility(showStats ? View.GONE : View.VISIBLE);
        pageStats.setVisibility(showStats ? View.VISIBLE : View.GONE);
    }

    void setCurrency(boolean useTwd) {
        twd = useTwd;
        segment(curTwd, curUsd, !useTwd);
        rateRow.setVisibility(useTwd ? View.VISIBLE : View.GONE);
        calc();
    }

    void setRange(boolean wide) {
        range95 = wide;
        segment(rng1, rng2, wide);
        calc();
    }

    private static void segment(TextView first, TextView second, boolean secondOn) {
        first.setBackgroundResource(secondOn ? 0 : R.drawable.seg_on);
        second.setBackgroundResource(secondOn ? R.drawable.seg_on : 0);
    }

    void setStatus(String text) {
        status.setText(text);
    }

    void setRate(String value, String label) {
        settingRate = true;
        rate.setText(value);
        settingRate = false;
        if (label != null) rateInfo.setText(label);
        calc();
    }

    void setLive(Quotes.Live soxx, Quotes.Live dj) {
        liveChip(soxxLive, soxxEst, soxx);
        liveChip(djLive, djEst, dj);
    }

    private void liveChip(TextView chip, EditText est, Quotes.Live live) {
        if (live == null || !(live.price > 0)) {
            chip.setVisibility(View.GONE);
            return;
        }
        chip.setText("帶入" + live.session + " " + money(live.price));
        chip.setOnClickListener(v -> setEst(est, live.price));
        chip.setVisibility(View.VISIBLE);
    }

    void setStats(Stats s) {
        stats = s;
        showStats();
    }

    void setStatsError(String message) {
        if (stats == null) rangeNote.setText(message);
    }

    static double num(EditText e) {
        try { return Double.parseDouble(e.getText().toString().trim()); } catch (NumberFormatException ex) { return Double.NaN; }
    }

    static String money(double v) {
        return String.format(Locale.US, "%,.2f", v);
    }

    private static String pct(double r) {
        return String.format(Locale.US, "%+.2f%%", r * 100);
    }

    private static void setEst(EditText est, double v) {
        est.setText(String.format(Locale.US, "%.2f", v));
        est.setSelection(est.getText().length());
    }

    private void step(EditText prev, EditText est, double pct) {
        double a = num(prev);
        if (a > 0) setEst(est, Calc.step(a, num(est), pct));
    }

    private void applyScenario(double soxx, double dj) {
        if (soxx > 0) setEst(soxxEst, soxx);
        if (dj > 0) setEst(djEst, dj);
        setTab(false);
    }

    private int color(int id) {
        return ctx.getColor(id);
    }

    double levSoxl() {
        return useBeta && stats != null ? stats.betaSoxl : 3;
    }

    double levUsdSoxx() {
        return useBeta && stats != null ? stats.betaUsd : 2;
    }

    void calc() {
        double rSoxx = Calc.change(num(soxxPrev), num(soxxEst));
        double rDj = Calc.change(num(djPrev), num(djEst));
        label(soxxChg, rSoxx);
        label(djChg, rDj);
        double budget = Calc.budgetUsd(num(amount), twd, num(rate));
        boolean cal = useBeta && stats != null;
        String soxlLevText = cal ? String.format(Locale.US, "%.2f× 實際倍數", levSoxl()) : "3× 槓桿";
        soxlLev.setText(soxlLevText);
        rowSoxlSub.setText(soxlLevText);
        usdSoxxCap.setText(cal ? String.format(Locale.US, "以 SOXX 推算 · %.2f×", levUsdSoxx()) : "以 SOXX 推算");
        result(result, soxlChg, soxlShares, num(soxlPrev), levSoxl(), rSoxx, budget);
        result(resultUsdSoxx, usdSoxxChg, usdSoxxShares, num(usdPrev), levUsdSoxx(), rSoxx, budget);
        result(resultUsd, usdChg, usdShares, num(usdPrev), 2, rDj, budget);
        hint.setVisibility(Double.isNaN(rSoxx) && Double.isNaN(rDj) ? View.VISIBLE : View.GONE);
        updateRange(budget);
    }

    private void label(TextView t, double r) {
        t.setText(Double.isNaN(r) ? "預估價" : pct(r));
        t.setTextColor(color(r > 0 ? R.color.up : r < 0 ? R.color.down : R.color.sub));
    }

    private static String sharesText(long n) {
        return n < 0 ? "" : String.format(Locale.US, "可買 %,d 股", n);
    }

    private void result(TextView price, TextView pill, TextView shares, double prev, double lev, double r, double budget) {
        if (Double.isNaN(r) || !(prev > 0)) {
            price.setText("—");
            pill.setVisibility(View.INVISIBLE);
            shares.setText("");
            return;
        }
        double v = Calc.project(prev, lev, r);
        price.setText(money(v));
        pill.setText(String.format(Locale.US, "%s  %+.2f", pct(Calc.leveragedReturn(lev, r)), v - prev));
        pill.setBackgroundTintList(ColorStateList.valueOf(color(r > 0 ? R.color.up : r < 0 ? R.color.down : R.color.flat)));
        pill.setVisibility(View.VISIBLE);
        shares.setText(sharesText(Calc.shares(budget, v)));
    }

    /** 價格在上、說明在下的兩行文字。 */
    private CharSequence cell(String main, String sub, int subColor) {
        SpannableStringBuilder b = new SpannableStringBuilder(main);
        int start = b.length();
        b.append("\n").append(sub);
        b.setSpan(new RelativeSizeSpan(0.76f), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setSpan(new ForegroundColorSpan(subColor), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setSpan(new StyleSpan(Typeface.NORMAL), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }

    private void updateRange(double budget) {
        soxxLo = soxxHi = djLo = djHi = Double.NaN;
        for (TextView t : new TextView[] {vSoxxLo, vSoxxHi, vSoxlLo, vSoxlHi, vUsdSLo, vUsdSHi, vDjLo, vDjHi, vUsdDLo, vUsdDHi}) t.setText("—");
        if (stats == null) return;
        double z = range95 ? 1.96 : 1.0;
        double rs = z * stats.sigmaSoxx, rd = z * stats.sigmaDj;
        double a = num(soxxPrev), d = num(djPrev);
        if (a > 0) {
            soxxLo = a * (1 - rs);
            soxxHi = a * (1 + rs);
            vSoxxLo.setText(cell(money(soxxLo), pct(-rs), color(R.color.down)));
            vSoxxHi.setText(cell(money(soxxHi), pct(rs), color(R.color.up)));
            etfCell(vSoxlLo, num(soxlPrev), levSoxl(), -rs, budget);
            etfCell(vSoxlHi, num(soxlPrev), levSoxl(), rs, budget);
            etfCell(vUsdSLo, num(usdPrev), levUsdSoxx(), -rs, budget);
            etfCell(vUsdSHi, num(usdPrev), levUsdSoxx(), rs, budget);
        }
        if (d > 0) {
            djLo = d * (1 - rd);
            djHi = d * (1 + rd);
            vDjLo.setText(cell(money(djLo), pct(-rd), color(R.color.down)));
            vDjHi.setText(cell(money(djHi), pct(rd), color(R.color.up)));
            etfCell(vUsdDLo, num(usdPrev), 2, -rd, budget);
            etfCell(vUsdDHi, num(usdPrev), 2, rd, budget);
        }
    }

    private void etfCell(TextView t, double prev, double lev, double r, double budget) {
        if (!(prev > 0)) return;
        double v = Calc.project(prev, lev, r);
        long n = Calc.shares(budget, v);
        String sub = n >= 0 ? String.format(Locale.US, "%,d 股", n) : pct(Calc.leveragedReturn(lev, r));
        t.setText(cell(money(v), sub, color(r < 0 ? R.color.down : R.color.up)));
    }

    private void showStats() {
        betaDj.setText("2.00×");
        r2Dj.setText("設計倍數，指數無歷史資料可驗證");
        if (stats == null) {
            calc();
            return;
        }
        betaSoxl.setText(String.format(Locale.US, "%.2f×", stats.betaSoxl));
        r2Soxl.setText(String.format(Locale.US, "相關度 %.1f%% · 誤差 %.2f%%（3× 時 %.2f%%）", stats.r2Soxl * 100, stats.errSoxlBeta * 100, stats.errSoxlNominal * 100));
        betaUsd.setText(String.format(Locale.US, "%.2f×", stats.betaUsd));
        r2Usd.setText(String.format(Locale.US, "相關度 %.1f%% · 誤差 %.2f%%（2× 時 %.2f%%）", stats.r2Usd * 100, stats.errUsdBeta * 100, stats.errUsdNominal * 100));
        rangeNote.setText(String.format(Locale.US, "依近 %d 個交易日的每日波動估算（SOXX 一日標準差 %.2f%%）。「一般」約 68%% 的交易日漲跌落在此範圍內，「極端」約 95%%。道瓊指數沒有公開歷史資料，以 USD 波動 ÷ 2 估算。", Stats.WINDOW, stats.sigmaSoxx * 100));
        betaNote.setText(String.format(Locale.US, "Yahoo Finance 日線%s · 近 %d 個交易日。誤差是用當天實際的 SOXX 漲跌去推算 ETF，與 ETF 實際漲跌的平均差距（百分點）；不含你預估 SOXX 本身的誤差。倍數會隨時間變動。", stats.asOf == null || stats.asOf.isEmpty() ? "" : " · 截至 " + stats.asOf, Stats.WINDOW));
        calc();
    }
}
