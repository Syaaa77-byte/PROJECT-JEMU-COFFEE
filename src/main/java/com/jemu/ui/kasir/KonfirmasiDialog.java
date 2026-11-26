package com.jemu.ui.kasir;

import com.jemu.AplikasiKafe;
import com.jemu.domain.Struk;
import com.jemu.domain.Transaksi;
import com.jemu.ui.ThemeConfig;
import com.jemu.ui.components.PrimaryButton;
import com.jemu.ui.components.RoundedCard;
import com.jemu.ui.components.SecondaryButton;
import com.jemu.util.FormatUtil;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.miginfocom.swing.MigLayout;

/**
 * Dialog konfirmasi pembayaran sukses beraksen Deep Emerald ({@code #165B49})
 * dengan pilihan melihat/mencetak struk atau langsung memulai pesanan baru.
 */
public class KonfirmasiDialog extends JDialog {

    public KonfirmasiDialog(AplikasiKafe aplikasi, Transaksi transaksi) {
        super(aplikasi, "Pembayaran Berhasil", true);
        setLayout(new MigLayout("insets 28 30 24 30, fillx, wrap 1, gapy 12", "[410!,grow,fill]"));
        getContentPane().setBackground(ThemeConfig.SURFACE);
        setResizable(false);

        JPanel header = new JPanel(new MigLayout("insets 0, wrap 1, gapy 6", "[center]"));
        header.setOpaque(false);
        header.add(new IkonCentangSukses(), "w 56!, h 56!");

        JLabel lblJudul = new JLabel("Pembayaran Berhasil Dicatat!");
        lblJudul.setFont(ThemeConfig.FONT_TITLE.deriveFont(20f));
        lblJudul.setForeground(ThemeConfig.PRIMARY);

        JLabel lblSub = new JLabel("Transaksi tersimpan secara atomik pada database jemu COFFEE.");
        lblSub.setFont(ThemeConfig.FONT_CAPTION);
        lblSub.setForeground(ThemeConfig.TEXT_SECONDARY);
        header.add(lblJudul);
        header.add(lblSub);

        RoundedCard rincian = new RoundedCard(
                new MigLayout("insets 14 18 14 18, fillx, wrap 2, gapy 8", "[grow][]"), 14);
        rincian.setCardBackground(ThemeConfig.SOFT_PEDESTAL);
        rincian.setBorderColor(ThemeConfig.BORDER);

        tambahBaris(rincian, "ID Transaksi", transaksi.getIdTransaksi(), true);
        tambahBaris(rincian, "No. Pesanan", "#" + transaksi.getPesanan().getIdPesanan(), false);
        tambahBaris(rincian, "Metode Pembayaran", transaksi.getMetode(), false);
        tambahBaris(rincian, "Total Dibayar", FormatUtil.formatRupiah(transaksi.getTotal()), true);

        if (transaksi.getNoReferensi() != null && !transaksi.getNoReferensi().isBlank()) {
            tambahBaris(rincian, "No. Referensi QRIS", transaksi.getNoReferensi(), true);
        } else {
            tambahBaris(rincian, "Uang Diterima", FormatUtil.formatRupiah(transaksi.getUangDiterima()), false);
            tambahBaris(rincian, "Kembalian", FormatUtil.formatRupiah(transaksi.getKembalian()), true);
        }

        JPanel aksi = new JPanel(new MigLayout("insets 6 0 0 0, gap 10, fillx", "[50%,fill][50%,fill]"));
        aksi.setOpaque(false);

        SecondaryButton btnStruk = new SecondaryButton("Lihat & Cetak Struk");
        btnStruk.addActionListener(e -> {
            Struk struk = new Struk(transaksi);
            new PratinjauStrukDialog(aplikasi, struk, false).setVisible(true);
        });

        PrimaryButton btnPesananBaru = new PrimaryButton("Pesanan Baru");
        btnPesananBaru.addActionListener(e -> dispose());

        aksi.add(btnStruk, "h 43!");
        aksi.add(btnPesananBaru, "h 43!");

        add(header, "growx");
        add(rincian, "growx");
        add(aksi, "growx");

        pack();
        setLocationRelativeTo(aplikasi);
    }

    private static void tambahBaris(JPanel target, String label, String nilai, boolean tebal) {
        JLabel k = new JLabel(label);
        k.setFont(ThemeConfig.FONT_BODY);
        k.setForeground(ThemeConfig.TEXT_SECONDARY);

        JLabel v = new JLabel(nilai);
        v.setFont(tebal ? ThemeConfig.FONT_BODY_BOLD : ThemeConfig.FONT_BODY);
        v.setForeground(ThemeConfig.TEXT_PRIMARY);

        target.add(k);
        target.add(v, "right");
    }

    private static final class IkonCentangSukses extends JComponent {

        private IkonCentangSukses() {
            setPreferredSize(new Dimension(56, 56));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = Math.min(getWidth(), getHeight());

            g2.setColor(ThemeConfig.MINT_TINT);
            g2.fill(new Ellipse2D.Float(0, 0, s, s));
            g2.setColor(ThemeConfig.PRIMARY);
            g2.fill(new Ellipse2D.Float(8, 8, s - 16, s - 16));

            g2.setFont(new Font(ThemeConfig.FONT_FAMILY, Font.BOLD, 22));
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            String ok = "✓";
            g2.drawString(ok, (s - fm.stringWidth(ok)) / 2, ((s - fm.getHeight()) / 2) + fm.getAscent());
            g2.dispose();
        }
    }
}
