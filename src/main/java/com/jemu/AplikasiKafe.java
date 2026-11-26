package com.jemu;

import com.jemu.domain.Admin;
import com.jemu.service.SistemKafe;
import com.jemu.ui.LoginPanel;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.admin.AdminShellPanel;
import com.jemu.ui.kasir.KasirShellPanel;
import java.awt.CardLayout;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Jendela utama aplikasi desktop jemu COFFEE — Coffee Shop Management & Point of Sale System.
 * Menggunakan {@link CardLayout} untuk berpindah mulus antar layar Login, Modul Admin, dan Modul Kasir.
 */
public class AplikasiKafe extends JFrame {

    private static final String CARD_LOGIN = "CARD_LOGIN";
    private static final String CARD_ADMIN = "CARD_ADMIN";
    private static final String CARD_KASIR = "CARD_KASIR";

    private SistemKafe sistem;
    private final CardLayout rootCardLayout;
    private final JPanel rootContainer;

    private final LoginPanel loginPanel;
    private final AdminShellPanel adminShellPanel;
    private final KasirShellPanel kasirShellPanel;

    public AplikasiKafe() {
        this(new SistemKafe());
    }

    public AplikasiKafe(SistemKafe sistem) {
        super("jemu COFFEE — Point of Sale System");
        this.sistem = sistem;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(new Dimension(1366, 768));
        setMinimumSize(new Dimension(1140, 700));
        setLocationRelativeTo(null);

        rootCardLayout = new CardLayout();
        rootContainer = new JPanel(rootCardLayout);
        rootContainer.setBackground(ThemeConfig.CANVAS_BG);

        loginPanel = new LoginPanel(this);
        adminShellPanel = new AdminShellPanel(this);
        kasirShellPanel = new KasirShellPanel(this);

        rootContainer.add(loginPanel, CARD_LOGIN);
        rootContainer.add(adminShellPanel, CARD_ADMIN);
        rootContainer.add(kasirShellPanel, CARD_KASIR);

        setContentPane(rootContainer);
        tampilkanLogin();
    }

    public SistemKafe getSistem() {
        return sistem;
    }

    public void tampilkanLogin() {
        loginPanel.resetForm();
        rootCardLayout.show(rootContainer, CARD_LOGIN);
    }

    public void tampilkanDashboard() {
        if (sistem.getPenggunaAktif() instanceof Admin) {
            adminShellPanel.bukaTab(AdminShellPanel.TAB_DASHBOARD);
            rootCardLayout.show(rootContainer, CARD_ADMIN);
        } else {
            kasirShellPanel.bukaTab(KasirShellPanel.TAB_DASHBOARD);
            rootCardLayout.show(rootContainer, CARD_KASIR);
        }
    }

    public void tampilkanMenu() {
        adminShellPanel.bukaTab(AdminShellPanel.TAB_MENU);
        rootCardLayout.show(rootContainer, CARD_ADMIN);
    }

    public void tampilkanDiskon() {
        adminShellPanel.bukaTab(AdminShellPanel.TAB_DISKON);
        rootCardLayout.show(rootContainer, CARD_ADMIN);
    }

    public void tampilkanLaporan() {
        adminShellPanel.bukaTab(AdminShellPanel.TAB_LAPORAN);
        rootCardLayout.show(rootContainer, CARD_ADMIN);
    }

    public void tampilkanPesanan() {
        kasirShellPanel.bukaTab(KasirShellPanel.TAB_PESANAN);
        rootCardLayout.show(rootContainer, CARD_KASIR);
    }

    public void tampilkanPembayaran() {
        rootCardLayout.show(rootContainer, CARD_KASIR);
        kasirShellPanel.bukaDialogPembayaranAktif();
    }

    public void tampilkanRiwayat() {
        kasirShellPanel.bukaTab(KasirShellPanel.TAB_RIWAYAT);
        rootCardLayout.show(rootContainer, CARD_KASIR);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ThemeConfig.setup();
            SistemKafe sistemKafe = new SistemKafe();
            AplikasiKafe frame = new AplikasiKafe(sistemKafe);
            frame.setVisible(true);
        });
    }
}
