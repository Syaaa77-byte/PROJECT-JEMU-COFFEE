package com.jemu.ui.components;

import com.jemu.ui.ThemeConfig;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JComponent;

/**
 * Logo tipografi murni {@code jemu / COFFEE} bergaya foodiv COFFEE:
 * lowercase tebal {@code jemu} dengan tracking rapat dan subteks {@code COFFEE} rata kanan di bawahnya,
 * serta varian mini {@code j.} untuk icon rail Kasir.
 */
public class JemuWordmark extends JComponent {

    public enum Varian {
        STANDAR_HIJAU,
        BESAR_PUTIH,
        MINI_RAIL
    }

    private final Varian varian;
    private final float ukuranUtama;

    public JemuWordmark(Varian varian, float ukuranUtama) {
        this.varian = varian;
        this.ukuranUtama = ukuranUtama;
        setOpaque(false);
    }

    public static JemuWordmark standar() {
        return new JemuWordmark(Varian.STANDAR_HIJAU, 28f);
    }

    public static JemuWordmark besarPutih() {
        return new JemuWordmark(Varian.BESAR_PUTIH, 40f);
    }

    public static JemuWordmark miniRail() {
        return new JemuWordmark(Varian.MINI_RAIL, 20f);
    }

    @Override
    public Dimension getPreferredSize() {
        if (varian == Varian.MINI_RAIL) {
            return new Dimension(40, 40);
        }
        int w = Math.round(ukuranUtama * 2.85f);
        int h = Math.round(ukuranUtama * 1.48f);
        return new Dimension(w, h);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        if (varian == Varian.MINI_RAIL) {
            gambarMiniRail(g2);
        } else {
            gambarTipografiPenuh(g2);
        }
        g2.dispose();
    }

    private void gambarMiniRail(Graphics2D g2) {
        int size = Math.min(getWidth(), getHeight());
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;

        g2.setColor(ThemeConfig.PRIMARY);
        g2.fill(new RoundRectangle2D.Float(x, y, size, size, 12f, 12f));

        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.FAMILY, ThemeConfig.FONT_FAMILY);
        attrs.put(TextAttribute.WEIGHT, TextAttribute.WEIGHT_EXTRABOLD);
        attrs.put(TextAttribute.SIZE, ukuranUtama);
        attrs.put(TextAttribute.TRACKING, -0.04f);

        Font font = Font.getFont(attrs);
        g2.setFont(font);
        g2.setColor(Color.WHITE);

        String teks = "j.";
        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (size - fm.stringWidth(teks)) / 2;
        int ty = y + ((size - fm.getHeight()) / 2) + fm.getAscent() - 1;
        g2.drawString(teks, tx, ty);
    }

    private void gambarTipografiPenuh(Graphics2D g2) {
        Color warnaJemu = (varian == Varian.BESAR_PUTIH) ? Color.WHITE : ThemeConfig.PRIMARY;
        Color warnaCoffee = (varian == Varian.BESAR_PUTIH)
                ? new Color(255, 255, 255, 205)
                : ThemeConfig.TEXT_SECONDARY;

        Map<TextAttribute, Object> jemuAttrs = new HashMap<>();
        jemuAttrs.put(TextAttribute.FAMILY, ThemeConfig.FONT_FAMILY);
        jemuAttrs.put(TextAttribute.WEIGHT, TextAttribute.WEIGHT_EXTRABOLD);
        jemuAttrs.put(TextAttribute.SIZE, ukuranUtama);
        jemuAttrs.put(TextAttribute.TRACKING, -0.045f);
        Font fontJemu = Font.getFont(jemuAttrs);

        float subSize = Math.max(8.5f, ukuranUtama * 0.30f);
        Map<TextAttribute, Object> coffeeAttrs = new HashMap<>();
        coffeeAttrs.put(TextAttribute.FAMILY, ThemeConfig.FONT_FAMILY);
        coffeeAttrs.put(TextAttribute.WEIGHT, TextAttribute.WEIGHT_BOLD);
        coffeeAttrs.put(TextAttribute.SIZE, subSize);
        coffeeAttrs.put(TextAttribute.TRACKING, 0.22f);
        Font fontCoffee = Font.getFont(coffeeAttrs);

        g2.setFont(fontJemu);
        FontMetrics fmJemu = g2.getFontMetrics();
        String kataUtama = "jemu";
        int lebarJemu = fmJemu.stringWidth(kataUtama);
        int yJemu = fmJemu.getAscent() - Math.round(ukuranUtama * 0.10f);

        g2.setColor(warnaJemu);
        g2.drawString(kataUtama, 0, yJemu);

        g2.setFont(fontCoffee);
        FontMetrics fmCoffee = g2.getFontMetrics();
        String kataSub = "COFFEE";
        int lebarCoffee = fmCoffee.stringWidth(kataSub);
        int xCoffee = Math.max(0, lebarJemu - lebarCoffee);
        int yCoffee = yJemu + fmCoffee.getAscent() + Math.round(ukuranUtama * 0.08f);

        g2.setColor(warnaCoffee);
        g2.drawString(kataSub, xCoffee, yCoffee);
    }
}
