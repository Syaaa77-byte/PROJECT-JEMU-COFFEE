package com.jemu.domain;

import java.util.Locale;
import java.util.Objects;

/**
 * Voucher diskon persentase dengan syarat minimum subtotal belanja.
 */
public class Diskon {

    private String kode;
    private int persentase;
    private long minSubtotal;
    private boolean aktif;

    public Diskon(String kode, int persentase, long minSubtotal, boolean aktif) {
        if (kode == null || kode.isBlank()) {
            throw new IllegalArgumentException("Kode diskon wajib diisi.");
        }
        validasiAturan(persentase, minSubtotal);
        this.kode = kode.trim().toUpperCase(Locale.ROOT);
        this.persentase = persentase;
        this.minSubtotal = minSubtotal;
        this.aktif = aktif;
    }

    public Diskon(String kode, int persentase, long minSubtotal) {
        this(kode, persentase, minSubtotal, true);
    }

    public long hitung(long subtotal) {
        if (!isBerlaku(subtotal) || subtotal <= 0) {
            return 0L;
        }
        return Math.min((subtotal * persentase) / 100L, subtotal);
    }

    public boolean isBerlaku(long subtotal) {
        return aktif && subtotal >= 0 && subtotal >= minSubtotal;
    }

    public void ubahAturan(int persentaseBaru, long minSubtotalBaru) {
        validasiAturan(persentaseBaru, minSubtotalBaru);
        this.persentase = persentaseBaru;
        this.minSubtotal = minSubtotalBaru;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    public String getKode() {
        return kode;
    }

    public int getPersentase() {
        return persentase;
    }

    public long getMinSubtotal() {
        return minSubtotal;
    }

    public boolean isAktif() {
        return aktif;
    }

    private static void validasiAturan(int persentase, long minSubtotal) {
        if (persentase < 0 || persentase > 100) {
            throw new IllegalArgumentException("Persentase diskon harus berada di antara 0 hingga 100.");
        }
        if (minSubtotal < 0) {
            throw new IllegalArgumentException("Minimum subtotal tidak boleh negatif.");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Diskon diskon)) {
            return false;
        }
        return Objects.equals(kode, diskon.kode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kode);
    }
}
