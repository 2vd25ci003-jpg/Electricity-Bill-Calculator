package com.student.electricity.config;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Centralized Graphite Luxe Theme Manager.
 * 70% Neutral dark graphite & charcoal, 20% white/ivory/grey, 10% emerald & warm gold accents.
 * Zero blue or cyan colors.
 */
public final class ThemeManager {
    public enum ThemeMode {
        DARK, LIGHT
    }

    // Graphite Luxe (Dark) Palette
    public static final Color MAIN_BG = Color.decode("#17191E");
    public static final Color SIDEBAR_BG = Color.decode("#202329");
    public static final Color CARD_BG = Color.decode("#282C34");
    public static final Color PRIMARY_ACCENT = Color.decode("#10B981");   // Emerald
    public static final Color SECONDARY_ACCENT = Color.decode("#D9A441"); // Warm Gold
    public static final Color HIGHLIGHT = Color.decode("#F5F1E8");        // Ivory
    public static final Color PRIMARY_TEXT = Color.decode("#F8FAFC");     // White
    public static final Color SECONDARY_TEXT = Color.decode("#A1A1AA");   // Muted Grey
    public static final Color BORDER = Color.decode("#393D46");           // Graphite Border
    public static final Color SUCCESS = Color.decode("#22C55E");          // Green
    public static final Color WARNING = Color.decode("#F59E0B");          // Amber
    public static final Color DANGER = Color.decode("#EF6461");           // Coral Red

    // Derived Neutral Tones
    public static final Color INPUT_BG = Color.decode("#1B1E24");
    public static final Color TABLE_ALT_ROW = Color.decode("#23272F");
    public static final Color SIDEBAR_HOVER = Color.decode("#2C3038");

    // Ivory Luxe (Light) Palette (Zero Blue)
    public static final Color LIGHT_MAIN_BG = Color.decode("#F5F1E8");
    public static final Color LIGHT_SIDEBAR_BG = Color.decode("#202329");
    public static final Color LIGHT_CARD_BG = Color.decode("#FFFFFF");
    public static final Color LIGHT_PRIMARY_TEXT = Color.decode("#17191E");
    public static final Color LIGHT_SECONDARY_TEXT = Color.decode("#52525B");
    public static final Color LIGHT_BORDER = Color.decode("#D4D4D8");
    public static final Color LIGHT_INPUT_BG = Color.decode("#FAF8F4");
    public static final Color LIGHT_TABLE_ALT_ROW = Color.decode("#F8F6F0");

    private static ThemeMode currentMode = ThemeMode.DARK;
    private static final List<Runnable> themeListeners = new ArrayList<>();

    private ThemeManager() {}

