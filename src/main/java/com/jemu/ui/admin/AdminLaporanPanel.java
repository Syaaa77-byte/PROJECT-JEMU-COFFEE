package com.jemu.ui.admin;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.LaporanPenjualan;
import com.jemu.domain.LaporanPenjualan.ItemPerforma;
import com.jemu.domain.LaporanPenjualan.RincianKerugian;
import com.jemu.domain.MenuItem;
import com.jemu.domain.PembayaranQRIS;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.ImageBox;
import com.jemu.ui.components.PillButton;
import com.jemu.ui.components.PrimaryButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.ScrollablePanel;
import com.jemu.ui.components.SecondaryButton;
import com.jemu.ui.components.StatusBadge;
import com.jemu.ui.components.ToastManager;
import com.jemu.util.FormatUtil;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Modul Laporan Penjualan Admin menggunakan {@link ScrollablePanel}, filter bar 1 baris ringkas,
 * {@link GridLayout} 4 kartu KPI sama rata, perbandingan Best Seller vs Kurang Peminat 50:50,
 * tabel Rekap Item Terjual, serta Ekspor CSV.
 */
public class AdminLaporanPanel extends JPanel {

    private static final String CARD_TABEL = "TABEL_ISI";
    private static final String CARD_KOSONG = "EMPTY_STATE";

    private final AplikasiKafe aplikasi;
    private LocalDate tanggalAwal;
    private LocalDate tanggalAkhir;
    private LaporanPenjualan laporanAktif;

    private final PillButton btnPresetHariIni;
    private final PillButton btnPresetSeminggu;
    private final PillButton btnPresetSebulan;
    private final JTextField txtTanggalAwal;
    private final JTextField txtTanggalAkhir;
    private final JLabel lblSubJudulPeriode;

    // 4 KPI Cards
    private final JLabel lblKpiOmzet;
    private final JLabel lblSubOmzet;
    private final JLabel lblKpiProfit;
    private final JLabel lblSubProfit;
    private final JLabel lblKpiKerugian;
    private final JLabel lblSubKerugian;
    private final JLabel lblKpiTransaksi;
    private final JLabel lblSubMetode;

    // Best Seller, Kurang Peminat & Tabel Rekap Item Terjual
    private final JPanel panelBestSeller;
    private final JPanel panelKurangPeminat;
    private final DefaultTableModel modelRekapItem;
    private final CardLayout rekapCardLayout;
    private final JPanel containerRekap;

    public AdminLaporanPanel(AplikasiKafe aplikasi) {
        super(new BorderLayout());
        this.aplikasi = aplikasi;
        setBackground(ThemeConfig.CANVAS_BG);

        this.tanggalAkhir = LocalDate.now();
        this.tanggalAwal = tanggalAkhir.minusDays(29);

        ScrollablePanel konten = new ScrollablePanel(new MigLayout(
                "wrap 1, fillx, insets 24",
                "[grow, fill]",
                "[]14[]18[]18[]18[]"));
        konten.setBackground(ThemeConfig.CANVAS_BG);

        // =====================================================================
        // 1. HEADER JUDUL LAPORAN
        // =====================================================================
        JPanel boxJudul = new JPanel(new MigLayout("insets 0, gapy 2, wrap 1"));
        boxJudul.setOpaque(false);
        JLabel lblJudul = new JLabel("Laporan Analitik Penjualan");
        lblJudul.setFont(ThemeConfig.FONT_TITLE);
        lblJudul.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblSubJudulPeriode = new JLabel("Memuat laporan periode...");
        lblSubJudulPeriode.setFont(ThemeConfig.FONT_BODY);
        lblSubJudulPeriode.setForeground(ThemeConfig.TEXT_SECONDARY);
        boxJudul.add(lblJudul);
        boxJudul.add(lblSubJudulPeriode);

        // =====================================================================
        // 2. FILTER CARD 1 BARIS (Preset + Tanggal Awal + s.d. + Tanggal Akhir + Terapkan + Ekspor CSV)
        // =====================================================================
        RoundedCard cardFilter = new RoundedCard(
                new MigLayout("fillx, insets 12 16, gap 8, aligny center", "[][grow][][][][][]"));

        JPanel grupPreset = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        grupPreset.setOpaque(false);
        btnPresetHariIni = new PillButton("Hari Ini", false);
        btnPresetSeminggu = new PillButton("Seminggu", false);
        btnPresetSebulan = new PillButton("Sebulan", true);

        btnPresetHariIni.addActionListener(e -> terapkanPreset(0, btnPresetHariIni));
        btnPresetSeminggu.addActionListener(e -> terapkanPreset(6, btnPresetSeminggu));
        btnPresetSebulan.addActionListener(e -> terapkanPreset(29, btnPresetSebulan));
        grupPreset.add(btnPresetHariIni);
        grupPreset.add(btnPresetSeminggu);
        grupPreset.add(btnPresetSebulan);

        txtTanggalAwal = new JTextField(tanggalAwal.toString());
        txtTanggalAwal.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "YYYY-MM-DD");
        txtTanggalAwal.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        JLabel lblSampai = new JLabel("s.d.");
        lblSampai.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblSampai.setForeground(ThemeConfig.TEXT_SECONDARY);

