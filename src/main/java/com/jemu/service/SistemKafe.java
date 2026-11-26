package com.jemu.service;

import com.jemu.domain.Admin;
import com.jemu.domain.Diskon;
import com.jemu.domain.Kasir;
import com.jemu.domain.LaporanPenjualan;
import com.jemu.domain.MenuItem;
import com.jemu.domain.Pembayaran;
import com.jemu.domain.Pengguna;
import com.jemu.domain.Pesanan;
import com.jemu.domain.Struk;
import com.jemu.domain.Transaksi;
import com.jemu.storage.Penyimpanan;
import com.jemu.util.PasswordUtil;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Layanan logika bisnis utama jemu COFFEE yang mengatur autentikasi sesi,
 * penegakan Role-Based Access Control ({@link #pastikanHak(String)}),
 * alur pemesanan & pembayaran atomik Kasir, serta manajemen & laporan Admin.
 */
public class SistemKafe {

    private static final AtomicInteger URUTAN_PESANAN = new AtomicInteger(1);
    private static final DateTimeFormatter TS_PESANAN = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final Penyimpanan penyimpanan;
    private Pengguna penggunaAktif;

    public SistemKafe() {
        this(new Penyimpanan());
    }

    public SistemKafe(Penyimpanan penyimpanan) {
        if (penyimpanan == null) {
            throw new IllegalArgumentException("Objek Penyimpanan tidak boleh null.");
        }
        this.penyimpanan = penyimpanan;
        this.penyimpanan.inisialisasiDatabase();
    }

    public Penyimpanan getPenyimpanan() {
        return penyimpanan;
    }

    // =========================================================================
    // AUTENTIKASI & RBAC
    // =========================================================================

    public Pengguna login(String username, char[] password) {
        if (username == null || username.isBlank() || password == null || password.length == 0) {
            throw new IllegalArgumentException("Username dan password wajib diisi.");
        }
        Pengguna user = penyimpanan.cariPenggunaByUsername(username.trim())
                .orElseThrow(() -> new SecurityException("Username atau password salah."));

        if (!user.verifikasiPassword(password)) {
            throw new SecurityException("Username atau password salah.");
        }
        if (!user.isAktif()) {
            throw new SecurityException("Akun '" + user.getUsername() + "' sedang dinonaktifkan.");
        }

        this.penggunaAktif = user;
        return user;
    }

    public Pengguna login(String username, String password) {
        if (password == null) {
            throw new IllegalArgumentException("Password wajib diisi.");
        }
        return login(username, password.toCharArray());
    }

    public void logout() {
        this.penggunaAktif = null;
    }

    public Pengguna getPenggunaAktif() {
        return penggunaAktif;
    }

    /**
     * Memastikan sesi aktif tersedia dan memiliki hak akses atas aksi terkait.
     */
    public void pastikanHak(String aksi) {
        if (penggunaAktif == null) {
            throw new SecurityException("Sesi belum login. Silakan login terlebih dahulu.");
        }
        if (!penggunaAktif.isAktif() || !penggunaAktif.boleh(aksi)) {
            throw new SecurityException(String.format(
                    "Akses ditolak: peran '%s' tidak berhak menjalankan aksi '%s'.",
                    penggunaAktif.getPeran(), aksi));
        }
    }

    // =========================================================================
    // LAYANAN BERSAMA (ADMIN & KASIR)
    // =========================================================================

    public List<MenuItem> ambilSemuaMenu() {
        pastikanHak(Pengguna.AKSI_LIHAT_MENU);
        return penyimpanan.ambilSemuaMenu();
    }

    public List<MenuItem> ambilMenuTersedia() {
        pastikanHak(Pengguna.AKSI_LIHAT_MENU);
        return penyimpanan.ambilMenuTersedia();
    }

    public MenuItem cariMenu(String idMenu) {
        pastikanHak(Pengguna.AKSI_LIHAT_MENU);
        return penyimpanan.cariMenuById(idMenu)
                .orElseThrow(() -> new IllegalArgumentException("Menu tidak ditemukan: " + idMenu));
    }

    public List<Diskon> ambilDiskonAktif() {
        pastikanHak(Pengguna.AKSI_LIHAT_DISKON);
        return penyimpanan.ambilDiskonAktif();
    }

    public List<Transaksi> ambilRiwayatTransaksi() {
        pastikanHak(Pengguna.AKSI_LIHAT_TRANSAKSI);
        return penyimpanan.ambilSemuaTransaksi();
    }

    public List<Transaksi> ambilRiwayatTransaksi(LocalDate awal, LocalDate akhir) {
        pastikanHak(Pengguna.AKSI_LIHAT_TRANSAKSI);
        return penyimpanan.ambilTransaksiPeriode(awal, akhir);
    }

    public List<Pesanan> ambilSemuaPesananRiwayat() {
        pastikanHak(Pengguna.AKSI_LIHAT_TRANSAKSI);
        return penyimpanan.ambilSemuaPesanan();
    }

    public java.util.Optional<Transaksi> cariTransaksiUntukPesanan(String idPesanan) {
        pastikanHak(Pengguna.AKSI_LIHAT_TRANSAKSI);
        return penyimpanan.cariTransaksiByIdPesanan(idPesanan);
    }

    /**
     * Membuat objek {@link Struk} dari transaksi yang sudah lunas untuk dicetak atau dicetak ulang
     * tanpa mengubah database ataupun menambah omzet.
     */
    public Struk cetakUlangStruk(String idTransaksi) {
        pastikanHak(Pengguna.AKSI_CETAK_STRUK);
        Transaksi trx = penyimpanan.cariTransaksiById(idTransaksi)
                .orElseThrow(() -> new IllegalArgumentException("Transaksi tidak ditemukan: " + idTransaksi));
        return new Struk(trx);
    }

    // =========================================================================
    // LAYANAN KHUSUS ADMIN
    // =========================================================================

    public void simpanMenu(MenuItem menu) {
        pastikanHak(Pengguna.AKSI_KELOLA_MENU);
        penyimpanan.simpanMenu(menu);
    }

    public void ubahInfoMenu(String idMenu, String namaBaru, long hargaBaru) {
        pastikanHak(Pengguna.AKSI_KELOLA_MENU);
        MenuItem menu = penyimpanan.cariMenuById(idMenu)
                .orElseThrow(() -> new IllegalArgumentException("Menu tidak ditemukan: " + idMenu));
        menu.ubahInfo(namaBaru, hargaBaru);
        penyimpanan.simpanMenu(menu);
    }

    public void ubahKetersediaanMenu(String idMenu, boolean tersedia) {
        pastikanHak(Pengguna.AKSI_KELOLA_MENU);
        MenuItem menu = penyimpanan.cariMenuById(idMenu)
                .orElseThrow(() -> new IllegalArgumentException("Menu tidak ditemukan: " + idMenu));
        menu.setTersedia(tersedia);
        penyimpanan.simpanMenu(menu);
    }

    public void hapusMenu(String idMenu) {
        pastikanHak(Pengguna.AKSI_KELOLA_MENU);
        penyimpanan.hapusMenu(idMenu);
    }

    public String buatIdMenuBerikutnya() {
        pastikanHak(Pengguna.AKSI_KELOLA_MENU);
        int maks = 0;
        for (MenuItem m : penyimpanan.ambilSemuaMenu()) {
            String id = m.getIdMenu();
            if (id.startsWith("MNU-")) {
                try {
                    maks = Math.max(maks, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ignored) {
                    // Abaikan format ID kustom non-numerik
                }
            }
        }
        return String.format("MNU-%02d", maks + 1);
    }

    public List<Diskon> ambilSemuaDiskon() {
        pastikanHak(Pengguna.AKSI_KELOLA_DISKON);
        return penyimpanan.ambilSemuaDiskon();
    }

    public void simpanDiskon(Diskon diskon) {
        pastikanHak(Pengguna.AKSI_KELOLA_DISKON);
        penyimpanan.simpanDiskon(diskon);
    }

    public void ubahStatusDiskon(String kode, boolean aktif) {
        pastikanHak(Pengguna.AKSI_KELOLA_DISKON);
        Diskon diskon = penyimpanan.cariDiskonByKode(kode)
                .orElseThrow(() -> new IllegalArgumentException("Diskon tidak ditemukan: " + kode));
        diskon.setAktif(aktif);
        penyimpanan.simpanDiskon(diskon);
    }

    public List<Pengguna> ambilSemuaPengguna() {
        pastikanHak(Pengguna.AKSI_KELOLA_PENGGUNA);
        return penyimpanan.ambilSemuaPengguna();
    }

    public Pengguna tambahPengguna(String nama, String username, String plainPassword, String peran) {
        pastikanHak(Pengguna.AKSI_KELOLA_PENGGUNA);
        if (penyimpanan.cariPenggunaByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username '" + username + "' sudah digunakan.");
        }
        String idBaru = buatIdPenggunaBerikutnya();
        String hash = PasswordUtil.hashPassword(plainPassword);
        Pengguna baru = "Admin".equalsIgnoreCase(peran)
                ? new Admin(idBaru, nama, username, hash, true)
                : new Kasir(idBaru, nama, username, hash, true);
        penyimpanan.simpanPengguna(baru);
        return baru;
    }

    public void ubahStatusPengguna(String idPengguna, boolean aktif) {
        pastikanHak(Pengguna.AKSI_KELOLA_PENGGUNA);
        if (!aktif && penggunaAktif.getIdPengguna().equals(idPengguna)) {
            throw new IllegalArgumentException("Tidak dapat menonaktifkan akun Admin yang sedang aktif digunakan.");
        }
        Pengguna target = penyimpanan.cariPenggunaById(idPengguna)
                .orElseThrow(() -> new IllegalArgumentException("Pengguna tidak ditemukan: " + idPengguna));
        target.setAktif(aktif);
        penyimpanan.simpanPengguna(target);
    }

    public void resetPasswordPengguna(String idPengguna, String passwordBaru) {
        pastikanHak(Pengguna.AKSI_KELOLA_PENGGUNA);
        Pengguna target = penyimpanan.cariPenggunaById(idPengguna)
                .orElseThrow(() -> new IllegalArgumentException("Pengguna tidak ditemukan: " + idPengguna));
        target.ubahPasswordHash(PasswordUtil.hashPassword(passwordBaru));
        penyimpanan.simpanPengguna(target);
    }

    public LaporanPenjualan buatLaporanPenjualan(LocalDate awal, LocalDate akhir) {
        pastikanHak(Pengguna.AKSI_LIHAT_LAPORAN);
        if (awal == null || akhir == null || akhir.isBefore(awal)) {
            throw new IllegalArgumentException("Rentang tanggal laporan tidak valid.");
        }
        List<Transaksi> trx = penyimpanan.ambilTransaksiPeriode(awal, akhir);
        List<Pesanan> batal = penyimpanan.ambilPesananBatalPeriode(awal, akhir);
        List<MenuItem> semuaMenu = penyimpanan.ambilSemuaMenu();
        return new LaporanPenjualan(awal, akhir, trx, batal, semuaMenu);
    }

    public void eksporLaporanCSV(LocalDate awal, LocalDate akhir, Path lokasi) {
        pastikanHak(Pengguna.AKSI_EKSPOR_LAPORAN);
        LaporanPenjualan laporan = buatLaporanPenjualan(awal, akhir);
        laporan.eksporCSV(lokasi);
    }

    // =========================================================================
    // LAYANAN KHUSUS KASIR (POS & PEMBAYARAN ATOMIK)
    // =========================================================================

    public Pesanan buatPesananBaru() {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        Kasir kasir = (Kasir) penggunaAktif;
        LocalDateTime waktu = LocalDateTime.now().withNano(0);
        String idPesanan = String.format("PSN-%s-%03d",
                waktu.format(TS_PESANAN), URUTAN_PESANAN.getAndIncrement());
        Pesanan pesanan = new Pesanan(idPesanan, waktu, kasir);
        penyimpanan.simpanPesanan(pesanan);
        return pesanan;
    }

    public List<Pesanan> ambilPesananDraftKasirAktif() {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        return penyimpanan.ambilPesananDraftKasir(penggunaAktif.getIdPengguna());
    }

    public void tambahItemPesanan(Pesanan pesanan, String idMenu, int jumlah) {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        MenuItem menu = penyimpanan.cariMenuById(idMenu)
                .orElseThrow(() -> new IllegalArgumentException("Menu tidak ditemukan: " + idMenu));
        pesanan.tambahItem(menu, jumlah);
        penyimpanan.simpanPesanan(pesanan);
    }

    public void ubahJumlahItemPesanan(Pesanan pesanan, String idMenu, int jumlahBaru) {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        pesanan.ubahJumlah(idMenu, jumlahBaru);
        penyimpanan.simpanPesanan(pesanan);
    }

    public void hapusItemPesanan(Pesanan pesanan, String idMenu) {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        pesanan.hapusItem(idMenu);
        penyimpanan.simpanPesanan(pesanan);
    }

    public void pasangDiskonPesanan(Pesanan pesanan, String kodeDiskon) {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        if (kodeDiskon == null || kodeDiskon.isBlank()) {
            pesanan.lepasDiskon();
        } else {
            Diskon diskon = penyimpanan.cariDiskonByKode(kodeDiskon)
                    .orElseThrow(() -> new IllegalArgumentException("Kode diskon '" + kodeDiskon + "' tidak ditemukan."));
            pesanan.pasangDiskon(diskon);
        }
        penyimpanan.simpanPesanan(pesanan);
    }

    public void lepasDiskonPesanan(Pesanan pesanan) {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        pesanan.lepasDiskon();
        penyimpanan.simpanPesanan(pesanan);
    }

    public void simpanDraftPesanan(Pesanan pesanan) {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        penyimpanan.simpanPesanan(pesanan);
    }

    public void batalkanPesanan(Pesanan pesanan) {
        pastikanHak(Pengguna.AKSI_BUAT_PESANAN);
        pesanan.batalkan();
        if (penyimpanan.cariPesananById(pesanan.getIdPesanan()).isPresent()) {
            penyimpanan.perbaruiStatusPesanan(pesanan.getIdPesanan(), Pesanan.STATUS_BATAL);
        }
    }

    public Transaksi prosesPembayaran(Pesanan pesanan, Pembayaran metodePembayaran) {
        pastikanHak(Pengguna.AKSI_PROSES_PEMBAYARAN);
        if (pesanan == null || metodePembayaran == null) {
            throw new IllegalArgumentException("Pesanan dan metode pembayaran wajib diisi.");
        }
        Transaksi trx = metodePembayaran.proses(pesanan);
        try {
            penyimpanan.simpanPembayaran(trx);
            return trx;
        } catch (RuntimeException ex) {
            pesanan.kembalikanKeDraftSaatRollback();
            throw ex;
        }
    }

    private String buatIdPenggunaBerikutnya() {
        int maks = 0;
        for (Pengguna p : penyimpanan.ambilSemuaPengguna()) {
            String id = p.getIdPengguna();
            if (id.startsWith("USR-")) {
                try {
                    maks = Math.max(maks, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ignored) {
                    // Abaikan ID kustom non-numerik
                }
            }
        }
        return String.format("USR-%02d", maks + 1);
    }
}
