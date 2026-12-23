package com.student.electricity.ui.components;

import com.student.electricity.config.ThemeManager;
import com.student.electricity.utils.IconUtils;
import com.student.electricity.utils.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Top navigation bar styled with the Graphite Luxe palette.
 */
public class TopBarPanel extends JPanel {
    private final JLabel pageTitle = new JLabel("Dashboard");
    private final JLabel pageSubtitle = new JLabel("Overview of customers, billing, and energy consumption");
    private final JButton themeToggleBtn;
    private final JButton quickCalcBtn;

    public TopBarPanel(Runnable onToggleTheme, Runnable onQuickCalc) {
        setLayout(new BorderLayout());
        setBackground(ThemeManager.topBarBg());
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeManager.cardBorder()),
                new EmptyBorder(12, 22, 12, 22)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        pageTitle.setFont(new Font("SansSerif", Font.BOLD, 20));
        pageTitle.setForeground(ThemeManager.textPrimary());
        pageSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        pageSubtitle.setForeground(ThemeManager.textSecondary());
        titleBox.add(pageTitle);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(pageSubtitle);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        quickCalcBtn = UiUtils.createGoldButton("Quick Bill Calculator");
        quickCalcBtn.addActionListener(e -> onQuickCalc.run());

        themeToggleBtn = UiUtils.createSecondaryButton(ThemeManager.isDark() ? "Ivory Light" : "Graphite Dark");
        themeToggleBtn.setIcon(IconUtils.createIcon(IconUtils.IconType.THEME, 15, ThemeManager.SECONDARY_ACCENT));
        themeToggleBtn.addActionListener(e -> onToggleTheme.run());

        actions.add(quickCalcBtn);
        actions.add(themeToggleBtn);

        add(titleBox, BorderLayout.WEST);
        add(actions, BorderLayout.EAST);
    }

    public void setHeader(String title, String subtitle) {
        pageTitle.setText(title);
        pageSubtitle.setText(subtitle);
    }

    public void refreshTheme() {
        setBackground(ThemeManager.topBarBg());
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeManager.cardBorder()),
                new EmptyBorder(12, 22, 12, 22)
        ));
        pageTitle.setForeground(ThemeManager.textPrimary());
        pageSubtitle.setForeground(ThemeManager.textSecondary());
        themeToggleBtn.setText(ThemeManager.isDark() ? "Ivory Light" : "Graphite Dark");
        themeToggleBtn.setIcon(IconUtils.createIcon(IconUtils.IconType.THEME, 15, ThemeManager.SECONDARY_ACCENT));
        repaint();
    }
}
