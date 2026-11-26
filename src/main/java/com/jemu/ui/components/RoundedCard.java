package com.jemu.ui.components;

import com.jemu.ui.ThemeConfig;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/**
 * Panel permukaan putih ({@code #FFFFFF}) dengan garis tepi 1px {@code #E6EAEE}
 * dan sudut membulat halus ({@code 16px}).
 */
public class RoundedCard extends JPanel {

    private int arc = 16;
    private Color cardBackground = ThemeConfig.SURFACE;
    private Color borderColor = ThemeConfig.BORDER;

    public RoundedCard() {
        super();
        setOpaque(false);
    }

    public RoundedCard(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public RoundedCard(LayoutManager layout, int arc) {
        super(layout);
        this.arc = arc;
        setOpaque(false);
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public void setCardBackground(Color cardBackground) {
        this.cardBackground = cardBackground;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        float w = getWidth() - 1f;
        float h = getHeight() - 1f;

        if (cardBackground != null) {
            g2.setColor(cardBackground);
            g2.fill(new RoundRectangle2D.Float(0.5f, 0.5f, w, h, arc, arc));
        }
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w, h, arc, arc));
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
