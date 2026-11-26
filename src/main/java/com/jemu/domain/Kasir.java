package com.jemu.domain;

import java.util.Locale;
import java.util.Set;

/**
 * Representasi pengguna dengan peran Kasir yang bertugas melayani pesanan pelanggan,
 * memproses pembayaran, serta mencetak struk transaksi.
 */
public class Kasir extends Pengguna {

    private static final Set<String> HAK_KASIR = Set.of(
            AKSI_BUAT_PESANAN,
            AKSI_PROSES_PEMBAYARAN,
            AKSI_LIHAT_MENU,
            AKSI_LIHAT_DISKON,
            AKSI_LIHAT_TRANSAKSI,
            AKSI_CETAK_STRUK
    );

    public Kasir(String idPengguna, String nama, String username, String passwordHash, boolean aktif) {
        super(idPengguna, nama, username, passwordHash, aktif);
    }

    public Kasir(String idPengguna, String nama, String username, String passwordHash) {
        this(idPengguna, nama, username, passwordHash, true);
    }

    @Override
    public String getPeran() {
        return "Kasir";
    }

    @Override
    public boolean boleh(String aksi) {
        if (!isAktif() || aksi == null || aksi.isBlank()) {
            return false;
        }
        return HAK_KASIR.contains(aksi.trim().toUpperCase(Locale.ROOT));
    }
}
