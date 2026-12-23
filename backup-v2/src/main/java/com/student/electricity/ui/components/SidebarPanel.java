package com.student.electricity.ui.components;

import com.student.electricity.config.AppConfig;
import com.student.electricity.config.ThemeManager;
import com.student.electricity.utils.IconUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Deep Graphite sidebar navigation with Emerald active indicator and Warm Gold accents.
 */
public class SidebarPanel extends JPanel {
    private final Map<String, NavButton> buttons = new LinkedHashMap<>();
    private final Consumer<String> onNavigate;
    private String activeRoute = "DASHBOARD";

    public SidebarPanel(Consumer<String> onNavigate) {
        this.onNavigate = onNavigate;
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(238, 0));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeManager.BORDER),
                new EmptyBorder(18, 12, 16, 12)
        ));
        setBackground(ThemeManager.SIDEBAR_BG);

        // Brand Header
        JPanel brandPanel = new JPanel(new BorderLayout(10, 0));
        brandPanel.setOpaque(false);
        brandPanel.setBorder(new EmptyBorder(4, 8, 22, 8));

        JLabel iconLabel = new JLabel(IconUtils.createIcon(IconUtils.IconType.BOLT, 26, ThemeManager.SECONDARY_ACCENT));
        JPanel textCol = new JPanel();
        textCol.setOpaque(false);
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        JLabel appTitle = new JLabel("EBMS V" + AppConfig.APP_VERSION);
        appTitle.setFont(new Font("SansSerif", Font.BOLD, 17));
        appTitle.setForeground(ThemeManager.PRIMARY_TEXT);
        JLabel appSub = new JLabel("Graphite Luxe Edition");
        appSub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        appSub.setForeground(ThemeManager.SECONDARY_ACCENT);
        textCol.add(appTitle);
        textCol.add(appSub);

        brandPanel.add(iconLabel, BorderLayout.WEST);
        brandPanel.add(textCol, BorderLayout.CENTER);
        add(brandPanel, BorderLayout.NORTH);

        // Navigation Items
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        addNavItem(navList, "DASHBOARD", "Dashboard", IconUtils.IconType.DASHBOARD);
        addNavItem(navList, "CUSTOMERS", "Customers", IconUtils.IconType.CUSTOMERS);
        addNavItem(navList, "METER", "Meter Readings", IconUtils.IconType.METER);
        addNavItem(navList, "BILLING", "Bills & Calculator", IconUtils.IconType.BILLING);
        addNavItem(navList, "PAYMENTS", "Payments & Receipts", IconUtils.IconType.PAYMENTS);
        addNavItem(navList, "ANALYTICS", "Analytics & Charts", IconUtils.IconType.ANALYTICS);
        addNavItem(navList, "SETTINGS", "Settings & Backup", IconUtils.IconType.SETTINGS);

        add(navList, BorderLayout.CENTER);

        // Footer
        JLabel footer = new JLabel("<html><center>Offline Academic Edition<br>Java Swing + SQLite</center></html>", SwingConstants.CENTER);
        footer.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.setForeground(ThemeManager.SECONDARY_TEXT);
        footer.setBorder(new EmptyBorder(12, 4, 4, 4));
        add(footer, BorderLayout.SOUTH);

        setActiveRoute("DASHBOARD");
    }

    private void addNavItem(JPanel container, String route, String label, IconUtils.IconType iconType) {
        NavButton btn = new NavButton(label, iconType);
        btn.addActionListener(e -> {
            setActiveRoute(route);
            onNavigate.accept(route);
        });
        buttons.put(route, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(6));
    }

    public void setActiveRoute(String route) {
        this.activeRoute = route;
        buttons.forEach((key, btn) -> btn.setActive(key.equals(route)));
    }

    public void refreshTheme() {
        setBackground(ThemeManager.SIDEBAR_BG);
        setActiveRoute(activeRoute);
        repaint();
    }

    private static class NavButton extends JButton {
        private final IconUtils.IconType iconType;
        private boolean active = false;
        private boolean hovered = false;

        NavButton(String text, IconUtils.IconType iconType) {
            super(text, IconUtils.createIcon(iconType, 18, ThemeManager.HIGHLIGHT));
            this.iconType = iconType;
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(12);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setForeground(ThemeManager.PRIMARY_TEXT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(212, 42));
            setBorder(new EmptyBorder(8, 14, 8, 14));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? ThemeManager.MAIN_BG : ThemeManager.PRIMARY_TEXT);
            setIcon(IconUtils.createIcon(iconType, 18, active ? ThemeManager.MAIN_BG : ThemeManager.HIGHLIGHT));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(ThemeManager.PRIMARY_ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            } else if (hovered) {
                g2.setColor(ThemeManager.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(ThemeManager.SECONDARY_ACCENT);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
