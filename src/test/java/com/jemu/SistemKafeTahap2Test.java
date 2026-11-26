package com.jemu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jemu.domain.Admin;
import com.jemu.domain.DetailPesanan;
import com.jemu.domain.Diskon;
import com.jemu.domain.Kasir;
import com.jemu.domain.LaporanPenjualan;
import com.jemu.domain.LaporanPenjualan.ItemPerforma;
import com.jemu.domain.Makanan;
import com.jemu.domain.MenuItem;
import com.jemu.domain.Minuman;
import com.jemu.domain.PembayaranQRIS;
import com.jemu.domain.PembayaranTunai;
import com.jemu.domain.Pengguna;
import com.jemu.domain.Pesanan;
import com.jemu.domain.Struk;
import com.jemu.domain.Transaksi;
import com.jemu.service.SistemKafe;
import com.jemu.storage.Penyimpanan;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pengujian otomatis menyeluruh Tahap 2 untuk seluruh 17 class + 1 interface OOP,
 * penegakan RBAC SistemKafe, atomisitas SQLite Penyimpanan, dan analitik LaporanPenjualan.
 */
class SistemKafeTahap2Test {

    @TempDir
    Path tempDir;

    private Penyimpanan penyimpanan;
    private SistemKafe sistem;

    @BeforeEach
    void setUp() {
        Path dbFile = tempDir.resolve("jemu_tahap2_test.db");
        penyimpanan = new Penyimpanan(dbFile.toString());
        sistem = new SistemKafe(penyimpanan);
    }

    @Test
    void loginDanRbacHarusMenolakAkunNonaktifDanPelanggaranHakAkses() {
        // Tanpa login semua method layanan harus ditolak
        assertThrows(SecurityException.class, () -> sistem.ambilSemuaMenu());
        assertThrows(SecurityException.class, () -> sistem.buatPesananBaru());

        // Password salah & username tidak dikenal ditolak
        assertThrows(SecurityException.class, () -> sistem.login("admin", "salah123"));
        assertThrows(SecurityException.class, () -> sistem.login("user_gaib", "admin123"));

        // Akun nonaktif (kasir_nonaktif) wajib ditolak
        assertThrows(SecurityException.class, () -> sistem.login("kasir_nonaktif", "kasir123"));

        // Login Kasir sukses, namun DILARANG memanggil seluruh method Admin
        Pengguna kasir = sistem.login("kasir", "kasir123".toCharArray());
        assertTrue(kasir instanceof Kasir);
        assertEquals("Kasir", kasir.getPeran());

        Makanan menuBaru = new Makanan("MNU-99", "Roti Bakar", 18_000, 8_000, "Side Dish", "Camilan");
        assertThrows(SecurityException.class, () -> sistem.simpanMenu(menuBaru));
        assertThrows(SecurityException.class, () -> sistem.ubahInfoMenu("MNU-01", "Nasi Goreng Baru", 30_000));
        assertThrows(SecurityException.class, () -> sistem.ubahKetersediaanMenu("MNU-01", false));
        assertThrows(SecurityException.class, () -> sistem.hapusMenu("MNU-05"));
        assertThrows(SecurityException.class, () -> sistem.ambilSemuaDiskon());
        assertThrows(SecurityException.class, () -> sistem.simpanDiskon(new Diskon("TES5", 5, 10_000, true)));
        assertThrows(SecurityException.class, () -> sistem.ambilSemuaPengguna());
        assertThrows(SecurityException.class, () -> sistem.tambahPengguna("Budi", "budi_kasir", "rahasia1", "Kasir"));
        assertThrows(SecurityException.class, () -> sistem.buatLaporanPenjualan(LocalDate.now(), LocalDate.now()));
        assertThrows(SecurityException.class,
                () -> sistem.eksporLaporanCSV(LocalDate.now(), LocalDate.now(), tempDir.resolve("tolak.csv")));

        // Login Admin sukses, berhak mengelola data & laporan, namun tidak membuat pesanan Kasir
        sistem.logout();
        Pengguna admin = sistem.login("admin", "admin123");
        assertTrue(admin instanceof Admin);
        assertEquals("Admin", admin.getPeran());
        assertEquals(20, sistem.ambilSemuaMenu().size());
        assertThrows(SecurityException.class, () -> sistem.buatPesananBaru());

        // Admin tidak boleh menonaktifkan dirinya sendiri yang sedang aktif
        assertThrows(IllegalArgumentException.class, () -> sistem.ubahStatusPengguna("USR-01", false));
    }

