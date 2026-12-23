package com.student.electricity.utils;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Vector-drawn Swing Icons using Java2D so icons stay sharp at any DPI and theme.
 */
public final class IconUtils {
    private IconUtils() {}

    public enum IconType {
        DASHBOARD, CUSTOMERS, METER, BILLING, PAYMENTS, ANALYTICS, SETTINGS, THEME, BOLT
    }

    public static Icon createIcon(IconType type, int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.translate(x, y);

                switch (type) {
                    case DASHBOARD -> {
                        int half = size / 2 - 2;
                        g2.drawRoundRect(2, 2, half, half, 3, 3);
                        g2.drawRoundRect(size / 2 + 1, 2, half, half, 3, 3);
                        g2.drawRoundRect(2, size / 2 + 1, half, half, 3, 3);
                        g2.drawRoundRect(size / 2 + 1, size / 2 + 1, half, half, 3, 3);
                    }
                    case CUSTOMERS -> {
                        g2.draw(new Ellipse2D.Double(size * 0.3, 2, size * 0.4, size * 0.4));
                        g2.drawArc(2, (int) (size * 0.52), size - 4, (int) (size * 0.65), 0, 180);
                    }
                    case METER -> {
                        g2.draw(new Ellipse2D.Double(2, 2, size - 4, size - 4));
                        g2.drawLine(size / 2, size / 2, size - 5, 5);
                    }
                    case BILLING -> {
                        g2.drawRoundRect(3, 2, size - 6, size - 4, 3, 3);
                        g2.drawLine(6, size / 3, size - 6, size / 3);
                        g2.drawLine(6, size / 2 + 2, size - 6, size / 2 + 2);
                        g2.drawLine(6, size - 5, size - 9, size - 5);
                    }
                    case PAYMENTS -> {
                        g2.drawRoundRect(2, 4, size - 4, size - 8, 3, 3);
                        g2.drawLine(2, 8, size - 2, 8);
                        g2.fillOval(size - 7, size - 8, 3, 3);
                    }
                    case ANALYTICS -> {
                        g2.drawLine(2, size - 2, size - 2, size - 2);
                        g2.fillRect(4, size / 2, 3, size / 2 - 2);
                        g2.fillRect(size / 2 - 1, 5, 3, size - 7);
                        g2.fillRect(size - 7, 3, 3, size - 5);
                    }
                    case SETTINGS -> {
                        g2.draw(new Ellipse2D.Double(size * 0.28, size * 0.28, size * 0.44, size * 0.44));
                        g2.draw(new Ellipse2D.Double(2, 2, size - 4, size - 4));
                    }
                    case THEME -> {
                        g2.draw(new Ellipse2D.Double(3, 3, size - 6, size - 6));
                        g2.fillArc(3, 3, size - 6, size - 6, 90, 180);
                    }
                    case BOLT -> {
                        Path2D path = new Path2D.Double();
                        path.moveTo(size * 0.58, 1);
                        path.lineTo(size * 0.22, size * 0.55);
                        path.lineTo(size * 0.5, size * 0.55);
                        path.lineTo(size * 0.40, size - 1);
                        path.lineTo(size * 0.78, size * 0.44);
                        path.lineTo(size * 0.5, size * 0.44);
                        path.closePath();
                        g2.fill(path);
                    }
                }
                g2.dispose();
            }

            @Override
            public int getIconWidth() { return size; }

            @Override
            public int getIconHeight() { return size; }
        };
    }
}
