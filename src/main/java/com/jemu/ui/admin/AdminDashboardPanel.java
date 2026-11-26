package com.jemu.ui.admin;

import com.jemu.AplikasiKafe;
import com.jemu.domain.LaporanPenjualan;
import com.jemu.domain.LaporanPenjualan.ItemPerforma;
import com.jemu.domain.LaporanPenjualan.RincianKerugian;
import com.jemu.domain.MenuItem;
import com.jemu.domain.PembayaranQRIS;
import com.jemu.domain.Transaksi;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.ImageBox;
import com.jemu.ui.components.PillButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.ScrollablePanel;
import com.jemu.ui.components.StatusBadge;
import com.jemu.util.FormatUtil;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Dashboard Analitik Admin jemu COFFEE menggunakan {@link ScrollablePanel},
 * {@link GridLayout} 4 kolom KPI sama rata, grafik tren proporsional penuh kiri-ke-kanan,
 * serta panel Best Seller & Kurang Peminat berdampingan 50:50.
 */
public class AdminDashboardPanel extends JPanel {

    public enum Periode {
        HARI_INI,
        SEMINGGU,
        SEBULAN
    }

    private final AplikasiKafe aplikasi;
    private Periode periodeAktif = Periode.SEBULAN;

    private final JLabel lblRentangPeriode;
    private final PillButton btnHariIni;
    private final PillButton btnSeminggu;
    private final PillButton btnSebulan;

    // 4 KPI Cards
    private final JLabel lblKpiOmzet;
    private final JLabel lblSubOmzet;
    private final JLabel lblKpiProfit;
    private final StatusBadge badgeMarginProfit;
    private final JLabel lblSubProfitModal;
    private final JLabel lblKpiKerugian;
    private final JLabel lblSubKerugian;
    private final JLabel lblKpiTransaksi;
    private final JLabel lblSubMenuAktif;

    // Chart & Metode Pembayaran
    private final SalesTrendChart chartTren;
    private final JLabel lblNominalTunai;
    private final JLabel lblPersenTunai;
    private final ProgressBarHalus barTunai;
    private final JLabel lblNominalQris;
    private final JLabel lblPersenQris;
    private final ProgressBarHalus barQris;
    private final JLabel lblCatatanMetode;

    // Best Seller, Kurang Peminat, & Tabel Transaksi Terbaru
    private final JPanel listBestSeller;
    private final JPanel listKurangPeminat;
    private final DefaultTableModel modelTransaksiTerbaru;