    @Test
    void validasiMenuPolimorfismeDanSnapshotHargaModalHarusKebalPerubahanHarga() {
        Makanan makanan = new Makanan("MNU-50", "Croissant", 24_000, 10_000, "Side Dish", "Camilan");
        Minuman minuman = new Minuman("MNU-51", "Cold Brew", 26_000, 9_000, "Coffee", "Dingin");

        assertEquals("Camilan", makanan.getDetail());
        assertEquals("Dingin", minuman.getDetail());
        makanan.ubahKategori("Pastry");
        minuman.ubahPenyajian("Panas");
        assertEquals("Pastry", makanan.getDetail());
        assertEquals("Panas", minuman.getDetail());

        assertThrows(IllegalArgumentException.class, () -> makanan.ubahInfo("", 20_000));
        assertThrows(IllegalArgumentException.class, () -> makanan.ubahInfo("Croissant", 0));
        assertThrows(IllegalArgumentException.class, () -> makanan.ubahInfo("Croissant", -5_000));

        // Uji snapshot harga & modal saat pemesanan
        sistem.login("kasir", "kasir123");
        Pesanan pesanan = sistem.buatPesananBaru();
        sistem.tambahItemPesanan(pesanan, "MNU-01", 2); // Nasi Goreng Rp25.000, modal Rp12.000

        // Admin mengubah nama, harga jual, dan harga modal MNU-01 di master menu
        sistem.login("admin", "admin123");
        MenuItem masterNasiGoreng = sistem.cariMenu("MNU-01");
        masterNasiGoreng.ubahInfo("Nasi Goreng Wagyu", 45_000);
        masterNasiGoreng.ubahHargaModal(22_000);
        sistem.simpanMenu(masterNasiGoreng);

        // Nonaktifkan MNU-04 dan pastikan ditolak saat ditambahkan ke pesanan
        sistem.ubahKetersediaanMenu("MNU-04", false);

        sistem.login("kasir", "kasir123");
        assertThrows(IllegalStateException.class, () -> sistem.tambahItemPesanan(pesanan, "MNU-04", 1));
        assertThrows(IllegalArgumentException.class, () -> sistem.tambahItemPesanan(pesanan, "MNU-02", 0));

        // Verifikasi snapshot pada objek memori maupun hasil baca ulang dari SQLite tetap Rp25.000 / modal Rp12.000
        Pesanan dariDb = penyimpanan.cariPesananById(pesanan.getIdPesanan()).orElseThrow();
        DetailPesanan item = dariDb.getItem().get(0);
        assertEquals("Nasi Goreng", item.getNamaSaatPesan());
        assertEquals(25_000L, item.getHargaSaatPesan());
        assertEquals(12_000L, item.getModalSaatPesan());
        assertEquals(50_000L, item.getSubtotal());
        assertEquals(24_000L, item.getTotalModal());
    }

    @Test
    void penggabunganItemUnmodifiableListDanPelepasanDiskonOtomatis() {
        sistem.login("kasir", "kasir123");
        Pesanan pesanan = sistem.buatPesananBaru();

        // Tambah item dengan idMenu sama harus digabung menjadi 1 baris
        sistem.tambahItemPesanan(pesanan, "MNU-01", 1); // 25.000
        sistem.tambahItemPesanan(pesanan, "MNU-01", 2); // +50.000 = 75.000 (qty 3)
        assertEquals(1, pesanan.getItem().size());
        assertEquals(3, pesanan.getItem().get(0).getJumlah());
        assertEquals(75_000L, pesanan.hitungSubtotal());

        // getItem() wajib unmodifiable
        List<DetailPesanan> daftarImutabel = pesanan.getItem();
        assertThrows(UnsupportedOperationException.class, daftarImutabel::clear);

        // Diskon nonaktif (PROMO20) wajib ditolak
        assertThrows(IllegalArgumentException.class, () -> sistem.pasangDiskonPesanan(pesanan, "PROMO20"));

        // Diskon JEMU15 (min Rp80.000) ditolak karena subtotal baru Rp75.000
        assertThrows(IllegalArgumentException.class, () -> sistem.pasangDiskonPesanan(pesanan, "JEMU15"));

        // Pasang HEMAT10 (min Rp50.000) berhasil -> potongan Rp7.500
        sistem.pasangDiskonPesanan(pesanan, "HEMAT10");
        assertNotNull(pesanan.getDiskon());
        assertEquals(7_500L, pesanan.hitungDiskon());
        assertEquals(67_500L, pesanan.hitungTotal());

        // Turunkan jumlah menjadi 1 (subtotal Rp25.000 < Rp50.000) -> diskon otomatis dilepas + notifikasi terisi
        sistem.ubahJumlahItemPesanan(pesanan, "MNU-01", 1);
        assertNull(pesanan.getDiskon());
        assertEquals(0L, pesanan.hitungDiskon());
        assertEquals(25_000L, pesanan.hitungTotal());
        assertNotNull(pesanan.getPesanNotifikasiDiskon());
        assertTrue(pesanan.getPesanNotifikasiDiskon().contains("HEMAT10"));

        // Uji pelepasan otomatis akibat hapusItem
        sistem.tambahItemPesanan(pesanan, "MNU-03", 2); // +68.000 -> total subtotal 93.000
        sistem.pasangDiskonPesanan(pesanan, "JEMU15");  // min 80.000 -> berlaku
        assertEquals("JEMU15", pesanan.getDiskon().getKode());
        sistem.hapusItemPesanan(pesanan, "MNU-03");     // kembali ke 25.000 -> JEMU15 otomatis lepas
        assertNull(pesanan.getDiskon());
        assertTrue(pesanan.getPesanNotifikasiDiskon().contains("JEMU15"));
    }

