package com.jemu.ui.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.DetailPesanan;
import com.jemu.domain.Diskon;
import com.jemu.domain.PembayaranQRIS;
import com.jemu.domain.Pengguna;
import com.jemu.domain.Pesanan;
import com.jemu.domain.Struk;
import com.jemu.domain.Transaksi;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.ImageBox;
import com.jemu.ui.components.PrimaryButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.ScrollablePanel;
import com.jemu.ui.components.SecondaryButton;
import com.jemu.ui.components.StatusBadge;
import com.jemu.util.FormatUtil;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Timer;
import net.miginfocom.swing.MigLayout;

/**
 * Dashboard Operasional Kasir jemu COFFEE:
 * Hero Shift Banner (sapaan, tanggal & jam live, tombol + Buat Pesanan Baru),
 * 3 Kartu KPI Shift dari DB, Meja Draft Aktif, Transaksi Lunas Terakhir Saya,
 * Promo & Diskon Aktif, serta Ringkasan Metode Pembayaran Shift.
 */
public class KasirDashboardPanel extends JPanel {

    private final AplikasiKafe aplikasi;
    private final KasirShellPanel shell;

    private final JLabel lblSapaanHero;
    private final JLabel lblWaktuShiftHero;

    private final JLabel lblKpiLunasSaya;
    private final JLabel lblSubLunasSaya;
    private final JLabel lblKpiDraftAktif;
    private final JLabel lblSubDraftAktif;
    private final JLabel lblKpiPenjualanSaya;
    private final JLabel lblSubPenjualanSaya;

    private final JPanel containerDraftAktif;
    private final JPanel containerTransaksiTerakhir;
    private final JPanel containerDiskonAktif;

    private final JLabel lblShiftTunai;
    private final JLabel lblPersenShiftTunai;
    private final BarProporsi barShiftTunai;
    private final JLabel lblShiftQris;
    private final JLabel lblPersenShiftQris;
    private final BarProporsi barShiftQris;

    private final Timer timerHero;

