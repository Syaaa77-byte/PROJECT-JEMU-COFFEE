package com.jemu.domain;

import com.jemu.util.FormatUtil;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implementasi pembayaran menggunakan uang tunai dengan perhitungan kembalian otomatis.
 */
public class PembayaranTunai implements Pembayaran {

    private static final AtomicInteger URUTAN = new AtomicInteger(1);
    private static final DateTimeFormatter TS_ID = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private long uangDiterima;
    private final String idTransaksiKustom;

    public PembayaranTunai(long uangDiterima) {
        this(null, uangDiterima);
    }

    public PembayaranTunai(String idTransaksiKustom, long uangDiterima) {
        if (uangDiterima <= 0) {
            throw new IllegalArgumentException("Nominal uang tunai diterima harus lebih besar dari 0.");
        }
        this.idTransaksiKustom = (idTransaksiKustom == null || idTransaksiKustom.isBlank())
                ? null
                : idTransaksiKustom.trim();
        this.uangDiterima = uangDiterima;
    }

    public long hitungKembalian(long total) {
        if (total < 0) {
            throw new IllegalArgumentException("Total tagihan tidak boleh negatif.");
        }
        if (uangDiterima < total) {
            throw new IllegalArgumentException(String.format(
                    "Uang tunai diterima (%s) kurang dari total tagihan (%s).",
                    FormatUtil.formatRupiah(uangDiterima),
                    FormatUtil.formatRupiah(total)));
        }
        return uangDiterima - total;
    }

    public long getUangDiterima() {
        return uangDiterima;
    }

    @Override
    public String getMetode() {
        return "Tunai";
    }

    @Override
    public Transaksi proses(Pesanan pesanan) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan tidak boleh null.");
        }
        if (!pesanan.isDraft()) {
            throw new IllegalStateException(
                    "Pembayaran ditolak: pesanan sudah berstatus " + pesanan.getStatus() + ".");
        }
        if (pesanan.getItem().isEmpty()) {
            throw new IllegalStateException("Pembayaran ditolak: pesanan masih kosong.");
        }

        long subtotal = pesanan.hitungSubtotal();
        long potonganDiskon = pesanan.hitungDiskon();
        long total = pesanan.hitungTotal();
        long kembalian = hitungKembalian(total);

        pesanan.tandaiLunas();

        LocalDateTime waktuBayar = LocalDateTime.now().withNano(0);
        String idTrx = (idTransaksiKustom != null)
                ? idTransaksiKustom
                : String.format("TRX-%s-%04d", waktuBayar.format(TS_ID), URUTAN.getAndIncrement());

        return new Transaksi(
                idTrx,
                pesanan,
                waktuBayar,
                getMetode(),
                subtotal,
                potonganDiskon,
                total,
                uangDiterima,
                kembalian,
                null
        );
    }
}
