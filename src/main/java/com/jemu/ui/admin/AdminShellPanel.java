package com.jemu.ui.admin;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.Pengguna;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.DangerButton;
import com.jemu.ui.components.JemuWordmark;
import com.jemu.ui.components.RoundedCard;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.miginfocom.swing.MigLayout;

/**
 * Shell utama modul Admin dengan sidebar putih {@code 230px} di sebelah kiri
 * dan area kerja dinamis berbasis {@link CardLayout} di sebelah kanan.
 */
public class AdminShellPanel extends JPanel {

    public static final String TAB_DASHBOARD = "ADMIN_DASHBOARD";
    public static final String TAB_MENU = "ADMIN_MENU";
    public static final String TAB_DISKON = "ADMIN_DISKON";
    public static final String TAB_LAPORAN = "ADMIN_LAPORAN";

    private final AplikasiKafe aplikasi;
    private final CardLayout contentCardLayout;
    private final JPanel contentContainer;

    private final AdminDashboardPanel dashboardPanel;
    private final AdminMenuPanel menuPanel;
    private final AdminDiskonPanel diskonPanel;
    private final AdminLaporanPanel laporanPanel;

    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final JLabel lblProfilNama;
    private final JLabel lblProfilPeran;
    private final AvatarBadge avatarBadge;

