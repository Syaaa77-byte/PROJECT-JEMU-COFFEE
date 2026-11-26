package com.jemu.domain;

import com.jemu.util.FormatUtil;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

/**
 * Pembentuk teks struk kasir jemu COFFEE serta pencetakan ke printer fisik maupun Save as PDF
 * melalui {@link PrinterJob}.
 */
public class Struk {

    private static final int LEBAR_KARAKTER = 42;
    private static final String GARIS_TEBAL = "=".repeat(LEBAR_KARAKTER);
    private static final String GARIS_TIPIS = "-".repeat(LEBAR_KARAKTER);

    private Transaksi transaksi;

    public Struk(Transaksi transaksi) {
        if (transaksi == null) {
            throw new IllegalArgumentException("Transaksi untuk struk tidak boleh null.");
        }
        this.transaksi = transaksi;
    }

    public Transaksi getTransaksi() {
        return transaksi;
    }

    public String buatTeks() {
        Pesanan pesanan = transaksi.getPesanan();
        StringBuilder sb = new StringBuilder(512);

        sb.append(GARIS_TEBAL).append('\n');
        sb.append(tengah("jemu COFFEE")).append('\n');
        sb.append(tengah("Coffee Shop & Point of Sale")).append('\n');
        sb.append(GARIS_TEBAL).append('\n');

        sb.append(barisKiriKanan("No. Transaksi", transaksi.getIdTransaksi())).append('\n');
        sb.append(barisKiriKanan("No. Pesanan", pesanan.getIdPesanan())).append('\n');
        sb.append(barisKiriKanan("Waktu Bayar", FormatUtil.formatTanggalWaktuIndonesia(transaksi.getWaktuBayar()))).append('\n');
        sb.append(barisKiriKanan("Kasir", pesanan.getKasir().getNama())).append('\n');
        sb.append(GARIS_TIPIS).append('\n');

        for (DetailPesanan detail : pesanan.getItem()) {
            sb.append(detail.getNamaSaatPesan()).append('\n');
            String kiri = String.format("  %d x %s",
                    detail.getJumlah(),
                    FormatUtil.formatRupiah(detail.getHargaSaatPesan()));
            String kanan = FormatUtil.formatRupiah(detail.getSubtotal());
            sb.append(barisKiriKanan(kiri, kanan)).append('\n');
        }

        sb.append(GARIS_TIPIS).append('\n');
        sb.append(barisKiriKanan("Subtotal", FormatUtil.formatRupiah(transaksi.getSubtotal()))).append('\n');

        if (transaksi.getDiskon() > 0) {
            String labelDiskon = pesanan.getDiskon() != null
                    ? "Diskon (" + pesanan.getDiskon().getKode() + ")"
                    : "Diskon";
            sb.append(barisKiriKanan(labelDiskon, "-" + FormatUtil.formatRupiah(transaksi.getDiskon()))).append('\n');
        }

        sb.append(GARIS_TEBAL).append('\n');
        sb.append(barisKiriKanan("TOTAL BAYAR", FormatUtil.formatRupiah(transaksi.getTotal()))).append('\n');
        sb.append(barisKiriKanan("Metode", transaksi.getMetode())).append('\n');
        sb.append(barisKiriKanan("Uang Diterima", FormatUtil.formatRupiah(transaksi.getUangDiterima()))).append('\n');
        sb.append(barisKiriKanan("Kembalian", FormatUtil.formatRupiah(transaksi.getKembalian()))).append('\n');

        if (transaksi.getNoReferensi() != null && !transaksi.getNoReferensi().isBlank()) {
            sb.append(barisKiriKanan("Ref. QRIS", transaksi.getNoReferensi())).append('\n');
        }

        sb.append(GARIS_TEBAL).append('\n');
        sb.append(tengah("Terima kasih telah singgah di jemu COFFEE!")).append('\n');
        sb.append(GARIS_TEBAL);

        return sb.toString();
    }

    /**
     * Membuka dialog cetak sistem (mendukung printer thermal fisik maupun Save as PDF).
     *
     * @return {@code true} apabila proses cetak dikirim ke printer, {@code false} jika dibatalkan pengguna
     */
    public boolean cetak() {
        String[] barisStruk = buatTeks().split("\\R");
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Struk jemu COFFEE - " + transaksi.getIdTransaksi());

        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2d = (Graphics2D) graphics;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            Font font = new Font(Font.MONOSPACED, Font.PLAIN, 9);
            g2d.setFont(font);
            FontMetrics fm = g2d.getFontMetrics();
            int tinggiBaris = fm.getHeight();
            int y = fm.getAscent() + 8;

            for (String baris : barisStruk) {
                g2d.drawString(baris, 10, y);
                y += tinggiBaris;
            }
            return Printable.PAGE_EXISTS;
        });

        if (!job.printDialog()) {
            return false;
        }
        try {
            job.print();
            return true;
        } catch (PrinterException ex) {
            throw new IllegalStateException("Gagal mencetak struk transaksi: " + ex.getMessage(), ex);
        }
    }

    private static String tengah(String teks) {
        if (teks.length() >= LEBAR_KARAKTER) {
            return teks;
        }
        int padKiri = (LEBAR_KARAKTER - teks.length()) / 2;
        return " ".repeat(padKiri) + teks;
    }

    private static String barisKiriKanan(String kiri, String kanan) {
        int spasi = LEBAR_KARAKTER - kiri.length() - kanan.length();
        if (spasi >= 1) {
            return kiri + " ".repeat(spasi) + kanan;
        }
        return kiri + " " + kanan;
    }
}
