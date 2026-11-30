package com.soxl.calc;

/** 純計算，不依賴 Android，可在 JVM 上測試。 */
final class Calc {
    private Calc() {}

    /** 槓桿 ETF 推算價：昨收 ×（1 + 倍數 × 標的漲跌幅），跌幅最多 −100%。 */
    static double project(double prev, double leverage, double underlyingReturn) {
        return prev * (1 + leveragedReturn(leverage, underlyingReturn));
    }

    static double leveragedReturn(double leverage, double underlyingReturn) {
        return Math.max(leverage * underlyingReturn, -1);
    }

    /** 標的漲跌幅；任一價格無效時回傳 NaN。 */
    static double change(double prev, double estimate) {
        return prev > 0 && estimate > 0 ? estimate / prev - 1 : Double.NaN;
    }

    /** 可用美金預算；金額或匯率無效時回傳 NaN。 */
    static double budgetUsd(double amount, boolean twd, double usdTwd) {
        if (!(amount > 0)) return Double.NaN;
        if (!twd) return amount;
        return usdTwd > 0 ? amount / usdTwd : Double.NaN;
    }

    /** 可買整股數；無法計算時回傳 −1。 */
    static long shares(double budgetUsd, double price) {
        return budgetUsd > 0 && price > 0 ? (long) Math.floor(budgetUsd / price + 1e-9) : -1;
    }

    /** 以昨收為基準加減一定比例後的價格，最低 0.01。 */
    static double step(double prev, double current, double pct) {
        return Math.max((current > 0 ? current : prev) + prev * pct, 0.01);
    }
}
