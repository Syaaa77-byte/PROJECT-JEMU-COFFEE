package com.jemu.domain;

import java.time.LocalDateTime;

/**
 * Rekaman transaksi pembayaran final atas suatu {@link Pesanan} yang telah lunas.
 */
public class Transaksi {

    private String idTransaksi;
    private Pesanan pesanan;
    private LocalDateTime waktuBayar;
    private String metode;
    private long subtotal;
    private long diskon;
    private long total;
    private long uangDiterima;
    private long kembalian;
    private String noReferensi;

    public Transaksi(
            String idTransaksi,
            Pesanan pesanan,
            LocalDateTime waktuBayar,
            String metode,
            long subtotal,
            long diskon,
            long total,
            long uangDiterima,
            long kembalian,
            String noReferensi) {
        if (idTransaksi == null || idTransaksi.isBlank()) {
            throw new IllegalArgumentException("ID transaksi wajib diisi.");
        }
        if (pesanan == null) {
            throw new IllegalArgumentException("Objek pesanan wajib diisi.");
        }
        if (waktuBayar == null) {
            throw new IllegalArgumentException("Waktu bayar wajib diisi.");
        }
        if (metode == null || metode.isBlank()) {
            throw new IllegalArgumentException("Metode pembayaran wajib diisi.");
        }
        if (subtotal < 0 || diskon < 0 || total < 0) {
            throw new IllegalArgumentException("Nilai nominal transaksi tidak boleh negatif.");
        }
        if (uangDiterima < total) {
            throw new IllegalArgumentException("Uang diterima tidak boleh kurang dari total tagihan.");
        }
        if (kembalian != (uangDiterima - total)) {
            throw new IllegalArgumentException("Nilai kembalian tidak konsisten dengan uang diterima - total.");
        }

        this.idTransaksi = idTransaksi.trim();
        this.pesanan = pesanan;
        this.waktuBayar = waktuBayar;
        this.metode = metode.trim();
        this.subtotal = subtotal;
        this.diskon = diskon;
        this.total = total;
        this.uangDiterima = uangDiterima;
        this.kembalian = kembalian;
        this.noReferensi = (noReferensi == null || noReferensi.isBlank()) ? null : noReferensi.trim();
    }

    public String getIdTransaksi() {
        return idTransaksi;
    }

    public Pesanan getPesanan() {
        return pesanan;
    }

    public LocalDateTime getWaktuBayar() {
        return waktuBayar;
    }

    public String getMetode() {
        return metode;
    }

    public long getSubtotal() {
        return subtotal;
    }

    public long getDiskon() {
        return diskon;
    }

    public long getTotal() {
        return total;
    }

    public long getUangDiterima() {
        return uangDiterima;
    }

    public long getKembalian() {
        return kembalian;
    }

    public String getNoReferensi() {
        return noReferensi;
    }

    public long hitungTotalModal() {
        return pesanan.hitungTotalModal();
    }

    public long hitungProfit() {
        return total - pesanan.hitungTotalModal();
    }
}
