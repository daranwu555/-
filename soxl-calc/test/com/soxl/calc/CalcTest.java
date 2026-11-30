package com.soxl.calc;

/** 不需 Android 的單元測試：./test.sh 執行。 */
public class CalcTest {
    private static int failures;

    private static void eq(String name, double expected, double actual, double tol) {
        boolean ok = Double.isNaN(expected) ? Double.isNaN(actual) : Math.abs(expected - actual) <= tol;
        System.out.println((ok ? "  ok   " : "  FAIL ") + name + (ok ? "" : " expected " + expected + " got " + actual));
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        // 推算價
        eq("SOXX +2% → SOXL ×1.06", 31.8, Calc.project(30, 3, 0.02), 1e-9);
        eq("SOXX −2% → USD ×0.96", 38.4, Calc.project(40, 2, -0.02), 1e-9);
        eq("跌幅上限 −100%", 0, Calc.project(30, 3, -0.5), 1e-9);
        eq("漲跌幅", 0.02, Calc.change(250, 255), 1e-12);
        eq("昨收無效時漲跌幅為 NaN", Double.NaN, Calc.change(0, 255), 0);
        eq("預估無效時漲跌幅為 NaN", Double.NaN, Calc.change(250, Double.NaN), 0);
        // 預算與股數
        eq("台幣換美金", 1000, Calc.budgetUsd(32900, true, 32.9), 1e-9);
        eq("美金直接使用", 500, Calc.budgetUsd(500, false, Double.NaN), 0);
        eq("缺匯率", Double.NaN, Calc.budgetUsd(32900, true, Double.NaN), 0);
        eq("缺金額", Double.NaN, Calc.budgetUsd(0, false, 32.9), 0);
        eq("整股無條件捨去", 33, Calc.shares(1000, 30), 0);
        eq("剛好整除不被浮點誤差少算", 3, Calc.shares(0.3, 0.1), 0);
        eq("無預算回傳 −1", -1, Calc.shares(Double.NaN, 30), 0);
        // 微調
        eq("從昨收 +0.5%", 251.25, Calc.step(250, Double.NaN, 0.005), 1e-9);
        eq("從目前預估再 −0.5%", 253.75, Calc.step(250, 255, -0.005), 1e-9);
        eq("最低 0.01", 0.01, Calc.step(1, 0.001, -0.5), 1e-12);
        // 統計：y = 3x 完全相關時倍數 3、相關度 1、3× 誤差 0
        double[] x = new double[40], y3 = new double[40], y2 = new double[40];
        java.util.Random rnd = new java.util.Random(1);
        for (int i = 0; i < x.length; i++) {
            x[i] = rnd.nextGaussian() * 0.03;
            y3[i] = 3 * x[i];
            y2[i] = 1.8 * x[i] + rnd.nextGaussian() * 0.01;
        }
        Stats s = Stats.compute(x, y3, y2);
        eq("完全相關倍數", 3, s.betaSoxl, 1e-9);
        eq("完全相關相關度", 1, s.r2Soxl, 1e-9);
        eq("完全相關 3× 誤差", 0, s.errSoxlNominal, 1e-12);
        eq("帶雜訊倍數接近 1.8", 1.8, s.betaUsd, 0.1);
        eq("帶雜訊相關度 < 1", 1, Math.min(s.r2Usd, 1) < 1 ? 1 : 0, 0);
        eq("迴歸倍數誤差不大於固定 2×", 1, s.errUsdBeta <= s.errUsdNominal + 1e-12 ? 1 : 0, 0);
        eq("SOXX 標準差", Math.sqrt(Stats.cov(x, x)), s.sigmaSoxx, 1e-12);
        eq("道瓊波動 = USD 波動 ÷ 2", Math.sqrt(Stats.cov(y2, y2)) / 2, s.sigmaDj, 1e-12);
        System.out.println(failures == 0 ? "全部通過" : failures + " 項失敗");
        System.exit(failures == 0 ? 0 : 1);
    }
}
