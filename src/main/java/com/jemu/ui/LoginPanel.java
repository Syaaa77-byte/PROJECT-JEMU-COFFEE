package com.jemu.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.Admin;
import com.jemu.domain.Pengguna;
import com.jemu.ui.components.ImageBox;
import com.jemu.ui.components.JemuWordmark;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.ToastManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.miginfocom.swing.MigLayout;

/**
 * Halaman autentikasi jemu COFFEE bergaya editorial:
 * Kiri (48%) Inset Rounded Photo Hero berlatar seduhan specialty coffee + overlay gradasi Deep Emerald;
 * Kanan (52%) Kartu Form Login putih minimalis terpusat tanpa tombol isi cepat maupun kredensial demo.
 */
public class LoginPanel extends JPanel {

    private static final String LOGIN_INPUT_STYLE =
            "arc: 12; background: #FFFFFF; borderColor: #DCE2E8; focusedBorderColor: #165B49; "
            + "focusWidth: 1; focusColor: #ECF5F2; foreground: #182026; placeholderForeground: #9AA5B1; "
            + "margin: 8,14,8,14";

    private static final String LOGIN_BTN_STYLE =
            "arc: 12; background: #165B49; foreground: #FFFFFF; "
            + "hoverBackground: #114839; pressedBackground: #0D3A2E; "
            + "borderWidth: 0; focusWidth: 0; margin: 10,18,10,18";

    private final AplikasiKafe aplikasi;
    private final JTextField txtUsername;
    private final JPasswordField txtPassword;
    private final RoundedCard panelError;
    private final JLabel lblPesanError;

