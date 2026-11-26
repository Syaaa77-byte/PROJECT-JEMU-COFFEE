package com.jemu.ui.components;

import com.jemu.ui.ThemeConfig;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JComponent;

/**
 * Komponen penampil foto menu ter-cache ({@code Map<String, BufferedImage>})
 * yang selalu melakukan clipping {@link RoundRectangle2D} ketat sebelum menggambar
 * center-crop (aspect-fill) agar piksel gambar mustahil bocor keluar dari bingkai komponen.
 */
public class ImageBox extends JComponent {

    private static final Map<String, BufferedImage> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, ImageIcon> ICON_CACHE = new ConcurrentHashMap<>();
    private static final BufferedImage SENTINEL_KOSONG = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

    private String gambarPath;
    private String labelFallback;
    private final int targetWidth;
    private final int targetHeight;
    private final int arc;

    public ImageBox(int width, int height) {
        this(null, "", width, height, 12);
    }

    public ImageBox(String gambarPath, String labelFallback, int width, int height) {
        this(gambarPath, labelFallback, width, height, 12);
    }

    public ImageBox(String gambarPath, String labelFallback, int width, int height, int arc) {
        this.gambarPath = gambarPath;
        this.labelFallback = labelFallback;
        this.targetWidth = Math.max(16, width);
        this.targetHeight = Math.max(16, height);
        this.arc = Math.max(0, arc);
        setOpaque(false);
    }

    public void setGambar(String gambarPath, String labelFallback) {
        this.gambarPath = gambarPath;
        this.labelFallback = labelFallback;
        repaint();
    }

    public String getGambarPath() {
        return gambarPath;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(targetWidth, targetHeight);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(Math.min(32, targetWidth), targetHeight);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, targetHeight);
    }

    /**
     * Memuat gambar dari cache memori atau membaca dari classpath / sistem berkas lokal sekali saja.
     */
    public static BufferedImage muatGambarTerCache(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String key = path.trim();
        BufferedImage cached = IMAGE_CACHE.computeIfAbsent(key, ImageBox::bacaGambarDariSumber);
        return (cached == SENTINEL_KOSONG) ? null : cached;
    }

    /**
     * Menghasilkan {@link ImageIcon} membulat hasil render center-crop yang di-cache untuk sel {@code JTable}.
     */
    public static ImageIcon buatThumbnailIcon(String gambarPath, String labelFallback, int w, int h, int arc) {
        String cacheKey = (gambarPath == null ? "" : gambarPath) + "|" + labelFallback + "|" + w + "x" + h + "@" + arc;
        return ICON_CACHE.computeIfAbsent(cacheKey, k -> {
            BufferedImage canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = canvas.createGraphics();
            try {
                gambarIsiTerklip(g2, muatGambarTerCache(gambarPath), labelFallback, w, h, arc);
            } finally {
                g2.dispose();
            }
            return new ImageIcon(canvas);
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            BufferedImage img = muatGambarTerCache(gambarPath);
            gambarIsiTerklip(g2, img, labelFallback, w, h, arc);
        } finally {
            g2.dispose();
        }
    }

    private static void gambarIsiTerklip(
            Graphics2D g2,
            BufferedImage img,
            String labelFallback,
            int w,
            int h,
            int arc) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Pasang clip RoundRectangle2D SEBELUM menggambar latar maupun piksel gambar
        RoundRectangle2D.Float clipShape = new RoundRectangle2D.Float(0, 0, w, h, arc, arc);
        g2.setClip(clipShape);

        if (img != null && img.getWidth() > 0 && img.getHeight() > 0) {
            g2.setColor(ThemeConfig.SOFT_PEDESTAL);
            g2.fillRect(0, 0, w, h);

            int imgW = img.getWidth();
            int imgH = img.getHeight();
            double targetRatio = (double) w / h;
            double srcRatio = (double) imgW / imgH;

            int srcX;
            int srcY;
            int srcW;
            int srcH;
            if (srcRatio > targetRatio) {
                srcH = imgH;
                srcW = Math.max(1, (int) Math.round(imgH * targetRatio));
                srcX = (imgW - srcW) / 2;
                srcY = 0;
            } else {
                srcW = imgW;
                srcH = Math.max(1, (int) Math.round(imgW / targetRatio));
                srcX = 0;
                srcY = (imgH - srcH) / 2;
            }

            g2.drawImage(img, 0, 0, w, h, srcX, srcY, srcX + srcW, srcY + srcH, null);
        } else {
            g2.setColor(ThemeConfig.MINT_TINT);
            g2.fillRect(0, 0, w, h);

            String inisial = ambilInisial(labelFallback);
            float fontSize = Math.max(10f, Math.min(w, h) * 0.32f);
            g2.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, Math.round(fontSize)));
            g2.setColor(ThemeConfig.PRIMARY);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(inisial)) / 2;
            int ty = ((h - fm.getHeight()) / 2) + fm.getAscent();
            g2.drawString(inisial, tx, ty);
        }

        // Gambar garis tepi halus 1px setelah melepas clip isi
        g2.setClip(null);
        g2.setColor(ThemeConfig.BORDER);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, arc, arc));
    }

    private static String ambilInisial(String teks) {
        if (teks == null || teks.isBlank()) {
            return "JM";
        }
        String[] kata = teks.trim().split("\\s+");
        if (kata.length >= 2) {
            return ("" + Character.toUpperCase(kata[0].charAt(0))
                    + Character.toUpperCase(kata[1].charAt(0)));
        }
        String tunggal = kata[0].toUpperCase();
        return tunggal.length() >= 2 ? tunggal.substring(0, 2) : tunggal;
    }

    private static BufferedImage bacaGambarDariSumber(String path) {
        String normal = path.startsWith("/") ? path : "/" + path;
        try (InputStream in = ImageBox.class.getResourceAsStream(normal)) {
            if (in != null) {
                BufferedImage img = ImageIO.read(in);
                if (img != null) {
                    return img;
                }
            }
        } catch (IOException ignored) {
        }

        Path[] kandidat = new Path[] {
            Paths.get(path),
            Paths.get("src", "main", "resources", path.startsWith("/") ? path.substring(1) : path)
        };
        for (Path p : kandidat) {
            try {
                if (Files.exists(p) && Files.isRegularFile(p)) {
                    BufferedImage img = ImageIO.read(p.toFile());
                    if (img != null) {
                        return img;
                    }
                }
            } catch (IOException ignored) {
            }
        }
        return SENTINEL_KOSONG;
    }
}
