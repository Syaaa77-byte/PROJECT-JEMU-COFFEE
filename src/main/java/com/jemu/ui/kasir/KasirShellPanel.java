package com.jemu.ui.kasir;

import com.jemu.AplikasiKafe;
import com.jemu.domain.Pengguna;
import com.jemu.domain.Pesanan;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.JemuWordmark;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.StatusBadge;
import com.jemu.util.FormatUtil;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.miginfocom.swing.MigLayout;

/**
 * Shell utama Modul Kasir jemu COFFEE:
 * Slim Icon Rail {@code 72px} di kiri (monogram mini {@code j.}, 3 ikon navigasi dengan badge DRAFT aktif,
 * tombol Logout di bawah), Topbar bersih ber-logo {@link JemuWordmark} tanpa teks tambahan di sebelahnya,
 * profil Kasir aktif + jam lokal live di kanan, serta area kerja {@link CardLayout}.
 */
public class KasirShellPanel extends JPanel {

    public static final String TAB_DASHBOARD = "KASIR_DASHBOARD";
    public static final String TAB_PESANAN = "KASIR_PESANAN";
    public static final String TAB_RIWAYAT = "KASIR_RIWAYAT";

    private final AplikasiKafe aplikasi;
    private final CardLayout contentCardLayout;
    private final JPanel contentContainer;

    private final KasirDashboardPanel dashboardPanel;
    private final KasirPesananPanel pesananPanel;
    private final KasirRiwayatPanel riwayatPanel;

    private final Map<String, RailIconButton> railButtons = new LinkedHashMap<>();
    private final RailIconButton btnRailRiwayat;

    private final JLabel lblJamLive;
    private final JLabel lblNamaKasir;
    private final AvatarMini avatarKasir;
    private final Timer timerJam;

