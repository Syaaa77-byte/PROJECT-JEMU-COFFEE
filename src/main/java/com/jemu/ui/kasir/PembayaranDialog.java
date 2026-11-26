package com.jemu.ui.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.PembayaranQRIS;
import com.jemu.domain.PembayaranTunai;
import com.jemu.domain.Pesanan;
import com.jemu.domain.Transaksi;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.PillButton;
import com.jemu.ui.components.PrimaryButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.SecondaryButton;
import com.jemu.util.FormatUtil;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.miginfocom.swing.MigLayout;

/**
 * Dialog modal Pembayaran (width 540px) dengan 2 tab pill:
 * {@code [ Tunai ]} (input besar, 4 chip cepat, kalkulasi kembalian real-time) dan
 * {@code [ Simulasi QRIS ]} (banner peringatan demo kuning, QR visual Graphics2D, input referensi & checkbox wajib),
 * dilengkapi proteksi anti-duplikasi tombol submit.
 */
public class PembayaranDialog extends JDialog {

    private static final String TAB_TUNAI = "TAB_TUNAI";
    private static final String TAB_QRIS = "TAB_QRIS";

    private final AplikasiKafe aplikasi;
    private final Pesanan pesanan;
    private final long totalTagihan;

    private Transaksi transaksiBerhasil;
    private boolean sedangMemproses;

    // Tab Tunai
    private final JTextField txtUangDiterima;
    private final RoundedCard boxStatusKembalian;
    private final JLabel lblJudulKembalian;
    private final JLabel lblNominalKembalian;
    private final PrimaryButton btnBayarTunai;

    // Tab Simulasi QRIS
    private final JTextField txtNoReferensi;
    private final JCheckBox chkKonfirmasiQris;
    private final PrimaryButton btnBayarQris;