    public KasirDashboardPanel(AplikasiKafe aplikasi, KasirShellPanel shell) {
        super(new BorderLayout());
        this.aplikasi = aplikasi;
        this.shell = shell;
        setBackground(ThemeConfig.CANVAS_BG);

        ScrollablePanel konten = new ScrollablePanel(new MigLayout(
                "wrap 1, fillx, insets 24",
                "[grow, fill]",
                "[]16[]16[]"));
        konten.setBackground(ThemeConfig.CANVAS_BG);

        // =====================================================================
        // 1. HERO SHIFT BANNER (GRADIENT #165B49 -> #1D6F5A)
        // =====================================================================
        HeroBannerPanel heroBanner = new HeroBannerPanel();
        heroBanner.setLayout(new MigLayout("insets 22 26 22 26, fillx, aligny center", "[grow][]"));

        JPanel infoHero = new JPanel(new MigLayout("insets 0, gapy 4, wrap 1"));
        infoHero.setOpaque(false);
        lblSapaanHero = new JLabel("Selamat bertugas, Kasir");
        lblSapaanHero.setFont(ThemeConfig.FONT_TITLE);
        lblSapaanHero.setForeground(Color.WHITE);

        lblWaktuShiftHero = new JLabel();
        lblWaktuShiftHero.setFont(ThemeConfig.FONT_BODY);
        lblWaktuShiftHero.setForeground(new Color(255, 255, 255, 215));
        infoHero.add(lblSapaanHero);
        infoHero.add(lblWaktuShiftHero);

        JButton btnBuatBaru = new JButton("+ Buat Pesanan Baru");
        btnBuatBaru.setFont(ThemeConfig.FONT_BODY_BOLD);
        btnBuatBaru.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnBuatBaru.setFocusable(false);
        btnBuatBaru.putClientProperty(FlatClientProperties.STYLE,
                "arc: 12; background: #FFFFFF; foreground: #165B49; "
                + "hoverBackground: #ECF5F2; pressedBackground: #D8EDE6; "
                + "borderWidth: 0; focusWidth: 0; margin: 10,20,10,20");
        btnBuatBaru.addActionListener(e -> shell.mulaiPesananBaruSegar());

        heroBanner.add(infoHero, "growx");
        heroBanner.add(btnBuatBaru, "h 44!");

        // =====================================================================
        // 2. 3 KARTU KPI SHIFT (GRIDLAYOUT 1x3 SAMA RATA)
        // =====================================================================
        JPanel rowKpi = new JPanel(new GridLayout(1, 3, 14, 0));
        rowKpi.setOpaque(false);

        RoundedCard cardLunas = new RoundedCard(new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 4", "[grow,fill]"));
        cardLunas.add(judulKpi("Transaksi Lunas Saya", ThemeConfig.SUCCESS));
        lblKpiLunasSaya = angkaKpi(ThemeConfig.TEXT_PRIMARY);
        lblSubLunasSaya = subKpi();
        cardLunas.add(lblKpiLunasSaya);
        cardLunas.add(lblSubLunasSaya);

        RoundedCard cardDraft = new RoundedCard(new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 4", "[grow,fill]"));
        cardDraft.add(judulKpi("Draft Aktif", ThemeConfig.WARNING));
        lblKpiDraftAktif = angkaKpi(ThemeConfig.WARNING);
        lblSubDraftAktif = subKpi();
        cardDraft.add(lblKpiDraftAktif);
        cardDraft.add(lblSubDraftAktif);

        RoundedCard cardOmzet = new RoundedCard(new MigLayout("insets 16 18 16 18, fillx, wrap 1, gapy 4", "[grow,fill]"));
        cardOmzet.add(judulKpi("Total Penjualan Saya", ThemeConfig.PRIMARY));
        lblKpiPenjualanSaya = angkaKpi(ThemeConfig.PRIMARY);
        lblSubPenjualanSaya = subKpi();
        cardOmzet.add(lblKpiPenjualanSaya);
        cardOmzet.add(lblSubPenjualanSaya);

        rowKpi.add(cardLunas);
        rowKpi.add(cardDraft);
        rowKpi.add(cardOmzet);

        // =====================================================================
        // 3. GRID 2 KOLOM (65% KIRI / 35% KANAN)
        // =====================================================================
        JPanel gridUtama = new JPanel(new MigLayout(
                "fillx, insets 0",
                "[65%, fill]16[35%, fill]",
                "[top]"));
        gridUtama.setOpaque(false);

        // --- KOLOM KIRI ---
        JPanel kolomKiri = new JPanel(new MigLayout("insets 0, gapy 16, fillx, wrap 1", "[grow,fill]"));
        kolomKiri.setOpaque(false);

        RoundedCard cardMejaDraft = new RoundedCard(
                new MigLayout("insets 18 20 18 20, fillx, wrap 1, gapy 10", "[grow,fill]"));
        JPanel headDraft = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        headDraft.setOpaque(false);
        JLabel tDraft = new JLabel("Meja Draft Aktif");
        tDraft.setFont(ThemeConfig.FONT_SECTION);
        headDraft.add(tDraft);
        headDraft.add(new StatusBadge("Belum Dibayar", StatusBadge.Tipe.WARNING));
        containerDraftAktif = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 10", "[grow,fill]"));
        containerDraftAktif.setOpaque(false);
        cardMejaDraft.add(headDraft, "growx");
        cardMejaDraft.add(containerDraftAktif, "growx");

        RoundedCard cardTerakhir = new RoundedCard(
                new MigLayout("insets 18 20 18 20, fillx, wrap 1, gapy 10", "[grow,fill]"));
        JPanel headTerakhir = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        headTerakhir.setOpaque(false);
        JLabel tTerakhir = new JLabel("Transaksi Lunas Terakhir Saya");
        tTerakhir.setFont(ThemeConfig.FONT_SECTION);
        SecondaryButton btnSemuaRiwayat = new SecondaryButton("Lihat Semua");
        btnSemuaRiwayat.addActionListener(e -> aplikasi.tampilkanRiwayat());
        headTerakhir.add(tTerakhir);
        headTerakhir.add(btnSemuaRiwayat, "h 34!");
        containerTransaksiTerakhir = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 8", "[grow,fill]"));
        containerTransaksiTerakhir.setOpaque(false);
        cardTerakhir.add(headTerakhir, "growx");
        cardTerakhir.add(containerTransaksiTerakhir, "growx");

        kolomKiri.add(cardMejaDraft);
        kolomKiri.add(cardTerakhir);

        // --- KOLOM KANAN ---
        JPanel kolomKanan = new JPanel(new MigLayout("insets 0, gapy 16, fillx, wrap 1", "[grow,fill]"));
        kolomKanan.setOpaque(false);

        RoundedCard cardPromo = new RoundedCard(
                new MigLayout("insets 18 20 18 20, fillx, wrap 1, gapy 10", "[grow,fill]"));
        JPanel headPromo = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        headPromo.setOpaque(false);
        JLabel tPromo = new JLabel("Promo & Diskon Aktif");
        tPromo.setFont(ThemeConfig.FONT_SECTION);
        headPromo.add(tPromo);
        headPromo.add(new StatusBadge("Voucher", StatusBadge.Tipe.MINT));
        containerDiskonAktif = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 8", "[grow,fill]"));
        containerDiskonAktif.setOpaque(false);
        cardPromo.add(headPromo, "growx");
        cardPromo.add(containerDiskonAktif, "growx");

        RoundedCard cardMetodeShift = new RoundedCard(
                new MigLayout("insets 18 20 18 20, fillx, wrap 1, gapy 8", "[grow,fill]"));
        JLabel tMetode = new JLabel("Ringkasan Metode Pembayaran Shift");
        tMetode.setFont(ThemeConfig.FONT_SECTION);

        JPanel rowTunai = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        rowTunai.setOpaque(false);
        JLabel lTunai = new JLabel("Tunai");
        lTunai.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblShiftTunai = new JLabel("Rp 0");
        lblShiftTunai.setFont(ThemeConfig.FONT_BODY_BOLD);
        rowTunai.add(lTunai);
        rowTunai.add(lblShiftTunai);
        barShiftTunai = new BarProporsi(ThemeConfig.PRIMARY);
        lblPersenShiftTunai = subKpi();

        JPanel rowQris = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        rowQris.setOpaque(false);
        JLabel lQris = new JLabel("Simulasi QRIS");
        lQris.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblShiftQris = new JLabel("Rp 0");
        lblShiftQris.setFont(ThemeConfig.FONT_BODY_BOLD);
        rowQris.add(lQris);
        rowQris.add(lblShiftQris);
        barShiftQris = new BarProporsi(ThemeConfig.EMERALD_PROFIT);
        lblPersenShiftQris = subKpi();

        cardMetodeShift.add(tMetode, "gapbottom 4");
        cardMetodeShift.add(rowTunai);
        cardMetodeShift.add(barShiftTunai, "h 10!");
        cardMetodeShift.add(lblPersenShiftTunai, "gapbottom 6");
        cardMetodeShift.add(rowQris);
        cardMetodeShift.add(barShiftQris, "h 10!");
        cardMetodeShift.add(lblPersenShiftQris);

        kolomKanan.add(cardPromo);
        kolomKanan.add(cardMetodeShift);

        gridUtama.add(kolomKiri, "growx");
        gridUtama.add(kolomKanan, "growx");

        konten.add(heroBanner, "growx");
        konten.add(rowKpi, "growx, h 112!");
        konten.add(gridUtama, "growx");

        JScrollPane scroll = new JScrollPane(konten);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(ThemeConfig.CANVAS_BG);
        add(scroll, BorderLayout.CENTER);

        perbaruiJamHero();
        timerHero = new Timer(1000, e -> perbaruiJamHero());
        timerHero.start();
    }

    public void segarkanData() {
        Pengguna aktif = aplikasi.getSistem().getPenggunaAktif();
        if (aktif == null) {
            return;
        }
        lblSapaanHero.setText("Selamat bertugas, " + aktif.getNama());
        perbaruiJamHero();

        List<Pesanan> daftarDraft = aplikasi.getSistem().ambilPesananDraftKasirAktif();
        List<Transaksi> semuaTrx = aplikasi.getSistem().ambilRiwayatTransaksi();

        List<Transaksi> trxSaya = new ArrayList<>();
        long totalSaya = 0L;
        long totalTunaiSaya = 0L;
        long totalQrisSaya = 0L;
        int lunasHariIni = 0;
        LocalDate hariIni = LocalDate.now();

        for (Transaksi t : semuaTrx) {
            if (t.getPesanan().getKasir().getIdPengguna().equals(aktif.getIdPengguna())) {
                trxSaya.add(t);
                totalSaya += t.getTotal();
                if (PembayaranQRIS.METODE_SIMULASI_QRIS.equalsIgnoreCase(t.getMetode())) {
                    totalQrisSaya += t.getTotal();
                } else {
                    totalTunaiSaya += t.getTotal();
                }
                if (t.getWaktuBayar().toLocalDate().equals(hariIni)) {
                    lunasHariIni++;
                }
            }
        }

        lblKpiLunasSaya.setText(trxSaya.size() + " Transaksi");
        lblSubLunasSaya.setText(lunasHariIni + " transaksi diselesaikan hari ini");

        lblKpiDraftAktif.setText(daftarDraft.size() + " Draft");
        lblSubDraftAktif.setText(daftarDraft.isEmpty()
                ? "Tidak ada pesanan menggantung"
                : "Klik 'Lanjutkan' di bawah untuk memproses");

        lblKpiPenjualanSaya.setText(FormatUtil.formatRupiah(totalSaya));
        lblSubPenjualanSaya.setText(String.format("Tunai: %s • QRIS: %s",
                FormatUtil.formatRupiah(totalTunaiSaya),
                FormatUtil.formatRupiah(totalQrisSaya)));

        muatDaftarDraft(daftarDraft);
        muatTransaksiTerakhir(trxSaya);
        muatDiskonAktif(aplikasi.getSistem().ambilDiskonAktif());

        long pembagi = Math.max(1L, totalTunaiSaya + totalQrisSaya);
        double rTunai = totalSaya > 0 ? (double) totalTunaiSaya / pembagi : 0.0;
        double rQris = totalSaya > 0 ? (double) totalQrisSaya / pembagi : 0.0;

        lblShiftTunai.setText(FormatUtil.formatRupiah(totalTunaiSaya));
        barShiftTunai.setRasio(rTunai);
        lblPersenShiftTunai.setText(String.format("%.1f%% dari penjualan Anda", rTunai * 100.0));

        lblShiftQris.setText(FormatUtil.formatRupiah(totalQrisSaya));
        barShiftQris.setRasio(rQris);
        lblPersenShiftQris.setText(String.format("%.1f%% dari penjualan Anda", rQris * 100.0));

        revalidate();
        repaint();
    }

    private void muatDaftarDraft(List<Pesanan> daftarDraft) {
        containerDraftAktif.removeAll();
        if (daftarDraft.isEmpty()) {
            JLabel kosong = new JLabel("Belum ada pesanan draft aktif saat ini.");
            kosong.setFont(ThemeConfig.FONT_BODY);
            kosong.setForeground(ThemeConfig.TEXT_MUTED);
            containerDraftAktif.add(kosong, "pad 12 4 12 4");
            return;
        }

        for (Pesanan p : daftarDraft) {
            RoundedCard itemCard = new RoundedCard(
                    new MigLayout("insets 10 14 10 14, gap 10, fillx, aligny center", "[][grow,fill][][]"), 12);
            itemCard.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
            itemCard.setBorderColor(ThemeConfig.BORDER);

            JPanel thumbRow = new JPanel(new MigLayout("insets 0, gap 4"));
            thumbRow.setOpaque(false);
            List<DetailPesanan> items = p.getItem();
            int maksThumb = Math.min(3, items.size());
            for (int i = 0; i < maksThumb; i++) {
                DetailPesanan d = items.get(i);
                thumbRow.add(new ImageBox(d.getMenu().getGambarPath(), d.getNamaSaatPesan(), 34, 34, 8),
                        "w 34!, h 34!");
            }

            int totalPcs = 0;
            for (DetailPesanan d : items) {
                totalPcs += d.getJumlah();
            }

            JPanel info = new JPanel(new MigLayout("insets 0, gapy 2, wrap 1", "[grow,fill]"));
            info.setOpaque(false);
            JLabel lblId = new JLabel("#" + p.getIdPesanan());
            lblId.setFont(ThemeConfig.FONT_BODY_BOLD);
            JLabel lblMeta = new JLabel(String.format("%s • %d menu (%d pcs)",
                    FormatUtil.formatTanggalWaktuIndonesia(p.getWaktu()),
                    items.size(),
                    totalPcs));
            lblMeta.setFont(ThemeConfig.FONT_CAPTION);
            lblMeta.setForeground(ThemeConfig.TEXT_SECONDARY);
            info.add(lblId);
            info.add(lblMeta);

            JLabel lblTotal = new JLabel(FormatUtil.formatRupiah(p.hitungTotal()));
            lblTotal.setFont(ThemeConfig.FONT_SECTION);
            lblTotal.setForeground(ThemeConfig.PRIMARY);

            PrimaryButton btnLanjut = new PrimaryButton("Lanjutkan");
            btnLanjut.addActionListener(e -> shell.lanjutkanPesananDraft(p));

            itemCard.add(thumbRow);
            itemCard.add(info, "growx, w 80:pref:100%");
            itemCard.add(lblTotal, "gapright 4");
            itemCard.add(btnLanjut, "h 36!");
            containerDraftAktif.add(itemCard, "growx");
        }
    }

    private void muatTransaksiTerakhir(List<Transaksi> trxSaya) {
        containerTransaksiTerakhir.removeAll();
        if (trxSaya.isEmpty()) {
            JLabel kosong = new JLabel("Belum ada transaksi lunas yang tercatat.");
            kosong.setFont(ThemeConfig.FONT_BODY);
            kosong.setForeground(ThemeConfig.TEXT_MUTED);
            containerTransaksiTerakhir.add(kosong, "pad 12 4 12 4");
            return;
        }

        int batas = Math.min(5, trxSaya.size());
        for (int i = 0; i < batas; i++) {
            Transaksi t = trxSaya.get(i);
            RoundedCard row = new RoundedCard(
                    new MigLayout("insets 10 14 10 14, gap 10, fillx, aligny center", "[grow,fill][][][]"), 12);
            row.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
            row.setBorderColor(ThemeConfig.DIVIDER);

            JPanel info = new JPanel(new MigLayout("insets 0, gapy 1, wrap 1"));
            info.setOpaque(false);
            JLabel idLbl = new JLabel(t.getIdTransaksi());
            idLbl.setFont(ThemeConfig.FONT_BODY_BOLD);
            JLabel waktuLbl = new JLabel(FormatUtil.formatTanggalWaktuIndonesia(t.getWaktuBayar()));
            waktuLbl.setFont(ThemeConfig.FONT_CAPTION);
            waktuLbl.setForeground(ThemeConfig.TEXT_SECONDARY);
            info.add(idLbl);
            info.add(waktuLbl);

            StatusBadge badgeMetode = new StatusBadge(t.getMetode(), StatusBadge.Tipe.MINT);
            JLabel nominal = new JLabel(FormatUtil.formatRupiah(t.getTotal()));
            nominal.setFont(ThemeConfig.FONT_BODY_BOLD);

            SecondaryButton btnStruk = new SecondaryButton("Cetak Struk");
            btnStruk.addActionListener(e -> {
                Struk struk = aplikasi.getSistem().cetakUlangStruk(t.getIdTransaksi());
                new PratinjauStrukDialog(aplikasi, struk, true).setVisible(true);
            });

            row.add(info, "growx, w 80:pref:100%");
            row.add(badgeMetode);
            row.add(nominal, "gapleft 4, gapright 4");
            row.add(btnStruk, "h 34!");
            containerTransaksiTerakhir.add(row, "growx");
        }
    }

    private void muatDiskonAktif(List<Diskon> daftarDiskon) {
        containerDiskonAktif.removeAll();
        if (daftarDiskon.isEmpty()) {
            JLabel kosong = new JLabel("Tidak ada kode voucher aktif saat ini.");
            kosong.setFont(ThemeConfig.FONT_BODY);
            kosong.setForeground(ThemeConfig.TEXT_MUTED);
            containerDiskonAktif.add(kosong, "pad 10 4 10 4");
            return;
        }

        for (Diskon d : daftarDiskon) {
            RoundedCard box = new RoundedCard(
                    new MigLayout("insets 10 12 10 12, gap 8, fillx, aligny center", "[][grow,fill][]"), 12);
            box.setCardBackground(ThemeConfig.MINT_TINT);
            box.setBorderColor(ThemeConfig.MINT_BORDER);

            StatusBadge kodeBadge = new StatusBadge(d.getKode(), StatusBadge.Tipe.SUCCESS);

            JLabel syarat = new JLabel("Min. " + FormatUtil.formatRupiah(d.getMinSubtotal()));
            syarat.setFont(ThemeConfig.FONT_CAPTION);
            syarat.setForeground(ThemeConfig.TEXT_SECONDARY);

            JLabel persen = new JLabel(d.getPersentase() + "%");
            persen.setFont(ThemeConfig.FONT_BODY_BOLD);
            persen.setForeground(ThemeConfig.PRIMARY);

            box.add(kodeBadge);
            box.add(syarat, "growx");
            box.add(persen);
            containerDiskonAktif.add(box, "growx");
        }
    }

    private void perbaruiJamHero() {
        lblWaktuShiftHero.setText("Shift Operasional • " + FormatUtil.formatTanggalWaktuLengkap(LocalDateTime.now()));
    }

    private static JLabel judulKpi(String teks, Color warna) {
        JLabel l = new JLabel("●  " + teks);
        l.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        l.setForeground(warna);
        return l;
    }

    private static JLabel angkaKpi(Color warna) {
        JLabel l = new JLabel("0");
        l.setFont(ThemeConfig.FONT_KPI.deriveFont(22f));
        l.setForeground(warna);
        return l;
    }

    private static JLabel subKpi() {
        JLabel l = new JLabel(" ");
        l.setFont(ThemeConfig.FONT_CAPTION);
        l.setForeground(ThemeConfig.TEXT_SECONDARY);
        return l;
    }

    private static final class HeroBannerPanel extends JPanel {

        private HeroBannerPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0, 0, w, h, 18f, 18f);
                g2.setClip(shape);

                GradientPaint gp = new GradientPaint(
                        0, 0, ThemeConfig.PRIMARY,
                        w, h, new Color(0x1D, 0x6F, 0x5A));
                g2.setPaint(gp);
                g2.fillRect(0, 0, w, h);

                g2.setColor(new Color(255, 255, 255, 14));
                g2.fill(new Ellipse2D.Float(w * 0.68f, -h * 0.55f, h * 2.1f, h * 2.1f));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    private static final class BarProporsi extends JComponent {

        private final Color warna;
        private double rasio;

        private BarProporsi(Color warna) {
            this.warna = warna;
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
                    g2.setColor(warna);
                    g2.fill(new RoundRectangle2D.Float(0, 0, Math.max(h, fw), h, h, h));
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
