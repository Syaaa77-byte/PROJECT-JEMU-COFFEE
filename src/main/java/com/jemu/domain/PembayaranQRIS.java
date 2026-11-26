package com.jemu.domain;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implementasi pembayaran non-tunai melalui simulasi QRIS yang mewajibkan konfirmasi nomor referensi.
 */
public class PembayaranQRIS implements Pembayaran {

    public static final String METODE_SIMULASI_QRIS = "Simulasi QRIS";

    private static final AtomicInteger URUTAN = new AtomicInteger(1);
    private static final DateTimeFormatter TS_ID = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private String noReferensi;
    private boolean terkonfirmasi;
    private final String idTransaksiKustom;

    public PembayaranQRIS() {
        this(null);
    }

    public PembayaranQRIS(String idTransaksiKustom) {
        this.idTransaksiKustom = (idTransaksiKustom == null || idTransaksiKustom.isBlank())
                ? null
                : idTransaksiKustom.trim();
        this.noReferensi = null;
        this.terkonfirmasi = false;
    }

    public void konfirmasi(String noRef) {
        if (noRef == null || noRef.isBlank()) {
            throw new IllegalArgumentException("Nomor referensi QRIS wajib diisi sebelum konfirmasi.");
        }
        this.noReferensi = noRef.trim();
        this.terkonfirmasi = true;
    }

    public String getNoReferensi() {
        return noReferensi;
    }

    public boolean isTerkonfirmasi() {
        return terkonfirmasi;
    }

    @Override
    public String getMetode() {
        return METODE_SIMULASI_QRIS;
    }

    @Override
    public Transaksi proses(Pesanan pesanan) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan tidak boleh null.");
        }
        if (!pesanan.isDraft()) {
            throw new IllegalStateException(
                    "Pembayaran QRIS ditolak: pesanan sudah berstatus " + pesanan.getStatus() + ".");
        }
        if (pesanan.getItem().isEmpty()) {
            throw new IllegalStateException("Pembayaran QRIS ditolak: pesanan masih kosong.");
        }
        if (!terkonfirmasi || noReferensi == null || noReferensi.isBlank()) {
            throw new IllegalStateException(
                    "Pembayaran QRIS belum dikonfirmasi atau nomor referensi kosong.");
        }

        long subtotal = pesanan.hitungSubtotal();
        long potonganDiskon = pesanan.hitungDiskon();
        long total = pesanan.hitungTotal();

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
                total,
                0L,
                noReferensi
        );
    }
}
