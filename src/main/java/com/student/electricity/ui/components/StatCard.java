package com.student.electricity.ui.components;

import com.student.electricity.config.ThemeManager;
import com.student.electricity.utils.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Rounded KPI Stat Card for the Dashboard.
 */
public class StatCard extends UiUtils.RoundedPanel {
    private final JLabel titleLabel = new JLabel();
    private final JLabel valueLabel = new JLabel();
    private final JLabel subtitleLabel = new JLabel();
    private final Color accentColor;

    public StatCard(String title, String value, String subtitle, Color accentColor) {
        super(16);
        this.accentColor = accentColor;
        setLayout(new BorderLayout(8, 6));
        setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        titleLabel.setText(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        titleLabel.setForeground(ThemeManager.textSecondary());

        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accentColor);
                g2.fillOval(0, 2, 10, 10);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(12, 14));

        topRow.add(titleLabel, BorderLayout.WEST);
        topRow.add(dot, BorderLayout.EAST);

        valueLabel.setText(value);
        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        valueLabel.setForeground(ThemeManager.textPrimary());

        subtitleLabel.setText(subtitle);
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        subtitleLabel.setForeground(ThemeManager.textSecondary());

        add(topRow, BorderLayout.NORTH);
        add(valueLabel, BorderLayout.CENTER);
        add(subtitleLabel, BorderLayout.SOUTH);
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setSubtitle(String subtitle) {
        subtitleLabel.setText(subtitle);
    }

    public void refreshColors() {
        titleLabel.setForeground(ThemeManager.textSecondary());
        valueLabel.setForeground(ThemeManager.textPrimary());
        subtitleLabel.setForeground(ThemeManager.textSecondary());
        repaint();
    }
}
