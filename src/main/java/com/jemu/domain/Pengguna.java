package com.jemu.domain;

import com.jemu.util.PasswordUtil;
import java.util.Objects;

/**
 * Kelas abstrak dasar bagi seluruh pengguna sistem jemu COFFEE (Admin maupun Kasir).
 */
public abstract class Pengguna {

    public static final String AKSI_KELOLA_MENU = "KELOLA_MENU";
    public static final String AKSI_KELOLA_DISKON = "KELOLA_DISKON";
    public static final String AKSI_KELOLA_PENGGUNA = "KELOLA_PENGGUNA";
    public static final String AKSI_LIHAT_LAPORAN = "LIHAT_LAPORAN";
    public static final String AKSI_EKSPOR_LAPORAN = "EKSPOR_LAPORAN";
    public static final String AKSI_BUAT_PESANAN = "BUAT_PESANAN";
    public static final String AKSI_PROSES_PEMBAYARAN = "PROSES_PEMBAYARAN";
    public static final String AKSI_LIHAT_MENU = "LIHAT_MENU";
    public static final String AKSI_LIHAT_DISKON = "LIHAT_DISKON";
    public static final String AKSI_LIHAT_TRANSAKSI = "LIHAT_TRANSAKSI";
    public static final String AKSI_CETAK_STRUK = "CETAK_STRUK";

    private String idPengguna;
    private String nama;
    private String username;
    private String passwordHash;
    private boolean aktif;

    protected Pengguna(String idPengguna, String nama, String username, String passwordHash, boolean aktif) {
        if (idPengguna == null || idPengguna.isBlank()) {
            throw new IllegalArgumentException("ID pengguna wajib diisi.");
        }
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama pengguna wajib diisi.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username wajib diisi.");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash wajib diisi.");
        }
        this.idPengguna = idPengguna.trim();
        this.nama = nama.trim();
        this.username = username.trim();
        this.passwordHash = passwordHash;
        this.aktif = aktif;
    }

    public boolean verifikasiPassword(char[] password) {
        if (password == null || password.length == 0) {
            return false;
        }
        return PasswordUtil.verifyPassword(password, this.passwordHash);
    }

    public String getIdPengguna() {
        return idPengguna;
    }

    public String getNama() {
        return nama;
    }

    public void ubahNama(String namaBaru) {
        if (namaBaru == null || namaBaru.isBlank()) {
            throw new IllegalArgumentException("Nama pengguna tidak boleh kosong.");
        }
        this.nama = namaBaru.trim();
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void ubahPasswordHash(String passwordHashBaru) {
        if (passwordHashBaru == null || passwordHashBaru.isBlank()) {
            throw new IllegalArgumentException("Password hash tidak boleh kosong.");
        }
        this.passwordHash = passwordHashBaru;
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    public abstract String getPeran();

    public abstract boolean boleh(String aksi);

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Pengguna that)) {
            return false;
        }
        return Objects.equals(idPengguna, that.idPengguna);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPengguna);
    }
}
