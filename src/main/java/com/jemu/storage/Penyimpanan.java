package com.jemu.storage;

import com.jemu.domain.Admin;
import com.jemu.domain.DetailPesanan;
import com.jemu.domain.Diskon;
import com.jemu.domain.Kasir;
import com.jemu.domain.Makanan;
import com.jemu.domain.MenuItem;
import com.jemu.domain.Minuman;
import com.jemu.domain.PembayaranQRIS;
import com.jemu.domain.Pengguna;
import com.jemu.domain.Pesanan;
import com.jemu.domain.Transaksi;
import com.jemu.util.FormatUtil;
import com.jemu.util.PasswordUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.sqlite.SQLiteConfig;

/**
 * Pengelola persistensi database SQLite untuk jemu COFFEE ({@code data/jemu_kafe.db}).
 * Menyediakan inisialisasi skema 6 tabel utama, seed data awal, operasi CRUD lengkap,
 * serta penyimpanan pembayaran atomik berbasis transaksi ACID.
 */
public class Penyimpanan {

    public static final String DEFAULT_DB_PATH = "data/jemu_kafe.db";

    private final Path dbFilePath;
    private final String jdbcUrl;

    public Penyimpanan() {
        this(DEFAULT_DB_PATH);
    }

    public Penyimpanan(String relativeOrAbsolutePath) {
        this.dbFilePath = Paths.get(relativeOrAbsolutePath);
        this.jdbcUrl = "jdbc:sqlite:" + this.dbFilePath.toString();
    }

    public Path getDbFilePath() {
        return dbFilePath;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    /**
     * Membuka koneksi baru ke SQLite dengan {@code PRAGMA foreign_keys = ON;} aktif.
     */
    public Connection bukaKoneksi() throws SQLException {
        pastikanDirektoriAda();
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        Connection conn = DriverManager.getConnection(jdbcUrl, config.toProperties());
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    /**
     * Menginisialisasi skema 6 tabel SQLite dan mengisi seed data awal apabila tabel masih kosong.
     */
    public void inisialisasiDatabase() {
        pastikanDirektoriAda();
        try (Connection conn = bukaKoneksi()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                buatSkemaTabel(conn);
                seedDataAwalJikaKosong(conn);
                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menginisialisasi database SQLite di " + dbFilePath, ex);
        }
    }

    // =========================================================================
    // OPERASI PENGGUNA
    // =========================================================================

    public Optional<Pengguna> cariPenggunaByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String sql = """
            SELECT id_pengguna, nama, username, password_hash, peran, aktif
            FROM pengguna WHERE LOWER(username) = LOWER(?)
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(petakanPengguna(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mencari pengguna berdasarkan username.", ex);
        }
    }

    public Optional<Pengguna> cariPenggunaById(String idPengguna) {
        if (idPengguna == null || idPengguna.isBlank()) {
            return Optional.empty();
        }
        String sql = """
            SELECT id_pengguna, nama, username, password_hash, peran, aktif
            FROM pengguna WHERE id_pengguna = ?
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idPengguna.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(petakanPengguna(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mencari pengguna berdasarkan ID.", ex);
        }
    }

    public List<Pengguna> ambilSemuaPengguna() {
        String sql = """
            SELECT id_pengguna, nama, username, password_hash, peran, aktif
            FROM pengguna ORDER BY id_pengguna ASC
            """;
        List<Pengguna> hasil = new ArrayList<>();
        try (Connection conn = bukaKoneksi();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                hasil.add(petakanPengguna(rs));
            }
            return hasil;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat daftar pengguna.", ex);
        }
    }

    public void simpanPengguna(Pengguna pengguna) {
        if (pengguna == null) {
            throw new IllegalArgumentException("Pengguna tidak boleh null.");
        }
        String sql = """
            INSERT INTO pengguna (id_pengguna, nama, username, password_hash, peran, aktif)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(id_pengguna) DO UPDATE SET
                nama = excluded.nama,
                username = excluded.username,
                password_hash = excluded.password_hash,
                peran = excluded.peran,
                aktif = excluded.aktif
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pengguna.getIdPengguna());
            ps.setString(2, pengguna.getNama());
            ps.setString(3, pengguna.getUsername());
            ps.setString(4, pengguna.getPasswordHash());
            ps.setString(5, pengguna.getPeran());
            ps.setInt(6, pengguna.isAktif() ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan data pengguna: " + ex.getMessage(), ex);
        }
    }

    // =========================================================================
    // OPERASI MENU
    // =========================================================================

    public List<MenuItem> ambilSemuaMenu() {
        String sql = """
            SELECT id_menu, nama, jenis, detail_jenis, grup_menu,
                   harga_rupiah, harga_modal, best_seller, gambar_path, tersedia
            FROM menu ORDER BY id_menu ASC
            """;
        List<MenuItem> hasil = new ArrayList<>();
        try (Connection conn = bukaKoneksi();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                hasil.add(petakanMenu(rs));
            }
            return hasil;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat daftar menu.", ex);
        }
    }

    public List<MenuItem> ambilMenuTersedia() {
        String sql = """
            SELECT id_menu, nama, jenis, detail_jenis, grup_menu,
                   harga_rupiah, harga_modal, best_seller, gambar_path, tersedia
            FROM menu WHERE tersedia = 1 ORDER BY id_menu ASC
            """;
        List<MenuItem> hasil = new ArrayList<>();
        try (Connection conn = bukaKoneksi();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                hasil.add(petakanMenu(rs));
            }
            return hasil;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat daftar menu tersedia.", ex);
        }
    }

    public Optional<MenuItem> cariMenuById(String idMenu) {
        if (idMenu == null || idMenu.isBlank()) {
            return Optional.empty();
        }
        String sql = """
            SELECT id_menu, nama, jenis, detail_jenis, grup_menu,
                   harga_rupiah, harga_modal, best_seller, gambar_path, tersedia
            FROM menu WHERE id_menu = ?
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idMenu.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(petakanMenu(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mencari menu berdasarkan ID.", ex);
        }
    }

    public void simpanMenu(MenuItem menu) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        String sql = """
            INSERT INTO menu (
                id_menu, nama, jenis, detail_jenis, grup_menu,
                harga_rupiah, harga_modal, best_seller, gambar_path, tersedia
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id_menu) DO UPDATE SET
                nama = excluded.nama,
                jenis = excluded.jenis,
                detail_jenis = excluded.detail_jenis,
                grup_menu = excluded.grup_menu,
                harga_rupiah = excluded.harga_rupiah,
                harga_modal = excluded.harga_modal,
                best_seller = excluded.best_seller,
                gambar_path = excluded.gambar_path,
                tersedia = excluded.tersedia
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, menu.getIdMenu());
            ps.setString(2, menu.getNama());
            ps.setString(3, menu.getJenis());
            ps.setString(4, menu.getDetail());
            ps.setString(5, menu.getGrupMenu());
            ps.setLong(6, menu.getHargaRupiah());
            ps.setLong(7, menu.getHargaModal());
            ps.setInt(8, menu.isBestSeller() ? 1 : 0);
            if (menu.getGambarPath() == null) {
                ps.setNull(9, Types.VARCHAR);
            } else {
                ps.setString(9, menu.getGambarPath());
            }
            ps.setInt(10, menu.isTersedia() ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan data menu: " + ex.getMessage(), ex);
        }
    }

    public void hapusMenu(String idMenu) {
        if (idMenu == null || idMenu.isBlank()) {
            throw new IllegalArgumentException("ID menu tidak boleh kosong.");
        }
        String sql = "DELETE FROM menu WHERE id_menu = ?";
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idMenu.trim());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException(
                    "Menu tidak dapat dihapus karena sudah tercatat pada histori pesanan. Nonaktifkan status tersedia sebagai gantinya.",
                    ex);
        }
    }

    // =========================================================================
    // OPERASI DISKON
    // =========================================================================

    public List<Diskon> ambilSemuaDiskon() {
        String sql = "SELECT kode, persentase, min_subtotal, aktif FROM diskon ORDER BY kode ASC";
        List<Diskon> hasil = new ArrayList<>();
        try (Connection conn = bukaKoneksi();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                hasil.add(petakanDiskon(rs));
            }
            return hasil;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat daftar diskon.", ex);
        }
    }

    public List<Diskon> ambilDiskonAktif() {
        String sql = "SELECT kode, persentase, min_subtotal, aktif FROM diskon WHERE aktif = 1 ORDER BY kode ASC";
        List<Diskon> hasil = new ArrayList<>();
        try (Connection conn = bukaKoneksi();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                hasil.add(petakanDiskon(rs));
            }
            return hasil;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat daftar diskon aktif.", ex);
        }
    }

    public Optional<Diskon> cariDiskonByKode(String kode) {
        if (kode == null || kode.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT kode, persentase, min_subtotal, aktif FROM diskon WHERE UPPER(kode) = UPPER(?)";
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kode.trim().toUpperCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(petakanDiskon(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mencari diskon berdasarkan kode.", ex);
        }
    }

    public void simpanDiskon(Diskon diskon) {
        if (diskon == null) {
            throw new IllegalArgumentException("Diskon tidak boleh null.");
        }
        String sql = """
            INSERT INTO diskon (kode, persentase, min_subtotal, aktif)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(kode) DO UPDATE SET
                persentase = excluded.persentase,
                min_subtotal = excluded.min_subtotal,
                aktif = excluded.aktif
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, diskon.getKode());
            ps.setInt(2, diskon.getPersentase());
            ps.setLong(3, diskon.getMinSubtotal());
            ps.setInt(4, diskon.isAktif() ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan data diskon: " + ex.getMessage(), ex);
        }
    }