    public static void applyTheme(ThemeMode mode) {
        currentMode = mode == null ? ThemeMode.DARK : mode;
        try {
            if (currentMode == ThemeMode.DARK) {
                UIManager.setLookAndFeel(new FlatDarkLaf());
            } else {
                UIManager.setLookAndFeel(new FlatLightLaf());
            }

            // Typography & Shape
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("defaultFont", new Font("SansSerif", Font.PLAIN, 13));

            // Surfaces (Zero Blue)
            UIManager.put("Panel.background", windowBg());
            UIManager.put("RootPane.background", windowBg());
            UIManager.put("Viewport.background", cardBg());
            UIManager.put("ScrollPane.background", cardBg());
            UIManager.put("OptionPane.background", cardBg());
            UIManager.put("OptionPane.messageForeground", textPrimary());
            UIManager.put("Dialog.background", windowBg());

            // Focus & Borders (Emerald Focus, Neutral Grey Border)
            UIManager.put("Component.focusColor", PRIMARY_ACCENT);
            UIManager.put("Component.focusedBorderColor", PRIMARY_ACCENT);
            UIManager.put("Component.borderColor", cardBorder());
            UIManager.put("Component.accentColor", PRIMARY_ACCENT);
            UIManager.put("@accentColor", PRIMARY_ACCENT);

            // Text & Labels
            UIManager.put("Label.foreground", textPrimary());
            UIManager.put("CheckBox.foreground", textPrimary());
            UIManager.put("CheckBox.background", cardBg());
            UIManager.put("CheckBox.icon.focusedBorderColor", PRIMARY_ACCENT);
            UIManager.put("CheckBox.icon.selectedBackground", PRIMARY_ACCENT);
            UIManager.put("CheckBox.icon.checkmarkColor", MAIN_BG);

            // Input Fields & ComboBoxes
            UIManager.put("TextField.background", inputBg());
            UIManager.put("TextField.foreground", textPrimary());
            UIManager.put("TextField.caretForeground", PRIMARY_ACCENT);
            UIManager.put("TextField.selectionBackground", PRIMARY_ACCENT);
            UIManager.put("TextField.selectionForeground", MAIN_BG);

            UIManager.put("TextArea.background", inputBg());
            UIManager.put("TextArea.foreground", textPrimary());
            UIManager.put("TextArea.caretForeground", PRIMARY_ACCENT);
            UIManager.put("TextArea.selectionBackground", PRIMARY_ACCENT);
            UIManager.put("TextArea.selectionForeground", MAIN_BG);

            UIManager.put("ComboBox.background", inputBg());
            UIManager.put("ComboBox.foreground", textPrimary());
            UIManager.put("ComboBox.selectionBackground", PRIMARY_ACCENT);
            UIManager.put("ComboBox.selectionForeground", MAIN_BG);
            UIManager.put("ComboBox.buttonBackground", cardBg());

            // Buttons
            UIManager.put("Button.background", sidebarBg());
            UIManager.put("Button.foreground", PRIMARY_TEXT);
            UIManager.put("Button.focusedBorderColor", PRIMARY_ACCENT);
            UIManager.put("Button.default.background", PRIMARY_ACCENT);
            UIManager.put("Button.default.foreground", MAIN_BG);
            UIManager.put("Button.default.focusedBorderColor", SECONDARY_ACCENT);

            // Tables
            UIManager.put("Table.background", cardBg());
            UIManager.put("Table.foreground", textPrimary());
            UIManager.put("Table.gridColor", cardBorder());
            UIManager.put("Table.selectionBackground", PRIMARY_ACCENT);
            UIManager.put("Table.selectionForeground", MAIN_BG);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("Table.rowHeight", 34);
            UIManager.put("TableHeader.background", isDark() ? MAIN_BG : LIGHT_SIDEBAR_BG);
            UIManager.put("TableHeader.foreground", HIGHLIGHT);
            UIManager.put("TableHeader.bottomSeparatorColor", cardBorder());

            // ScrollBars
            UIManager.put("ScrollBar.track", windowBg());
            UIManager.put("ScrollBar.thumb", cardBorder());
            UIManager.put("ScrollBar.hoverThumbColor", PRIMARY_ACCENT);

            for (Window window : Window.getWindows()) {
                SwingUtilities.updateComponentTreeUI(window);
            }
            FlatLaf.updateUI();
            notifyListeners();
        } catch (Exception ex) {
            System.err.println("Failed to apply Graphite Luxe theme: " + ex.getMessage());
        }
    }

    public static ThemeMode getCurrentMode() {
        return currentMode;
    }

    public static boolean isDark() {
        return currentMode == ThemeMode.DARK;
    }

    public static void addThemeListener(Runnable listener) {
        if (listener != null && !themeListeners.contains(listener)) {
            themeListeners.add(listener);
        }
    }

    private static void notifyListeners() {
        for (Runnable listener : List.copyOf(themeListeners)) {
            listener.run();
        }
    }

    // Semantic Palette Accessors
    public static Color windowBg() { return isDark() ? MAIN_BG : LIGHT_MAIN_BG; }
    public static Color sidebarBg() { return isDark() ? SIDEBAR_BG : LIGHT_SIDEBAR_BG; }
    public static Color sidebarHover() { return SIDEBAR_HOVER; }
    public static Color sidebarActive() { return PRIMARY_ACCENT; }
    public static Color cardBg() { return isDark() ? CARD_BG : LIGHT_CARD_BG; }
    public static Color cardBorder() { return isDark() ? BORDER : LIGHT_BORDER; }
    public static Color topBarBg() { return isDark() ? SIDEBAR_BG : LIGHT_CARD_BG; }
    public static Color textPrimary() { return isDark() ? PRIMARY_TEXT : LIGHT_PRIMARY_TEXT; }
    public static Color textSecondary() { return isDark() ? SECONDARY_TEXT : LIGHT_SECONDARY_TEXT; }
    public static Color primaryAccent() { return PRIMARY_ACCENT; }
    public static Color secondaryAccent() { return SECONDARY_ACCENT; }
    public static Color highlightColor() { return HIGHLIGHT; }
    public static Color successColor() { return SUCCESS; }
    public static Color warningColor() { return WARNING; }
    public static Color dangerColor() { return DANGER; }
    public static Color infoColor() { return SECONDARY_ACCENT; }
    public static Color tableAltRow() { return isDark() ? TABLE_ALT_ROW : LIGHT_TABLE_ALT_ROW; }
    public static Color inputBg() { return isDark() ? INPUT_BG : LIGHT_INPUT_BG; }
}
