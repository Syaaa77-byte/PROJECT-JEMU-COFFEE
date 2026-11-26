package com.jemu.ui.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.DetailPesanan;
import com.jemu.domain.Diskon;
import com.jemu.domain.Kasir;
import com.jemu.domain.MenuItem;
import com.jemu.domain.Pengguna;
import com.jemu.domain.Pesanan;
import com.jemu.domain.Transaksi;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.DangerButton;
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
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.OverlayLayout;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.miginfocom.swing.MigLayout;

/**
 * Layar Point of Sale (Buat Pesanan) split-screen menggunakan {@link BorderLayout}:
 * {@code CENTER} katalog menu 3 kolom proporsional di dalam {@link ScrollablePanel},
 * {@code EAST} panel keranjang tetap lebar {@code 380px}.
 */
public class KasirPesananPanel extends JPanel {

    private static final String[] KATEGORI_PILLS = {
        "Semua", "Best Seller", "Makanan", "Coffee", "Non-Coffee", "Side Dish"
    };
    private static final AtomicInteger URUTAN_ORD = new AtomicInteger(101);
    private static final DateTimeFormatter TS_ORD = DateTimeFormatter.ofPattern("ddHHmmss");

    private final AplikasiKafe aplikasi;
    private final KasirShellPanel shell;

    // Katalog Kiri (BorderLayout.CENTER)
    private final JTextField txtCariMenu;
    private final JLabel lblJumlahMenuDitemukan;
    private final Map<String, PillButton> mapPills = new LinkedHashMap<>();
    private String kategoriAktif = "Semua";
    private List<MenuItem> daftarMenuTersedia = new ArrayList<>();
    private final JPanel menuGrid;
    private final JPanel gridHostPanel;

    // Keranjang Kanan (BorderLayout.EAST, lebar tetap 380px)
    private Pesanan pesananAktif;
    private boolean tersimpanDiDb;

    private final JLabel lblIdPesanan;
    private final RoundedCard bannerNotifikasiDiskon;
    private final JLabel lblTeksNotifikasiDiskon;
    private final ScrollablePanel listKeranjangContainer;

    private final JLabel lblInfoDiskonTerpilih;
    private final JButton btnPilihAtauUbahDiskon;
    private final JButton btnLepasDiskon;

    private final JLabel lblNilaiSubtotal;
    private final JLabel lblNilaiDiskon;
    private final JLabel lblNilaiTotal;
    private final PrimaryButton btnBayar;

