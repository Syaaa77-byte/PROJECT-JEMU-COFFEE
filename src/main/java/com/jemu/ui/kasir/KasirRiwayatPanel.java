package com.jemu.ui.kasir;

import com.formdev.flatlaf.FlatClientProperties;
import com.jemu.AplikasiKafe;
import com.jemu.domain.DetailPesanan;
import com.jemu.domain.Pesanan;
import com.jemu.domain.Struk;
import com.jemu.domain.Transaksi;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.PillButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.StatusBadge;
import com.jemu.ui.components.ToastManager;
import com.jemu.util.FormatUtil;
import java.awt.Component;
import java.awt.Cursor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import net.miginfocom.swing.MigLayout;

/**
 * Modul Riwayat Pesanan & Transaksi Kasir dengan tab filter {@code Semua | DRAFT | LUNAS | BATAL},
 * pencarian ID, serta aksi kontekstual per baris ({@code Lanjutkan}/{@code Batalkan} untuk DRAFT,
 * {@code Detail}/{@code Cetak Struk} untuk LUNAS, dan {@code Detail} untuk BATAL).
 */
public class KasirRiwayatPanel extends JPanel {

    private static final String[] STATUS_TABS = {"Semua", "DRAFT", "LUNAS", "BATAL"};

    private record BarisRiwayat(Pesanan pesanan, Transaksi transaksi) {
    }

    private final AplikasiKafe aplikasi;
    private final KasirShellPanel shell;

    private final JTextField txtCariId;
    private final Map<String, PillButton> tabPills = new LinkedHashMap<>();
    private String tabAktif = "Semua";

    private List<BarisRiwayat> semuaData = new ArrayList<>();
    private final List<BarisRiwayat> dataTerfilter = new ArrayList<>();

    private final DefaultTableModel tableModel;
    private final JTable tabelRiwayat;
    private final JLabel lblSubRingkasan;

