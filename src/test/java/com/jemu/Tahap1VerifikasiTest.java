package com.jemu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jemu.storage.Penyimpanan;
import com.jemu.util.FormatUtil;
import com.jemu.util.PasswordUtil;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pengujian otomatis Tahap 1: utilitas keamanan, pemformatan Rupiah/tanggal,
 * skema 6 tabel SQLite, seed data awal, idempotensi, dan validitas 20 aset foto menu.
 */
class Tahap1VerifikasiTest {

    @TempDir
    Path tempDir;

    @Test
    void passwordUtilHarusMenghasilkanSaltUnikDanMemverifikasiDenganBenar() {
        String hash1 = PasswordUtil.hashPassword("admin123");
        String hash2 = PasswordUtil.hashPassword("admin123");

        assertNotEquals(hash1, hash2, "Setiap hash harus memiliki salt acak yang berbeda");
        assertTrue(PasswordUtil.verifyPassword("admin123", hash1));
        assertTrue(PasswordUtil.verifyPassword("admin123", hash2));
        assertFalse(PasswordUtil.verifyPassword("salah123", hash1));
        assertFalse(PasswordUtil.verifyPassword("", hash1));
        assertFalse(PasswordUtil.verifyPassword("admin123", "format-rusak"));
    }

    @Test
    void formatUtilHarusMemformatRupiahDanTanggalIndonesia() {
        assertEquals("Rp 25.000", FormatUtil.formatRupiah(25_000));
        assertEquals("Rp 0", FormatUtil.formatRupiah(0));
        assertEquals("-Rp 12.500", FormatUtil.formatRupiah(-12_500));
        assertEquals(25_000, FormatUtil.parseRupiah("Rp 25.000"));

        LocalDate tgl = LocalDate.of(2026, 11, 26);
        assertTrue(FormatUtil.formatTanggalIndonesia(tgl).contains("2026"));
    }

    @Test
    void penyimpananHarusMembuatEnamTabelDanSeedDataLengkapSecaraIdempoten() throws Exception {
        Path dbFile = tempDir.resolve("uji_jemu.db");
        Penyimpanan penyimpanan = new Penyimpanan(dbFile.toString());

        // Panggil dua kali untuk memastikan seed hanya berjalan saat tabel kosong
        penyimpanan.inisialisasiDatabase();
        penyimpanan.inisialisasiDatabase();

        try (Connection conn = penyimpanan.bukaKoneksi();
             Statement st = conn.createStatement()) {

            // Pastikan foreign_keys = ON
            try (ResultSet rs = st.executeQuery("PRAGMA foreign_keys;")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1), "PRAGMA foreign_keys harus bernilai 1 (ON)");
            }

            // Pastikan tepat 6 tabel utama (selain sqlite_sequence internal)
            Set<String> tabelUtama = new HashSet<>();
            try (ResultSet rs = st.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")) {
                while (rs.next()) {
                    tabelUtama.add(rs.getString(1));
                }
            }
            assertEquals(
                    Set.of("pengguna", "menu", "diskon", "pesanan", "detail_pesanan", "transaksi"),
                    tabelUtama
            );

            assertEquals(8, penyimpanan.hitungBaris(conn, "pengguna"));
            assertEquals(20, penyimpanan.hitungBaris(conn, "menu"));
            assertEquals(3, penyimpanan.hitungBaris(conn, "diskon"));
            assertEquals(13, penyimpanan.hitungBaris(conn, "pesanan"));
            assertEquals(10, penyimpanan.hitungBaris(conn, "transaksi"));

            // Verifikasi akun admin, kasir, dan kasir_nonaktif
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT password_hash, peran, aktif FROM pengguna WHERE username = ?")) {
                ps.setString(1, "admin");
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertTrue(PasswordUtil.verifyPassword("admin123", rs.getString("password_hash")));
                    assertEquals("Admin", rs.getString("peran"));
                    assertEquals(1, rs.getInt("aktif"));
                }

                ps.setString(1, "kasir_nonaktif");
                try (ResultSet rs = ps.executeQuery()) {
                    assertTrue(rs.next());
                    assertTrue(PasswordUtil.verifyPassword("kasir123", rs.getString("password_hash")));
                    assertEquals("Kasir", rs.getString("peran"));
                    assertEquals(0, rs.getInt("aktif"));
                }
            }

            // Verifikasi pesanan DRAFT = Rp 70.000 (2x Nasi Goreng + 1x Americano)
            try (ResultSet rs = st.executeQuery("""
                    SELECT SUM(d.harga_saat_pesan * d.jumlah)
                    FROM pesanan p
                    JOIN detail_pesanan d ON p.id_pesanan = d.id_pesanan
                    WHERE p.status = 'DRAFT'
                    """)) {
                assertTrue(rs.next());
                assertEquals(70_000, rs.getInt(1));
            }

            // Verifikasi jumlah menu 0 terjual pada transaksi LUNAS (3-4 menu untuk panel Menu Kurang Peminat)
            try (ResultSet rs = st.executeQuery("""
                    SELECT COUNT(*) FROM menu m
                    WHERE NOT EXISTS (
                        SELECT 1 FROM detail_pesanan d
                        JOIN pesanan p ON p.id_pesanan = d.id_pesanan
                        WHERE p.status = 'LUNAS' AND d.id_menu = m.id_menu
                    )
                    """)) {
                assertTrue(rs.next());
                int nolTerjual = rs.getInt(1);
                assertTrue(nolTerjual >= 3 && nolTerjual <= 4,
                        "Harus ada 3-4 menu dengan 0 penjualan LUNAS, aktual: " + nolTerjual);
            }
        }
    }

    @Test
    void seluruhDuaPuluhFotoMenuHarusValidDanTerbacaSebagaiGambar() throws Exception {
        for (int i = 1; i <= 20; i++) {
            String resPath = String.format("/images/menu/mnu_%02d.jpg", i);
            try (InputStream in = getClass().getResourceAsStream(resPath)) {
                assertNotNull(in, "Resource gambar tidak ditemukan: " + resPath);
                BufferedImage img = ImageIO.read(in);
                assertNotNull(img, "File bukan gambar valid: " + resPath);
                assertTrue(img.getWidth() >= 200 && img.getWidth() <= 600,
                        "Lebar gambar di luar rentang wajar: " + img.getWidth());
            }
        }
    }
}
