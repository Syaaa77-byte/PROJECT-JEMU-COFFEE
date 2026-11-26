package com.jemu.ui.kasir;

import com.jemu.AplikasiKafe;
import com.jemu.domain.DetailPesanan;
import com.jemu.domain.Pesanan;
import com.jemu.domain.Struk;
import com.jemu.domain.Transaksi;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.PrimaryButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.SecondaryButton;
import com.jemu.ui.components.StatusBadge;
import com.jemu.util.FormatUtil;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;

/**
 * Dialog rincian historis Pesanan / Transaksi yang menampilkan snapshot item pada saat pemesanan,
 * rincian subtotal, diskon, total, informasi pembayaran, serta tombol Cetak Ulang Struk (khusus LUNAS).
 */
public class DetailTransaksiDialog extends JDialog {

    public DetailTransaksiDialog(AplikasiKafe aplikasi, Pesanan pesanan, Transaksi transaksi) {
        super(aplikasi, "Detail Pesanan — #" + pesanan.getIdPesanan(), true);
        setLayout(new MigLayout("insets 22 26 20 26, fillx, wrap 1, gapy 12", "[520!,grow,fill]"));
        getContentPane().setBackground(ThemeConfig.SURFACE);

        // Header
        JPanel head = new JPanel(new MigLayout("insets 0, fillx, aligny center", "[grow][]"));
        head.setOpaque(false);
        JLabel judul = new JLabel("Rincian Historis Pesanan #" + pesanan.getIdPesanan());
        judul.setFont(ThemeConfig.FONT_SECTION);
        head.add(judul);
        head.add(StatusBadge.otomatis(pesanan.getStatus()));

        // Metadata
        RoundedCard metaCard = new RoundedCard(
                new MigLayout("insets 12 16 12 16, fillx, wrap 2, gapy 5", "[grow][]"), 12);
        metaCard.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
        metaCard.setBorderColor(ThemeConfig.BORDER);

        tambahBarisMeta(metaCard, "Kasir Penanggung Jawab", pesanan.getKasir().getNama());
        tambahBarisMeta(metaCard, "Waktu Pemesanan", FormatUtil.formatTanggalWaktuIndonesia(pesanan.getWaktu()));
        if (transaksi != null) {
            tambahBarisMeta(metaCard, "ID Transaksi", transaksi.getIdTransaksi());
            tambahBarisMeta(metaCard, "Waktu Pembayaran", FormatUtil.formatTanggalWaktuIndonesia(transaksi.getWaktuBayar()));
            tambahBarisMeta(metaCard, "Metode Pembayaran", transaksi.getMetode());
            if (transaksi.getNoReferensi() != null && !transaksi.getNoReferensi().isBlank()) {
                tambahBarisMeta(metaCard, "No. Referensi QRIS", transaksi.getNoReferensi());
            }
        }

        // Tabel Snapshot Item Historis
        DefaultTableModel modelItem = new DefaultTableModel(
                new Object[] {"Menu (Snapshot Saat Pesan)", "Harga Satuan", "Qty", "Subtotal"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (DetailPesanan d : pesanan.getItem()) {
            modelItem.addRow(new Object[] {
                d.getNamaSaatPesan(),
                FormatUtil.formatRupiah(d.getHargaSaatPesan()),
                d.getJumlah(),
                FormatUtil.formatRupiah(d.getSubtotal())
            });
        }

        JTable tabelItem = new JTable(modelItem);
        tabelItem.setRowHeight(40);
        tabelItem.setShowVerticalLines(false);
        tabelItem.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer tengah = new DefaultTableCellRenderer();
        tengah.setHorizontalAlignment(SwingConstants.CENTER);
        tabelItem.getColumnModel().getColumn(2).setCellRenderer(tengah);

        DefaultTableCellRenderer kanan = new DefaultTableCellRenderer();
        kanan.setHorizontalAlignment(SwingConstants.RIGHT);
        tabelItem.getColumnModel().getColumn(1).setCellRenderer(kanan);
        tabelItem.getColumnModel().getColumn(3).setCellRenderer(kanan);

        JScrollPane scrollItem = new JScrollPane(tabelItem);
        scrollItem.setBorder(BorderFactory.createLineBorder(ThemeConfig.BORDER, 1));
        scrollItem.getViewport().setBackground(ThemeConfig.SURFACE);
        scrollItem.setPreferredSize(new Dimension(100, 175));

        // Ringkasan Nominal
        RoundedCard totalCard = new RoundedCard(
                new MigLayout("insets 12 16 12 16, fillx, wrap 2, gapy 5", "[grow][]"), 12);
        totalCard.setCardBackground(ThemeConfig.MINT_TINT);
        totalCard.setBorderColor(ThemeConfig.MINT_BORDER);

        long sub = transaksi != null ? transaksi.getSubtotal() : pesanan.hitungSubtotal();
        long pot = transaksi != null ? transaksi.getDiskon() : pesanan.hitungDiskon();
        long tot = transaksi != null ? transaksi.getTotal() : pesanan.hitungTotal();

        tambahBarisMeta(totalCard, "Subtotal Item", FormatUtil.formatRupiah(sub));
        String labelDisk = pesanan.getDiskon() != null
                ? "Potongan Diskon (" + pesanan.getDiskon().getKode() + ")"
                : "Potongan Diskon";
        tambahBarisMeta(totalCard, labelDisk, pot > 0 ? "-" + FormatUtil.formatRupiah(pot) : "Rp 0");

        JLabel kTot = new JLabel("Total Akhir");
        kTot.setFont(ThemeConfig.FONT_SECTION);
        kTot.setForeground(ThemeConfig.PRIMARY);
        JLabel vTot = new JLabel(FormatUtil.formatRupiah(tot));
        vTot.setFont(ThemeConfig.FONT_SECTION);
        vTot.setForeground(ThemeConfig.PRIMARY);
        totalCard.add(kTot);
        totalCard.add(vTot, "right");

        if (transaksi != null && transaksi.getNoReferensi() == null) {
            tambahBarisMeta(totalCard, "Uang Tunai Diterima", FormatUtil.formatRupiah(transaksi.getUangDiterima()));
            tambahBarisMeta(totalCard, "Kembalian", FormatUtil.formatRupiah(transaksi.getKembalian()));
        }

        // Footer Tombol
        JPanel footer = new JPanel(new MigLayout("insets 4 0 0 0, gap 10, fillx", "push[][]"));
        footer.setOpaque(false);

        SecondaryButton btnTutup = new SecondaryButton("Tutup");
        btnTutup.addActionListener(e -> dispose());
        footer.add(btnTutup, "h 40!");

        if (Pesanan.STATUS_LUNAS.equals(pesanan.getStatus()) && transaksi != null) {
            PrimaryButton btnCetakUlang = new PrimaryButton("Cetak Ulang Struk");
            btnCetakUlang.addActionListener(e -> {
                Struk struk = aplikasi.getSistem().cetakUlangStruk(transaksi.getIdTransaksi());
                new PratinjauStrukDialog(aplikasi, struk, true).setVisible(true);
            });
            footer.add(btnCetakUlang, "h 40!");
        }

        add(head, "growx");
        add(metaCard, "growx");
        add(scrollItem, "h 175!, growx");
        add(totalCard, "growx");
        add(footer, "growx");

        pack();
        setLocationRelativeTo(aplikasi);
    }

    private static void tambahBarisMeta(JPanel panel, String label, String nilai) {
        JLabel k = new JLabel(label);
        k.setFont(ThemeConfig.FONT_CAPTION);
        k.setForeground(ThemeConfig.TEXT_SECONDARY);

        JLabel v = new JLabel(nilai);
        v.setFont(ThemeConfig.FONT_BODY_BOLD);
        v.setForeground(ThemeConfig.TEXT_PRIMARY);

        panel.add(k);
        panel.add(v, "right");
    }
}