    public KasirRiwayatPanel(AplikasiKafe aplikasi, KasirShellPanel shell) {
        super(new MigLayout("insets 22 26 24 26, fill, wrap 1, gapy 14", "[grow,fill]", "[][][grow,fill]"));
        this.aplikasi = aplikasi;
        this.shell = shell;
        setBackground(ThemeConfig.CANVAS_BG);

        // Header
        JPanel header = new JPanel(new MigLayout("insets 0, gapy 2, wrap 1"));
        header.setOpaque(false);
        JLabel lblJudul = new JLabel("Riwayat Pesanan & Transaksi");
        lblJudul.setFont(ThemeConfig.FONT_TITLE);
        lblJudul.setForeground(ThemeConfig.TEXT_PRIMARY);
        lblSubRingkasan = new JLabel("Memuat riwayat pesanan...");
        lblSubRingkasan.setFont(ThemeConfig.FONT_BODY);
        lblSubRingkasan.setForeground(ThemeConfig.TEXT_SECONDARY);
        header.add(lblJudul);
        header.add(lblSubRingkasan);

        // Toolbar Filter Tab + Search ID
        RoundedCard toolbar = new RoundedCard(
                new MigLayout("insets 12 16 12 16, gap 8, fillx, aligny center", "[][][][]push[280!]"));

        for (String st : STATUS_TABS) {
            PillButton pb = new PillButton(st, st.equals(tabAktif));
            pb.addActionListener(e -> {
                tabAktif = st;
                for (Map.Entry<String, PillButton> en : tabPills.entrySet()) {
                    en.getValue().setAktifPill(en.getKey().equals(st));
                }
                terapkanFilter();
            });
            tabPills.put(st, pb);
            toolbar.add(pb);
        }

        txtCariId = new JTextField();
        txtCariId.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cari ID Pesanan / Transaksi...");
        txtCariId.putClientProperty(FlatClientProperties.STYLE, ThemeConfig.INPUT_STYLE);
        txtCariId.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                terapkanFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                terapkanFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                terapkanFilter();
            }
        });
        toolbar.add(txtCariId, "h 38!, growx");

        // Tabel Riwayat
        RoundedCard cardTabel = new RoundedCard(new MigLayout("insets 0, fill", "[grow,fill]", "[grow,fill]"));

        tableModel = new DefaultTableModel(
                new Object[] {"ID Pesanan", "ID Transaksi", "Waktu", "Kasir", "Ringkasan Item", "Metode", "Total", "Status", "Aksi"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 8;
            }
        };

        tabelRiwayat = new JTable(tableModel);
        tabelRiwayat.setRowHeight(52);
        tabelRiwayat.setShowVerticalLines(false);
        tabelRiwayat.getTableHeader().setReorderingAllowed(false);

        tabelRiwayat.getColumnModel().getColumn(0).setPreferredWidth(125);
        tabelRiwayat.getColumnModel().getColumn(1).setPreferredWidth(125);
        tabelRiwayat.getColumnModel().getColumn(2).setPreferredWidth(135);
        tabelRiwayat.getColumnModel().getColumn(3).setPreferredWidth(115);
        tabelRiwayat.getColumnModel().getColumn(4).setPreferredWidth(215);
        tabelRiwayat.getColumnModel().getColumn(5).setPreferredWidth(105);
        tabelRiwayat.getColumnModel().getColumn(6).setPreferredWidth(115);
        tabelRiwayat.getColumnModel().getColumn(7).setPreferredWidth(95);
        tabelRiwayat.getColumnModel().getColumn(8).setPreferredWidth(210);
        tabelRiwayat.getColumnModel().getColumn(8).setMinWidth(195);

        DefaultTableCellRenderer kananBold = new DefaultTableCellRenderer();
        kananBold.setHorizontalAlignment(SwingConstants.RIGHT);
        kananBold.setFont(ThemeConfig.FONT_BODY_BOLD);
        tabelRiwayat.getColumnModel().getColumn(6).setCellRenderer(kananBold);

        tabelRiwayat.getColumnModel().getColumn(7).setCellRenderer((tbl, val, sel, foc, row, col) -> {
            JPanel p = new JPanel(new MigLayout("insets 0, align center"));
            p.setBackground(sel ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            p.add(StatusBadge.otomatis(String.valueOf(val)));
            return p;
        });

        tabelRiwayat.getColumnModel().getColumn(8).setCellRenderer(new AksiRiwayatRenderer());
        tabelRiwayat.getColumnModel().getColumn(8).setCellEditor(new AksiRiwayatEditor());

        JScrollPane scroll = new JScrollPane(tabelRiwayat);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(ThemeConfig.SURFACE);
        cardTabel.add(scroll, "grow");

        add(header, "growx");
        add(toolbar, "growx");
        add(cardTabel, "grow");
    }

    public void segarkanData() {
        com.jemu.domain.Pengguna aktif = aplikasi.getSistem().getPenggunaAktif();
        if (aktif == null) {
            return;
        }
        if (tabelRiwayat.isEditing()) {
            tabelRiwayat.getCellEditor().stopCellEditing();
        }

        List<Pesanan> pesananList = aplikasi.getSistem().ambilSemuaPesananRiwayat();
        List<Transaksi> transaksiList = aplikasi.getSistem().ambilRiwayatTransaksi();
        Map<String, Transaksi> petaTrxByPesanan = new HashMap<>();
        for (Transaksi t : transaksiList) {
            petaTrxByPesanan.put(t.getPesanan().getIdPesanan(), t);
        }

        semuaData = new ArrayList<>();
        for (Pesanan p : pesananList) {
            if (p.getKasir().getIdPengguna().equals(aktif.getIdPengguna())) {
                semuaData.add(new BarisRiwayat(p, petaTrxByPesanan.get(p.getIdPesanan())));
            }
        }
        shell.perbaruiBadgeDraft();
        terapkanFilter();
    }

    private void terapkanFilter() {
        if (tabelRiwayat.isEditing()) {
            tabelRiwayat.getCellEditor().stopCellEditing();
        }
        String q = txtCariId.getText() == null ? "" : txtCariId.getText().trim().toLowerCase(Locale.ROOT);
        dataTerfilter.clear();
        tableModel.setRowCount(0);

        int nDraft = 0;
        int nLunas = 0;
        int nBatal = 0;

        for (BarisRiwayat br : semuaData) {
            Pesanan p = br.pesanan();
            Transaksi t = br.transaksi();
            switch (p.getStatus()) {
                case Pesanan.STATUS_DRAFT -> nDraft++;
                case Pesanan.STATUS_LUNAS -> nLunas++;
                case Pesanan.STATUS_BATAL -> nBatal++;
                default -> {
                }
            }

            if (!"Semua".equals(tabAktif) && !tabAktif.equals(p.getStatus())) {
                continue;
            }
            String idTrx = t != null ? t.getIdTransaksi() : "-";
            if (!q.isEmpty()) {
                String hay = (p.getIdPesanan() + " " + idTrx + " " + p.getKasir().getNama()).toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) {
                    continue;
                }
            }

            dataTerfilter.add(br);

            long nominalTampil = (t != null) ? t.getTotal() : p.hitungTotal();
            String metodeTampil = (t != null) ? t.getMetode() : "-";

            tableModel.addRow(new Object[] {
                "#" + p.getIdPesanan(),
                idTrx,
                FormatUtil.formatTanggalWaktuIndonesia(t != null ? t.getWaktuBayar() : p.getWaktu()),
                p.getKasir().getNama(),
                buatRingkasanItemSingkat(p),
                metodeTampil,
                FormatUtil.formatRupiah(nominalTampil),
                p.getStatus(),
                p.getIdPesanan()
            });
        }

        lblSubRingkasan.setText(String.format(
                "Menampilkan %d catatan (%d DRAFT aktif, %d LUNAS, %d BATAL)",
                dataTerfilter.size(), nDraft, nLunas, nBatal));
    }

    private static String buatRingkasanItemSingkat(Pesanan p) {
        List<DetailPesanan> items = p.getItem();
        if (items.isEmpty()) {
            return "0 item";
        }
        int totalQty = 0;
        for (DetailPesanan d : items) {
            totalQty += d.getJumlah();
        }
        String pertama = items.get(0).getNamaSaatPesan() + " x" + items.get(0).getJumlah();
        if (items.size() == 1) {
            return pertama;
        }
        return pertama + " (+" + (items.size() - 1) + " menu, " + totalQty + " pcs)";
    }

    private void aksiBatalkanDariRiwayat(Pesanan draft) {
        int jawab = JOptionPane.showConfirmDialog(
                aplikasi,
                "Yakin ingin membatalkan pesanan DRAFT #" + draft.getIdPesanan() + "?",
                "Konfirmasi Pembatalan",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            aplikasi.getSistem().batalkanPesanan(draft);
            segarkanData();
            ToastManager.info(aplikasi, "Pesanan #" + draft.getIdPesanan() + " telah dibatalkan.");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(aplikasi, ex.getMessage(), "Gagal Membatalkan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void bukaDetail(BarisRiwayat br) {
        new DetailTransaksiDialog(aplikasi, br.pesanan(), br.transaksi()).setVisible(true);
    }

    private void cetakStrukBaris(BarisRiwayat br) {
        if (br.transaksi() == null) {
            return;
        }
        Struk struk = aplikasi.getSistem().cetakUlangStruk(br.transaksi().getIdTransaksi());
        new PratinjauStrukDialog(aplikasi, struk, true).setVisible(true);
    }

    private static JButton tombolAksi(String teks, String tipe) {
        JButton b = new JButton(teks);
        b.setFont(ThemeConfig.FONT_CAPTION_BOLD);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusable(false);
        switch (tipe) {
            case "PRIMARY" -> b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #165B49; foreground: #FFFFFF; "
                    + "hoverBackground: #114839; borderWidth: 0; focusWidth: 0; margin: 4,10,4,10");
            case "DANGER" -> b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #FEF2F2; foreground: #DC2626; borderColor: #FECACA; "
                    + "hoverBackground: #FEE2E2; borderWidth: 1; focusWidth: 0; margin: 4,10,4,10");
            default -> b.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; background: #F4F6F8; foreground: #182026; borderColor: #E6EAEE; "
                    + "hoverBackground: #E8ECEF; borderWidth: 1; focusWidth: 0; margin: 4,10,4,10");
        }
        return b;
    }

    private final class AksiRiwayatRenderer implements TableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JPanel p = new JPanel(new MigLayout("insets 0 6 0 6, gap 6, align center"));
            p.setBackground(isSelected ? ThemeConfig.MINT_TINT : ThemeConfig.SURFACE);
            if (row >= 0 && row < dataTerfilter.size()) {
                String status = dataTerfilter.get(row).pesanan().getStatus();
                if (Pesanan.STATUS_DRAFT.equals(status)) {
                    p.add(tombolAksi("Lanjutkan", "PRIMARY"));
                    p.add(tombolAksi("Batalkan", "DANGER"));
                } else if (Pesanan.STATUS_LUNAS.equals(status)) {
                    p.add(tombolAksi("Detail", "NEUTRAL"));
                    p.add(tombolAksi("Cetak Struk", "PRIMARY"));
                } else {
                    p.add(tombolAksi("Detail", "NEUTRAL"));
                }
            }
            return p;
        }
    }

    private final class AksiRiwayatEditor extends AbstractCellEditor implements TableCellEditor {

        private BarisRiwayat barisAktif;

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected, int row, int column) {
            JPanel p = new JPanel(new MigLayout("insets 0 6 0 6, gap 6, align center"));
            p.setBackground(ThemeConfig.MINT_TINT);
            if (row >= 0 && row < dataTerfilter.size()) {
                barisAktif = dataTerfilter.get(row);
                BarisRiwayat target = barisAktif;
                String status = target.pesanan().getStatus();

                if (Pesanan.STATUS_DRAFT.equals(status)) {
                    JButton btnLanjut = tombolAksi("Lanjutkan", "PRIMARY");
                    JButton btnBatal = tombolAksi("Batalkan", "DANGER");
                    btnLanjut.addActionListener(e -> {
                        fireEditingStopped();
                        shell.lanjutkanPesananDraft(target.pesanan());
                    });
                    btnBatal.addActionListener(e -> {
                        fireEditingStopped();
                        aksiBatalkanDariRiwayat(target.pesanan());
                    });
                    p.add(btnLanjut);
                    p.add(btnBatal);
                } else if (Pesanan.STATUS_LUNAS.equals(status)) {
                    JButton btnDetail = tombolAksi("Detail", "NEUTRAL");
                    JButton btnStruk = tombolAksi("Cetak Struk", "PRIMARY");
                    btnDetail.addActionListener(e -> {
                        fireEditingStopped();
                        bukaDetail(target);
                    });
                    btnStruk.addActionListener(e -> {
                        fireEditingStopped();
                        cetakStrukBaris(target);
                    });
                    p.add(btnDetail);
                    p.add(btnStruk);
                } else {
                    JButton btnDetail = tombolAksi("Detail", "NEUTRAL");
                    btnDetail.addActionListener(e -> {
                        fireEditingStopped();
                        bukaDetail(target);
                    });
                    p.add(btnDetail);
                }
            }
            return p;
        }

        @Override
        public Object getCellEditorValue() {
            return barisAktif != null ? barisAktif.pesanan().getIdPesanan() : "";
        }
    }
}