    // =========================================================================
    // OPERASI PESANAN & TRANSAKSI ATOMIK
    // =========================================================================

    /**
     * Menyimpan atau memperbarui pesanan berstatus DRAFT beserta seluruh baris detail_pesanan secara atomik.
     */
    public void simpanPesanan(Pesanan pesanan) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan tidak boleh null.");
        }
        try (Connection conn = bukaKoneksi()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                upsertPesananDanDetail(conn, pesanan);
                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan pesanan " + pesanan.getIdPesanan() + ": " + ex.getMessage(), ex);
        }
    }

    public void perbaruiStatusPesanan(String idPesanan, String statusBaru) {
        if (idPesanan == null || idPesanan.isBlank()) {
            throw new IllegalArgumentException("ID pesanan wajib diisi.");
        }
        String sql = "UPDATE pesanan SET status = ? WHERE id_pesanan = ? AND status = 'DRAFT'";
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statusBaru);
            ps.setString(2, idPesanan.trim());
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new IllegalStateException("Pesanan tidak ditemukan atau sudah tidak berstatus DRAFT.");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memperbarui status pesanan: " + ex.getMessage(), ex);
        }
    }

    /**
     * Menyimpan pembayaran secara ATOMIK:
     * {@code setAutoCommit(false)} -> pastikan pesanan masih {@code DRAFT} lalu update ke {@code LUNAS}
     * -> insert ke tabel {@code transaksi} ({@code UNIQUE(id_pesanan)}) -> {@code commit()},
     * atau {@code rollback()} penuh apabila terjadi kegagalan.
     */
    public void simpanPembayaran(Transaksi transaksi) {
        if (transaksi == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh null.");
        }
        Pesanan pesanan = transaksi.getPesanan();
        if (!Pesanan.STATUS_LUNAS.equals(pesanan.getStatus())) {
            throw new IllegalStateException("Objek pesanan pada transaksi harus berstatus LUNAS.");
        }

        try (Connection conn = bukaKoneksi()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // Jika pesanan belum pernah ditulis ke DB (misal dibuat in-memory pada unit test),
                // sisipkan terlebih dahulu sebagai DRAFT sebelum di-upgrade atomik ke LUNAS.
                if (!cekPesananAda(conn, pesanan.getIdPesanan())) {
                    sisipkanPesananAwalSebagaiDraft(conn, pesanan);
                } else {
                    sinkronkanDetailSaatDraft(conn, pesanan);
                }

                // Langkah atomik 1: Ubah status pesanan dari DRAFT -> LUNAS (tolak jika sudah LUNAS/BATAL!)
                String sqlUpdatePesanan = """
                    UPDATE pesanan
                    SET status = 'LUNAS', kode_diskon = ?
                    WHERE id_pesanan = ? AND status = 'DRAFT'
                    """;
                try (PreparedStatement psUpdate = conn.prepareStatement(sqlUpdatePesanan)) {
                    if (pesanan.getDiskon() == null) {
                        psUpdate.setNull(1, Types.VARCHAR);
                    } else {
                        psUpdate.setString(1, pesanan.getDiskon().getKode());
                    }
                    psUpdate.setString(2, pesanan.getIdPesanan());
                    int barisTerubah = psUpdate.executeUpdate();
                    if (barisTerubah != 1) {
                        throw new IllegalStateException(
                                "Pembayaran ditolak: pesanan " + pesanan.getIdPesanan()
                                        + " sudah diproses sebelumnya atau tidak berstatus DRAFT.");
                    }
                }

                // Langkah atomik 2: Sisipkan rekaman transaksi (UNIQUE(id_pesanan) & PK id_transaksi)
                String sqlInsertTransaksi = """
                    INSERT INTO transaksi (
                        id_transaksi, id_pesanan, waktu_bayar, metode,
                        subtotal, diskon, total, uang_diterima, kembalian, no_referensi
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;
                try (PreparedStatement psTrx = conn.prepareStatement(sqlInsertTransaksi)) {
                    psTrx.setString(1, transaksi.getIdTransaksi());
                    psTrx.setString(2, pesanan.getIdPesanan());
                    psTrx.setString(3, FormatUtil.formatWaktuDb(transaksi.getWaktuBayar()));
                    psTrx.setString(4, transaksi.getMetode());
                    psTrx.setLong(5, transaksi.getSubtotal());
                    psTrx.setLong(6, transaksi.getDiskon());
                    psTrx.setLong(7, transaksi.getTotal());
                    psTrx.setLong(8, transaksi.getUangDiterima());
                    psTrx.setLong(9, transaksi.getKembalian());
                    if (transaksi.getNoReferensi() == null) {
                        psTrx.setNull(10, Types.VARCHAR);
                    } else {
                        psTrx.setString(10, transaksi.getNoReferensi());
                    }
                    psTrx.executeUpdate();
                }

                conn.commit();
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                if (ex instanceof IllegalStateException ise) {
                    throw ise;
                }
                throw new IllegalStateException(
                        "Transaksi pembayaran gagal dan telah di-rollback secara atomik: " + ex.getMessage(), ex);
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Kegagalan koneksi SQLite saat menyimpan pembayaran.", ex);
        }
    }

    public Optional<Pesanan> cariPesananById(String idPesanan) {
        if (idPesanan == null || idPesanan.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = bukaKoneksi()) {
            Map<String, MenuItem> petaMenu = muatPetaMenuObjek(conn);
            Map<String, Diskon> petaDiskon = muatPetaDiskonObjek(conn);
            Map<String, Kasir> petaKasir = muatPetaKasirObjek(conn);
            return muatSatuPesanan(conn, idPesanan.trim(), petaMenu, petaDiskon, petaKasir);
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat pesanan berdasarkan ID.", ex);
        }
    }

    public List<Pesanan> ambilPesananDraftKasir(String idKasir) {
        String sql = """
            SELECT id_pesanan FROM pesanan
            WHERE status = 'DRAFT' AND id_kasir = ?
            ORDER BY waktu DESC
            """;
        return muatDaftarPesananByQuery(sql, ps -> ps.setString(1, idKasir));
    }

    public List<Pesanan> ambilSemuaPesanan() {
        String sql = "SELECT id_pesanan FROM pesanan ORDER BY waktu DESC";
        return muatDaftarPesananByQuery(sql, ps -> {
        });
    }

    public Optional<Transaksi> cariTransaksiByIdPesanan(String idPesanan) {
        if (idPesanan == null || idPesanan.isBlank()) {
            return Optional.empty();
        }
        String sql = """
            SELECT id_transaksi, id_pesanan, waktu_bayar, metode,
                   subtotal, diskon, total, uang_diterima, kembalian, no_referensi
            FROM transaksi WHERE id_pesanan = ?
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idPesanan.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Map<String, MenuItem> petaMenu = muatPetaMenuObjek(conn);
                Map<String, Diskon> petaDiskon = muatPetaDiskonObjek(conn);
                Map<String, Kasir> petaKasir = muatPetaKasirObjek(conn);
                return Optional.of(petakanTransaksi(conn, rs, petaMenu, petaDiskon, petaKasir));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mencari transaksi berdasarkan ID pesanan.", ex);
        }
    }

    public List<Pesanan> ambilPesananBatalPeriode(LocalDate awal, LocalDate akhir) {
        String sql = """
            SELECT id_pesanan FROM pesanan
            WHERE status = 'BATAL' AND date(waktu) BETWEEN date(?) AND date(?)
            ORDER BY waktu DESC
            """;
        return muatDaftarPesananByQuery(sql, ps -> {
            ps.setString(1, awal.toString());
            ps.setString(2, akhir.toString());
        });
    }

    public Optional<Transaksi> cariTransaksiById(String idTransaksi) {
        if (idTransaksi == null || idTransaksi.isBlank()) {
            return Optional.empty();
        }
        String sql = """
            SELECT id_transaksi, id_pesanan, waktu_bayar, metode,
                   subtotal, diskon, total, uang_diterima, kembalian, no_referensi
            FROM transaksi WHERE id_transaksi = ?
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idTransaksi.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Map<String, MenuItem> petaMenu = muatPetaMenuObjek(conn);
                Map<String, Diskon> petaDiskon = muatPetaDiskonObjek(conn);
                Map<String, Kasir> petaKasir = muatPetaKasirObjek(conn);
                return Optional.of(petakanTransaksi(conn, rs, petaMenu, petaDiskon, petaKasir));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal mencari transaksi berdasarkan ID.", ex);
        }
    }

    public List<Transaksi> ambilSemuaTransaksi() {
        String sql = """
            SELECT id_transaksi, id_pesanan, waktu_bayar, metode,
                   subtotal, diskon, total, uang_diterima, kembalian, no_referensi
            FROM transaksi ORDER BY waktu_bayar DESC
            """;
        try (Connection conn = bukaKoneksi();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            Map<String, MenuItem> petaMenu = muatPetaMenuObjek(conn);
            Map<String, Diskon> petaDiskon = muatPetaDiskonObjek(conn);
            Map<String, Kasir> petaKasir = muatPetaKasirObjek(conn);
            List<Transaksi> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(petakanTransaksi(conn, rs, petaMenu, petaDiskon, petaKasir));
            }
            return hasil;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat daftar transaksi.", ex);
        }
    }

    public List<Transaksi> ambilTransaksiPeriode(LocalDate awal, LocalDate akhir) {
        String sql = """
            SELECT id_transaksi, id_pesanan, waktu_bayar, metode,
                   subtotal, diskon, total, uang_diterima, kembalian, no_referensi
            FROM transaksi
            WHERE date(waktu_bayar) BETWEEN date(?) AND date(?)
            ORDER BY waktu_bayar DESC
            """;
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, awal.toString());
            ps.setString(2, akhir.toString());
            try (ResultSet rs = ps.executeQuery()) {
                Map<String, MenuItem> petaMenu = muatPetaMenuObjek(conn);
                Map<String, Diskon> petaDiskon = muatPetaDiskonObjek(conn);
                Map<String, Kasir> petaKasir = muatPetaKasirObjek(conn);
                List<Transaksi> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(petakanTransaksi(conn, rs, petaMenu, petaDiskon, petaKasir));
                }
                return hasil;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat daftar transaksi periode.", ex);
        }
    }

    public int hitungBaris(Connection conn, String namaTabel) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + namaTabel)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // =========================================================================
    // HELPER INTERNAL PEMETAAN & TRANSAKSI DB
    // =========================================================================

    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<Pesanan> muatDaftarPesananByQuery(String sql, StatementBinder binder) {
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            List<String> ids = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getString(1));
                }
            }
            if (ids.isEmpty()) {
                return List.of();
            }
            Map<String, MenuItem> petaMenu = muatPetaMenuObjek(conn);
            Map<String, Diskon> petaDiskon = muatPetaDiskonObjek(conn);
            Map<String, Kasir> petaKasir = muatPetaKasirObjek(conn);
            List<Pesanan> hasil = new ArrayList<>(ids.size());
            for (String id : ids) {
                muatSatuPesanan(conn, id, petaMenu, petaDiskon, petaKasir).ifPresent(hasil::add);
            }
            return hasil;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memuat daftar pesanan.", ex);
        }
    }

    private Optional<Pesanan> muatSatuPesanan(
            Connection conn,
            String idPesanan,
            Map<String, MenuItem> petaMenu,
            Map<String, Diskon> petaDiskon,
            Map<String, Kasir> petaKasir) throws SQLException {
        String sqlPesanan = "SELECT id_pesanan, waktu, id_kasir, kode_diskon, status FROM pesanan WHERE id_pesanan = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlPesanan)) {
            ps.setString(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                LocalDateTime waktu = FormatUtil.parseWaktuDb(rs.getString("waktu"));
                String idKasir = rs.getString("id_kasir");
                String kodeDiskon = rs.getString("kode_diskon");
                String status = rs.getString("status");

                Kasir kasir = petaKasir.get(idKasir);
                if (kasir == null) {
                    throw new IllegalStateException("Data kasir tidak ditemukan untuk ID: " + idKasir);
                }
                Diskon diskon = kodeDiskon == null ? null : petaDiskon.get(kodeDiskon);

                List<DetailPesanan> rincian = new ArrayList<>();
                String sqlDetail = """
                    SELECT id_menu, nama_saat_pesan, harga_saat_pesan, modal_saat_pesan, jumlah
                    FROM detail_pesanan WHERE id_pesanan = ? ORDER BY id_detail ASC
                    """;
                try (PreparedStatement psDet = conn.prepareStatement(sqlDetail)) {
                    psDet.setString(1, idPesanan);
                    try (ResultSet rsDet = psDet.executeQuery()) {
                        while (rsDet.next()) {
                            String idMenu = rsDet.getString("id_menu");
                            MenuItem menu = petaMenu.get(idMenu);
                            rincian.add(new DetailPesanan(
                                    menu,
                                    rsDet.getString("nama_saat_pesan"),
                                    rsDet.getLong("harga_saat_pesan"),
                                    rsDet.getLong("modal_saat_pesan"),
                                    rsDet.getInt("jumlah")));
                        }
                    }
                }
                return Optional.of(new Pesanan(idPesanan, waktu, kasir, rincian, diskon, status));
            }
        }
    }

    private Transaksi petakanTransaksi(
            Connection conn,
            ResultSet rs,
            Map<String, MenuItem> petaMenu,
            Map<String, Diskon> petaDiskon,
            Map<String, Kasir> petaKasir) throws SQLException {
        String idTrx = rs.getString("id_transaksi");
        String idPesanan = rs.getString("id_pesanan");
        Pesanan pesanan = muatSatuPesanan(conn, idPesanan, petaMenu, petaDiskon, petaKasir)
                .orElseThrow(() -> new IllegalStateException("Pesanan tidak ditemukan untuk transaksi " + idTrx));

        return new Transaksi(
                idTrx,
                pesanan,
                FormatUtil.parseWaktuDb(rs.getString("waktu_bayar")),
                rs.getString("metode"),
                rs.getLong("subtotal"),
                rs.getLong("diskon"),
                rs.getLong("total"),
                rs.getLong("uang_diterima"),
                rs.getLong("kembalian"),
                rs.getString("no_referensi"));
    }

    private boolean cekPesananAda(Connection conn, String idPesanan) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM pesanan WHERE id_pesanan = ?")) {
            ps.setString(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void sisipkanPesananAwalSebagaiDraft(Connection conn, Pesanan pesanan) throws SQLException {
        String sql = """
            INSERT INTO pesanan (id_pesanan, waktu, id_kasir, kode_diskon, status)
            VALUES (?, ?, ?, ?, 'DRAFT')
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pesanan.getIdPesanan());
            ps.setString(2, FormatUtil.formatWaktuDb(pesanan.getWaktu()));
            ps.setString(3, pesanan.getKasir().getIdPengguna());
            if (pesanan.getDiskon() == null) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, pesanan.getDiskon().getKode());
            }
            ps.executeUpdate();
        }
        tulisUlangDetailPesanan(conn, pesanan);
    }

    private void sinkronkanDetailSaatDraft(Connection conn, Pesanan pesanan) throws SQLException {
        String cekSql = "SELECT status FROM pesanan WHERE id_pesanan = ?";
        try (PreparedStatement ps = conn.prepareStatement(cekSql)) {
            ps.setString(1, pesanan.getIdPesanan());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && Pesanan.STATUS_DRAFT.equals(rs.getString("status"))) {
                    tulisUlangDetailPesanan(conn, pesanan);
                }
            }
        }
    }

    private void upsertPesananDanDetail(Connection conn, Pesanan pesanan) throws SQLException {
        if (cekPesananAda(conn, pesanan.getIdPesanan())) {
            String cekStatus = "SELECT status FROM pesanan WHERE id_pesanan = ?";
            try (PreparedStatement psCek = conn.prepareStatement(cekStatus)) {
                psCek.setString(1, pesanan.getIdPesanan());
                try (ResultSet rs = psCek.executeQuery()) {
                    if (rs.next() && !Pesanan.STATUS_DRAFT.equals(rs.getString("status"))) {
                        throw new IllegalStateException(
                                "Pesanan " + pesanan.getIdPesanan() + " sudah berstatus " + rs.getString("status")
                                        + " dan tidak dapat dimodifikasi.");
                    }
                }
            }
        }

        String sql = """
            INSERT INTO pesanan (id_pesanan, waktu, id_kasir, kode_diskon, status)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(id_pesanan) DO UPDATE SET
                kode_diskon = excluded.kode_diskon,
                status = excluded.status
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pesanan.getIdPesanan());
            ps.setString(2, FormatUtil.formatWaktuDb(pesanan.getWaktu()));
            ps.setString(3, pesanan.getKasir().getIdPengguna());
            if (pesanan.getDiskon() == null) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, pesanan.getDiskon().getKode());
            }
            ps.setString(5, pesanan.getStatus());
            ps.executeUpdate();
        }
        tulisUlangDetailPesanan(conn, pesanan);
    }

    private void tulisUlangDetailPesanan(Connection conn, Pesanan pesanan) throws SQLException {
        try (PreparedStatement psDel = conn.prepareStatement("DELETE FROM detail_pesanan WHERE id_pesanan = ?")) {
            psDel.setString(1, pesanan.getIdPesanan());
            psDel.executeUpdate();
        }
        if (pesanan.getItem().isEmpty()) {
            return;
        }
        String sqlIns = """
            INSERT INTO detail_pesanan (
                id_pesanan, id_menu, nama_saat_pesan, harga_saat_pesan, modal_saat_pesan, jumlah
            ) VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement psIns = conn.prepareStatement(sqlIns)) {
            for (DetailPesanan detail : pesanan.getItem()) {
                psIns.setString(1, pesanan.getIdPesanan());
                psIns.setString(2, detail.getMenu().getIdMenu());
                psIns.setString(3, detail.getNamaSaatPesan());
                psIns.setLong(4, detail.getHargaSaatPesan());
                psIns.setLong(5, detail.getModalSaatPesan());
                psIns.setInt(6, detail.getJumlah());
                psIns.addBatch();
            }
            psIns.executeBatch();
        }
    }

    private Pengguna petakanPengguna(ResultSet rs) throws SQLException {
        String id = rs.getString("id_pengguna");
        String nama = rs.getString("nama");
        String user = rs.getString("username");
        String hash = rs.getString("password_hash");
        String peran = rs.getString("peran");
        boolean aktif = rs.getInt("aktif") == 1;

        if ("Admin".equals(peran)) {
            return new Admin(id, nama, user, hash, aktif);
        }
        return new Kasir(id, nama, user, hash, aktif);
    }

    private MenuItem petakanMenu(ResultSet rs) throws SQLException {
        String id = rs.getString("id_menu");
        String nama = rs.getString("nama");
        String jenis = rs.getString("jenis");
        String detail = rs.getString("detail_jenis");
        String grup = rs.getString("grup_menu");
        long harga = rs.getLong("harga_rupiah");
        long modal = rs.getLong("harga_modal");
        boolean bestSeller = rs.getInt("best_seller") == 1;
        String gambar = rs.getString("gambar_path");
        boolean tersedia = rs.getInt("tersedia") == 1;

        if ("Makanan".equals(jenis)) {
            return new Makanan(id, nama, harga, modal, grup, detail, bestSeller, gambar, tersedia);
        }
        return new Minuman(id, nama, harga, modal, grup, detail, bestSeller, gambar, tersedia);
    }

    private Diskon petakanDiskon(ResultSet rs) throws SQLException {
        return new Diskon(
                rs.getString("kode"),
                rs.getInt("persentase"),
                rs.getLong("min_subtotal"),
                rs.getInt("aktif") == 1);
    }

    private Map<String, MenuItem> muatPetaMenuObjek(Connection conn) throws SQLException {
        Map<String, MenuItem> peta = new HashMap<>();
        String sql = """
            SELECT id_menu, nama, jenis, detail_jenis, grup_menu,
                   harga_rupiah, harga_modal, best_seller, gambar_path, tersedia
            FROM menu
            """;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                MenuItem item = petakanMenu(rs);
                peta.put(item.getIdMenu(), item);
            }
        }
        return peta;
    }

    private Map<String, Diskon> muatPetaDiskonObjek(Connection conn) throws SQLException {
        Map<String, Diskon> peta = new HashMap<>();
        String sql = "SELECT kode, persentase, min_subtotal, aktif FROM diskon";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Diskon d = petakanDiskon(rs);
                peta.put(d.getKode(), d);
            }
        }
        return peta;
    }

    private Map<String, Kasir> muatPetaKasirObjek(Connection conn) throws SQLException {
        Map<String, Kasir> peta = new HashMap<>();
        String sql = "SELECT id_pengguna, nama, username, password_hash, peran, aktif FROM pengguna";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String id = rs.getString("id_pengguna");
                peta.put(id, new Kasir(
                        id,
                        rs.getString("nama"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getInt("aktif") == 1));
            }
        }
        return peta;
    }

    private void pastikanDirektoriAda() {
        Path parent = dbFilePath.toAbsolutePath().getParent();
        if (parent != null && !Files.exists(parent)) {
            try {
                Files.createDirectories(parent);
            } catch (IOException ex) {
                throw new IllegalStateException("Gagal membuat folder database: " + parent, ex);
            }
        }
    }

    // =========================================================================
    // SKEMA 6 TABEL & SEEDING DATA AWAL
    // =========================================================================

    private void buatSkemaTabel(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS pengguna (
                    id_pengguna TEXT PRIMARY KEY,
                    nama TEXT NOT NULL,
                    username TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL,
                    peran TEXT NOT NULL CHECK (peran IN ('Admin', 'Kasir')),
                    aktif INTEGER NOT NULL DEFAULT 1
                );
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS menu (
                    id_menu TEXT PRIMARY KEY,
                    nama TEXT NOT NULL,
                    jenis TEXT NOT NULL CHECK (jenis IN ('Makanan', 'Minuman')),
                    detail_jenis TEXT NOT NULL,
                    grup_menu TEXT NOT NULL CHECK (grup_menu IN ('Makanan', 'Coffee', 'Non-Coffee', 'Side Dish')),
                    harga_rupiah INTEGER NOT NULL CHECK (harga_rupiah > 0),
                    harga_modal INTEGER NOT NULL CHECK (harga_modal >= 0),
                    best_seller INTEGER NOT NULL DEFAULT 0,
                    gambar_path TEXT,
                    tersedia INTEGER NOT NULL DEFAULT 1
                );
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS diskon (
                    kode TEXT PRIMARY KEY,
                    persentase INTEGER NOT NULL CHECK (persentase BETWEEN 0 AND 100),
                    min_subtotal INTEGER NOT NULL CHECK (min_subtotal >= 0),
                    aktif INTEGER NOT NULL DEFAULT 1
                );
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS pesanan (
                    id_pesanan TEXT PRIMARY KEY,
                    waktu TEXT NOT NULL,
                    id_kasir TEXT NOT NULL REFERENCES pengguna(id_pengguna),
                    kode_diskon TEXT REFERENCES diskon(kode),
                    status TEXT NOT NULL CHECK (status IN ('DRAFT', 'LUNAS', 'BATAL'))
                );
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS detail_pesanan (
                    id_detail INTEGER PRIMARY KEY AUTOINCREMENT,
                    id_pesanan TEXT NOT NULL REFERENCES pesanan(id_pesanan) ON DELETE CASCADE,
                    id_menu TEXT NOT NULL REFERENCES menu(id_menu),
                    nama_saat_pesan TEXT NOT NULL,
                    harga_saat_pesan INTEGER NOT NULL,
                    modal_saat_pesan INTEGER NOT NULL,
                    jumlah INTEGER NOT NULL CHECK (jumlah > 0)
                );
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS transaksi (
                    id_transaksi TEXT PRIMARY KEY,
                    id_pesanan TEXT UNIQUE NOT NULL REFERENCES pesanan(id_pesanan),
                    waktu_bayar TEXT NOT NULL,
                    metode TEXT NOT NULL,
                    subtotal INTEGER NOT NULL,
                    diskon INTEGER NOT NULL,
                    total INTEGER NOT NULL,
                    uang_diterima INTEGER NOT NULL,
                    kembalian INTEGER NOT NULL,
                    no_referensi TEXT
                );
                """);
        }
    }

    private void seedDataAwalJikaKosong(Connection conn) throws SQLException {
        if (hitungBaris(conn, "pengguna") == 0) {
            seedPengguna(conn);
        }
        pastikanAkunKasirTambahanAda(conn);
        if (hitungBaris(conn, "menu") == 0) {
            seedMenu(conn);
        }
        if (hitungBaris(conn, "diskon") == 0) {
            seedDiskon(conn);
        }
        if (hitungBaris(conn, "pesanan") == 0 && hitungBaris(conn, "transaksi") == 0) {
            seedTransaksiDemo(conn);
        }
    }

    private void pastikanAkunKasirTambahanAda(Connection conn) throws SQLException {
        pastikanPenggunaAda(conn, "USR-KSR-02", "Ilman Dewantara", "ilman", "kasir123", "Kasir", 1);
        pastikanPenggunaAda(conn, "USR-KSR-03", "Isya", "isya", "kasir123", "Kasir", 1);
        pastikanPenggunaAda(conn, "USR-KSR-04", "Fikri Firdaus", "fikri", "kasir123", "Kasir", 1);
        pastikanPenggunaAda(conn, "USR-KSR-05", "Dimas Amanullah", "dimas", "kasir123", "Kasir", 1);
        pastikanPenggunaAda(conn, "USR-KSR-06", "Ihsan Luthfi", "ihsan", "kasir123", "Kasir", 1);
    }

    private void pastikanPenggunaAda(
            Connection conn,
            String idPengguna,
            String nama,
            String username,
            String plainPassword,
            String peran,
            int aktif) throws SQLException {
        String sqlCek = "SELECT 1 FROM pengguna WHERE LOWER(username) = LOWER(?) OR id_pengguna = ?";
        try (PreparedStatement psCek = conn.prepareStatement(sqlCek)) {
            psCek.setString(1, username);
            psCek.setString(2, idPengguna);
            try (ResultSet rs = psCek.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }

        String sqlInsert = """
            INSERT OR IGNORE INTO pengguna (id_pengguna, nama, username, password_hash, peran, aktif)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
            ps.setString(1, idPengguna);
            ps.setString(2, nama);
            ps.setString(3, username);
            ps.setString(4, PasswordUtil.hashPassword(plainPassword));
            ps.setString(5, peran);
            ps.setInt(6, aktif);
            ps.executeUpdate();
        }
    }

    private void seedPengguna(Connection conn) throws SQLException {
        String sql = """
            INSERT INTO pengguna (id_pengguna, nama, username, password_hash, peran, aktif)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            tambahPengguna(ps, "USR-01", "Manajer Jemu", "admin", "admin123", "Admin", 1);
            tambahPengguna(ps, "USR-02", "Raka Pratama", "kasir", "kasir123", "Kasir", 1);
            tambahPengguna(ps, "USR-03", "Sinta Dewi", "kasir_nonaktif", "kasir123", "Kasir", 0);
            ps.executeBatch();
        }
    }

    private void tambahPengguna(
            PreparedStatement ps,
            String id,
            String nama,
            String username,
            String plainPassword,
            String peran,
            int aktif) throws SQLException {
        ps.setString(1, id);
        ps.setString(2, nama);
        ps.setString(3, username);
        ps.setString(4, PasswordUtil.hashPassword(plainPassword));
        ps.setString(5, peran);
        ps.setInt(6, aktif);
        ps.addBatch();
    }

    private void seedMenu(Connection conn) throws SQLException {
        String sql = """
            INSERT INTO menu (
                id_menu, nama, jenis, detail_jenis, grup_menu,
                harga_rupiah, harga_modal, best_seller, gambar_path, tersedia
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // Makanan
            tambahMenu(ps, "MNU-01", "Nasi Goreng", "Makanan", "Hidangan Utama", "Makanan", 25_000, 12_000, 0, "/images/menu/mnu_01.jpg", 1);
            tambahMenu(ps, "MNU-02", "Rice Bowl Ayam", "Makanan", "Hidangan Utama", "Makanan", 28_000, 13_500, 1, "/images/menu/mnu_02.jpg", 1);
            tambahMenu(ps, "MNU-03", "Rice Bowl Sapi", "Makanan", "Hidangan Utama", "Makanan", 34_000, 17_000, 0, "/images/menu/mnu_03.jpg", 1);
            tambahMenu(ps, "MNU-04", "Mie Goreng", "Makanan", "Hidangan Utama", "Makanan", 22_000, 10_000, 0, "/images/menu/mnu_04.jpg", 1);
            tambahMenu(ps, "MNU-05", "Spaghetti", "Makanan", "Hidangan Utama", "Makanan", 30_000, 14_000, 0, "/images/menu/mnu_05.jpg", 1);

            // Coffee
            tambahMenu(ps, "MNU-06", "Caramel Macchiato", "Minuman", "Dingin", "Coffee", 28_000, 11_000, 0, "/images/menu/mnu_06.jpg", 1);
            tambahMenu(ps, "MNU-07", "Coffee Latte", "Minuman", "Panas", "Coffee", 24_000, 9_500, 0, "/images/menu/mnu_07.jpg", 1);
            tambahMenu(ps, "MNU-08", "Americano", "Minuman", "Dingin", "Coffee", 20_000, 7_000, 0, "/images/menu/mnu_08.jpg", 1);
            tambahMenu(ps, "MNU-09", "Coffee Jemu", "Minuman", "Dingin", "Coffee", 26_000, 10_000, 1, "/images/menu/mnu_09.jpg", 1);
            tambahMenu(ps, "MNU-10", "Butterscotch", "Minuman", "Dingin", "Coffee", 29_000, 11_500, 1, "/images/menu/mnu_10.jpg", 1);

            // Non-Coffee
            tambahMenu(ps, "MNU-11", "Matcha Latte", "Minuman", "Dingin", "Non-Coffee", 27_000, 11_000, 1, "/images/menu/mnu_11.jpg", 1);
            tambahMenu(ps, "MNU-12", "Strawberry Milkshake", "Minuman", "Dingin", "Non-Coffee", 26_000, 10_500, 0, "/images/menu/mnu_12.jpg", 1);
            tambahMenu(ps, "MNU-13", "Coklat Mint", "Minuman", "Dingin", "Non-Coffee", 25_000, 10_000, 0, "/images/menu/mnu_13.jpg", 1);
            tambahMenu(ps, "MNU-14", "Susu Jemu", "Minuman", "Dingin", "Non-Coffee", 23_000, 9_000, 0, "/images/menu/mnu_14.jpg", 1);
            tambahMenu(ps, "MNU-15", "Teh", "Minuman", "Panas", "Non-Coffee", 15_000, 4_500, 0, "/images/menu/mnu_15.jpg", 1);
            tambahMenu(ps, "MNU-16", "Melon Squeeze", "Minuman", "Dingin", "Non-Coffee", 22_000, 8_500, 0, "/images/menu/mnu_16.jpg", 1);

            // Side Dish
            tambahMenu(ps, "MNU-17", "Dimsum", "Makanan", "Camilan", "Side Dish", 20_000, 9_500, 0, "/images/menu/mnu_17.jpg", 1);
            tambahMenu(ps, "MNU-18", "Siomay", "Makanan", "Camilan", "Side Dish", 18_000, 8_500, 0, "/images/menu/mnu_18.jpg", 1);
            tambahMenu(ps, "MNU-19", "Cireng Rujak", "Makanan", "Camilan", "Side Dish", 16_000, 6_500, 1, "/images/menu/mnu_19.jpg", 1);
            tambahMenu(ps, "MNU-20", "Mix Platter", "Makanan", "Camilan", "Side Dish", 32_000, 15_000, 0, "/images/menu/mnu_20.jpg", 1);

            ps.executeBatch();
        }
    }

    private void tambahMenu(
            PreparedStatement ps,
            String idMenu,
            String nama,
            String jenis,
            String detailJenis,
            String grupMenu,
            int hargaRupiah,
            int hargaModal,
            int bestSeller,
            String gambarPath,
            int tersedia) throws SQLException {
        ps.setString(1, idMenu);
        ps.setString(2, nama);
        ps.setString(3, jenis);
        ps.setString(4, detailJenis);
        ps.setString(5, grupMenu);
        ps.setInt(6, hargaRupiah);
        ps.setInt(7, hargaModal);
        ps.setInt(8, bestSeller);
        ps.setString(9, gambarPath);
        ps.setInt(10, tersedia);
        ps.addBatch();
    }

    private void seedDiskon(Connection conn) throws SQLException {
        String sql = "INSERT INTO diskon (kode, persentase, min_subtotal, aktif) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            tambahDiskon(ps, "HEMAT10", 10, 50_000, 1);
            tambahDiskon(ps, "JEMU15", 15, 80_000, 1);
            tambahDiskon(ps, "PROMO20", 20, 120_000, 0);
            ps.executeBatch();
        }
    }

    private void tambahDiskon(PreparedStatement ps, String kode, int persentase, int minSubtotal, int aktif)
            throws SQLException {
        ps.setString(1, kode);
        ps.setInt(2, persentase);
        ps.setInt(3, minSubtotal);
        ps.setInt(4, aktif);
        ps.addBatch();
    }

    private void seedTransaksiDemo(Connection conn) throws SQLException {
        Map<String, MenuSnapshot> petaMenu = muatSnapshotMenu(conn);
        Map<String, DiskonSnapshot> petaDiskon = muatSnapshotDiskon(conn);

        LocalDate hariIni = LocalDate.now();
        LocalTime jamSekarang = LocalTime.now();

        LocalDateTime waktuHariIni1 = waktuAmanHariIni(hariIni, jamSekarang, 4, 240);
        LocalDateTime waktuHariIni2 = waktuAmanHariIni(hariIni, jamSekarang, 3, 165);
        LocalDateTime waktuHariIni3 = waktuAmanHariIni(hariIni, jamSekarang, 2, 95);
        LocalDateTime waktuHariIniBatal = waktuAmanHariIni(hariIni, jamSekarang, 2, 60);
        LocalDateTime waktuHariIniDraft = waktuAmanHariIni(hariIni, jamSekarang, 1, 15);

        // --- A. HARI INI (3 LUNAS + 1 BATAL + 1 DRAFT) ---
        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-01", "TRX-DEMO-01", waktuHariIni1, "USR-02", "JEMU15",
                List.of(
                        new ItemSeed("MNU-09", 2),
                        new ItemSeed("MNU-02", 2),
                        new ItemSeed("MNU-19", 2)
                ),
                PembayaranQRIS.METODE_SIMULASI_QRIS, 0, "QRIS-JEMU-0001");

        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-02", "TRX-DEMO-02", waktuHariIni2, "USR-02", "HEMAT10",
                List.of(
                        new ItemSeed("MNU-10", 2),
                        new ItemSeed("MNU-11", 1),
                        new ItemSeed("MNU-17", 1)
                ),
                "Tunai", 100_000, null);

        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-03", "TRX-DEMO-03", waktuHariIni3, "USR-02", null,
                List.of(
                        new ItemSeed("MNU-09", 2),
                        new ItemSeed("MNU-07", 1)
                ),
                "Tunai", 100_000, null);

        simpanSeedNonLunas(conn, petaMenu,
                "PSN-DEMO-04", waktuHariIniBatal, "USR-02", null, "BATAL",
                List.of(
                        new ItemSeed("MNU-03", 1),
                        new ItemSeed("MNU-12", 1)
                ));

        simpanSeedNonLunas(conn, petaMenu,
                "PSN-DRAFT-01", waktuHariIniDraft, "USR-02", null, "DRAFT",
                List.of(
                        new ItemSeed("MNU-01", 2),
                        new ItemSeed("MNU-08", 1)
                ));

        // --- B. 3-6 HARI LALU (4 LUNAS + 1 BATAL) ---
        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-05", "TRX-DEMO-04", hariIni.minusDays(3).atTime(11, 20, 15), "USR-02", "JEMU15",
                List.of(
                        new ItemSeed("MNU-02", 2),
                        new ItemSeed("MNU-10", 2),
                        new ItemSeed("MNU-19", 2)
                ),
                PembayaranQRIS.METODE_SIMULASI_QRIS, 0, "QRIS-JEMU-0002");

        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-06", "TRX-DEMO-05", hariIni.minusDays(4).atTime(15, 45, 30), "USR-02", "HEMAT10",
                List.of(
                        new ItemSeed("MNU-11", 3),
                        new ItemSeed("MNU-04", 1)
                ),
                "Tunai", 100_000, null);

        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-07", "TRX-DEMO-06", hariIni.minusDays(5).atTime(18, 10, 0), "USR-02", null,
                List.of(
                        new ItemSeed("MNU-09", 2),
                        new ItemSeed("MNU-20", 1),
                        new ItemSeed("MNU-15", 1)
                ),
                PembayaranQRIS.METODE_SIMULASI_QRIS, 0, "QRIS-JEMU-0003");

        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-08", "TRX-DEMO-07", hariIni.minusDays(6).atTime(13, 5, 42), "USR-02", "HEMAT10",
                List.of(
                        new ItemSeed("MNU-02", 2),
                        new ItemSeed("MNU-06", 1),
                        new ItemSeed("MNU-19", 2)
                ),
                "Tunai", 120_000, null);

        simpanSeedNonLunas(conn, petaMenu,
                "PSN-DEMO-09", hariIni.minusDays(5).atTime(19, 30, 0), "USR-02", null, "BATAL",
                List.of(
                        new ItemSeed("MNU-08", 2)
                ));

        // --- C. 12-25 HARI LALU (3 LUNAS) ---
        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-10", "TRX-DEMO-08", hariIni.minusDays(13).atTime(14, 15, 10), "USR-02", "JEMU15",
                List.of(
                        new ItemSeed("MNU-10", 3),
                        new ItemSeed("MNU-11", 2),
                        new ItemSeed("MNU-01", 1)
                ),
                PembayaranQRIS.METODE_SIMULASI_QRIS, 0, "QRIS-JEMU-0004");

        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-11", "TRX-DEMO-09", hariIni.minusDays(18).atTime(16, 50, 25), "USR-02", "HEMAT10",
                List.of(
                        new ItemSeed("MNU-09", 3),
                        new ItemSeed("MNU-19", 2),
                        new ItemSeed("MNU-14", 1)
                ),
                "Tunai", 150_000, null);

        simpanSeedLunas(conn, petaMenu, petaDiskon,
                "PSN-DEMO-12", "TRX-DEMO-10", hariIni.minusDays(23).atTime(19, 25, 0), "USR-02", "JEMU15",
                List.of(
                        new ItemSeed("MNU-02", 2),
                        new ItemSeed("MNU-03", 1),
                        new ItemSeed("MNU-12", 1),
                        new ItemSeed("MNU-08", 1)
                ),
                "Tunai", 150_000, null);
    }

    private LocalDateTime waktuAmanHariIni(
            LocalDate hariIni,
            LocalTime jamSekarang,
            int fallbackMenitSetelahTengahMalam,
            int menitMundurNormal) {
        int detikSekarang = jamSekarang.toSecondOfDay();
        int detikMundur = menitMundurNormal * 60;
        if (detikSekarang > detikMundur + 300) {
            return LocalDateTime.of(hariIni, jamSekarang.minusSeconds(detikMundur).withNano(0));
        }
        int detikAman = Math.min(Math.max(60, fallbackMenitSetelahTengahMalam * 60), Math.max(60, detikSekarang - 30));
        return LocalDateTime.of(hariIni, LocalTime.ofSecondOfDay(Math.max(0, detikAman)));
    }

    private void simpanSeedNonLunas(
            Connection conn,
            Map<String, MenuSnapshot> petaMenu,
            String idPesanan,
            LocalDateTime waktu,
            String idKasir,
            String kodeDiskon,
            String status,
            List<ItemSeed> items) throws SQLException {
        String sqlPesanan = """
            INSERT INTO pesanan (id_pesanan, waktu, id_kasir, kode_diskon, status)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sqlPesanan)) {
            ps.setString(1, idPesanan);
            ps.setString(2, FormatUtil.formatWaktuDb(waktu));
            ps.setString(3, idKasir);
            if (kodeDiskon == null) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, kodeDiskon);
            }
            ps.setString(5, status);
            ps.executeUpdate();
        }
        simpanDetailSeed(conn, petaMenu, idPesanan, items);
    }

    private void simpanSeedLunas(
            Connection conn,
            Map<String, MenuSnapshot> petaMenu,
            Map<String, DiskonSnapshot> petaDiskon,
            String idPesanan,
            String idTransaksi,
            LocalDateTime waktu,
            String idKasir,
            String kodeDiskon,
            List<ItemSeed> items,
            String metode,
            int uangTunaiDiterima,
            String noReferensi) throws SQLException {
        simpanSeedNonLunas(conn, petaMenu, idPesanan, waktu, idKasir, kodeDiskon, "LUNAS", items);

        int subtotal = 0;
        for (ItemSeed item : items) {
            MenuSnapshot m = petaMenu.get(item.idMenu());
            subtotal += m.hargaRupiah() * item.jumlah();
        }

        int nominalDiskon = 0;
        if (kodeDiskon != null) {
            DiskonSnapshot d = petaDiskon.get(kodeDiskon);
            if (d != null && d.aktif() == 1 && subtotal >= d.minSubtotal()) {
                nominalDiskon = (subtotal * d.persentase()) / 100;
            }
        }

        int total = subtotal - nominalDiskon;
        int uangDiterima = PembayaranQRIS.METODE_SIMULASI_QRIS.equalsIgnoreCase(metode)
                ? total
                : Math.max(total, uangTunaiDiterima);
        int kembalian = uangDiterima - total;

        String sqlTrx = """
            INSERT INTO transaksi (
                id_transaksi, id_pesanan, waktu_bayar, metode,
                subtotal, diskon, total, uang_diterima, kembalian, no_referensi
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sqlTrx)) {
            ps.setString(1, idTransaksi);
            ps.setString(2, idPesanan);
            ps.setString(3, FormatUtil.formatWaktuDb(waktu.plusMinutes(2)));
            ps.setString(4, metode);
            ps.setInt(5, subtotal);
            ps.setInt(6, nominalDiskon);
            ps.setInt(7, total);
            ps.setInt(8, uangDiterima);
            ps.setInt(9, kembalian);
            if (noReferensi == null) {
                ps.setNull(10, Types.VARCHAR);
            } else {
                ps.setString(10, noReferensi);
            }
            ps.executeUpdate();
        }
    }

    private void simpanDetailSeed(
            Connection conn,
            Map<String, MenuSnapshot> petaMenu,
            String idPesanan,
            List<ItemSeed> items) throws SQLException {
        String sqlDetail = """
            INSERT INTO detail_pesanan (
                id_pesanan, id_menu, nama_saat_pesan, harga_saat_pesan, modal_saat_pesan, jumlah
            ) VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sqlDetail)) {
            for (ItemSeed item : items) {
                MenuSnapshot menu = petaMenu.get(item.idMenu());
                if (menu == null) {
                    throw new IllegalStateException("Menu tidak ditemukan saat seeding: " + item.idMenu());
                }
                ps.setString(1, idPesanan);
                ps.setString(2, item.idMenu());
                ps.setString(3, menu.nama());
                ps.setInt(4, menu.hargaRupiah());
                ps.setInt(5, menu.hargaModal());
                ps.setInt(6, item.jumlah());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private Map<String, MenuSnapshot> muatSnapshotMenu(Connection conn) throws SQLException {
        Map<String, MenuSnapshot> map = new HashMap<>();
        String sql = "SELECT id_menu, nama, harga_rupiah, harga_modal FROM menu";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String id = rs.getString("id_menu");
                map.put(id, new MenuSnapshot(
                        id,
                        rs.getString("nama"),
                        rs.getInt("harga_rupiah"),
                        rs.getInt("harga_modal")
                ));
            }
        }
        return map;
    }

    private Map<String, DiskonSnapshot> muatSnapshotDiskon(Connection conn) throws SQLException {
        Map<String, DiskonSnapshot> map = new HashMap<>();
        String sql = "SELECT kode, persentase, min_subtotal, aktif FROM diskon";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String kode = rs.getString("kode");
                map.put(kode, new DiskonSnapshot(
                        kode,
                        rs.getInt("persentase"),
                        rs.getInt("min_subtotal"),
                        rs.getInt("aktif")
                ));
            }
        }
        return map;
    }

    private record MenuSnapshot(String idMenu, String nama, int hargaRupiah, int hargaModal) {
    }

    private record DiskonSnapshot(String kode, int persentase, int minSubtotal, int aktif) {
    }

    private record ItemSeed(String idMenu, int jumlah) {
    }
}
