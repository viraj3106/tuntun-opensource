package com.tuntun.ui;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class CanvasWindow {
    private record DrawnWord(String text, int x, int y) {}

    private final List<DrawnWord> words = new ArrayList<>();
    private JFrame frame;
    private JPanel panel;

    public void fixWord(String text, int x, int y) {
        SwingUtilities.invokeLater(() -> {
            ensureWindow();
            words.add(new DrawnWord(text, x, y));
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
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(new Font("SansSerif", Font.BOLD, 18));
                g2.setColor(Color.BLACK);
                for (DrawnWord w : words) {
                    g2.drawString(w.text(), w.x(), w.y());
                }
            }
        };
        panel.setBackground(Color.WHITE);
        frame.add(panel);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