    public LoginPanel(AplikasiKafe aplikasi) {
        super(new MigLayout("fill, insets 18", "[48%, fill]24[52%, fill]", "[grow, fill]"));
        this.aplikasi = aplikasi;
        setBackground(ThemeConfig.CANVAS_BG);

        // =====================================================================
        // PANEL KIRI (48%): INSET ROUNDED EDITORIAL PHOTO HERO
        // =====================================================================
        HeroBrandPanel heroPanel = new HeroBrandPanel();
        heroPanel.setLayout(new MigLayout("wrap 1, fill, insets 32 34 30 34", "[grow, fill]", "[]push[][]"));

        // Baris Atas: JemuWordmark putih kiri + Glass Pill kanan
        JPanel heroTop = new JPanel(new MigLayout("insets 0, fillx, aligny center", "[]push[]"));
        heroTop.setOpaque(false);
        JemuWordmark logoPutih = new JemuWordmark(JemuWordmark.Varian.BESAR_PUTIH, 32f);
        GlassPill pillStatusHero = new GlassPill(
                "Sistem Operasional Kafe",
                new Color(255, 255, 255, 36),
                new Color(255, 255, 255, 64));
        heroTop.add(logoPutih, "aligny center");
        heroTop.add(pillStatusHero, "aligny center");

        // Bagian Bawah: Headline + Subjudul + 3 Glass Pill Chips
        JPanel heroBottomMain = new JPanel(new MigLayout("wrap 1, fillx, insets 0, gapy 12", "[grow, fill]"));
        heroBottomMain.setOpaque(false);

        JLabel lblHeadline = new JLabel("<html><div style='line-height:1.22;'>"
                + "Satu Ruang Kerja untuk<br>Setiap Seduhan."
                + "</div></html>");
        lblHeadline.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, 27));
        lblHeadline.setForeground(Color.WHITE);

        JLabel lblSubHero = new JLabel("<html><div style='line-height:1.45;'>"
                + "Kelola pesanan kasir, voucher diskon, cetak struk, dan laporan profit jemu COFFEE dalam satu aplikasi."
                + "</div></html>");
        lblSubHero.setFont(ThemeConfig.FONT_BODY);
        lblSubHero.setForeground(new Color(255, 255, 255, 210));

        JPanel rowChips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        rowChips.setOpaque(false);
        Color chipBg = new Color(255, 255, 255, 31);
        Color chipBorder = new Color(255, 255, 255, 56);
        rowChips.add(new GlassPill("POS Cepat", chipBg, chipBorder));
        rowChips.add(new GlassPill("Struk Instan", chipBg, chipBorder));
        rowChips.add(new GlassPill("Analitik Profit", chipBg, chipBorder));

        heroBottomMain.add(lblHeadline, "growx");
        heroBottomMain.add(lblSubHero, "growx");
        heroBottomMain.add(rowChips, "growx, gaptop 4");

        // Footer tipis di dasar Hero
        JPanel heroFooter = new JPanel(new MigLayout("wrap 1, fillx, insets 14 0 0 0, gapy 10", "[grow, fill]"));
        heroFooter.setOpaque(false);

        JPanel dividerTipis = new JPanel();
        dividerTipis.setBackground(new Color(255, 255, 255, 38));
        dividerTipis.setOpaque(true);

        JLabel lblBrandFooter = new JLabel("jemu COFFEE • Point of Sale Desktop");
        lblBrandFooter.setFont(ThemeConfig.FONT_CAPTION);
        lblBrandFooter.setForeground(new Color(255, 255, 255, 178));

        heroFooter.add(dividerTipis, "growx, h 1!");
        heroFooter.add(lblBrandFooter, "left");

        heroPanel.add(heroTop, "growx");
        heroPanel.add(heroBottomMain, "growx");
        heroPanel.add(heroFooter, "growx");

        // =====================================================================
        // PANEL KANAN (52%): KARTU FORM LOGIN MINIMALIS TERPUSAT
        // =====================================================================
        JPanel panelKanan = new JPanel(new MigLayout("wrap 1, insets 0, align center center", "[center]"));
        panelKanan.setBackground(ThemeConfig.CANVAS_BG);

        RoundedCard cardForm = new RoundedCard(
                new MigLayout("insets 38 34 36 34, fillx, wrap 1, hidemode 3", "[grow, fill]"), 22);
        cardForm.setCardBackground(ThemeConfig.SURFACE);
        cardForm.setBorderColor(new Color(0xEA, 0xEC, 0xEF));

        // Header Kartu Rata Tengah: JemuWordmark Emerald + Subjudul
        JemuWordmark logoCard = new JemuWordmark(JemuWordmark.Varian.STANDAR_HIJAU, 32f);

        JLabel lblSubCard = new JLabel("Masuk ke sistem operasional kafe", SwingConstants.CENTER);
        lblSubCard.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.PLAIN, 14).deriveFont(13.5f));
        lblSubCard.setForeground(ThemeConfig.TEXT_SECONDARY);

        // Banner Error Inline (tersembunyi secara default)
        panelError = new RoundedCard(new MigLayout("insets 10 14 10 14, fillx", "[grow, fill]"), 10);
        panelError.setCardBackground(ThemeConfig.DANGER_BG);
        panelError.setBorderColor(ThemeConfig.DANGER_BORDER);
        lblPesanError = new JLabel(" ");
        lblPesanError.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblPesanError.setForeground(ThemeConfig.DANGER);
        panelError.add(lblPesanError, "growx");
        panelError.setVisible(false);

        // Field Username
        JLabel lblUser = buatLabelField("Username");
        txtUsername = new JTextField();
        txtUsername.setFont(ThemeConfig.FONT_BODY);
        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan username");
        txtUsername.putClientProperty(FlatClientProperties.STYLE, LOGIN_INPUT_STYLE);

        // Field Password (identik dengan Username + showRevealButton)
        JLabel lblPass = buatLabelField("Password");
        txtPassword = new JPasswordField();
        txtPassword.setFont(ThemeConfig.FONT_BODY);
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan password");
        txtPassword.putClientProperty(
                FlatClientProperties.STYLE,
                LOGIN_INPUT_STYLE + "; showRevealButton: true");

        // Tombol Masuk
        JButton btnMasuk = new JButton("Masuk");
        btnMasuk.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, 14));
        btnMasuk.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnMasuk.setFocusable(false);
        btnMasuk.putClientProperty(FlatClientProperties.STYLE, LOGIN_BTN_STYLE);

        ActionListener aksiLogin = e -> prosesLogin();
        txtUsername.addActionListener(aksiLogin);
        txtPassword.addActionListener(aksiLogin);
        btnMasuk.addActionListener(aksiLogin);

        cardForm.add(logoCard, "alignx center");
        cardForm.add(lblSubCard, "alignx center, gaptop 10");
        cardForm.add(panelError, "growx, gaptop 14");
        cardForm.add(lblUser, "gaptop 26, gapbottom 6");
        cardForm.add(txtUsername, "h 44!, growx");
        cardForm.add(lblPass, "gaptop 16, gapbottom 6");
        cardForm.add(txtPassword, "h 44!, growx");
        cardForm.add(btnMasuk, "gaptop 22, h 46!, growx");

        panelKanan.add(cardForm, "w 400!");

        add(heroPanel, "grow");
        add(panelKanan, "grow");
    }

    public void resetForm() {
        txtUsername.setText("");
        txtPassword.setText("");
        panelError.setVisible(false);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(() -> txtUsername.requestFocusInWindow());
    }

    private void prosesLogin() {
        String username = txtUsername.getText() == null ? "" : txtUsername.getText().trim();
        char[] password = txtPassword.getPassword();

        if (username.isEmpty() || password.length == 0) {
            tampilkanError("Username dan password wajib diisi.");
            return;
        }

        try {
            Pengguna user = aplikasi.getSistem().login(username, password);
            txtPassword.setText("");
            panelError.setVisible(false);

            ToastManager.sukses(aplikasi, "Selamat datang, " + user.getNama() + " (" + user.getPeran() + ")");
            if (user instanceof Admin) {
                aplikasi.tampilkanDashboard();
            } else {
                aplikasi.tampilkanDashboard();
            }
        } catch (IllegalArgumentException | SecurityException ex) {
            txtPassword.setText("");
            tampilkanError(ex.getMessage());
            txtPassword.requestFocusInWindow();
        }
    }

    private void tampilkanError(String pesan) {
        lblPesanError.setText("<html>" + pesan + "</html>");
        panelError.setVisible(true);
        revalidate();
        repaint();
    }

    private static JLabel buatLabelField(String teks) {
        JLabel lbl = new JLabel(teks);
        lbl.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, 13).deriveFont(12.5f));
        lbl.setForeground(new Color(0x52, 0x60, 0x6D));
        return lbl;
    }

    /**
     * Chip kapsul transparan bergaya glassmorphism halus untuk panel editorial Hero.
     */
    private static final class GlassPill extends JComponent {

        private final String teks;
        private final Color bg;
        private final Color border;

        private GlassPill(String teks, Color bg, Color border) {
            this.teks = teks;
            this.bg = bg;
            this.border = border;
            setOpaque(false);
            setFont(new Font(ThemeConfig.FONT_FAMILY, Font.PLAIN, 12));
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(teks) + 24, 28);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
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
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                RoundRectangle2D.Float pill = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, h, h);
                g2.setColor(bg);
                g2.fill(pill);
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);

                g2.setFont(getFont());
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                int tx = (w - fm.stringWidth(teks)) / 2;
                int ty = ((h - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(teks, tx, ty);
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Panel editorial kiri berbingkai membulat 24px berisi foto specialty coffee (aspect-fill center-crop),
     * overlay LinearGradientPaint Deep Emerald, dan garis tepi halus transparan 1px.
     */
    private static final class HeroBrandPanel extends JPanel {

        private static final String HERO_IMAGE_PATH = "/images/login_hero.jpg";
        private static final String FALLBACK_COFFEE_PATH = "/images/menu/mnu_07.jpg";

        private HeroBrandPanel() {
            setOpaque(false);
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
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                RoundRectangle2D.Float clip = new RoundRectangle2D.Float(0, 0, w, h, 24f, 24f);
                g2.setClip(clip);

                // Layer 1: Foto specialty coffee (aspect-fill center crop) atau fallback gradasi radial
                BufferedImage heroImg = ImageBox.muatGambarTerCache(HERO_IMAGE_PATH);
                if (heroImg == null) {
                    heroImg = ImageBox.muatGambarTerCache(FALLBACK_COFFEE_PATH);
                }

                if (heroImg != null && heroImg.getWidth() > 0 && heroImg.getHeight() > 0) {
                    int imgW = heroImg.getWidth();
                    int imgH = heroImg.getHeight();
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
                    g2.drawImage(heroImg, 0, 0, w, h, srcX, srcY, srcX + srcW, srcY + srcH, null);
                } else {
                    RadialGradientPaint fallback = new RadialGradientPaint(
                            new Point2D.Float(w * 0.35f, h * 0.30f),
                            Math.max(w, h) * 0.85f,
                            new float[] {0.0f, 1.0f},
                            new Color[] {new Color(0x1A, 0x6B, 0x56), new Color(0x0D, 0x34, 0x2A)});
                    g2.setPaint(fallback);
                    g2.fillRect(0, 0, w, h);
                }

                // Layer 2: LinearGradientPaint vertikal Deep Emerald
                LinearGradientPaint overlay = new LinearGradientPaint(
                        0f, 0f,
                        0f, h,
                        new float[] {0.0f, 0.45f, 1.0f},
                        new Color[] {
                            new Color(14, 58, 46, 155),
                            new Color(12, 46, 37, 130),
                            new Color(10, 35, 29, 242)
                        });
                g2.setPaint(overlay);
                g2.fillRect(0, 0, w, h);

                // Layer 3: Border tipis 1px transparan
                g2.setClip(null);
                g2.setColor(new Color(255, 255, 255, 35));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 24f, 24f));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