    public AdminShellPanel(AplikasiKafe aplikasi) {
        super(new MigLayout("insets 0, gap 0, fill", "[230!,fill][grow,fill]", "[fill]"));
        this.aplikasi = aplikasi;
        setBackground(ThemeConfig.CANVAS_BG);

        // =====================================================================
        // SIDEBAR KIRI 230PX (#FFFFFF + BORDER KANAN #E6EAEE)
        // =====================================================================
        JPanel sidebar = new JPanel(new MigLayout(
                "insets 24 16 18 16, fillx, wrap 1",
                "[grow,fill]",
                "[]22[]6[]6[]6[]push[]12[]"));
        sidebar.setBackground(ThemeConfig.SURFACE);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeConfig.BORDER));

        // Header Logo jemu / COFFEE
        JPanel headerBrand = new JPanel(new MigLayout("insets 0 6 4 6, fillx, wrap 1", "[grow,fill]"));
        headerBrand.setOpaque(false);
        headerBrand.add(JemuWordmark.standar(), "left");
        JLabel lblWorkspace = new JLabel("ADMIN WORKSPACE");
        lblWorkspace.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblWorkspace.setForeground(ThemeConfig.TEXT_MUTED);
        headerBrand.add(lblWorkspace, "gaptop 6");

        JButton btnDashboard = buatTombolNav("Overview", TAB_DASHBOARD, aplikasi::tampilkanDashboard);
        JButton btnMenu = buatTombolNav("Kelola Menu", TAB_MENU, aplikasi::tampilkanMenu);
        JButton btnDiskon = buatTombolNav("Kelola Diskon", TAB_DISKON, aplikasi::tampilkanDiskon);
        JButton btnLaporan = buatTombolNav("Laporan Penjualan", TAB_LAPORAN, aplikasi::tampilkanLaporan);

        // Footer Kartu Profil Admin
        RoundedCard profilCard = new RoundedCard(
                new MigLayout("insets 10 12 10 12, gap 10, aligny center", "[][grow,fill]"), 12);
        profilCard.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
        profilCard.setBorderColor(ThemeConfig.BORDER);

        avatarBadge = new AvatarBadge("MJ");
        JPanel infoProfil = new JPanel(new MigLayout("insets 0, gapy 1, wrap 1", "[grow,fill]"));
        infoProfil.setOpaque(false);
        lblProfilNama = new JLabel("Manajer Jemu");
        lblProfilNama.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblProfilNama.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblProfilPeran = new JLabel("Admin • Aktif");
        lblProfilPeran.setFont(ThemeConfig.FONT_CAPTION);
        lblProfilPeran.setForeground(ThemeConfig.TEXT_SECONDARY);
        infoProfil.add(lblProfilNama);
        infoProfil.add(lblProfilPeran);

        profilCard.add(avatarBadge);
        profilCard.add(infoProfil, "growx");

        DangerButton btnLogout = new DangerButton("Logout");
        btnLogout.addActionListener(e -> {
            aplikasi.getSistem().logout();
            aplikasi.tampilkanLogin();
        });

        sidebar.add(headerBrand, "growx");
        sidebar.add(btnDashboard, "h 42!, growx");
        sidebar.add(btnMenu, "h 42!, growx");
        sidebar.add(btnDiskon, "h 42!, growx");
        sidebar.add(btnLaporan, "h 42!, growx");
        sidebar.add(profilCard, "growx");
        sidebar.add(btnLogout, "h 40!, growx");

        // =====================================================================
        // AREA KONTEN KANAN (CARDLAYOUT)
        // =====================================================================
        contentCardLayout = new CardLayout();
        contentContainer = new JPanel(contentCardLayout);
        contentContainer.setBackground(ThemeConfig.CANVAS_BG);

        dashboardPanel = new AdminDashboardPanel(aplikasi);
        menuPanel = new AdminMenuPanel(aplikasi);
        diskonPanel = new AdminDiskonPanel(aplikasi);
        laporanPanel = new AdminLaporanPanel(aplikasi);

        contentContainer.add(dashboardPanel, TAB_DASHBOARD);
        contentContainer.add(menuPanel, TAB_MENU);
        contentContainer.add(diskonPanel, TAB_DISKON);
        contentContainer.add(laporanPanel, TAB_LAPORAN);

        add(sidebar, "growy");
        add(contentContainer, "grow");
    }

    public void bukaTab(String tabKey) {
        segarkanProfil();
        setNavAktif(tabKey);

        switch (tabKey) {
            case TAB_MENU -> menuPanel.segarkanData();
            case TAB_DISKON -> diskonPanel.segarkanData();
            case TAB_LAPORAN -> laporanPanel.segarkanData();
            default -> dashboardPanel.segarkanData();
        }
        contentCardLayout.show(contentContainer, tabKey);
    }

    private void segarkanProfil() {
        Pengguna aktif = aplikasi.getSistem().getPenggunaAktif();
        if (aktif != null) {
            lblProfilNama.setText(aktif.getNama());
            lblProfilPeran.setText("@" + aktif.getUsername() + " • " + aktif.getPeran());
            avatarBadge.setInisial(ambilInisial(aktif.getNama()));
        }
    }

    private JButton buatTombolNav(String label, String key, Runnable aksi) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFocusable(false);
        btn.addActionListener(e -> aksi.run());
        navButtons.put(key, btn);
        terapkanGayaNav(btn, false);
        return btn;
    }

    private void setNavAktif(String activeKey) {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            terapkanGayaNav(entry.getValue(), entry.getKey().equals(activeKey));
        }
    }

    private static void terapkanGayaNav(JButton btn, boolean aktif) {
        if (aktif) {
            btn.setFont(ThemeConfig.FONT_BODY_BOLD);
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 10; background: #ECF5F2; foreground: #165B49; "
                    + "hoverBackground: #E3F0EC; borderColor: #CFE4DC; borderWidth: 1; "
                    + "focusWidth: 0; margin: 8,14,8,14");
        } else {
            btn.setFont(ThemeConfig.FONT_BODY);
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 10; background: #FFFFFF; foreground: #63707E; "
                    + "hoverBackground: #F4F6F8; borderWidth: 0; "
                    + "focusWidth: 0; margin: 8,14,8,14");
        }
    }

    private static String ambilInisial(String nama) {
        if (nama == null || nama.isBlank()) {
            return "AD";
        }
        String[] p = nama.trim().split("\\s+");
        if (p.length >= 2) {
            return ("" + Character.toUpperCase(p[0].charAt(0)) + Character.toUpperCase(p[1].charAt(0)));
        }
        return nama.substring(0, Math.min(2, nama.length())).toUpperCase();
    }

    private static final class AvatarBadge extends JComponent {

        private String inisial;

        private AvatarBadge(String inisial) {
            this.inisial = inisial;
            setPreferredSize(new Dimension(36, 36));
            setMinimumSize(new Dimension(36, 36));
        }

        private void setInisial(String inisial) {
            this.inisial = inisial;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int size = Math.min(getWidth(), getHeight());
            g2.setColor(ThemeConfig.PRIMARY);
            g2.fill(new Ellipse2D.Float(0, 0, size, size));

            g2.setFont(ThemeConfig.FONT_CAPTION_BOLD);
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (size - fm.stringWidth(inisial)) / 2;
            int ty = ((size - fm.getHeight()) / 2) + fm.getAscent();
            g2.drawString(inisial, tx, ty);
            g2.dispose();
        }
    }
}
