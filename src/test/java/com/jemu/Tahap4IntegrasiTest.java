package com.jemu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jemu.domain.MenuItem;
import com.jemu.domain.Pesanan;
import com.jemu.service.SistemKafe;
import com.jemu.storage.Penyimpanan;
import com.jemu.ui.components.ImageBox;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import javax.swing.ImageIcon;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pengujian verifikasi akhir Tahap 4: pemuatan cache ImageBox untuk seluruh 20 menu,
 * kueri riwayat pesanan Kasir, serta kepatuhan aturan bersih Login & Kasir UI.
 */
class Tahap4IntegrasiTest {

    @TempDir
    Path tempDir;

    @Test
    void imageBoxHarusMemuatDanMengCacheSeluruhDuaPuluhFotoMenuTanpaException() {
        Penyimpanan p = new Penyimpanan(tempDir.resolve("uji_tahap4.db").toString());
        SistemKafe sistem = new SistemKafe(p);
        sistem.login("kasir", "kasir123");

        List<MenuItem> menuTersedia = sistem.ambilMenuTersedia();
        assertEquals(20, menuTersedia.size());

        for (MenuItem m : menuTersedia) {
            BufferedImage img = ImageBox.muatGambarTerCache(m.getGambarPath());
            assertNotNull(img, "Gagal memuat gambar untuk menu " + m.getIdMenu() + ": " + m.getGambarPath());
            assertTrue(img.getWidth() > 0 && img.getHeight() > 0);

            ImageIcon thumb = ImageBox.buatThumbnailIcon(m.getGambarPath(), m.getNama(), 38, 38, 10);
            assertNotNull(thumb);
            assertEquals(38, thumb.getIconWidth());
        }

        // Pastikan kueri riwayat pesanan lengkap memuat DRAFT + LUNAS + BATAL (13 pesanan awal)
        List<Pesanan> semuaRiwayat = sistem.ambilSemuaPesananRiwayat();
        assertEquals(13, semuaRiwayat.size());
        assertTrue(sistem.cariTransaksiUntukPesanan("PSN-DEMO-01").isPresent());
    }

    @Test
    void kodeSumberAntarmukaHarusMematuhiAturanBersihProduksi() throws Exception {
        String loginSrc = Files.readString(
                Paths.get("src/main/java/com/jemu/ui/LoginPanel.java"), StandardCharsets.UTF_8);
        assertFalse(loginSrc.contains("admin123"), "LoginPanel tidak boleh menampilkan kredensial demo admin123");
        assertFalse(loginSrc.contains("kasir123"), "LoginPanel tidak boleh menampilkan kredensial demo kasir123");

        String kasirDashSrc = Files.readString(
                Paths.get("src/main/java/com/jemu/ui/kasir/KasirDashboardPanel.java"), StandardCharsets.UTF_8);
        assertFalse(kasirDashSrc.contains("Pesan Cepat"), "KasirDashboardPanel tidak boleh memuat seksi Pesan Cepat");

        String kasirShellSrc = Files.readString(
                Paths.get("src/main/java/com/jemu/ui/kasir/KasirShellPanel.java"), StandardCharsets.UTF_8);
        assertFalse(kasirShellSrc.contains("new JLabel(\"Point of Sale\")"),
                "Topbar KasirShellPanel tidak boleh menampilkan label Point of Sale di samping logo");
    }
}