        txtTanggalAkhir = new JTextField(tanggalAkhir.toString());
        txtTanggalAkhir.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "YYYY-MM-DD");
        txtTanggalAkhir.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);

        SecondaryButton btnTerapkan = new SecondaryButton("Terapkan");
        btnTerapkan.addActionListener(e -> terapkanRentangKustom());

        PrimaryButton btnEksporCsv = new PrimaryButton("Ekspor CSV");
        btnEksporCsv.addActionListener(e -> aksiEksporCsv());

        cardFilter.add(grupPreset);
        cardFilter.add(new JLabel(""), "growx");
        cardFilter.add(txtTanggalAwal, "w 115!, h 38!");
        cardFilter.add(lblSampai);
        cardFilter.add(txtTanggalAkhir, "w 115!, h 38!");
        cardFilter.add(btnTerapkan, "h 38!");
        cardFilter.add(btnEksporCsv, "h 38!");

        // =====================================================================
        // 3. BARIS 4 KPI CARDS (GRIDLAYOUT 1x4 TEPAT 25% SAMA RATA)
        // =====================================================================
        JPanel rowKpi = new JPanel(new GridLayout(1, 4, 14, 0));
        rowKpi.setOpaque(false);

        RoundedCard cOmzet = new RoundedCard(new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 4", "[grow, fill]"));
        cOmzet.add(judulKpi("Total Omzet Bersih", ThemeConfig.PRIMARY));
        lblKpiOmzet = nilaiKpi(ThemeConfig.TEXT_PRIMARY);
        lblSubOmzet = subKpi();
        cOmzet.add(lblKpiOmzet);
        cOmzet.add(lblSubOmzet);

        RoundedCard cProfit = new RoundedCard(new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 4", "[grow, fill]"));
        cProfit.add(judulKpi("Total Profit (Laba Bersih)", ThemeConfig.SUCCESS));
        lblKpiProfit = nilaiKpi(ThemeConfig.SUCCESS);
        lblSubProfit = subKpi();
        cProfit.add(lblKpiProfit);
        cProfit.add(lblSubProfit);

        RoundedCard cRugi = new RoundedCard(new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 4", "[grow, fill]"));
        cRugi.add(judulKpi("Total Kerugian", ThemeConfig.DANGER));
        lblKpiKerugian = nilaiKpi(ThemeConfig.DANGER);
        lblSubKerugian = subKpi();
        cRugi.add(lblKpiKerugian);
        cRugi.add(lblSubKerugian);

        RoundedCard cTrx = new RoundedCard(new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 4", "[grow, fill]"));
        cTrx.add(judulKpi("Transaksi & Rekap Metode", ThemeConfig.TEXT_SECONDARY));
        lblKpiTransaksi = nilaiKpi(ThemeConfig.TEXT_PRIMARY);
        lblSubMetode = subKpi();
        cTrx.add(lblKpiTransaksi);
        cTrx.add(lblSubMetode);

        rowKpi.add(cOmzet);
        rowKpi.add(cProfit);
        rowKpi.add(cRugi);
        rowKpi.add(cTrx);

        // =====================================================================
        // 4. PANEL BERDAMPINGAN 50:50 (BEST SELLER VS KURANG PEMINAT)
        // =====================================================================
        JPanel rowPerforma = new JPanel(new GridLayout(1, 2, 14, 0));
        rowPerforma.setOpaque(false);

        RoundedCard cardBest = new RoundedCard(
                new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 8", "[grow, fill]"));
        JLabel tBest = new JLabel("Menu Best Seller (Periode Terpilih)");
        tBest.setFont(ThemeConfig.FONT_SECTION);
        panelBestSeller = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 8", "[grow, fill]"));
        panelBestSeller.setOpaque(false);
        cardBest.add(tBest, "gapbottom 4");
        cardBest.add(panelBestSeller, "growx");

        RoundedCard cardKurang = new RoundedCard(
                new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 8", "[grow, fill]"));
        JLabel tKurang = new JLabel("Menu Kurang Peminat (Termasuk 0 Terjual)");
        tKurang.setFont(ThemeConfig.FONT_SECTION);
        panelKurangPeminat = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 8", "[grow, fill]"));
        panelKurangPeminat.setOpaque(false);
        cardKurang.add(tKurang, "gapbottom 4");
        cardKurang.add(panelKurangPeminat, "growx");

        rowPerforma.add(cardBest);
        rowPerforma.add(cardKurang);

        // =====================================================================
        // 5. TABEL REKAP ITEM TERJUAL LENGKAP + EMPTY STATE RAPI
        // =====================================================================
        RoundedCard cardRekap = new RoundedCard(
                new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 10", "[grow, fill]"));
        JLabel tRekap = new JLabel("Rekapitulasi Item Menu Terjual");
        tRekap.setFont(ThemeConfig.FONT_SECTION);
        cardRekap.add(tRekap);

        modelRekapItem = new DefaultTableModel(
                new Object[] {"ID Menu", "Nama Menu", "Grup", "Qty Terjual", "Omzet Kotor", "Total Modal (HPP)", "Estimasi Profit"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable tabelRekap = new JTable(modelRekapItem);
        tabelRekap.setRowHeight(44);
        tabelRekap.setShowVerticalLines(false);
        tabelRekap.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer tengahRenderer = new DefaultTableCellRenderer();
        tengahRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        tabelRekap.getColumnModel().getColumn(3).setCellRenderer(tengahRenderer);

        DefaultTableCellRenderer kananRenderer = new DefaultTableCellRenderer();
        kananRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        tabelRekap.getColumnModel().getColumn(4).setCellRenderer(kananRenderer);
        tabelRekap.getColumnModel().getColumn(5).setCellRenderer(kananRenderer);
        tabelRekap.getColumnModel().getColumn(6).setCellRenderer(kananRenderer);

        JScrollPane scrollRekap = new JScrollPane(tabelRekap);
        scrollRekap.setBorder(BorderFactory.createLineBorder(ThemeConfig.BORDER, 1));
        scrollRekap.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollRekap.getVerticalScrollBar().setUnitIncrement(16);
        scrollRekap.getViewport().setBackground(ThemeConfig.SURFACE);
        scrollRekap.setPreferredSize(new Dimension(100, 250));

        JPanel panelKosong = new JPanel(new MigLayout("insets 36, fill, wrap 1", "[center]", "push[]6[]push"));
        panelKosong.setBackground(ThemeConfig.SOFT_PEDESTAL);
        panelKosong.setBorder(BorderFactory.createLineBorder(ThemeConfig.BORDER, 1));
        JLabel lblKosongJudul = new JLabel("Tidak Ada Transaksi Penjualan pada Periode Ini");
        lblKosongJudul.setFont(ThemeConfig.FONT_SECTION);
        lblKosongJudul.setForeground(ThemeConfig.TEXT_PRIMARY);
        JLabel lblKosongSub = new JLabel("Seluruh indikator omzet, modal, profit, dan item terjual bernilai Rp 0.");
        lblKosongSub.setFont(ThemeConfig.FONT_BODY);
        lblKosongSub.setForeground(ThemeConfig.TEXT_SECONDARY);
        panelKosong.add(lblKosongJudul);
        panelKosong.add(lblKosongSub);

        rekapCardLayout = new CardLayout();
        containerRekap = new JPanel(rekapCardLayout);
        containerRekap.setOpaque(false);
        containerRekap.add(scrollRekap, CARD_TABEL);
        containerRekap.add(panelKosong, CARD_KOSONG);
        cardRekap.add(containerRekap, "growx, h 255!");

        konten.add(boxJudul, "growx");
        konten.add(cardFilter, "growx");
        konten.add(rowKpi, "growx, h 114!");
        konten.add(rowPerforma, "growx");
        konten.add(cardRekap, "growx");

        JScrollPane rootScroll = new JScrollPane(konten);
        rootScroll.setBorder(BorderFactory.createEmptyBorder());
        rootScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rootScroll.getVerticalScrollBar().setUnitIncrement(16);
        rootScroll.getViewport().setBackground(ThemeConfig.CANVAS_BG);
        add(rootScroll, BorderLayout.CENTER);
    }

    private void terapkanPreset(int mundurHari, PillButton aktifBtn) {
        tanggalAkhir = LocalDate.now();
        tanggalAwal = tanggalAkhir.minusDays(mundurHari);
        txtTanggalAwal.setText(tanggalAwal.toString());
        txtTanggalAkhir.setText(tanggalAkhir.toString());

        btnPresetHariIni.setAktifPill(aktifBtn == btnPresetHariIni);
        btnPresetSeminggu.setAktifPill(aktifBtn == btnPresetSeminggu);
        btnPresetSebulan.setAktifPill(aktifBtn == btnPresetSebulan);
        segarkanData();
    }

    private void terapkanRentangKustom() {
        try {
            LocalDate awal = LocalDate.parse(txtTanggalAwal.getText().trim());
            LocalDate akhir = LocalDate.parse(txtTanggalAkhir.getText().trim());
            if (akhir.isBefore(awal)) {
                JOptionPane.showMessageDialog(aplikasi,
                        "Tanggal akhir tidak boleh lebih awal dari tanggal awal.",
                        "Rentang Tanggal Tidak Valid",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            this.tanggalAwal = awal;
            this.tanggalAkhir = akhir;
            btnPresetHariIni.setAktifPill(false);
            btnPresetSeminggu.setAktifPill(false);
            btnPresetSebulan.setAktifPill(false);
            segarkanData();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(aplikasi,
                    "Format tanggal harus YYYY-MM-DD (contoh: 2026-11-27).",
                    "Format Tanggal Salah",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    public void segarkanData() {
        if (aplikasi.getSistem().getPenggunaAktif() == null) {
            return;
        }
        laporanAktif = aplikasi.getSistem().buatLaporanPenjualan(tanggalAwal, tanggalAkhir);

        lblSubJudulPeriode.setText(String.format("Menampilkan data periode %s s.d. %s",
                FormatUtil.formatTanggalIndonesia(tanggalAwal),
                FormatUtil.formatTanggalIndonesia(tanggalAkhir)));

        long omzet = laporanAktif.hitungOmzet();
        long modal = laporanAktif.hitungTotalModal();
        long profit = laporanAktif.hitungTotalProfit();
        int jmlTrx = laporanAktif.hitungJumlahTransaksi();
        RincianKerugian rugi = laporanAktif.getRincianKerugian();
        Map<String, Long> perMetode = laporanAktif.hitungPerMetode();

        lblKpiOmzet.setText(FormatUtil.formatRupiah(omzet));
        lblSubOmzet.setText("Omzet bersih setelah diskon");

        lblKpiProfit.setText(FormatUtil.formatRupiah(profit));
        lblSubProfit.setText("HPP Modal: " + FormatUtil.formatRupiah(modal));

        lblKpiKerugian.setText(FormatUtil.formatRupiah(rugi.totalKerugian()));
        lblSubKerugian.setText(String.format("Batal: %s • Diskon: %s",
                FormatUtil.formatRupiah(rugi.nilaiPesananBatal()),
                FormatUtil.formatRupiah(rugi.totalPotonganDiskon())));

        lblKpiTransaksi.setText(jmlTrx + " Transaksi");
        lblSubMetode.setText(String.format("Tunai: %s • QRIS: %s",
                FormatUtil.formatRupiah(perMetode.getOrDefault("Tunai", 0L)),
                FormatUtil.formatRupiah(perMetode.getOrDefault(PembayaranQRIS.METODE_SIMULASI_QRIS, 0L))));

        Map<String, MenuItem> petaMenu = new HashMap<>();
        for (MenuItem m : laporanAktif.getSemuaMenu()) {
            petaMenu.put(m.getIdMenu(), m);
        }

        muatKartuPerforma(panelBestSeller, laporanAktif.getMenuBestSeller(5), petaMenu, true);
        muatKartuPerforma(panelKurangPeminat, laporanAktif.getMenuKurangPeminat(5), petaMenu, false);

        modelRekapItem.setRowCount(0);
        List<ItemPerforma> semuaTerjual = laporanAktif.getMenuBestSeller(100);
        if (semuaTerjual.isEmpty()) {
            rekapCardLayout.show(containerRekap, CARD_KOSONG);
        } else {
            for (ItemPerforma it : semuaTerjual) {
                modelRekapItem.addRow(new Object[] {
                    it.idMenu(),
                    it.namaMenu(),
                    it.grupMenu(),
                    it.jumlahTerjual(),
                    FormatUtil.formatRupiah(it.omzetKotor()),
                    FormatUtil.formatRupiah(it.totalModal()),
                    FormatUtil.formatRupiah(it.estimasiProfit())
                });
            }
            rekapCardLayout.show(containerRekap, CARD_TABEL);
        }

        revalidate();
        repaint();
    }

    private void muatKartuPerforma(
            JPanel target,
            List<ItemPerforma> daftar,
            Map<String, MenuItem> petaMenu,
            boolean bestSeller) {
        target.removeAll();
        if (daftar.isEmpty()) {
            JLabel lblKosong = new JLabel("Tidak ada item terjual pada rentang periode ini.");
            lblKosong.setFont(ThemeConfig.FONT_BODY);
            lblKosong.setForeground(ThemeConfig.TEXT_MUTED);
            target.add(lblKosong, "pad 14 4 14 4");
            return;
        }

        int no = 1;
        for (ItemPerforma item : daftar) {
            MenuItem master = petaMenu.get(item.idMenu());
            String path = master != null ? master.getGambarPath() : null;

            RoundedCard baris = new RoundedCard(
                    new MigLayout("insets 8 10 8 12, gap 10, fillx, aligny center", "[][][grow, fill][]"), 12);
            baris.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
            baris.setBorderColor(ThemeConfig.DIVIDER);

            JLabel rank = new JLabel("#" + no++);
            rank.setFont(ThemeConfig.FONT_CAPTION_BOLD);
            rank.setForeground(bestSeller ? ThemeConfig.PRIMARY : ThemeConfig.TEXT_MUTED);

            ImageBox img = new ImageBox(path, item.namaMenu(), 38, 38, 10);

            JPanel detail = new JPanel(new MigLayout("insets 0, gapy 1, wrap 1", "[grow, fill]"));
            detail.setOpaque(false);
            JLabel nama = new JLabel(item.namaMenu());
            nama.setFont(ThemeConfig.FONT_BODY_BOLD);
            JLabel meta = new JLabel(String.format("%s • Omzet %s",
                    item.grupMenu(),
                    FormatUtil.formatRupiah(item.omzetKotor())));
            meta.setFont(ThemeConfig.FONT_CAPTION);
            meta.setForeground(ThemeConfig.TEXT_SECONDARY);
            detail.add(nama, "w 40:pref:100%");
            detail.add(meta, "w 40:pref:100%");

            StatusBadge badge = bestSeller
                    ? new StatusBadge(item.jumlahTerjual() + " Terjual", StatusBadge.Tipe.MINT)
                    : (item.jumlahTerjual() == 0
                            ? new StatusBadge("0 Terjual", StatusBadge.Tipe.DANGER)
                            : new StatusBadge(item.jumlahTerjual() + " Terjual", StatusBadge.Tipe.WARNING));

            baris.add(rank);
            baris.add(img, "w 38!, h 38!");
            baris.add(detail, "growx");
            baris.add(badge);
            target.add(baris, "growx");
        }
    }

    private void aksiEksporCsv() {
        if (laporanAktif == null) {
            segarkanData();
        }
        String ringkasan = String.format(
                "Siap mengekspor Laporan Penjualan jemu COFFEE:%n%n"
                + "• Periode         : %s s.d. %s%n"
                + "• Transaksi Lunas : %d transaksi%n"
                + "• Omzet Bersih    : %s%n"
                + "• Profit Bersih   : %s%n"
                + "• Total Kerugian  : %s%n%n"
                + "Lanjutkan memilih lokasi penyimpanan file CSV?",
                tanggalAwal, tanggalAkhir,
                laporanAktif.hitungJumlahTransaksi(),
                FormatUtil.formatRupiah(laporanAktif.hitungOmzet()),
                FormatUtil.formatRupiah(laporanAktif.hitungTotalProfit()),
                FormatUtil.formatRupiah(laporanAktif.hitungTotalKerugian()));

        int konfirmasi = JOptionPane.showConfirmDialog(
                aplikasi,
                ringkasan,
                "Ringkasan Ekspor CSV",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE);
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Penjualan CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("Berkas CSV (*.csv)", "csv"));
        String namaDefault = String.format("laporan_jemu_coffee_%s_sd_%s.csv", tanggalAwal, tanggalAkhir);
        chooser.setSelectedFile(new File(namaDefault));

        if (chooser.showSaveDialog(aplikasi) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getParentFile(), file.getName() + ".csv");
            }
            Path tujuan = file.toPath();
            try {
                aplikasi.getSistem().eksporLaporanCSV(tanggalAwal, tanggalAkhir, tujuan);
                ToastManager.sukses(aplikasi, "Laporan CSV berhasil disimpan: " + file.getName());
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(aplikasi, ex.getMessage(), "Gagal Ekspor CSV", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static JLabel judulKpi(String teks, Color warna) {
        JLabel l = new JLabel("●  " + teks);
        l.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        l.setForeground(warna);
        return l;
    }

    private static JLabel nilaiKpi(Color warna) {
        JLabel l = new JLabel("Rp 0");
        l.setFont(ThemeConfig.FONT_KPI.deriveFont(21f));
        l.setForeground(warna);
        return l;
    }

    private static JLabel subKpi() {
        JLabel l = new JLabel(" ");
        l.setFont(ThemeConfig.FONT_CAPTION);
        l.setForeground(ThemeConfig.TEXT_SECONDARY);
        return l;
    }
}
