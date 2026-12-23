package com.student.electricity.charts;

import com.student.electricity.config.ThemeManager;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import java.awt.*;
import java.util.List;
import java.util.Map;

/**
 * Factory for Graphite Luxe themed JFreeChart visualizations.
 * Graphite backgrounds, Emerald primary series, Warm Gold secondary series, Ivory labels, Coral Red negative indicators.
 */
public final class ChartFactoryHelper {
    private static final Color[] PIE_PALETTE = {
            ThemeManager.PRIMARY_ACCENT,   // Emerald
            ThemeManager.SECONDARY_ACCENT, // Warm Gold
            ThemeManager.HIGHLIGHT,        // Ivory
            ThemeManager.WARNING,          // Amber
            ThemeManager.DANGER            // Coral Red
    };

    private ChartFactoryHelper() {}

    public static ChartPanel createBarChart(String title, String xLabel, String yLabel, Map<String, ? extends Number> data, Color barColor) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        if (data.isEmpty()) {
            dataset.addValue(0, yLabel, "No Data");
        } else {
            data.forEach((k, v) -> dataset.addValue(v, yLabel, k));
        }

        JFreeChart chart = ChartFactory.createBarChart(
                title, xLabel, yLabel, dataset, PlotOrientation.VERTICAL, false, true, false
        );
        styleCategoryChart(chart, barColor);
        return wrapChart(chart);
    }

    public static ChartPanel createLineChart(String title, String xLabel, String yLabel, Map<String, ? extends Number> data, Color lineColor) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        if (data.isEmpty()) {
            dataset.addValue(0, yLabel, "No Data");
        } else {
            data.forEach((k, v) -> dataset.addValue(v, yLabel, k));
        }

        JFreeChart chart = ChartFactory.createLineChart(
                title, xLabel, yLabel, dataset, PlotOrientation.VERTICAL, false, true, false
        );
        styleCategoryChart(chart, lineColor);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.getRenderer().setSeriesStroke(0, new BasicStroke(2.8f));
        return wrapChart(chart);
    }

    public static ChartPanel createPieChart(String title, Map<String, ? extends Number> data) {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        if (data.isEmpty()) {
            dataset.setValue("No Data", 1);
        } else {
            data.forEach(dataset::setValue);
        }

        JFreeChart chart = ChartFactory.createPieChart(title, dataset, true, true, false);
        stylePieChart(chart, dataset.getKeys());
        return wrapChart(chart);
    }

    private static ChartPanel wrapChart(JFreeChart chart) {
        ChartPanel panel = new ChartPanel(chart);
        panel.setMouseWheelEnabled(false);
        panel.setDomainZoomable(false);
        panel.setRangeZoomable(false);
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(360, 240));
        return panel;
    }

    private static void styleCategoryChart(JFreeChart chart, Color seriesColor) {
        Color bg = ThemeManager.cardBg();
        Color labelText = ThemeManager.isDark() ? ThemeManager.HIGHLIGHT : ThemeManager.textPrimary();
        Color subText = ThemeManager.textSecondary();
        Color grid = ThemeManager.cardBorder();

        chart.setBackgroundPaint(bg);
        if (chart.getTitle() != null) {
            chart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 14));
            chart.getTitle().setPaint(labelText);
        }

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(ThemeManager.windowBg());
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(grid);
        plot.setDomainGridlinesVisible(false);

        plot.getDomainAxis().setTickLabelPaint(subText);
        plot.getDomainAxis().setLabelPaint(labelText);
        plot.getRangeAxis().setTickLabelPaint(subText);
        plot.getRangeAxis().setLabelPaint(labelText);

        if (plot.getRenderer() instanceof BarRenderer renderer) {
            renderer.setBarPainter(new StandardBarPainter());
            renderer.setSeriesPaint(0, seriesColor);
            renderer.setShadowVisible(false);
        } else {
            plot.getRenderer().setSeriesPaint(0, seriesColor);
        }
    }

    private static void stylePieChart(JFreeChart chart, List<String> keys) {
        Color bg = ThemeManager.cardBg();
        Color labelText = ThemeManager.isDark() ? ThemeManager.HIGHLIGHT : ThemeManager.textPrimary();
        chart.setBackgroundPaint(bg);
        if (chart.getTitle() != null) {
            chart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 14));
            chart.getTitle().setPaint(labelText);
        }
        if (chart.getLegend() != null) {
            chart.getLegend().setBackgroundPaint(bg);
            chart.getLegend().setItemPaint(ThemeManager.textSecondary());
        }

        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setBackgroundPaint(ThemeManager.windowBg());
        plot.setOutlineVisible(false);
        plot.setLabelBackgroundPaint(ThemeManager.sidebarBg());
        plot.setLabelOutlinePaint(ThemeManager.cardBorder());
        plot.setLabelShadowPaint(null);
        plot.setLabelPaint(ThemeManager.PRIMARY_TEXT);
        plot.setShadowPaint(null);

        for (int i = 0; i < keys.size(); i++) {
            plot.setSectionPaint(keys.get(i), PIE_PALETTE[i % PIE_PALETTE.length]);
        }
    }
}