    public PembayaranDialog(AplikasiKafe aplikasi, Pesanan pesanan) {
        super(aplikasi, "Pembayaran Pesanan — #" + pesanan.getIdPesanan(), true);
        this.aplikasi = aplikasi;
        this.pesanan = pesanan;
        this.totalTagihan = pesanan.hitungTotal();

        setLayout(new MigLayout("insets 22 26 22 26, fillx, wrap 1, gapy 14", "[488!,grow,fill]"));
        getContentPane().setBackground(ThemeConfig.SURFACE);
        setResizable(false);

        // =====================================================================
        // 1. KARTU SOROTAN TOTAL TAGIHAN
        // =====================================================================
        RoundedCard cardSorotan = new RoundedCard(
                new MigLayout("insets 14 18 14 18, fillx, aligny center", "[grow][]"), 14);
        cardSorotan.setCardBackground(ThemeConfig.MINT_TINT);
        cardSorotan.setBorderColor(ThemeConfig.MINT_BORDER);

        JPanel kiriInfo = new JPanel(new MigLayout("insets 0, gapy 2, wrap 1"));
        kiriInfo.setOpaque(false);
        JLabel lblJudulTagihan = new JLabel("Total Tagihan Pembayaran");
        lblJudulTagihan.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblJudulTagihan.setForeground(ThemeConfig.PRIMARY);
        JLabel lblRincianKecil = new JLabel(String.format("Subtotal %s%s",
                FormatUtil.formatRupiah(pesanan.hitungSubtotal()),
                pesanan.hitungDiskon() > 0 ? " • Diskon -" + FormatUtil.formatRupiah(pesanan.hitungDiskon()) : ""));
        lblRincianKecil.setFont(ThemeConfig.FONT_CAPTION);
        lblRincianKecil.setForeground(ThemeConfig.TEXT_SECONDARY);
        kiriInfo.add(lblJudulTagihan);
        kiriInfo.add(lblRincianKecil);

        JLabel lblAngkaTotal = new JLabel(FormatUtil.formatRupiah(totalTagihan));
        lblAngkaTotal.setFont(ThemeConfig.FONT_KPI);
        lblAngkaTotal.setForeground(ThemeConfig.PRIMARY);

        cardSorotan.add(kiriInfo, "growx");
        cardSorotan.add(lblAngkaTotal);

        // =====================================================================
        // 2. 2 TAB PILL: [ Tunai ] & [ Simulasi QRIS ]
        // =====================================================================
        JPanel barTabs = new JPanel(new MigLayout("insets 0, gap 8, fillx", "[50%,fill][50%,fill]"));
        barTabs.setOpaque(false);
        PillButton pillTunai = new PillButton("Tunai", true);
        PillButton pillQris = new PillButton("Simulasi QRIS", false);
        barTabs.add(pillTunai, "h 38!");
        barTabs.add(pillQris, "h 38!");

        CardLayout metodeLayout = new CardLayout();
        JPanel containerMetode = new JPanel(metodeLayout);
        containerMetode.setOpaque(false);

        pillTunai.addActionListener(e -> {
            pillTunai.setAktifPill(true);
            pillQris.setAktifPill(false);
            metodeLayout.show(containerMetode, TAB_TUNAI);
        });
        pillQris.addActionListener(e -> {
            pillTunai.setAktifPill(false);
            pillQris.setAktifPill(true);
            metodeLayout.show(containerMetode, TAB_QRIS);
        });

        // --- ISI TAB TUNAI ---
        JPanel panelTunai = new JPanel(new MigLayout("insets 4 0 0 0, fillx, wrap 1, gapy 10", "[grow,fill]"));
        panelTunai.setOpaque(false);

        JLabel lblInputTunai = new JLabel("Uang Tunai Diterima (Rp)");
        lblInputTunai.setFont(ThemeConfig.FONT_CAPTION_BOLD);

        txtUangDiterima = new JTextField(String.valueOf(totalTagihan));
        txtUangDiterima.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, 18));
        txtUangDiterima.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        // 4 Chip Nominal Cepat
        JPanel rowChips = new JPanel(new MigLayout("insets 0, gap 8, fillx", "[25%,fill][25%,fill][25%,fill][25%,fill]"));
        rowChips.setOpaque(false);
        rowChips.add(buatChipNominal("Uang Pas", totalTagihan), "h 36!");
        rowChips.add(buatChipNominal("Rp 50.000", 50_000L), "h 36!");
        rowChips.add(buatChipNominal("Rp 100.000", 100_000L), "h 36!");
        rowChips.add(buatChipNominal("Rp 200.000", 200_000L), "h 36!");

        boxStatusKembalian = new RoundedCard(
                new MigLayout("insets 12 16 12 16, fillx, aligny center", "[grow][]"), 12);
        lblJudulKembalian = new JLabel("Kembalian");
        lblJudulKembalian.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblNominalKembalian = new JLabel("Rp 0");
        lblNominalKembalian.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, 18));
        boxStatusKembalian.add(lblJudulKembalian);
        boxStatusKembalian.add(lblNominalKembalian);

        btnBayarTunai = new PrimaryButton("Selesaikan Pembayaran Tunai");
        btnBayarTunai.addActionListener(e -> eksekusiPembayaranTunai());

        txtUangDiterima.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                hitungKembalianRealtime();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                hitungKembalianRealtime();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                hitungKembalianRealtime();
            }
        });

        panelTunai.add(lblInputTunai);
        panelTunai.add(txtUangDiterima, "h 46!");
        panelTunai.add(rowChips);
        panelTunai.add(boxStatusKembalian, "gaptop 4");
        panelTunai.add(btnBayarTunai, "h 45!, gaptop 6");

        // --- ISI TAB SIMULASI QRIS ---
        JPanel panelQris = new JPanel(new MigLayout("insets 4 0 0 0, fillx, wrap 1, gapy 10", "[grow,fill]"));
        panelQris.setOpaque(false);

        RoundedCard bannerPeringatan = new RoundedCard(new MigLayout("insets 10 14 10 14, fillx", "[grow,fill]"), 10);
        bannerPeringatan.setCardBackground(ThemeConfig.WARNING_BG);
        bannerPeringatan.setBorderColor(ThemeConfig.WARNING_BORDER);
        JLabel lblBanner = new JLabel(
                "<html><b>MODE SIMULASI QRIS DEMO</b> — Tidak terhubung ke penyedia pembayaran QRIS sungguhan.</html>");
        lblBanner.setFont(ThemeConfig.FONT_CAPTION);
        lblBanner.setForeground(ThemeConfig.WARNING);
        bannerPeringatan.add(lblBanner, "growx");

        JPanel qrWrapper = new JPanel(new MigLayout("insets 6, wrap 1, align center", "[center]"));
        qrWrapper.setOpaque(false);
        qrWrapper.add(new QrDemoVisual(pesanan.getIdPesanan()), "w 148!, h 148!");
        JLabel lblQrBrand = new JLabel("jemu COFFEE • Scan Simulasi " + FormatUtil.formatRupiah(totalTagihan));
        lblQrBrand.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblQrBrand.setForeground(ThemeConfig.TEXT_SECONDARY);
        qrWrapper.add(lblQrBrand, "gaptop 4");

        JLabel lblRef = new JLabel("Nomor Referensi Pembayaran (Wajib)");
        lblRef.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        txtNoReferensi = new JTextField();
        txtNoReferensi.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Contoh: QRIS-JEMU-8801");
        txtNoReferensi.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        chkKonfirmasiQris = new JCheckBox("Saya mengonfirmasi pembayaran simulasi QRIS telah diterima");
        chkKonfirmasiQris.setOpaque(false);
        chkKonfirmasiQris.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        chkKonfirmasiQris.setForeground(ThemeConfig.TEXT_PRIMARY);

        btnBayarQris = new PrimaryButton("Konfirmasi & Selesaikan Pembayaran");
        btnBayarQris.setEnabled(false);
        btnBayarQris.addActionListener(e -> eksekusiPembayaranQris());

        Runnable validasiTombolQris = () -> {
            boolean siap = !sedangMemproses
                    && txtNoReferensi.getText() != null
                    && !txtNoReferensi.getText().trim().isEmpty()
                    && chkKonfirmasiQris.isSelected();
            btnBayarQris.setEnabled(siap);
        };
        txtNoReferensi.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                validasiTombolQris.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                validasiTombolQris.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                validasiTombolQris.run();
            }
        });
        chkKonfirmasiQris.addActionListener(e -> validasiTombolQris.run());

        panelQris.add(bannerPeringatan);
        panelQris.add(qrWrapper);
        panelQris.add(lblRef);
        panelQris.add(txtNoReferensi, "h 40!");
        panelQris.add(chkKonfirmasiQris);
        panelQris.add(btnBayarQris, "h 45!, gaptop 4");

        containerMetode.add(panelTunai, TAB_TUNAI);
        containerMetode.add(panelQris, TAB_QRIS);

        SecondaryButton btnBatalModal = new SecondaryButton("Kembali ke Keranjang");
        btnBatalModal.addActionListener(e -> dispose());

        add(cardSorotan);
        add(barTabs);
        add(containerMetode);
        add(btnBatalModal, "right");

        hitungKembalianRealtime();
        pack();
        setSize(540, getPreferredSize().height);
        setLocationRelativeTo(aplikasi);
    }

    public Transaksi getTransaksiBerhasil() {
        return transaksiBerhasil;
    }

    private SecondaryButton buatChipNominal(String label, long nominal) {
        SecondaryButton chip = new SecondaryButton(label);
        chip.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        chip.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; background: #F4F6F8; foreground: #182026; borderColor: #E6EAEE; "
                + "hoverBackground: #ECF5F2; borderWidth: 1; focusWidth: 0; margin: 4,6,4,6");
        chip.addActionListener(e -> txtUangDiterima.setText(String.valueOf(nominal)));
        return chip;
    }

    private void hitungKembalianRealtime() {
        long uang = parseNominalAman(txtUangDiterima.getText());
        long selisih = uang - totalTagihan;

        if (selisih >= 0) {
            boxStatusKembalian.setCardBackground(ThemeConfig.SUCCESS_BG);
            boxStatusKembalian.setBorderColor(ThemeConfig.SUCCESS_BORDER);
            lblJudulKembalian.setText("Kembalian Pelanggan");
            lblJudulKembalian.setForeground(ThemeConfig.SUCCESS);
            lblNominalKembalian.setText(FormatUtil.formatRupiah(selisih));
            lblNominalKembalian.setForeground(ThemeConfig.SUCCESS);
            btnBayarTunai.setEnabled(!sedangMemproses);
        } else {
            boxStatusKembalian.setCardBackground(ThemeConfig.DANGER_BG);
            boxStatusKembalian.setBorderColor(ThemeConfig.DANGER_BORDER);
            lblJudulKembalian.setText("Nominal Uang Kurang");
            lblJudulKembalian.setForeground(ThemeConfig.DANGER);
            lblNominalKembalian.setText("-" + FormatUtil.formatRupiah(Math.abs(selisih)));
            lblNominalKembalian.setForeground(ThemeConfig.DANGER);
            btnBayarTunai.setEnabled(false);
        }
    }

    private void eksekusiPembayaranTunai() {
        if (sedangMemproses) {
            return;
        }
        sedangMemproses = true;
        btnBayarTunai.setEnabled(false);
        btnBayarQris.setEnabled(false);

        try {
            long uang = parseNominalAman(txtUangDiterima.getText());
            PembayaranTunai metode = new PembayaranTunai(uang);
            this.transaksiBerhasil = aplikasi.getSistem().prosesPembayaran(pesanan, metode);
            dispose();
        } catch (RuntimeException ex) {
            sedangMemproses = false;
            hitungKembalianRealtime();
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Pembayaran Tunai Gagal",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eksekusiPembayaranQris() {
        if (sedangMemproses) {
            return;
        }
        sedangMemproses = true;
        btnBayarQris.setEnabled(false);
        btnBayarTunai.setEnabled(false);

        try {
            PembayaranQRIS metode = new PembayaranQRIS();
            if (chkKonfirmasiQris.isSelected()) {
                metode.konfirmasi(txtNoReferensi.getText());
            }
            this.transaksiBerhasil = aplikasi.getSistem().prosesPembayaran(pesanan, metode);
            dispose();
        } catch (RuntimeException ex) {
            sedangMemproses = false;
            btnBayarQris.setEnabled(true);
            hitungKembalianRealtime();
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Pembayaran Simulasi QRIS Gagal",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static long parseNominalAman(String teks) {
        if (teks == null || teks.isBlank()) {
            return 0L;
        }
        String digits = teks.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    /**
     * Komponen visual QR Demo deterministik bersih yang digambar menggunakan Graphics2D.
     */
    private static final class QrDemoVisual extends JComponent {

        private final int seed;

        private QrDemoVisual(String seedStr) {
            this.seed = seedStr == null ? 42 : seedStr.hashCode();
            setPreferredSize(new Dimension(148, 148));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size = Math.min(getWidth(), getHeight());
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(0, 0, size, size, 14f, 14f));
            g2.setColor(ThemeConfig.BORDER);
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, size - 1f, size - 1f, 14f, 14f));

            int grid = 21;
            int pad = 12;
            int cell = (size - pad * 2) / grid;
            int startX = (size - cell * grid) / 2;
            int startY = (size - cell * grid) / 2;

            g2.setColor(ThemeConfig.TEXT_PRIMARY);
            gambarFinder(g2, startX, startY, cell);
            gambarFinder(g2, startX + (grid - 7) * cell, startY, cell);
            gambarFinder(g2, startX, startY + (grid - 7) * cell, cell);

            for (int r = 0; r < grid; r++) {
                for (int c = 0; c < grid; c++) {
                    if (diAreaFinderAtauTengah(r, c, grid)) {
                        continue;
                    }
                    int hash = (r * 31 + c * 17 + seed) ^ ((r + 3) * (c + 7));
                    if ((hash & 3) == 0 || (hash & 5) == 1) {
                        g2.fillRect(startX + c * cell, startY + r * cell, cell - 1, cell - 1);
                    }
                }
            }

            // Badge tengah j.
            int badge = cell * 5;
            int bx = startX + 8 * cell;
            int by = startY + 8 * cell;
            g2.setColor(ThemeConfig.PRIMARY);
            g2.fill(new RoundRectangle2D.Float(bx, by, badge, badge, 8f, 8f));
            g2.setFont(ThemeConfig.FONT_BODY_BOLD);
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("j.", bx + (badge - fm.stringWidth("j.")) / 2,
                    by + ((badge - fm.getHeight()) / 2) + fm.getAscent());

            g2.dispose();
        }

        private static boolean diAreaFinderAtauTengah(int r, int c, int grid) {
            if (r < 8 && c < 8) {
                return true;
            }
            if (r < 8 && c >= grid - 8) {
                return true;
            }
            if (r >= grid - 8 && c < 8) {
                return true;
            }
            return r >= 8 && r <= 12 && c >= 8 && c <= 12;
        }

        private static void gambarFinder(Graphics2D g2, int x, int y, int cell) {
            g2.fillRect(x, y, 7 * cell, 7 * cell);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + cell, y + cell, 5 * cell, 5 * cell);
            g2.setColor(ThemeConfig.TEXT_PRIMARY);
            g2.fillRect(x + 2 * cell, y + 2 * cell, 3 * cell, 3 * cell);
        }
    }
}
