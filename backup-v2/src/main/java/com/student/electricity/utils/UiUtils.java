package com.student.electricity.utils;

import com.student.electricity.config.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Reusable Swing UI components and styling utilities for the Graphite Luxe theme.
 */
public final class UiUtils {
    private UiUtils() {}

    public static class RoundedPanel extends JPanel {
        private final int radius;

        public RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ThemeManager.cardBg());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(ThemeManager.cardBorder());
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static RoundedPanel createCard(LayoutManager layout, int padding) {
        RoundedPanel card = new RoundedPanel(14);
        card.setLayout(layout);
        card.setBorder(new EmptyBorder(padding, padding, padding, padding));
        return card;
    }

    public static JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(ThemeManager.PRIMARY_ACCENT);
        btn.setForeground(ThemeManager.MAIN_BG);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        installHover(btn, ThemeManager.PRIMARY_ACCENT, ThemeManager.SUCCESS);
        return btn;
    }

    public static JButton createGoldButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(ThemeManager.SECONDARY_ACCENT);
        btn.setForeground(ThemeManager.MAIN_BG);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        installHover(btn, ThemeManager.SECONDARY_ACCENT, new Color(230, 182, 86));
        return btn;
    }

    public static JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.PLAIN, 13));
        btn.setBackground(ThemeManager.SIDEBAR_BG);
        btn.setForeground(ThemeManager.PRIMARY_TEXT);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.BORDER),
                new EmptyBorder(6, 12, 6, 12)
        ));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        installHover(btn, ThemeManager.SIDEBAR_BG, ThemeManager.SIDEBAR_HOVER);
        return btn;
    }

    public static JButton createDangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(ThemeManager.DANGER);
        btn.setForeground(ThemeManager.MAIN_BG);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        installHover(btn, ThemeManager.DANGER, new Color(248, 126, 123));
        return btn;
    }

    public static JButton createWarningButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(ThemeManager.WARNING);
        btn.setForeground(ThemeManager.MAIN_BG);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        installHover(btn, ThemeManager.WARNING, new Color(251, 191, 36));
        return btn;
    }

    private static void installHover(JButton btn, Color normalBg, Color hoverBg) {
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hoverBg);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(normalBg);
            }
        });
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(34);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(ThemeManager.cardBorder());
        table.setBackground(ThemeManager.cardBg());
        table.setForeground(ThemeManager.textPrimary());
        table.setSelectionBackground(ThemeManager.PRIMARY_ACCENT);
        table.setSelectionForeground(ThemeManager.MAIN_BG);
        table.setIntercellSpacing(new Dimension(8, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setFont(new Font("SansSerif", Font.BOLD, 12));
            header.setBackground(ThemeManager.isDark() ? ThemeManager.MAIN_BG : ThemeManager.SIDEBAR_BG);
            header.setForeground(ThemeManager.HIGHLIGHT);
            header.setReorderingAllowed(false);
        }

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, col);
                if (isSelected) {
                    c.setBackground(ThemeManager.PRIMARY_ACCENT);
                    c.setForeground(ThemeManager.MAIN_BG);
                } else {
                    c.setBackground(row % 2 == 0 ? ThemeManager.cardBg() : ThemeManager.tableAltRow());
                    c.setForeground(ThemeManager.textPrimary());
                }
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return c;
            }
        });
    }

    public static JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 16));
        label.setForeground(ThemeManager.textPrimary());
        return label;
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Validation / Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }
}