    @Test
    void skenarioKasirTunaiDuaNasiGorengSatuAmericanoDiskonHemat10() {
        sistem.login("kasir", "kasir123");
        Pesanan pesanan = sistem.buatPesananBaru();

        // 2x Nasi Goreng (Rp25.000) + 1x Americano (Rp20.000) = Rp70.000
        sistem.tambahItemPesanan(pesanan, "MNU-01", 2);
        sistem.tambahItemPesanan(pesanan, "MNU-08", 1);
        assertEquals(70_000L, pesanan.hitungSubtotal());

        // Pasang HEMAT10 (-Rp7.000) -> Total Rp63.000
        sistem.pasangDiskonPesanan(pesanan, "HEMAT10");
        assertEquals(7_000L, pesanan.hitungDiskon());
        assertEquals(63_000L, pesanan.hitungTotal());

        // Pembayaran Tunai Rp60.000 WAJIB DITOLAK dan status tetap DRAFT
        PembayaranTunai uangKurang = new PembayaranTunai(60_000L);
        assertThrows(IllegalArgumentException.class, () -> sistem.prosesPembayaran(pesanan, uangKurang));
        assertEquals(Pesanan.STATUS_DRAFT, pesanan.getStatus());

        // Pembayaran Tunai Rp100.000 -> Kembalian Rp37.000
        Transaksi trx = sistem.prosesPembayaran(pesanan, new PembayaranTunai(100_000L));
        assertEquals(Pesanan.STATUS_LUNAS, pesanan.getStatus());
        assertEquals("Tunai", trx.getMetode());
        assertEquals(70_000L, trx.getSubtotal());
        assertEquals(7_000L, trx.getDiskon());
        assertEquals(63_000L, trx.getTotal());
        assertEquals(100_000L, trx.getUangDiterima());
        assertEquals(37_000L, trx.getKembalian());
        assertNull(trx.getNoReferensi());

        // Pesanan yang sudah LUNAS tidak boleh diedit atau dibatalkan lagi
        assertThrows(IllegalStateException.class, () -> sistem.tambahItemPesanan(pesanan, "MNU-02", 1));
        assertThrows(IllegalStateException.class, () -> sistem.batalkanPesanan(pesanan));
    }

    @Test
    void validasiSimulasiQrisWajibKonfirmasiDanReferensiTidakKosong() {
        sistem.login("kasir", "kasir123");
        Pesanan pesanan = sistem.buatPesananBaru();
        sistem.tambahItemPesanan(pesanan, "MNU-09", 2); // 2x Coffee Jemu = Rp52.000

        PembayaranQRIS qris = new PembayaranQRIS();

        // Belum dikonfirmasi -> ditolak
        assertThrows(IllegalStateException.class, () -> sistem.prosesPembayaran(pesanan, qris));
        assertEquals(Pesanan.STATUS_DRAFT, pesanan.getStatus());

        // Nomor referensi kosong -> ditolak
        assertThrows(IllegalArgumentException.class, () -> qris.konfirmasi("   "));

        // Konfirmasi valid -> sukses dengan metode "Simulasi QRIS", uangDiterima = total, kembalian = 0
        qris.konfirmasi("QRIS-20261126-8899");
        Transaksi trx = sistem.prosesPembayaran(pesanan, qris);

        assertEquals("Simulasi QRIS", trx.getMetode());
        assertEquals(52_000L, trx.getTotal());
        assertEquals(52_000L, trx.getUangDiterima());
        assertEquals(0L, trx.getKembalian());
        assertEquals("QRIS-20261126-8899", trx.getNoReferensi());
    }