    public KasirShellPanel(AplikasiKafe aplikasi) {
        super(new MigLayout("insets 0, gap 0, fill", "[72!,fill][grow,fill]", "[fill]"));
        this.aplikasi = aplikasi;
        setBackground(ThemeConfig.CANVAS_BG);

        // =====================================================================
        // 1. SLIM ICON RAIL KIRI (72PX, #FFFFFF, BORDER KANAN #E6EAEE)
        // =====================================================================
        JPanel iconRail = new JPanel(new MigLayout(
                "insets 18 12 18 12, fillx, wrap 1",
                "[center]",
                "[]24[]10[]10[]push[]"));
        iconRail.setBackground(ThemeConfig.SURFACE);
        iconRail.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeConfig.BORDER));

        JemuWordmark miniLogo = JemuWordmark.miniRail();

        RailIconButton btnRailDashboard = new RailIconButton(
                JenisIkon.DASHBOARD, "Dashboard Kasir", false);
        btnRailDashboard.addActionListener(e -> bukaTab(TAB_DASHBOARD));

        RailIconButton btnRailPesanan = new RailIconButton(
                JenisIkon.POS, "Buat Pesanan (POS)", false);
        btnRailPesanan.addActionListener(e -> aplikasi.tampilkanPesanan());

        btnRailRiwayat = new RailIconButton(
                JenisIkon.RIWAYAT, "Riwayat Pesanan", false);
        btnRailRiwayat.addActionListener(e -> aplikasi.tampilkanRiwayat());

        railButtons.put(TAB_DASHBOARD, btnRailDashboard);
        railButtons.put(TAB_PESANAN, btnRailPesanan);
        railButtons.put(TAB_RIWAYAT, btnRailRiwayat);

        RailIconButton btnRailLogout = new RailIconButton(
                JenisIkon.LOGOUT, "Logout", true);
        btnRailLogout.addActionListener(e -> aksiLogout());

        iconRail.add(miniLogo, "w 40!, h 40!");
        iconRail.add(btnRailDashboard, "w 46!, h 46!");
        iconRail.add(btnRailPesanan, "w 46!, h 46!");
        iconRail.add(btnRailRiwayat, "w 46!, h 46!");
        iconRail.add(btnRailLogout, "w 46!, h 46!");

        // =====================================================================
        // 2. AREA KANAN: TOPBAR KASIR BERSIH + KONTEN UTAMA
        // =====================================================================
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(ThemeConfig.CANVAS_BG);

        // Topbar: Kiri hanya JemuWordmark bersih, Kanan: Jam live + Profil Kasir aktif
        JPanel topbar = new JPanel(new MigLayout("insets 10 24 10 24, fillx, aligny center", "[]push[]12[]", "[42!]"));
        topbar.setBackground(ThemeConfig.SURFACE);
        topbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeConfig.BORDER));

        JemuWordmark wordmarkTop = JemuWordmark.standar();

        RoundedCard pillJam = new RoundedCard(new MigLayout("insets 5 14 5 14, fill, aligny center"), 999);
        pillJam.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
        pillJam.setBorderColor(ThemeConfig.BORDER);
        lblJamLive = new JLabel();
        lblJamLive.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblJamLive.setForeground(ThemeConfig.TEXT_SECONDARY);
        pillJam.add(lblJamLive, "aligny center");

        RoundedCard pillProfil = new RoundedCard(new MigLayout("insets 4 12 4 8, gap 8, fill, aligny center"), 999);
        pillProfil.setCardBackground(ThemeConfig.SURFACE);
        pillProfil.setBorderColor(ThemeConfig.BORDER);
        avatarKasir = new AvatarMini("KS");
        lblNamaKasir = new JLabel("Kasir");
        lblNamaKasir.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblNamaKasir.setForeground(ThemeConfig.TEXT_PRIMARY);
        StatusBadge badgePeran = new StatusBadge("Kasir", StatusBadge.Tipe.MINT);
        pillProfil.add(avatarKasir, "w 26!, h 26!, aligny center");
        pillProfil.add(lblNamaKasir, "aligny center");
        pillProfil.add(badgePeran, "aligny center");

        topbar.add(wordmarkTop, "aligny center");
        topbar.add(pillJam, "h 36!, aligny center");
        topbar.add(pillProfil, "h 36!, aligny center");

        contentCardLayout = new CardLayout();
        contentContainer = new JPanel(contentCardLayout);
        contentContainer.setBackground(ThemeConfig.CANVAS_BG);

        dashboardPanel = new KasirDashboardPanel(aplikasi, this);
        pesananPanel = new KasirPesananPanel(aplikasi, this);
        riwayatPanel = new KasirRiwayatPanel(aplikasi, this);

        contentContainer.add(dashboardPanel, TAB_DASHBOARD);
        contentContainer.add(pesananPanel, TAB_PESANAN);
        contentContainer.add(riwayatPanel, TAB_RIWAYAT);

        mainArea.add(topbar, BorderLayout.NORTH);
        mainArea.add(contentContainer, BorderLayout.CENTER);

        add(iconRail, "growy");
        add(mainArea, "grow");

        perbaruiJam();
        timerJam = new Timer(1000, e -> perbaruiJam());
        timerJam.start();
    }

    public void bukaTab(String tabKey) {
        segarkanHeaderKasir();
        perbaruiBadgeDraft();

        for (Map.Entry<String, RailIconButton> en : railButtons.entrySet()) {
            en.getValue().setAktif(en.getKey().equals(tabKey));
        }

        switch (tabKey) {
            case TAB_PESANAN -> pesananPanel.segarkanKatalogDanKeranjang();
            case TAB_RIWAYAT -> riwayatPanel.segarkanData();
            default -> dashboardPanel.segarkanData();
        }
        contentCardLayout.show(contentContainer, tabKey);
    }

    public void mulaiPesananBaruSegar() {
        pesananPanel.buatKeranjangBaruSegar();
        bukaTab(TAB_PESANAN);
    }

    public void lanjutkanPesananDraft(Pesanan draft) {
        if (draft == null) {
            return;
        }
        pesananPanel.muatPesananDraft(draft);
        bukaTab(TAB_PESANAN);
    }

    public void bukaDialogPembayaranAktif() {
        bukaTab(TAB_PESANAN);
        pesananPanel.bukaDialogPembayaran();
    }

    public void perbaruiBadgeDraft() {
        Pengguna u = aplikasi.getSistem().getPenggunaAktif();
        if (u != null && u.boleh(Pengguna.AKSI_BUAT_PESANAN)) {
            int jmlDraft = aplikasi.getSistem().ambilPesananDraftKasirAktif().size();
            btnRailRiwayat.setBadgeCount(jmlDraft);
        } else {
            btnRailRiwayat.setBadgeCount(0);
        }
    }

    private void aksiLogout() {
        pesananPanel.resetSesiKasir();
        aplikasi.getSistem().logout();
        aplikasi.tampilkanLogin();
    }

    private void segarkanHeaderKasir() {
        Pengguna u = aplikasi.getSistem().getPenggunaAktif();
        if (u != null) {
            String nama = u.getNama().trim();
            lblNamaKasir.setText(nama);
            String[] kata = nama.split("\\s+");
            String inisial = kata.length >= 2
                    ? ("" + Character.toUpperCase(kata[0].charAt(0)) + Character.toUpperCase(kata[1].charAt(0)))
                    : nama.substring(0, Math.min(2, nama.length())).toUpperCase();
            avatarKasir.setInisial(inisial);
            revalidate();
            repaint();
        }
    }

    private void perbaruiJam() {
        lblJamLive.setText(FormatUtil.formatTanggalWaktuLengkap(LocalDateTime.now()));
    }

    private enum JenisIkon {
        DASHBOARD,
        POS,
        RIWAYAT,
        LOGOUT
    }

    /**
     * Tombol ikon vektor halus untuk Slim Icon Rail Kasir lengkap dengan indikator aktif & badge angka DRAFT.
     */
    private static final class RailIconButton extends JButton {

        private final JenisIkon jenis;
        private final boolean modeBahaya;
        private boolean aktif;
        private int badgeCount;

        private RailIconButton(JenisIkon jenis, String tooltip, boolean modeBahaya) {
            this.jenis = jenis;
            this.modeBahaya = modeBahaya;
            setToolTipText(tooltip);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        private void setAktif(boolean aktif) {
            this.aktif = aktif;
            repaint();
        }

        private void setBadgeCount(int count) {
            this.badgeCount = Math.max(0, count);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();
            boolean hover = getModel().isRollover();

            if (aktif) {
                g2.setColor(ThemeConfig.MINT_TINT);
                g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 12f, 12f));
                g2.setColor(ThemeConfig.MINT_BORDER);
                g2.draw(new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, 12f, 12f));

                g2.setColor(ThemeConfig.PRIMARY);
                g2.fill(new RoundRectangle2D.Float(0, h * 0.24f, 3.5f, h * 0.52f, 3f, 3f));
            } else if (hover) {
                g2.setColor(modeBahaya ? ThemeConfig.DANGER_BG : ThemeConfig.SOFT_PEDESTAL);
                g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 12f, 12f));
            }

            Color warnaIkon = modeBahaya
                    ? ThemeConfig.DANGER
                    : (aktif ? ThemeConfig.PRIMARY : ThemeConfig.TEXT_SECONDARY);
            g2.setColor(warnaIkon);
            g2.setStroke(new BasicStroke(1.85f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int cx = w / 2;
            int cy = h / 2;
            switch (jenis) {
                case DASHBOARD -> {
                    g2.draw(new RoundRectangle2D.Float(cx - 8, cy - 8, 7, 7, 2.5f, 2.5f));
                    g2.draw(new RoundRectangle2D.Float(cx + 1, cy - 8, 7, 7, 2.5f, 2.5f));
                    g2.draw(new RoundRectangle2D.Float(cx - 8, cy + 1, 7, 7, 2.5f, 2.5f));
                    g2.draw(new RoundRectangle2D.Float(cx + 1, cy + 1, 7, 7, 2.5f, 2.5f));
                }
                case POS -> {
                    g2.draw(new RoundRectangle2D.Float(cx - 8, cy - 5, 16, 14, 4f, 4f));
                    Path2D handle = new Path2D.Float();
                    handle.moveTo(cx - 4, cy - 5);
                    handle.curveTo(cx - 4, cy - 10, cx + 4, cy - 10, cx + 4, cy - 5);
                    g2.draw(handle);
                    g2.drawLine(cx, cy - 1, cx, cy + 5);
                    g2.drawLine(cx - 3, cy + 2, cx + 3, cy + 2);
                }
                case RIWAYAT -> {
                    g2.draw(new RoundRectangle2D.Float(cx - 7, cy - 9, 14, 18, 3f, 3f));
                    g2.drawLine(cx - 4, cy - 4, cx + 4, cy - 4);
                    g2.drawLine(cx - 4, cy, cx + 4, cy);
                    g2.drawLine(cx - 4, cy + 4, cx + 1, cy + 4);
                }
                case LOGOUT -> {
                    Path2D door = new Path2D.Float();
                    door.moveTo(cx - 1, cy - 8);
                    door.lineTo(cx - 7, cy - 8);
                    door.lineTo(cx - 7, cy + 8);
                    door.lineTo(cx - 1, cy + 8);
                    g2.draw(door);
                    g2.drawLine(cx - 3, cy, cx + 8, cy);
                    g2.drawLine(cx + 4, cy - 4, cx + 8, cy);
                    g2.drawLine(cx + 4, cy + 4, cx + 8, cy);
                }
            }

            if (badgeCount > 0) {
                String bText = badgeCount > 9 ? "9+" : String.valueOf(badgeCount);
                g2.setFont(ThemeConfig.FONT_CAPTION_BOLD.deriveFont(10f));
                FontMetrics fm = g2.getFontMetrics();
                int bw = Math.max(17, fm.stringWidth(bText) + 8);
                int bh = 17;
                int bx = w - bw - 3;
                int by = 3;

                g2.setColor(ThemeConfig.WARNING);
                g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh, bh, bh));
                g2.setColor(Color.WHITE);
                int tx = bx + (bw - fm.stringWidth(bText)) / 2;
                int ty = by + ((bh - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(bText, tx, ty);
            }

            g2.dispose();
        }
    }

    private static final class AvatarMini extends JComponent {

        private String inisial;

        private AvatarMini(String inisial) {
            this.inisial = inisial;
            setPreferredSize(new Dimension(28, 28));
        }

        private void setInisial(String inisial) {
            this.inisial = inisial;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight());
            g2.setColor(ThemeConfig.PRIMARY);
            g2.fill(new Ellipse2D.Float(0, 0, s, s));
            g2.setFont(ThemeConfig.FONT_CAPTION_BOLD.deriveFont(10.5f));
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(inisial, (s - fm.stringWidth(inisial)) / 2, ((s - fm.getHeight()) / 2) + fm.getAscent());
            g2.dispose();
        }
    }
}
