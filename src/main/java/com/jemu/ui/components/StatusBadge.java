package com.jemu.ui.components;

import com.jemu.ui.ThemeConfig;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;
import javax.swing.JComponent;

/**
 * Pill badge semantik untuk status {@code DRAFT}, {@code LUNAS}, {@code BATAL},
 * {@code Tersedia}, {@code Aktif}, {@code Nonaktif}, dan {@code Best Seller}.
 */
public class StatusBadge extends JComponent {

    public enum Tipe {
        SUCCESS,
        WARNING,
        DANGER,
        MUTED,
        MINT
    }

    private String teks;
    private Tipe tipe;

    public StatusBadge(String teks, Tipe tipe) {
        this.teks = teks;
        this.tipe = tipe;
        setOpaque(false);
        setFont(ThemeConfig.FONT_CAPTION_BOLD);
    }

    public static StatusBadge otomatis(String label) {
        if (label == null || label.isBlank()) {
            return new StatusBadge("-", Tipe.MUTED);
        }
        String u = label.trim().toUpperCase(Locale.ROOT);
        return switch (u) {
            case "LUNAS", "TERSEDIA", "AKTIF" -> new StatusBadge(label, Tipe.SUCCESS);
            case "DRAFT", "BEST SELLER", "★ BEST SELLER" -> new StatusBadge(label, Tipe.WARNING);
            case "BATAL", "RUGI", "0 TERJUAL" -> new StatusBadge(label, Tipe.DANGER);
            case "MINT" -> new StatusBadge(label, Tipe.MINT);
            default -> new StatusBadge(label, Tipe.MUTED);
        };
    }

    public void setBadge(String teks, Tipe tipe) {
        this.teks = teks;
        this.tipe = tipe;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int w = fm.stringWidth(teks) + 20;
        int h = Math.max(23, fm.getHeight() + 6);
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

        Color bg;
        Color fg;
        Color border;
        switch (tipe) {
            case SUCCESS -> {
                bg = ThemeConfig.SUCCESS_BG;
                fg = ThemeConfig.SUCCESS;
                border = ThemeConfig.SUCCESS_BORDER;
            }
            case WARNING -> {
                bg = ThemeConfig.WARNING_BG;
                fg = ThemeConfig.WARNING;
                border = ThemeConfig.WARNING_BORDER;
            }
            case DANGER -> {
                bg = ThemeConfig.DANGER_BG;
                fg = ThemeConfig.DANGER;
                border = ThemeConfig.DANGER_BORDER;
            }
            case MINT -> {
                bg = ThemeConfig.MINT_TINT;
                fg = ThemeConfig.PRIMARY;
                border = ThemeConfig.MINT_BORDER;
            }
            default -> {
                bg = ThemeConfig.SOFT_PEDESTAL;
                fg = ThemeConfig.TEXT_SECONDARY;
                border = ThemeConfig.BORDER;
            }
        }

        float w = getWidth() - 1f;
        float h = getHeight() - 1f;
        float arc = h;

        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Float(0.5f, 0.5f, w, h, arc, arc));
        g2.setColor(border);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w, h, arc, arc));

        g2.setFont(getFont());
        g2.setColor(fg);
        FontMetrics fm = g2.getFontMetrics();
        int tx = (getWidth() - fm.stringWidth(teks)) / 2;
        int ty = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(teks, tx, ty);

        g2.dispose();
    }
}
