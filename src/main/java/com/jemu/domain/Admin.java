package com.jemu.domain;

import java.util.Locale;
import java.util.Set;

/**
 * Representasi pengguna dengan peran Admin (manajer kafe) yang berhak mengelola master data
 * serta mengakses laporan analitik penjualan.
 */
public class Admin extends Pengguna {

    private static final Set<String> HAK_ADMIN = Set.of(
            AKSI_KELOLA_MENU,
            AKSI_KELOLA_DISKON,
            AKSI_KELOLA_PENGGUNA,
            AKSI_LIHAT_LAPORAN,
            AKSI_EKSPOR_LAPORAN,
            AKSI_LIHAT_MENU,
            AKSI_LIHAT_DISKON,
            AKSI_LIHAT_TRANSAKSI,
            AKSI_CETAK_STRUK
    );

    public Admin(String idPengguna, String nama, String username, String passwordHash, boolean aktif) {
        super(idPengguna, nama, username, passwordHash, aktif);
    }

    public Admin(String idPengguna, String nama, String username, String passwordHash) {
        this(idPengguna, nama, username, passwordHash, true);
    }

    @Override
    public String getPeran() {
        return "Admin";
    }

    @Override
    public boolean boleh(String aksi) {
        if (!isAktif() || aksi == null || aksi.isBlank()) {
            return false;
        }
        return HAK_ADMIN.contains(aksi.trim().toUpperCase(Locale.ROOT));
    }
}
