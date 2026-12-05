package com.tuntun.ui;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class CanvasWindow {
    private sealed interface Shape permits DrawnWord, DrawnCircle, DrawnBox {}
    private record DrawnWord(String text, int x, int y, Color color) implements Shape {}
    private record DrawnCircle(int x, int y, int size, Color color) implements Shape {}
    private record DrawnBox(int x, int y, int w, int h, Color color) implements Shape {}

    private final List<Shape> shapes = new ArrayList<>();
    private Color currentColor = Color.BLACK;
    private JFrame frame;
    private JPanel panel;

    public void setColor(String name) {
        currentColor = switch (name.toLowerCase()) {
            case "red" -> Color.RED;
            case "blue" -> new Color(56, 189, 248);
            case "green" -> new Color(34, 197, 94);
            case "yellow" -> Color.YELLOW;
            case "orange" -> Color.ORANGE;
            case "purple" -> new Color(168, 85, 247);
            case "white" -> Color.WHITE;
            default -> {
                try { yield Color.decode(name); }
                catch (Exception e) { yield Color.BLACK; }
            }
        };
    }

    public void fixWord(String text, int x, int y) {
        addShape(new DrawnWord(text, x, y, currentColor));
    }

    public void drawCircle(int x, int y, int size) {
        addShape(new DrawnCircle(x, y, size, currentColor));
    }

    public void drawBox(int x, int y, int w, int h) {
        addShape(new DrawnBox(x, y, w, h, currentColor));
    }

    private void addShape(Shape s) {
        SwingUtilities.invokeLater(() -> {
            ensureWindow();
            shapes.add(s);
            panel.repaint();
        });
    }

    private void ensureWindow() {
        if (frame != null) return;
        frame = new JFrame("Tuntun Canvas");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(800, 600);
        panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setFont(new Font("SansSerif", Font.BOLD, 18));
                for (Shape s : shapes) {
                    switch (s) {
                        case DrawnWord w -> { g2.setColor(w.color()); g2.drawString(w.text(), w.x(), w.y()); }
                        case DrawnCircle c -> { g2.setColor(c.color()); g2.fillOval(c.x(), c.y(), c.size(), c.size()); }
                        case DrawnBox b -> { g2.setColor(b.color()); g2.fillRect(b.x(), b.y(), b.w(), b.h()); }
                    }
                }
            }
        };
        panel.setBackground(Color.WHITE);
        frame.add(panel);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