    public KasirPesananPanel(AplikasiKafe aplikasi, KasirShellPanel shell) {
        super(new BorderLayout(0, 0));
        this.aplikasi = aplikasi;
        this.shell = shell;
        setBackground(ThemeConfig.CANVAS_BG);

        // =====================================================================
        // 1. PANEL KIRI: CATALOG CONTAINER (BorderLayout dengan padding 20px)
        // =====================================================================
        JPanel catalogContainer = new JPanel(new BorderLayout(0, 0));
        catalogContainer.setBackground(ThemeConfig.CANVAS_BG);
        catalogContainer.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // NORTH: Search bar + baris PillButton (FlowLayout.LEFT)
        JPanel topControls = new JPanel(new MigLayout("wrap 1, fillx, insets 0 0 14 0, gapy 10", "[grow, fill]"));
        topControls.setOpaque(false);

        RoundedCard barCari = new RoundedCard(
                new MigLayout("insets 8 14 8 16, gap 12, fillx, aligny center", "[grow, fill][]"), 14);
        txtCariMenu = new JTextField();
        txtCariMenu.setFont(ThemeConfig.FONT_BODY);
        txtCariMenu.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari nama menu...");
        txtCariMenu.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);
        txtCariMenu.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                renderGridMenu();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                renderGridMenu();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                renderGridMenu();
            }
        });

        lblJumlahMenuDitemukan = new JLabel("0 menu ditemukan");
        lblJumlahMenuDitemukan.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblJumlahMenuDitemukan.setForeground(ThemeConfig.TEXT_SECONDARY);
        barCari.add(txtCariMenu, "growx, h 40!");
        barCari.add(lblJumlahMenuDitemukan);

        JPanel pillBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pillBar.setOpaque(false);
        for (String kat : KATEGORI_PILLS) {
            PillButton pb = new PillButton(kat, kat.equals(kategoriAktif));
            pb.addActionListener(e -> {
                kategoriAktif = kat;
                for (Map.Entry<String, PillButton> en : mapPills.entrySet()) {
                    en.getValue().setAktifPill(en.getKey().equals(kat));
                }
                renderGridMenu();
            });
            mapPills.put(kat, pb);
            pillBar.add(pb);
        }

        topControls.add(barCari, "growx");
        topControls.add(pillBar, "growx");

        // CENTER: JScrollPane membungkus ScrollablePanel -> BorderLayout.NORTH -> GridLayout(0, 3, 14, 14)
        menuGrid = new JPanel(new GridLayout(0, 3, 14, 14));
        menuGrid.setOpaque(false);

        ScrollablePanel scrollableKatalog = new ScrollablePanel(new BorderLayout());
        scrollableKatalog.setBackground(ThemeConfig.CANVAS_BG);
        scrollableKatalog.setBorder(BorderFactory.createEmptyBorder(2, 0, 12, 6));

        gridHostPanel = new JPanel(new BorderLayout());
        gridHostPanel.setOpaque(false);
        gridHostPanel.add(menuGrid, BorderLayout.NORTH);
        scrollableKatalog.add(gridHostPanel, BorderLayout.NORTH);

        JScrollPane scrollKatalog = new JScrollPane(scrollableKatalog);
        scrollKatalog.setBorder(BorderFactory.createEmptyBorder());
        scrollKatalog.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollKatalog.getVerticalScrollBar().setUnitIncrement(16);
        scrollKatalog.getViewport().setBackground(ThemeConfig.CANVAS_BG);

        catalogContainer.add(topControls, BorderLayout.NORTH);
        catalogContainer.add(scrollKatalog, BorderLayout.CENTER);

        // =====================================================================
        // 2. PANEL KANAN: CART PANEL (BorderLayout.EAST, lebar tetap 380px)
        // =====================================================================
        JPanel cartPanel = new JPanel(new BorderLayout(0, 10));
        cartPanel.setBackground(ThemeConfig.SURFACE);
        cartPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, ThemeConfig.BORDER),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)));
        cartPanel.setPreferredSize(new Dimension(380, 0));

        // --- CART NORTH: Header + Tombol Draft/Batal + Notifikasi Diskon ---
        JPanel cartNorth = new JPanel(new MigLayout("wrap 1, fillx, insets 0, gapy 10, hidemode 3", "[grow, fill]"));
        cartNorth.setOpaque(false);

        JPanel headAtas = new JPanel(new MigLayout("insets 0, fillx, aligny center", "[][grow][]"));
        headAtas.setOpaque(false);
        JLabel lblJudulKeranjang = new JLabel("Pesanan");
        lblJudulKeranjang.setFont(ThemeConfig.FONT_SECTION);
        lblIdPesanan = new JLabel("#ORD-BARU");
        lblIdPesanan.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblIdPesanan.setForeground(ThemeConfig.TEXT_SECONDARY);
        StatusBadge badgeDraft = new StatusBadge("DRAFT", StatusBadge.Tipe.WARNING);
        headAtas.add(lblJudulKeranjang);
        headAtas.add(lblIdPesanan, "gapleft 6");
        headAtas.add(badgeDraft);

        JPanel headTombol = new JPanel(new GridLayout(1, 2, 8, 0));
        headTombol.setOpaque(false);
        SecondaryButton btnSimpanDraft = new SecondaryButton("Simpan Draft");
        btnSimpanDraft.addActionListener(e -> aksiSimpanDraft());
        DangerButton btnBatalkan = new DangerButton("Batalkan");
        btnBatalkan.addActionListener(e -> aksiBatalkanPesanan());
        headTombol.add(btnSimpanDraft);
        headTombol.add(btnBatalkan);

        bannerNotifikasiDiskon = new RoundedCard(new MigLayout("insets 8 12 8 12, fillx", "[grow,fill]"), 10);
        bannerNotifikasiDiskon.setCardBackground(ThemeConfig.WARNING_BG);
        bannerNotifikasiDiskon.setBorderColor(ThemeConfig.WARNING_BORDER);
        lblTeksNotifikasiDiskon = new JLabel(" ");
        lblTeksNotifikasiDiskon.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblTeksNotifikasiDiskon.setForeground(ThemeConfig.WARNING);
        bannerNotifikasiDiskon.add(lblTeksNotifikasiDiskon, "growx");
        bannerNotifikasiDiskon.setVisible(false);

        cartNorth.add(headAtas, "growx");
        cartNorth.add(headTombol, "growx, h 36!");
        cartNorth.add(bannerNotifikasiDiskon, "growx");

        // --- CART CENTER: ScrollablePanel daftar item keranjang ---
        listKeranjangContainer = new ScrollablePanel(
                new MigLayout("wrap 1, fillx, insets 6 0 6 4, gapy 8", "[grow, fill]"));
        listKeranjangContainer.setBackground(ThemeConfig.SURFACE);

        JScrollPane scrollKeranjang = new JScrollPane(listKeranjangContainer);
        scrollKeranjang.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, ThemeConfig.DIVIDER));
        scrollKeranjang.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollKeranjang.getVerticalScrollBar().setUnitIncrement(16);
        scrollKeranjang.getViewport().setBackground(ThemeConfig.SURFACE);

        // --- CART SOUTH: Pilih Diskon + Ringkasan + Tombol Bayar ---
        JPanel cartSouth = new JPanel(new MigLayout("wrap 1, fillx, insets 2 0 0 0, gapy 10", "[grow, fill]"));
        cartSouth.setOpaque(false);

        RoundedCard boxDiskon = new RoundedCard(
                new MigLayout("insets 9 12 9 12, gap 8, fillx, aligny center, hidemode 3", "[grow,fill][][]"), 12);
        boxDiskon.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
        boxDiskon.setBorderColor(ThemeConfig.BORDER);

        lblInfoDiskonTerpilih = new JLabel("Belum pakai voucher");
        lblInfoDiskonTerpilih.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        lblInfoDiskonTerpilih.setForeground(ThemeConfig.TEXT_SECONDARY);

        btnPilihAtauUbahDiskon = buatTombolMini("Pilih Diskon", false);
        btnPilihAtauUbahDiskon.addActionListener(e -> bukaDialogPemilihDiskon());

        btnLepasDiskon = buatTombolMini("Lepas", true);
        btnLepasDiskon.setVisible(false);
        btnLepasDiskon.addActionListener(e -> {
            if (pesananAktif != null) {
                aplikasi.getSistem().lepasDiskonPesanan(pesananAktif);
                tersimpanDiDb = true;
                shell.perbaruiBadgeDraft();
                renderKeranjang();
                ToastManager.info(aplikasi, "Voucher diskon dilepas dari pesanan.");
            }
        });

        boxDiskon.add(lblInfoDiskonTerpilih, "growx");
        boxDiskon.add(btnPilihAtauUbahDiskon);
        boxDiskon.add(btnLepasDiskon);

        JPanel ringkasanPanel = new JPanel(new MigLayout("insets 2 2 2 2, fillx, wrap 2, gapy 5", "[grow][]"));
        ringkasanPanel.setOpaque(false);

        JLabel tSub = new JLabel("Subtotal");
        tSub.setFont(ThemeConfig.FONT_BODY);
        tSub.setForeground(ThemeConfig.TEXT_SECONDARY);
        lblNilaiSubtotal = new JLabel("Rp 0");
        lblNilaiSubtotal.setFont(ThemeConfig.FONT_BODY_BOLD);

        JLabel tDisk = new JLabel("Potongan Diskon");
        tDisk.setFont(ThemeConfig.FONT_BODY);
        tDisk.setForeground(ThemeConfig.TEXT_SECONDARY);
        lblNilaiDiskon = new JLabel("Rp 0");
        lblNilaiDiskon.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblNilaiDiskon.setForeground(ThemeConfig.SUCCESS);

        JPanel garisTipis = new JPanel();
        garisTipis.setBackground(ThemeConfig.DIVIDER);
        garisTipis.setPreferredSize(new Dimension(10, 1));

        JLabel tTotal = new JLabel("Total Tagihan");
        tTotal.setFont(ThemeConfig.FONT_SECTION);
        lblNilaiTotal = new JLabel("Rp 0");
        lblNilaiTotal.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, 19));
        lblNilaiTotal.setForeground(ThemeConfig.PRIMARY);

        ringkasanPanel.add(tSub);
        ringkasanPanel.add(lblNilaiSubtotal, "right");
        ringkasanPanel.add(tDisk);
        ringkasanPanel.add(lblNilaiDiskon, "right");
        ringkasanPanel.add(garisTipis, "span 2, growx, h 1!, gaptop 2, gapbottom 2");
        ringkasanPanel.add(tTotal);
        ringkasanPanel.add(lblNilaiTotal, "right");

        btnBayar = new PrimaryButton("Bayar Rp 0");
        btnBayar.setEnabled(false);
        btnBayar.addActionListener(e -> bukaDialogPembayaran());

        cartSouth.add(boxDiskon, "growx");
        cartSouth.add(ringkasanPanel, "growx");
        cartSouth.add(btnBayar, "h 46!, growx");

        cartPanel.add(cartNorth, BorderLayout.NORTH);
        cartPanel.add(scrollKeranjang, BorderLayout.CENTER);
        cartPanel.add(cartSouth, BorderLayout.SOUTH);

        add(catalogContainer, BorderLayout.CENTER);
        add(cartPanel, BorderLayout.EAST);
    }

    public void segarkanKatalogDanKeranjang() {
        Pengguna aktif = aplikasi.getSistem().getPenggunaAktif();
        if (!(aktif instanceof Kasir kasir)) {
            return;
        }
        daftarMenuTersedia = aplikasi.getSistem().ambilMenuTersedia();
        if (pesananAktif == null
                || !pesananAktif.isDraft()
                || !pesananAktif.getKasir().getIdPengguna().equals(kasir.getIdPengguna())) {
            inisialisasiPesananKosongMemori(kasir);
            bannerNotifikasiDiskon.setVisible(false);
        }
        renderGridMenu();
        renderKeranjang();
    }

    public void resetSesiKasir() {
        this.pesananAktif = null;
        this.tersimpanDiDb = false;
        this.bannerNotifikasiDiskon.setVisible(false);
    }

    public void buatKeranjangBaruSegar() {
        Pengguna aktif = aplikasi.getSistem().getPenggunaAktif();
        if (aktif instanceof Kasir kasir) {
            inisialisasiPesananKosongMemori(kasir);
            bannerNotifikasiDiskon.setVisible(false);
            renderKeranjang();
        }
    }

    public void muatPesananDraft(Pesanan draftDariDb) {
        this.pesananAktif = aplikasi.getSistem().getPenyimpanan()
                .cariPesananById(draftDariDb.getIdPesanan())
                .orElse(draftDariDb);
        this.tersimpanDiDb = true;
        this.bannerNotifikasiDiskon.setVisible(false);
        renderKeranjang();
    }

    private void inisialisasiPesananKosongMemori(Kasir kasir) {
        LocalDateTime skrg = LocalDateTime.now().withNano(0);
        String idBaru = String.format("ORD-%s-%03d", skrg.format(TS_ORD), URUTAN_ORD.getAndIncrement());
        this.pesananAktif = new Pesanan(idBaru, skrg, kasir);
        this.tersimpanDiDb = false;
    }

    private void renderGridMenu() {
        menuGrid.removeAll();
        gridHostPanel.removeAll();

        String q = txtCariMenu.getText() == null ? "" : txtCariMenu.getText().trim().toLowerCase(Locale.ROOT);
        List<MenuItem> hasil = new ArrayList<>();
        for (MenuItem m : daftarMenuTersedia) {
            if (!m.isTersedia()) {
                continue;
            }
            if (!cocokKategori(m)) {
                continue;
            }
            if (!q.isEmpty()) {
                String teks = (m.getNama() + " " + m.getIdMenu() + " " + m.getDetail()).toLowerCase(Locale.ROOT);
                if (!teks.contains(q)) {
                    continue;
                }
            }
            hasil.add(m);
        }

        lblJumlahMenuDitemukan.setText(hasil.size() + " menu ditemukan");

        if (hasil.isEmpty()) {
            JPanel emptyWrap = new JPanel(new MigLayout("insets 32 8 32 8, fillx", "[center]"));
            emptyWrap.setOpaque(false);
            JLabel kosong = new JLabel("Tidak ada menu tersedia yang cocok dengan pencarian Anda.");
            kosong.setFont(ThemeConfig.FONT_BODY);
            kosong.setForeground(ThemeConfig.TEXT_MUTED);
            emptyWrap.add(kosong);
            gridHostPanel.add(emptyWrap, BorderLayout.NORTH);
        } else {
            for (MenuItem menu : hasil) {
                menuGrid.add(buatKartuMenu(menu));
            }
            // Jika baris terakhir kurang dari 3 kartu, tambahkan spacer transparan agar lebar 1 kartu tetap 1/3 layar
            int sisa = hasil.size() % 3;
            if (sisa != 0) {
                for (int i = 0; i < (3 - sisa); i++) {
                    JPanel dummy = new JPanel();
                    dummy.setOpaque(false);
                    menuGrid.add(dummy);
                }
            }
            gridHostPanel.add(menuGrid, BorderLayout.NORTH);
        }

        gridHostPanel.revalidate();
        gridHostPanel.repaint();
    }

    private boolean cocokKategori(MenuItem m) {
        return switch (kategoriAktif) {
            case "Best Seller" -> m.isBestSeller();
            case "Makanan" -> "Makanan".equals(m.getGrupMenu());
            case "Coffee" -> "Coffee".equals(m.getGrupMenu());
            case "Non-Coffee" -> "Non-Coffee".equals(m.getGrupMenu());
            case "Side Dish" -> "Side Dish".equals(m.getGrupMenu());
            default -> true;
        };
    }

    private RoundedCard buatKartuMenu(MenuItem menu) {
        RoundedCard card = new RoundedCard(
                new MigLayout("wrap 1, fillx, insets 10, gapy 8", "[grow, fill]"), 16);

        // Bagian atas: container foto tinggi tetap 125px (OverlayLayout: ImageBox + badge detail & Best Seller)
        JPanel photoWrapper = new JPanel();
        photoWrapper.setLayout(new OverlayLayout(photoWrapper));
        photoWrapper.setOpaque(false);
        photoWrapper.setPreferredSize(new Dimension(180, 125));
        photoWrapper.setMinimumSize(new Dimension(120, 125));
        photoWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));

        JPanel badgeLayer = new JPanel(new MigLayout("insets 7, fillx", "[]push[]"));
        badgeLayer.setOpaque(false);
        badgeLayer.setAlignmentX(0.5f);
        badgeLayer.setAlignmentY(0.5f);
        badgeLayer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));

        StatusBadge badgeDetail = new StatusBadge(menu.getDetail(), StatusBadge.Tipe.MUTED);
        badgeLayer.add(badgeDetail, "top");
        if (menu.isBestSeller()) {
            badgeLayer.add(new StatusBadge("Best Seller", StatusBadge.Tipe.WARNING), "top");
        } else {
            badgeLayer.add(new JLabel(""), "top");
        }

        ImageBox imageBox = new ImageBox(menu.getGambarPath(), menu.getNama(), 180, 125, 12);
        imageBox.setAlignmentX(0.5f);
        imageBox.setAlignmentY(0.5f);

        // Pada OverlayLayout, komponen indeks 0 digambar paling atas (depan)
        photoWrapper.add(badgeLayer);
        photoWrapper.add(imageBox);

        // Tengah: Nama menu
        JLabel lblNama = new JLabel(menu.getNama());
        lblNama.setFont(ThemeConfig.FONT_BODY_BOLD.deriveFont(13.5f));
        lblNama.setForeground(ThemeConfig.TEXT_PRIMARY);

        // Bawah: Harga di kiri & tombol '+' (32x32) di kanan
        JPanel barisBawah = new JPanel(new MigLayout("insets 0, fillx, aligny center", "[grow][]"));
        barisBawah.setOpaque(false);

        JLabel lblHarga = new JLabel(FormatUtil.formatRupiah(menu.getHargaRupiah()));
        lblHarga.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblHarga.setForeground(ThemeConfig.PRIMARY);

        TombolTambahPlus btnPlus = new TombolTambahPlus();
        btnPlus.addActionListener(e -> aksiTambahItem(menu));

        barisBawah.add(lblHarga, "growx");
        barisBawah.add(btnPlus, "w 32!, h 32!");

        card.add(photoWrapper, "h 125!, growx");
        card.add(lblNama, "w 40:pref:100%");
        card.add(barisBawah, "growx");
        return card;
    }

    private void aksiTambahItem(MenuItem menu) {
        if (pesananAktif == null) {
            return;
        }
        try {
            bannerNotifikasiDiskon.setVisible(false);
            aplikasi.getSistem().tambahItemPesanan(pesananAktif, menu.getIdMenu(), 1);
            tersimpanDiDb = true;
            shell.perbaruiBadgeDraft();
            renderKeranjang();
        } catch (RuntimeException ex) {
            ToastManager.error(aplikasi, ex.getMessage());
        }
    }

    private void renderKeranjang() {
        if (pesananAktif == null) {
            return;
        }
        lblIdPesanan.setText("#" + pesananAktif.getIdPesanan());

        String notifDiskon = pesananAktif.getPesanNotifikasiDiskon();
        if (notifDiskon != null && !notifDiskon.isBlank()) {
            lblTeksNotifikasiDiskon.setText("<html>" + notifDiskon + "</html>");
            bannerNotifikasiDiskon.setVisible(true);
            ToastManager.peringatan(aplikasi, notifDiskon);
            pesananAktif.bersihkanPesanNotifikasiDiskon();
        }

        listKeranjangContainer.removeAll();
        List<DetailPesanan> items = pesananAktif.getItem();

        if (items.isEmpty()) {
            JPanel emptyBox = new JPanel(new MigLayout("insets 36 12 36 12, fillx, wrap 1", "[center]"));
            emptyBox.setOpaque(false);
            JLabel t1 = new JLabel("Keranjang Masih Kosong");
            t1.setFont(ThemeConfig.FONT_BODY_BOLD);
            t1.setForeground(ThemeConfig.TEXT_SECONDARY);
            JLabel t2 = new JLabel("<html><center>Klik tombol <b>+</b> pada kartu menu di kiri<br>untuk menambahkan pesanan.</center></html>");
            t2.setFont(ThemeConfig.FONT_CAPTION);
            t2.setForeground(ThemeConfig.TEXT_MUTED);
            emptyBox.add(t1);
            emptyBox.add(t2, "gaptop 4");
            listKeranjangContainer.add(emptyBox, "growx");
        } else {
            for (DetailPesanan detail : items) {
                listKeranjangContainer.add(buatBarisKeranjang(detail), "growx");
            }
        }

        Diskon diskon = pesananAktif.getDiskon();
        if (diskon != null) {
            lblInfoDiskonTerpilih.setText(diskon.getKode() + " (-" + diskon.getPersentase() + "%)");
            lblInfoDiskonTerpilih.setForeground(ThemeConfig.PRIMARY);
            btnPilihAtauUbahDiskon.setText("Ubah");
            btnLepasDiskon.setVisible(true);
        } else {
            lblInfoDiskonTerpilih.setText("Belum pakai voucher");
            lblInfoDiskonTerpilih.setForeground(ThemeConfig.TEXT_SECONDARY);
            btnPilihAtauUbahDiskon.setText("Pilih Diskon");
            btnLepasDiskon.setVisible(false);
        }

        long sub = pesananAktif.hitungSubtotal();
        long pot = pesananAktif.hitungDiskon();
        long tot = pesananAktif.hitungTotal();

        lblNilaiSubtotal.setText(FormatUtil.formatRupiah(sub));
        lblNilaiDiskon.setText(pot > 0 ? "-" + FormatUtil.formatRupiah(pot) : "Rp 0");
        lblNilaiTotal.setText(FormatUtil.formatRupiah(tot));

        btnBayar.setText("Bayar " + FormatUtil.formatRupiah(tot));
        btnBayar.setEnabled(!items.isEmpty());

        listKeranjangContainer.revalidate();
        listKeranjangContainer.repaint();
        revalidate();
        repaint();
    }

    private RoundedCard buatBarisKeranjang(DetailPesanan detail) {
        RoundedCard row = new RoundedCard(
                new MigLayout("insets 8 10 8 10, gap 6, fillx, wrap 1", "[grow, fill]"), 12);
        row.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
        row.setBorderColor(ThemeConfig.BORDER);

        JPanel atas = new JPanel(new MigLayout("insets 0, gap 8, fillx, aligny center", "[][grow, fill][]"));
        atas.setOpaque(false);

        ImageBox thumb = new ImageBox(
                detail.getMenu().getGambarPath(), detail.getNamaSaatPesan(), 40, 40, 10);

        JPanel teksBox = new JPanel(new MigLayout("insets 0, gapy 1, wrap 1", "[grow, fill]"));
        teksBox.setOpaque(false);
        JLabel lblNama = new JLabel(detail.getNamaSaatPesan());
        lblNama.setFont(ThemeConfig.FONT_BODY_BOLD);
        JLabel lblHargaSatuan = new JLabel("@ " + FormatUtil.formatRupiah(detail.getHargaSaatPesan()));
        lblHargaSatuan.setFont(ThemeConfig.FONT_CAPTION);
        lblHargaSatuan.setForeground(ThemeConfig.TEXT_SECONDARY);
        teksBox.add(lblNama, "w 40:pref:100%");
        teksBox.add(lblHargaSatuan);

        JButton btnHapus = buatTombolStepper("×", true);
        btnHapus.setToolTipText("Hapus item");
        btnHapus.addActionListener(e -> {
            aplikasi.getSistem().hapusItemPesanan(pesananAktif, detail.getMenu().getIdMenu());
            shell.perbaruiBadgeDraft();
            renderKeranjang();
        });

        atas.add(thumb, "w 40!, h 40!");
        atas.add(teksBox, "growx");
        atas.add(btnHapus, "w 26!, h 26!");

        JPanel bawah = new JPanel(new MigLayout("insets 2 0 0 0, fillx, aligny center", "[][][]push[]"));
        bawah.setOpaque(false);

        JButton btnMinus = buatTombolStepper("−", false);
        JLabel lblQty = new JLabel(String.valueOf(detail.getJumlah()));
        lblQty.setFont(ThemeConfig.FONT_BODY_BOLD);
        JButton btnPlus = buatTombolStepper("+", false);

        btnMinus.addActionListener(e -> {
            String idMenu = detail.getMenu().getIdMenu();
            if (detail.getJumlah() > 1) {
                aplikasi.getSistem().ubahJumlahItemPesanan(pesananAktif, idMenu, detail.getJumlah() - 1);
            } else {
                aplikasi.getSistem().hapusItemPesanan(pesananAktif, idMenu);
            }
            shell.perbaruiBadgeDraft();
            renderKeranjang();
        });

        btnPlus.addActionListener(e -> {
            aplikasi.getSistem().ubahJumlahItemPesanan(
                    pesananAktif, detail.getMenu().getIdMenu(), detail.getJumlah() + 1);
            shell.perbaruiBadgeDraft();
            renderKeranjang();
        });

        JLabel lblSubBaris = new JLabel(FormatUtil.formatRupiah(detail.getSubtotal()));
        lblSubBaris.setFont(ThemeConfig.FONT_BODY_BOLD);
        lblSubBaris.setForeground(ThemeConfig.TEXT_PRIMARY);

        bawah.add(btnMinus, "w 28!, h 26!");
        bawah.add(lblQty, "gapleft 6, gapright 6");
        bawah.add(btnPlus, "w 28!, h 26!");
        bawah.add(lblSubBaris);

        row.add(atas, "growx");
        row.add(bawah, "growx");
        return row;
    }

    private void aksiSimpanDraft() {
        if (pesananAktif == null || pesananAktif.getItem().isEmpty()) {
            ToastManager.peringatan(aplikasi, "Tambahkan minimal 1 item menu sebelum menyimpan draft.");
            return;
        }
        aplikasi.getSistem().simpanDraftPesanan(pesananAktif);
        String idDisimpan = pesananAktif.getIdPesanan();
        shell.perbaruiBadgeDraft();
        buatKeranjangBaruSegar();
        ToastManager.sukses(aplikasi, "Pesanan #" + idDisimpan + " disimpan ke Meja Draft Aktif.");
    }

    private void aksiBatalkanPesanan() {
        if (pesananAktif == null) {
            return;
        }
        if (!tersimpanDiDb && pesananAktif.getItem().isEmpty()) {
            ToastManager.info(aplikasi, "Keranjang masih kosong.");
            return;
        }

        int jawab = JOptionPane.showConfirmDialog(
                aplikasi,
                "Yakin ingin membatalkan pesanan #" + pesananAktif.getIdPesanan() + "?",
                "Konfirmasi Pembatalan Pesanan",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }

        String idLama = pesananAktif.getIdPesanan();
        aplikasi.getSistem().batalkanPesanan(pesananAktif);
        shell.perbaruiBadgeDraft();
        buatKeranjangBaruSegar();
        ToastManager.info(aplikasi, "Pesanan #" + idLama + " telah dibatalkan.");
    }

    private void bukaDialogPemilihDiskon() {
        if (pesananAktif == null || pesananAktif.getItem().isEmpty()) {
            ToastManager.peringatan(aplikasi, "Tambahkan item ke keranjang terlebih dahulu sebelum memilih diskon.");
            return;
        }

        long subtotal = pesananAktif.hitungSubtotal();
        List<Diskon> daftarAktif = aplikasi.getSistem().ambilDiskonAktif();

        JDialog dlg = new JDialog(aplikasi, "Pilih Voucher Diskon Aktif", true);
        dlg.setLayout(new MigLayout("insets 22 24 20 24, fillx, wrap 1, gapy 10", "[420!,grow,fill]"));
        dlg.getContentPane().setBackground(ThemeConfig.SURFACE);

        JLabel judul = new JLabel("Pilih 1 Voucher Diskon");
        judul.setFont(ThemeConfig.FONT_SECTION);
        JLabel infoSub = new JLabel("Subtotal keranjang saat ini: " + FormatUtil.formatRupiah(subtotal));
        infoSub.setFont(ThemeConfig.FONT_BODY);
        infoSub.setForeground(ThemeConfig.TEXT_SECONDARY);

        dlg.add(judul);
        dlg.add(infoSub, "gapbottom 6");

        if (daftarAktif.isEmpty()) {
            JLabel kosong = new JLabel("Tidak ada voucher diskon aktif saat ini.");
            kosong.setFont(ThemeConfig.FONT_BODY);
            kosong.setForeground(ThemeConfig.TEXT_MUTED);
            dlg.add(kosong, "pad 12 0 12 0");
        } else {
            for (Diskon d : daftarAktif) {
                boolean memenuhi = d.isBerlaku(subtotal);
                RoundedCard itemBox = new RoundedCard(
                        new MigLayout("insets 12 14 12 14, gap 10, fillx, aligny center", "[grow,fill][]"), 12);

                if (memenuhi) {
                    itemBox.setCardBackground(ThemeConfig.MINT_TINT);
                    itemBox.setBorderColor(ThemeConfig.MINT_BORDER);
                } else {
                    itemBox.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
                    itemBox.setBorderColor(ThemeConfig.BORDER);
                }

                JPanel teks = new JPanel(new MigLayout("insets 0, gapy 2, wrap 1"));
                teks.setOpaque(false);
                JLabel lblKode = new JLabel(d.getKode() + " — Potongan " + d.getPersentase() + "%");
                lblKode.setFont(ThemeConfig.FONT_BODY_BOLD);
                lblKode.setForeground(memenuhi ? ThemeConfig.PRIMARY : ThemeConfig.TEXT_MUTED);

                String ket = memenuhi
                        ? "Syarat terpenuhi (hemat " + FormatUtil.formatRupiah(d.hitung(subtotal)) + ")"
                        : String.format("Min. belanja %s (kurang %s)",
                                FormatUtil.formatRupiah(d.getMinSubtotal()),
                                FormatUtil.formatRupiah(d.getMinSubtotal() - subtotal));
                JLabel lblSyarat = new JLabel(ket);
                lblSyarat.setFont(ThemeConfig.FONT_CAPTION);
                lblSyarat.setForeground(memenuhi ? ThemeConfig.TEXT_SECONDARY : ThemeConfig.WARNING);

                teks.add(lblKode);
                teks.add(lblSyarat);

                PrimaryButton btnPakai = new PrimaryButton("Pakai");
                btnPakai.setEnabled(memenuhi);
                btnPakai.addActionListener(ev -> {
                    aplikasi.getSistem().pasangDiskonPesanan(pesananAktif, d.getKode());
                    tersimpanDiDb = true;
                    bannerNotifikasiDiskon.setVisible(false);
                    dlg.dispose();
                    shell.perbaruiBadgeDraft();
                    renderKeranjang();
                    ToastManager.sukses(aplikasi, "Voucher " + d.getKode() + " berhasil diterapkan.");
                });

                itemBox.add(teks, "growx");
                itemBox.add(btnPakai, "h 36!");
                dlg.add(itemBox);
            }
        }

        SecondaryButton btnTutup = new SecondaryButton("Tutup");
        btnTutup.addActionListener(e -> dlg.dispose());
        dlg.add(btnTutup, "right, gaptop 6");

        dlg.pack();
        dlg.setLocationRelativeTo(aplikasi);
        dlg.setVisible(true);
    }

    public void bukaDialogPembayaran() {
        if (pesananAktif == null || pesananAktif.getItem().isEmpty()) {
            ToastManager.peringatan(aplikasi, "Keranjang masih kosong. Tambahkan item sebelum membayar.");
            return;
        }

        PembayaranDialog dlgBayar = new PembayaranDialog(aplikasi, pesananAktif);
        dlgBayar.setVisible(true);

        Transaksi hasilTrx = dlgBayar.getTransaksiBerhasil();
        if (hasilTrx != null) {
            shell.perbaruiBadgeDraft();
            buatKeranjangBaruSegar();
            KonfirmasiDialog dlgSukses = new KonfirmasiDialog(aplikasi, hasilTrx);
            dlgSukses.setVisible(true);
        }
    }

    private static JButton buatTombolMini(String teks, boolean merah) {
        JButton b = new JButton(teks);
        b.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusable(false);
        if (merah) {
            b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #FEF2F2; foreground: #DC2626; borderColor: #FECACA; "
                    + "hoverBackground: #FEE2E2; borderWidth: 1; focusWidth: 0; margin: 4,9,4,9");
        } else {
            b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #FFFFFF; foreground: #165B49; borderColor: #CFE4DC; "
                    + "hoverBackground: #ECF5F2; borderWidth: 1; focusWidth: 0; margin: 4,10,4,10");
        }
        return b;
    }

    private static JButton buatTombolStepper(String simbol, boolean merah) {
        JButton b = new JButton(simbol);
        b.setFont(ThemeConfig.FONT_BODY_BOLD);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusable(false);
        if (merah) {
            b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #FEF2F2; foreground: #DC2626; borderWidth: 0; "
                    + "hoverBackground: #FEE2E2; focusWidth: 0; margin: 0,0,0,0");
        } else {
            b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #FFFFFF; foreground: #182026; borderColor: #E6EAEE; "
                    + "hoverBackground: #ECF5F2; borderWidth: 1; focusWidth: 0; margin: 0,0,0,0");
        }
        return b;
    }

    private static final class TombolTambahPlus extends JButton {

        private boolean hover;

        private TombolTambahPlus() {
            super("+");
            setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, 17));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                if (hover || getModel().isPressed()) {
                    g2.setColor(ThemeConfig.PRIMARY);
                    g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 10f, 10f));
                    g2.setColor(Color.WHITE);
                } else {
                    g2.setColor(ThemeConfig.MINT_TINT);
                    g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 10f, 10f));
                    g2.setColor(ThemeConfig.MINT_BORDER);
                    g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 10f, 10f));
                    g2.setColor(ThemeConfig.PRIMARY);
                }

                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                String s = "+";
                g2.drawString(s, (w - fm.stringWidth(s)) / 2, ((h - fm.getHeight()) / 2) + fm.getAscent() - 1);
            } finally {
                g2.dispose();
            }
        }
    }
}