    @Test
    void atomisitasRollbackDatabaseDanAntiDuplikasiPembayaran() throws Exception {
        sistem.login("kasir", "kasir123");
        Pesanan pesanan = sistem.buatPesananBaru();
        sistem.tambahItemPesanan(pesanan, "MNU-10", 2); // 2x Butterscotch = Rp58.000

        // Picu kegagalan pada langkah INSERT INTO transaksi (menggunakan PK id_transaksi yang sudah ada: TRX-DEMO-01)
        PembayaranTunai bayarTabrakanPk = new PembayaranTunai("TRX-DEMO-01", 100_000L);
        assertThrows(IllegalStateException.class, () -> sistem.prosesPembayaran(pesanan, bayarTabrakanPk));

        // Pastikan status di memori maupun di SQLite ter-rollback utuh ke DRAFT (bukan LUNAS menggantung!)
        assertEquals(Pesanan.STATUS_DRAFT, pesanan.getStatus());
        Pesanan pesananDiDbSetelahGagal = penyimpanan.cariPesananById(pesanan.getIdPesanan()).orElseThrow();
        assertEquals(Pesanan.STATUS_DRAFT, pesananDiDbSetelahGagal.getStatus());

        // Sekarang bayar dengan ID transaksi baru yang valid -> sukses
        Transaksi trxSah = sistem.prosesPembayaran(pesanan, new PembayaranTunai(60_000L));
        assertEquals(Pesanan.STATUS_LUNAS, pesanan.getStatus());
        assertNotNull(trxSah.getIdTransaksi());

        // Percobaan bayar ulang lewat service wajib ditolak
        assertThrows(IllegalStateException.class,
                () -> sistem.prosesPembayaran(pesanan, new PembayaranTunai(60_000L)));

        // Percobaan bayar ulang langsung ke Penyimpanan dengan objek rekayasa juga WAJIB ditolak (anti-duplikasi)
        Pesanan duplikatPalsu = new Pesanan(
                pesanan.getIdPesanan(),
                pesanan.getWaktu(),
                pesanan.getKasir(),
                pesanan.getItem(),
                null,
                Pesanan.STATUS_LUNAS);
        Transaksi trxDuplikat = new Transaksi(
                "TRX-DUPLIKAT-999",
                duplikatPalsu,
                LocalDateTime.now().withNano(0),
                "Tunai",
                58_000L,
                0L,
                58_000L,
                60_000L,
                2_000L,
                null);
        assertThrows(IllegalStateException.class, () -> penyimpanan.simpanPembayaran(trxDuplikat));

        // Pastikan hanya ada tepat 1 baris transaksi untuk id_pesanan tersebut di SQLite
        try (Connection conn = penyimpanan.bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM transaksi WHERE id_pesanan = ?")) {
            ps.setString(1, pesanan.getIdPesanan());
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
        }
    }

    @Test
    void cetakUlangStrukMenghasilkanTeksLengkapTanpaMenambahOmzet() {
        sistem.login("kasir", "kasir123");
        Pesanan p = sistem.buatPesananBaru();
        sistem.tambahItemPesanan(p, "MNU-01", 2);
        sistem.tambahItemPesanan(p, "MNU-08", 1);
        sistem.pasangDiskonPesanan(p, "HEMAT10");
        Transaksi trx = sistem.prosesPembayaran(p, new PembayaranTunai(100_000L));

        sistem.login("admin", "admin123");
        LaporanPenjualan sebelum = sistem.buatLaporanPenjualan(LocalDate.now().minusDays(30), LocalDate.now());
        long omzetSebelum = sebelum.hitungOmzet();
        int jmlTrxSebelum = sebelum.hitungJumlahTransaksi();

        // Cetak ulang struk berkali-kali
        Struk struk1 = sistem.cetakUlangStruk(trx.getIdTransaksi());
        Struk struk2 = sistem.cetakUlangStruk(trx.getIdTransaksi());
        String teks = struk1.buatTeks();

        assertEquals(teks, struk2.buatTeks());
        assertTrue(teks.contains("jemu COFFEE"));
        assertTrue(teks.contains(trx.getIdTransaksi()));
        assertTrue(teks.contains("Nasi Goreng"));
        assertTrue(teks.contains("Americano"));
        assertTrue(teks.contains("HEMAT10"));
        assertTrue(teks.contains("Rp 63.000"));
        assertTrue(teks.contains("Rp 37.000"));

        LaporanPenjualan sesudah = sistem.buatLaporanPenjualan(LocalDate.now().minusDays(30), LocalDate.now());
        assertEquals(omzetSebelum, sesudah.hitungOmzet(), "Cetak ulang struk tidak boleh menambah omzet");
        assertEquals(jmlTrxSebelum, sesudah.hitungJumlahTransaksi());
    }