    public AdminDashboardPanel(AplikasiKafe aplikasi) {
        super(new BorderLayout());
        this.aplikasi = aplikasi;
        setBackground(ThemeConfig.CANVAS_BG);

        ScrollablePanel konten = new ScrollablePanel(new MigLayout(
                "wrap 1, fillx, insets 24",
                "[grow, fill]",
                "[]18[]18[]18[]18[]"));
        konten.setBackground(ThemeConfig.CANVAS_BG);

        // =====================================================================
        // 1. HEADER & FILTER BAR [ Hari Ini | Seminggu | Sebulan ]
        // =====================================================================
        JPanel topbar = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        topbar.setOpaque(false);

        JPanel judulBox = new JPanel(new MigLayout("insets 0, gapy 2, wrap 1"));
        judulBox.setOpaque(false);
        JLabel lblTitle = new JLabel("Dashboard Admin");
        lblTitle.setFont(ThemeConfig.FONT_TITLE);
        lblTitle.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblRentangPeriode = new JLabel("Memuat data penjualan...");
        lblRentangPeriode.setFont(ThemeConfig.FONT_BODY);
        lblRentangPeriode.setForeground(ThemeConfig.TEXT_SECONDARY);
        judulBox.add(lblTitle);
        judulBox.add(lblRentangPeriode);

        RoundedCard segmentedBar = new RoundedCard(new MigLayout("insets 4, gap 4"), 999);
        btnHariIni = new PillButton("Hari Ini", false);
        btnSeminggu = new PillButton("Seminggu", false);
        btnSebulan = new PillButton("Sebulan", true);

        btnHariIni.addActionListener(e -> pilihPeriode(Periode.HARI_INI));
        btnSeminggu.addActionListener(e -> pilihPeriode(Periode.SEMINGGU));
        btnSebulan.addActionListener(e -> pilihPeriode(Periode.SEBULAN));

        segmentedBar.add(btnHariIni);
        segmentedBar.add(btnSeminggu);
        segmentedBar.add(btnSebulan);

        topbar.add(judulBox, "growx");
        topbar.add(segmentedBar, "aligny center");

        // =====================================================================
        // 2. BARIS 4 KPI CARDS (GRIDLAYOUT 1x4 TEPAT 25% SAMA RATA)
        // =====================================================================
        JPanel rowKpi = new JPanel(new GridLayout(1, 4, 14, 0));
        rowKpi.setOpaque(false);

        RoundedCard cardOmzet = new RoundedCard(new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 4", "[grow, fill]"));
        cardOmzet.add(buatJudulKpi("Total Omzet Bersih", ThemeConfig.PRIMARY));
        lblKpiOmzet = buatAngkaKpi(ThemeConfig.TEXT_PRIMARY);
        lblSubOmzet = buatSubKpi();
        cardOmzet.add(lblKpiOmzet);
        cardOmzet.add(lblSubOmzet);

        RoundedCard cardProfit = new RoundedCard(new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 4", "[grow, fill]"));
        JPanel headProfit = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        headProfit.setOpaque(false);
        headProfit.add(buatJudulKpi("Total Profit", ThemeConfig.SUCCESS));
        badgeMarginProfit = new StatusBadge("0% Margin", StatusBadge.Tipe.SUCCESS);
        headProfit.add(badgeMarginProfit);
        lblKpiProfit = buatAngkaKpi(ThemeConfig.SUCCESS);
        lblSubProfitModal = buatSubKpi();
        cardProfit.add(headProfit, "growx");
        cardProfit.add(lblKpiProfit);
        cardProfit.add(lblSubProfitModal);

        RoundedCard cardKerugian = new RoundedCard(new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 4", "[grow, fill]"));
        cardKerugian.add(buatJudulKpi("Total Kerugian", ThemeConfig.DANGER));
        lblKpiKerugian = buatAngkaKpi(ThemeConfig.DANGER);
        lblSubKerugian = buatSubKpi();
        cardKerugian.add(lblKpiKerugian);
        cardKerugian.add(lblSubKerugian);

        RoundedCard cardTrx = new RoundedCard(new MigLayout("insets 14 16 14 16, fillx, wrap 1, gapy 4", "[grow, fill]"));
        cardTrx.add(buatJudulKpi("Transaksi & Menu", ThemeConfig.TEXT_SECONDARY));
        lblKpiTransaksi = buatAngkaKpi(ThemeConfig.TEXT_PRIMARY);
        lblSubMenuAktif = buatSubKpi();
        cardTrx.add(lblKpiTransaksi);
        cardTrx.add(lblSubMenuAktif);

        rowKpi.add(cardOmzet);
        rowKpi.add(cardProfit);
        rowKpi.add(cardKerugian);
        rowKpi.add(cardTrx);

        // =====================================================================
        // 3. BARIS TENGAH: GRAFIK (65%) + METODE PEMBAYARAN (35%)
        // =====================================================================
        JPanel rowTengah = new JPanel(new MigLayout(
                "fillx, insets 0",
                "[65%, fill]14[35%, fill]",
                "[275!, fill]"));
        rowTengah.setOpaque(false);

        RoundedCard cardChart = new RoundedCard(
                new MigLayout("insets 16 18 14 18, fill", "[grow, fill]", "[]8[grow, fill]"));
        JPanel headerChart = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        headerChart.setOpaque(false);
        JLabel lblJudulChart = new JLabel("Tren Penjualan & Laba Bersih");
        lblJudulChart.setFont(ThemeConfig.FONT_SECTION);
        lblJudulChart.setForeground(ThemeConfig.TEXT_PRIMARY);

        JPanel legendaChart = new JPanel(new MigLayout("insets 0, gap 12"));
        legendaChart.setOpaque(false);
        legendaChart.add(buatItemLegenda("Omzet Bersih", ThemeConfig.PRIMARY));
        legendaChart.add(buatItemLegenda("Profit Bersih", ThemeConfig.EMERALD_PROFIT));
        headerChart.add(lblJudulChart);
        headerChart.add(legendaChart);

        chartTren = new SalesTrendChart();
        cardChart.add(headerChart, "growx, wrap");
        cardChart.add(chartTren, "grow");

        RoundedCard cardMetode = new RoundedCard(new MigLayout(
                "insets 16 18 16 18, fillx, wrap 1, gapy 8",
                "[grow, fill]"));
        JLabel lblJudulMetode = new JLabel("Metode Pembayaran");
        lblJudulMetode.setFont(ThemeConfig.FONT_SECTION);
        lblJudulMetode.setForeground(ThemeConfig.TEXT_PRIMARY);

        JPanel rowTunaiLabel = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        rowTunaiLabel.setOpaque(false);
        JLabel tTunai = new JLabel("Tunai");
        tTunai.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblNominalTunai = new JLabel("Rp 0");
        lblNominalTunai.setFont(ThemeConfig.FONT_BODY_BOLD);
        rowTunaiLabel.add(tTunai);
        rowTunaiLabel.add(lblNominalTunai);
        barTunai = new ProgressBarHalus(ThemeConfig.PRIMARY);
        lblPersenTunai = buatSubKpi();

        JPanel rowQrisLabel = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        rowQrisLabel.setOpaque(false);
        JLabel tQris = new JLabel("Simulasi QRIS");
        tQris.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblNominalQris = new JLabel("Rp 0");
        lblNominalQris.setFont(ThemeConfig.FONT_BODY_BOLD);
        rowQrisLabel.add(tQris);
        rowQrisLabel.add(lblNominalQris);
        barQris = new ProgressBarHalus(ThemeConfig.EMERALD_PROFIT);
        lblPersenQris = buatSubKpi();

        lblCatatanMetode = new JLabel(" ");
        lblCatatanMetode.setFont(ThemeConfig.FONT_CAPTION);
        lblCatatanMetode.setForeground(ThemeConfig.TEXT_MUTED);

        cardMetode.add(lblJudulMetode, "gapbottom 4");
        cardMetode.add(rowTunaiLabel);
        cardMetode.add(barTunai, "h 10!");
        cardMetode.add(lblPersenTunai, "gapbottom 6");
        cardMetode.add(rowQrisLabel);
        cardMetode.add(barQris, "h 10!");
        cardMetode.add(lblPersenQris);
        cardMetode.add(lblCatatanMetode, "gaptop 6");

        rowTengah.add(cardChart, "grow");
        rowTengah.add(cardMetode, "grow");

        // =====================================================================
        // 4. BARIS PERFORMA: BEST SELLER (50%) & KURANG PEMINAT (50%)
        // =====================================================================
        JPanel rowPerforma = new JPanel(new GridLayout(1, 2, 14, 0));
        rowPerforma.setOpaque(false);

        RoundedCard cardBest = new RoundedCard(
                new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 8", "[grow, fill]"));
        JPanel headBest = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        headBest.setOpaque(false);
        JLabel lblBest = new JLabel("Menu Best Seller (Top 5)");
        lblBest.setFont(ThemeConfig.FONT_SECTION);
        headBest.add(lblBest);
        headBest.add(new StatusBadge("Terlaris", StatusBadge.Tipe.MINT));
        listBestSeller = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 8", "[grow, fill]"));
        listBestSeller.setOpaque(false);
        cardBest.add(headBest, "growx, gapbottom 4");
        cardBest.add(listBestSeller, "growx");

        RoundedCard cardKurang = new RoundedCard(
                new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 8", "[grow, fill]"));
        JPanel headKurang = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        headKurang.setOpaque(false);
        JLabel lblKurang = new JLabel("Menu Kurang Peminat (Bottom 5)");
        lblKurang.setFont(ThemeConfig.FONT_SECTION);
        headKurang.add(lblKurang);
        headKurang.add(new StatusBadge("Evaluasi Menu", StatusBadge.Tipe.WARNING));
        listKurangPeminat = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 8", "[grow, fill]"));
        listKurangPeminat.setOpaque(false);
        cardKurang.add(headKurang, "growx, gapbottom 4");
        cardKurang.add(listKurangPeminat, "growx");

        rowPerforma.add(cardBest);
        rowPerforma.add(cardKurang);

        // =====================================================================
        // 5. TABEL RINGKAS TRANSAKSI TERBARU
        // =====================================================================
        RoundedCard cardTerbaru = new RoundedCard(
                new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 10", "[grow, fill]"));
        JLabel lblTerbaru = new JLabel("Transaksi Lunas Terbaru pada Periode Ini");
        lblTerbaru.setFont(ThemeConfig.FONT_SECTION);
        cardTerbaru.add(lblTerbaru);

        modelTransaksiTerbaru = new DefaultTableModel(
                new Object[] {"No. Transaksi", "Waktu Bayar", "Kasir", "Metode", "Potongan Diskon", "Total Bersih", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable tabelTerbaru = new JTable(modelTransaksiTerbaru);
        tabelTerbaru.setRowHeight(44);
        tabelTerbaru.setFocusable(false);
        tabelTerbaru.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer kananRenderer = new DefaultTableCellRenderer();
        kananRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        tabelTerbaru.getColumnModel().getColumn(4).setCellRenderer(kananRenderer);
        tabelTerbaru.getColumnModel().getColumn(5).setCellRenderer(kananRenderer);
        tabelTerbaru.getColumnModel().getColumn(6).setCellRenderer((tbl, val, sel, foc, row, col) -> {
            JPanel p = new JPanel(new MigLayout("insets 0, align center"));
            p.setBackground(sel ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            p.add(StatusBadge.otomatis(String.valueOf(val)));
            return p;
        });

        JScrollPane scrollTabel = new JScrollPane(tabelTerbaru);
        scrollTabel.setBorder(BorderFactory.createLineBorder(ThemeConfig.BORDER, 1));
        scrollTabel.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollTabel.getVerticalScrollBar().setUnitIncrement(16);
        scrollTabel.getViewport().setBackground(ThemeConfig.SURFACE);
        scrollTabel.setPreferredSize(new Dimension(100, 220));
        cardTerbaru.add(scrollTabel, "growx, h 225!");

        konten.add(topbar, "growx");
        konten.add(rowKpi, "growx, h 114!");
        konten.add(rowTengah, "growx");
        konten.add(rowPerforma, "growx");
        konten.add(cardTerbaru, "growx");

        JScrollPane rootScroll = new JScrollPane(konten);
        rootScroll.setBorder(BorderFactory.createEmptyBorder());
        rootScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rootScroll.getVerticalScrollBar().setUnitIncrement(16);
        rootScroll.getViewport().setBackground(ThemeConfig.CANVAS_BG);
        add(rootScroll, BorderLayout.CENTER);
    }

    private void pilihPeriode(Periode baru) {
        this.periodeAktif = baru;
        btnHariIni.setAktifPill(baru == Periode.HARI_INI);
        btnSeminggu.setAktifPill(baru == Periode.SEMINGGU);
        btnSebulan.setAktifPill(baru == Periode.SEBULAN);
        segarkanData();
    }

    public void segarkanData() {
        if (aplikasi.getSistem().getPenggunaAktif() == null) {
            return;
        }
        LocalDate akhir = LocalDate.now();
        LocalDate awal = switch (periodeAktif) {
            case HARI_INI -> akhir;
            case SEMINGGU -> akhir.minusDays(6);
            case SEBULAN -> akhir.minusDays(29);
        };

        LaporanPenjualan laporan = aplikasi.getSistem().buatLaporanPenjualan(awal, akhir);
        List<MenuItem> semuaMenu = laporan.getSemuaMenu();
        Map<String, MenuItem> petaMenu = new HashMap<>();
        int menuAktif = 0;
        for (MenuItem m : semuaMenu) {
            petaMenu.put(m.getIdMenu(), m);
            if (m.isTersedia()) {
                menuAktif++;
            }
        }

        if (awal.equals(akhir)) {
            lblRentangPeriode.setText("Periode Hari Ini • " + FormatUtil.formatTanggalIndonesia(akhir));
        } else {
            lblRentangPeriode.setText(String.format("Periode %s – %s",
                    FormatUtil.formatTanggalSingkat(awal),
                    FormatUtil.formatTanggalSingkat(akhir)));
        }

        long omzet = laporan.hitungOmzet();
        long modal = laporan.hitungTotalModal();
        long profit = laporan.hitungTotalProfit();
        int jmlTrx = laporan.hitungJumlahTransaksi();
        RincianKerugian rugi = laporan.getRincianKerugian();

        lblKpiOmzet.setText(FormatUtil.formatRupiah(omzet));
        lblSubOmzet.setText("Dari " + jmlTrx + " transaksi LUNAS");

        lblKpiProfit.setText(FormatUtil.formatRupiah(profit));
        double margin = omzet > 0 ? (profit * 100.0) / omzet : 0.0;
        badgeMarginProfit.setBadge(String.format("%.1f%%", margin), StatusBadge.Tipe.SUCCESS);
        lblSubProfitModal.setText("HPP Modal: " + FormatUtil.formatRupiah(modal));

        lblKpiKerugian.setText(FormatUtil.formatRupiah(rugi.totalKerugian()));
        lblSubKerugian.setText(String.format("Batal: %s • Diskon: %s",
                FormatUtil.formatRupiah(rugi.nilaiPesananBatal()),
                FormatUtil.formatRupiah(rugi.totalPotonganDiskon())));

        lblKpiTransaksi.setText(jmlTrx + " Transaksi");
        lblSubMenuAktif.setText(menuAktif + " dari " + semuaMenu.size() + " menu aktif");

        chartTren.perbaruiData(periodeAktif, awal, akhir, laporan.getTransaksi());

        Map<String, Long> perMetode = laporan.hitungPerMetode();
        long nomTunai = perMetode.getOrDefault("Tunai", 0L);
        long nomQris = perMetode.getOrDefault(PembayaranQRIS.METODE_SIMULASI_QRIS, 0L);
        long totalMetode = Math.max(1L, nomTunai + nomQris);

        double rasioTunai = omzet > 0 ? (double) nomTunai / totalMetode : 0.0;
        double rasioQris = omzet > 0 ? (double) nomQris / totalMetode : 0.0;

        lblNominalTunai.setText(FormatUtil.formatRupiah(nomTunai));
        barTunai.setRasio(rasioTunai);
        lblPersenTunai.setText(String.format("%.1f%% dari total pembayaran lunas", rasioTunai * 100.0));

        lblNominalQris.setText(FormatUtil.formatRupiah(nomQris));
        barQris.setRasio(rasioQris);
        lblPersenQris.setText(String.format("%.1f%% dari total pembayaran lunas", rasioQris * 100.0));
        lblCatatanMetode.setText("Tercatat atomik di SQLite.");

        isiDaftarPerforma(listBestSeller, laporan.getMenuBestSeller(5), petaMenu, true);
        isiDaftarPerforma(listKurangPeminat, laporan.getMenuKurangPeminat(5), petaMenu, false);

        modelTransaksiTerbaru.setRowCount(0);
        List<Transaksi> daftarTrx = laporan.getTransaksi();
        int batas = Math.min(8, daftarTrx.size());
        for (int i = 0; i < batas; i++) {
            Transaksi t = daftarTrx.get(i);
            modelTransaksiTerbaru.addRow(new Object[] {
                t.getIdTransaksi(),
                FormatUtil.formatTanggalWaktuIndonesia(t.getWaktuBayar()),
                t.getPesanan().getKasir().getNama(),
                t.getMetode(),
                t.getDiskon() > 0 ? "-" + FormatUtil.formatRupiah(t.getDiskon()) : "Rp 0",
                FormatUtil.formatRupiah(t.getTotal()),
                "LUNAS"
            });
        }

        revalidate();
        repaint();
    }

    private void isiDaftarPerforma(
            JPanel target,
            List<ItemPerforma> items,
            Map<String, MenuItem> petaMenu,
            boolean modeBestSeller) {
        target.removeAll();
        if (items.isEmpty()) {
            JLabel kosong = new JLabel("Belum ada penjualan pada periode ini.");
            kosong.setFont(ThemeConfig.FONT_BODY);
            kosong.setForeground(ThemeConfig.TEXT_MUTED);
            target.add(kosong, "pad 14 4 14 4");
            return;
        }

        int urut = 1;
        for (ItemPerforma item : items) {
            MenuItem master = petaMenu.get(item.idMenu());
            String gambarPath = master != null ? master.getGambarPath() : null;

            RoundedCard row = new RoundedCard(
                    new MigLayout("insets 8 10 8 12, gap 10, fillx, aligny center", "[][][grow, fill][]"), 12);
            row.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
            row.setBorderColor(ThemeConfig.DIVIDER);

            JLabel lblRank = new JLabel("#" + urut++);
            lblRank.setFont(ThemeConfig.FONT_CAPTION_BOLD);
            lblRank.setForeground(modeBestSeller ? ThemeConfig.PRIMARY : ThemeConfig.TEXT_MUTED);

            ImageBox foto = new ImageBox(gambarPath, item.namaMenu(), 38, 38, 10);

            JPanel info = new JPanel(new MigLayout("insets 0, gapy 1, wrap 1", "[grow, fill]"));
            info.setOpaque(false);
            JLabel lblNama = new JLabel(item.namaMenu());
            lblNama.setFont(ThemeConfig.FONT_BODY_BOLD);
            lblNama.setForeground(ThemeConfig.TEXT_PRIMARY);
            JLabel lblSub = new JLabel(item.grupMenu() + " • " + FormatUtil.formatRupiah(item.omzetKotor()));
            lblSub.setFont(ThemeConfig.FONT_CAPTION);
            lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);
            info.add(lblNama, "w 40:pref:100%");
            info.add(lblSub, "w 40:pref:100%");

            StatusBadge badgeQty;
            if (modeBestSeller) {
                badgeQty = new StatusBadge(item.jumlahTerjual() + " Terjual", StatusBadge.Tipe.MINT);
            } else if (item.jumlahTerjual() == 0) {
                badgeQty = new StatusBadge("0 Terjual", StatusBadge.Tipe.DANGER);
            } else {
                badgeQty = new StatusBadge(item.jumlahTerjual() + " Terjual", StatusBadge.Tipe.WARNING);
            }

            row.add(lblRank);
            row.add(foto, "w 38!, h 38!");
            row.add(info, "growx");
            row.add(badgeQty);
            target.add(row, "growx");
        }
    }

    private static JLabel buatJudulKpi(String teks, Color warnaTitik) {
        JLabel lbl = new JLabel("●  " + teks);
        lbl.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lbl.setForeground(warnaTitik);
        return lbl;
    }

    private static JLabel buatAngkaKpi(Color warna) {
        JLabel lbl = new JLabel("Rp 0");
        lbl.setFont(ThemeConfig.FONT_KPI.deriveFont(21f));
        lbl.setForeground(warna);
        return lbl;
    }

    private static JLabel buatSubKpi() {
        JLabel lbl = new JLabel(" ");
        lbl.setFont(ThemeConfig.FONT_CAPTION);
        lbl.setForeground(ThemeConfig.TEXT_SECONDARY);
        return lbl;
    }

    private static Component buatItemLegenda(String teks, Color warna) {
        JPanel p = new JPanel(new MigLayout("insets 0, gap 6, aligny center"));
        p.setOpaque(false);
        JComponent kotak = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(10, 10);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(warna);
                    g2.fill(new RoundRectangle2D.Float(0, 0, 10, 10, 4, 4));
                } finally {
                    g2.dispose();
                }
            }
        };
        JLabel lbl = new JLabel(teks);
        lbl.setFont(ThemeConfig.FONT_CAPTION);
        lbl.setForeground(ThemeConfig.TEXT_SECONDARY);
        p.add(kotak);
        p.add(lbl);
        return p;
    }

    private static final class ProgressBarHalus extends JComponent {

        private final Color fill;
        private double rasio;

        private ProgressBarHalus(Color fill) {
            this.fill = fill;
        }

        private void setRasio(double rasio) {
            this.rasio = Math.max(0.0, Math.min(1.0, rasio));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(ThemeConfig.SOFT_PEDESTAL);
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
                int fw = (int) Math.round(w * rasio);
                if (fw > 0) {
                    g2.setColor(fill);
                    g2.fill(new RoundRectangle2D.Float(0, 0, Math.max(h, fw), h, h, h));
                }
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Custom Graphics2D Bar Chart proporsional penuh dari kiri ke kanan berdasarkan getWidth() & getHeight().
     */
    private static final class SalesTrendChart extends JComponent {

        private static final DateTimeFormatter FMT_BLN = DateTimeFormatter.ofPattern("dd MMM", FormatUtil.LOCALE_ID);

        private record Bucket(String label, long omzet, long profit) {
        }

        private List<Bucket> buckets = List.of();

        private SalesTrendChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(240, 200));
            setMinimumSize(new Dimension(160, 170));
        }

        private void perbaruiData(Periode periode, LocalDate awal, LocalDate akhir, List<Transaksi> daftarTrx) {
            List<Bucket> hasil = new ArrayList<>();
            if (periode == Periode.HARI_INI) {
                int[][] jamSlot = {{0, 4}, {4, 8}, {8, 12}, {12, 16}, {16, 20}, {20, 24}};
                String[] labelSlot = {"00-04", "04-08", "08-12", "12-16", "16-20", "20-24"};
                for (int i = 0; i < jamSlot.length; i++) {
                    int mulai = jamSlot[i][0];
                    int selesai = jamSlot[i][1];
                    long omzet = 0L;
                    long profit = 0L;
                    for (Transaksi t : daftarTrx) {
                        int jam = t.getWaktuBayar().getHour();
                        if (jam >= mulai && jam < selesai) {
                            omzet += t.getTotal();
                            profit += t.hitungProfit();
                        }
                    }
                    hasil.add(new Bucket(labelSlot[i], omzet, Math.max(0L, profit)));
                }
            } else if (periode == Periode.SEMINGGU) {
                for (int d = 0; d < 7; d++) {
                    LocalDate tgl = awal.plusDays(d);
                    long omzet = 0L;
                    long profit = 0L;
                    for (Transaksi t : daftarTrx) {
                        if (t.getWaktuBayar().toLocalDate().equals(tgl)) {
                            omzet += t.getTotal();
                            profit += t.hitungProfit();
                        }
                    }
                    hasil.add(new Bucket(tgl.format(FMT_BLN), omzet, Math.max(0L, profit)));
                }
            } else {
                for (int s = 0; s < 6; s++) {
                    LocalDate segAwal = awal.plusDays(s * 5L);
                    LocalDate segAkhir = (s == 5) ? akhir : segAwal.plusDays(4);
                    long omzet = 0L;
                    long profit = 0L;
                    for (Transaksi t : daftarTrx) {
                        LocalDate d = t.getWaktuBayar().toLocalDate();
                        if (!d.isBefore(segAwal) && !d.isAfter(segAkhir)) {
                            omzet += t.getTotal();
                            profit += t.hitungProfit();
                        }
                    }
                    hasil.add(new Bucket(segAkhir.format(FMT_BLN), omzet, Math.max(0L, profit)));
                }
            }
            this.buckets = hasil;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 60 || h <= 60 || buckets.isEmpty()) {
                return;
            }

            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int padLeft = 48;
                int padRight = 12;
                int padTop = 12;
                int padBottom = 26;

                int chartW = w - padLeft - padRight;
                int chartH = h - padTop - padBottom;
                if (chartW <= 20 || chartH <= 20) {
                    return;
                }

                long nilaiMaks = 0L;
                for (Bucket b : buckets) {
                    nilaiMaks = Math.max(nilaiMaks, Math.max(b.omzet(), b.profit()));
                }
                long plafon = nilaiMaks <= 0 ? 100_000L : (long) Math.ceil(nilaiMaks * 1.15 / 10_000.0) * 10_000L;

                g2.setFont(ThemeConfig.FONT_CAPTION.deriveFont(11f));
                FontMetrics fm = g2.getFontMetrics();
                Stroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                        10f, new float[] {4f, 4f}, 0f);
                Stroke solid = new BasicStroke(1f);

                for (int step = 0; step <= 3; step++) {
                    double frac = step / 3.0;
                    int y = padTop + chartH - (int) Math.round(chartH * frac);
                    long labelVal = Math.round(plafon * frac);

                    g2.setColor(ThemeConfig.DIVIDER);
                    g2.setStroke(step == 0 ? solid : dashed);
                    g2.drawLine(padLeft, y, padLeft + chartW, y);

                    String yText = ringkasNominal(labelVal);
                    g2.setColor(ThemeConfig.TEXT_MUTED);
                    g2.drawString(yText, Math.max(0, padLeft - fm.stringWidth(yText) - 8), y + 4);
                }

                int n = buckets.size();
                double slotW = (double) chartW / n;
                int barW = Math.max(8, Math.min(22, (int) (slotW * 0.27)));
                int gapAntarBar = 4;
                int baseY = padTop + chartH;

                for (int i = 0; i < n; i++) {
                    Bucket b = buckets.get(i);
                    int centerX = padLeft + (int) Math.round((i + 0.5) * slotW);
                    int groupW = barW * 2 + gapAntarBar;
                    int xOmzet = centerX - groupW / 2;
                    int xProfit = xOmzet + barW + gapAntarBar;

                    int hOmzet = b.omzet() > 0 ? Math.max(5, (int) Math.round((b.omzet() / (double) plafon) * chartH)) : 0;
                    int hProfit = b.profit() > 0 ? Math.max(5, (int) Math.round((b.profit() / (double) plafon) * chartH)) : 0;

                    if (hOmzet > 0) {
                        g2.setColor(ThemeConfig.PRIMARY);
                        g2.fill(new RoundRectangle2D.Float(xOmzet, baseY - hOmzet, barW, hOmzet, 6f, 6f));
                    } else {
                        g2.setColor(ThemeConfig.BORDER);
                        g2.fill(new RoundRectangle2D.Float(xOmzet, baseY - 3, barW, 3, 2f, 2f));
                    }

                    if (hProfit > 0) {
                        g2.setColor(ThemeConfig.EMERALD_PROFIT);
                        g2.fill(new RoundRectangle2D.Float(xProfit, baseY - hProfit, barW, hProfit, 6f, 6f));
                    } else {
                        g2.setColor(ThemeConfig.BORDER);
                        g2.fill(new RoundRectangle2D.Float(xProfit, baseY - 3, barW, 3, 2f, 2f));
                    }

                    g2.setColor(ThemeConfig.TEXT_SECONDARY);
                    int lx = centerX - fm.stringWidth(b.label()) / 2;
                    g2.drawString(b.label(), lx, baseY + 18);
                }
            } finally {
                g2.dispose();
            }
        }

        private static String ringkasNominal(long val) {
            if (val == 0) {
                return "0";
            }
            if (val >= 1_000_000L) {
                return String.format(FormatUtil.LOCALE_ID, "%.1fjt", val / 1_000_000.0);
            }
            return (val / 1_000L) + "rb";
        }
    }
}
