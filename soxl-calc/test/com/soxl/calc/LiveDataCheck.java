package com.soxl.calc;

/** 連線檢查真實資料來源是否仍可用：./test.sh --live 執行。 */
public class LiveDataCheck {
    public static void main(String[] args) throws Exception {
        Quotes q = Quotes.fetch();
        System.out.printf("昨收 %s：SOXX %.2f  SOXL %.2f  道瓊 %.2f  USD %.2f  匯率 %.3f%n", q.baseDate, q.soxx, q.soxl, q.dj, q.usd, q.usdTwd);
        System.out.println("SOXX 即時：" + (q.soxxLive == null ? "休市" : q.soxxLive.session + " " + q.soxxLive.price + "，延遲 " + (System.currentTimeMillis() / 1000 - q.soxxLive.time) + " 秒"));
        System.out.println("道瓊即時：" + (q.djLive == null ? "休市" : q.djLive.session + " " + q.djLive.price + "，延遲 " + (System.currentTimeMillis() / 1000 - q.djLive.time) + " 秒"));
        Stats s = Stats.fetch();
        System.out.printf("統計截至 %s：SOXL %.3f×（誤差 %.2f%% / 3× %.2f%%）  USD %.3f×（誤差 %.2f%% / 2× %.2f%%）  σ %.2f%%%n", s.asOf, s.betaSoxl, s.errSoxlBeta * 100, s.errSoxlNominal * 100, s.betaUsd, s.errUsdBeta * 100, s.errUsdNominal * 100, s.sigmaSoxx * 100);
    }
}