    @Test
    void analitikLaporanProfitKerugianBestSellerKurangPeminatPeriodeKosongDanEksporCsv() throws Exception {
        // 1. Uji analitik presisi pada rentang khusus terkontrol (tahun 2025)
        Kasir kasir = new Kasir("USR-02", "Raka Pratama", "kasir", "hash", true);
        Makanan mNasgor = new Makanan("MNU-01", "Nasi Goreng", 25_000, 12_000, "Makanan", "Hidangan Utama");
        Minuman mAmericano = new Minuman("MNU-08", "Americano", 20_000, 7_000, "Coffee", "Dingin");
        Makanan mSpaghetti = new Makanan("MNU-05", "Spaghetti", 30_000, 14_000, "Makanan", "Hidangan Utama");
        Diskon hemat10 = new Diskon("HEMAT10", 10, 50_000, true);

        LocalDate tglUji = LocalDate.of(2025, 5, 10);

        // Pesanan 1 LUNAS (Tunai + HEMAT10): 2x Nasgor (50rb, modal 24rb) + 1x Americano (20rb, modal 7rb)
        // Subtotal = 70.000, Diskon = 7.000, Total = 63.000, Modal = 31.000, Profit = 32.000
        Pesanan pLunas1 = new Pesanan("PSN-UJI-1", tglUji.atTime(10, 0), kasir);
        pLunas1.tambahItem(mNasgor, 2);
        pLunas1.tambahItem(mAmericano, 1);
        pLunas1.pasangDiskon(hemat10);
        pLunas1.tandaiLunas();
        Transaksi t1 = new Transaksi("TRX-UJI-1", pLunas1, tglUji.atTime(10, 2),
                "Tunai", 70_000, 7_000, 63_000, 100_000, 37_000, null);

        // Pesanan 2 LUNAS (Simulasi QRIS): 3x Americano (60rb, modal 21rb) -> Total 60.000, Modal 21.000, Profit 39.000
        Pesanan pLunas2 = new Pesanan("PSN-UJI-2", tglUji.atTime(11, 0), kasir);
        pLunas2.tambahItem(mAmericano, 3);
        pLunas2.tandaiLunas();
        Transaksi t2 = new Transaksi("TRX-UJI-2", pLunas2, tglUji.atTime(11, 1),
                "Simulasi QRIS", 60_000, 0, 60_000, 60_000, 0, "QRIS-UJI");

        // Pesanan 3 BATAL: 1x Spaghetti (Rp30.000) -> dihitung di nilai batal, BUKAN omzet
        Pesanan pBatal = new Pesanan("PSN-UJI-3", tglUji.atTime(12, 0), kasir);
        pBatal.tambahItem(mSpaghetti, 1);
        pBatal.batalkan();

        LaporanPenjualan laporanUji = new LaporanPenjualan(
                tglUji, tglUji,
                List.of(t1, t2),
                List.of(pBatal),
                List.of(mNasgor, mAmericano, mSpaghetti));

        assertEquals(2, laporanUji.hitungJumlahTransaksi());
        assertEquals(123_000L, laporanUji.hitungOmzet());        // 63.000 + 60.000
        assertEquals(52_000L, laporanUji.hitungTotalModal());    // 31.000 + 21.000
        assertEquals(71_000L, laporanUji.hitungTotalProfit());   // 123.000 - 52.000
        assertEquals(7_000L, laporanUji.hitungTotalDiskon());
        assertEquals(30_000L, laporanUji.hitungNilaiBatal());
        assertEquals(37_000L, laporanUji.hitungTotalKerugian()); // 7.000 + 30.000

        Map<String, Long> perMetode = laporanUji.hitungPerMetode();
        assertEquals(63_000L, perMetode.get("Tunai"));
        assertEquals(60_000L, perMetode.get("Simulasi QRIS"));

        List<ItemPerforma> best = laporanUji.getMenuBestSeller(2);
        assertEquals("MNU-08", best.get(0).idMenu()); // Americano terjual 4
        assertEquals(4, best.get(0).jumlahTerjual());
        assertEquals("MNU-01", best.get(1).idMenu()); // Nasi Goreng terjual 2

        List<ItemPerforma> kurang = laporanUji.getMenuKurangPeminat(2);
        assertEquals("MNU-05", kurang.get(0).idMenu()); // Spaghetti terjual 0 pada LUNAS
        assertEquals(0, kurang.get(0).jumlahTerjual());

        // 2. Uji periode kosong dari database nyata (tahun 2099) -> seluruh metrik wajib 0
        sistem.login("admin", "admin123");
        LaporanPenjualan kosong = sistem.buatLaporanPenjualan(
                LocalDate.of(2099, 1, 1), LocalDate.of(2099, 1, 31));
        assertEquals(0, kosong.hitungJumlahTransaksi());
        assertEquals(0L, kosong.hitungOmzet());
        assertEquals(0L, kosong.hitungTotalModal());
        assertEquals(0L, kosong.hitungTotalProfit());
        assertEquals(0L, kosong.hitungTotalDiskon());
        assertEquals(0L, kosong.hitungNilaiBatal());
        assertEquals(0L, kosong.hitungTotalKerugian());
        assertTrue(kosong.getMenuBestSeller(5).isEmpty());

        // 3. Uji laporan sebulan penuh dari DB seed nyata + validasi ekspor CSV
        LaporanPenjualan sebulan = sistem.buatLaporanPenjualan(LocalDate.now().minusDays(30), LocalDate.now());
        assertEquals(10, sebulan.hitungJumlahTransaksi());
        assertTrue(sebulan.hitungOmzet() > 0);
        assertTrue(sebulan.hitungTotalProfit() > 0);
        assertTrue(sebulan.hitungNilaiBatal() > 0);
        assertEquals(0, sebulan.getMenuKurangPeminat(4).get(0).jumlahTerjual());

        Path csvFile = tempDir.resolve("ekspor/laporan_jemu.csv");
        sistem.eksporLaporanCSV(LocalDate.now().minusDays(30), LocalDate.now(), csvFile);
        assertTrue(Files.exists(csvFile));
        String isiCsv = Files.readString(csvFile, StandardCharsets.UTF_8);
        assertTrue(isiCsv.contains("LAPORAN PENJUALAN jemu COFFEE"));
        assertTrue(isiCsv.contains("Omzet Bersih (Lunas)"));
        assertTrue(isiCsv.contains("Total Profit Bersih"));
        assertTrue(isiCsv.contains("Total Kerugian (Diskon + Batal)"));
        assertTrue(isiCsv.contains("MENU BEST SELLER"));
        assertTrue(isiCsv.contains("MENU KURANG PEMINAT"));
    }

