package com.soxl.calc

import android.view.View
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.ide.common.rendering.api.SessionParams
import com.android.resources.NightMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class RenderTest(private val night: Boolean) {
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "night={0}")
        fun params() = listOf(true, false)
    }

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(nightMode = if (night) NightMode.NIGHT else NightMode.NOTNIGHT, softButtons = false),
        theme = "AppTheme",
        renderingMode = SessionParams.RenderingMode.V_SCROLL,
        maxPercentDifference = 100.0,
    )

    private fun screen(fillEstimates: Boolean): Pair<View, Ui> {
        val root = paparazzi.inflate<View>(R.layout.main)
        val ui = Ui(root)
        ui.soxxPrev.setText("134.07")
        ui.soxlPrev.setText("36.57")
        ui.djPrev.setText("28864.71")
        ui.usdPrev.setText("41.88")
        if (fillEstimates) {
            ui.soxxEst.setText("138.49")
            ui.djEst.setText("29564.36")
            ui.amount.setText("100000")
        }
        ui.setRate("32.841", "最新 · 1 美金兌台幣")
        ui.setStats(Stats.compute(
            doubleArrayOf(0.02, -0.031, 0.045, -0.012, 0.008, -0.05, 0.061, -0.02, 0.013, 0.004, -0.044, 0.03),
            doubleArrayOf(0.0601, -0.093, 0.1352, -0.036, 0.0238, -0.151, 0.183, -0.06, 0.039, 0.012, -0.132, 0.091),
            doubleArrayOf(0.035, -0.06, 0.08, -0.03, 0.02, -0.09, 0.1, -0.035, 0.03, 0.01, -0.08, 0.05),
        ))
        ui.setLive(Quotes.Live(138.49, "現價", 0), Quotes.Live(29564.36, "現價", 0))
        ui.setStatus("昨收 11/27 · 21:05 更新")
        ui.refreshAll()
        return root to ui
    }

    @Test fun calcFilled() { val (v, _) = screen(true); paparazzi.snapshot(v) }
    @Test fun calcEmpty() { val (v, _) = screen(false); paparazzi.snapshot(v) }
    @Test fun statsTab() { val (v, ui) = screen(true); ui.setTab(true); paparazzi.snapshot(v) }
    @Test fun statsUsd() { val (v, ui) = screen(true); ui.setCurrency(false); ui.amount.setText("3000"); ui.setTab(true); ui.setRange(true); paparazzi.snapshot(v) }
}