    @Test
    void limaAkunKasirBaruHarusBisaLoginDenganNamaLengkapDanTerisolasiDraftnya() {
        String[][] akunBaru = {
            {"ilman", "Ilman Dewantara", "USR-KSR-02"},
            {"isya", "Isya", "USR-KSR-03"},
            {"fikri", "Fikri Firdaus", "USR-KSR-04"},
            {"dimas", "Dimas Amanullah", "USR-KSR-05"},
            {"ihsan", "Ihsan Luthfi", "USR-KSR-06"}
        };

        for (String[] a : akunBaru) {
            Pengguna user = sistem.login(a[0], "kasir123");
            assertTrue(user instanceof Kasir);
            assertEquals("Kasir", user.getPeran());
            assertEquals(a[1], user.getNama());
            assertEquals(a[2], user.getIdPengguna());
            assertTrue(sistem.ambilPesananDraftKasirAktif().isEmpty(),
                    "Kasir baru " + a[0] + " tidak boleh melihat draft milik kasir lain");
            sistem.logout();
        }

        // Uji pesanan & struk oleh akun kasir baru 'isya'
        sistem.login("isya", "kasir123");
        Pesanan pesananIsya = sistem.buatPesananBaru();
        sistem.tambahItemPesanan(pesananIsya, "MNU-09", 1);
        Transaksi trxIsya = sistem.prosesPembayaran(pesananIsya, new PembayaranTunai(30_000L));
        String teksStruk = new Struk(trxIsya).buatTeks();
        assertTrue(teksStruk.contains("Isya"), "Struk wajib menampilkan nama kasir yang login (Isya)");
    }
}
