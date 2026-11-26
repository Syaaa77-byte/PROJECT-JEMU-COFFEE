package com.jemu.domain;

import java.util.Objects;
import java.util.Set;

/**
 * Kelas abstrak untuk item menu di jemu COFFEE (induk dari {@link Makanan} dan {@link Minuman}).
 */
public abstract class MenuItem {

    public static final Set<String> GRUP_VALID = Set.of("Makanan", "Coffee", "Non-Coffee", "Side Dish");

    private String idMenu;
    private String nama;
    private long hargaRupiah;
    private long hargaModal;
    private String grupMenu;
    private boolean bestSeller;
    private String gambarPath;
    private boolean tersedia;

    protected MenuItem(
            String idMenu,
            String nama,
            long hargaRupiah,
            long hargaModal,
            String grupMenu,
            boolean bestSeller,
            String gambarPath,
            boolean tersedia) {
        if (idMenu == null || idMenu.isBlank()) {
            throw new IllegalArgumentException("ID menu wajib diisi.");
        }
        validasiNamaDanHarga(nama, hargaRupiah);
        validasiHargaModal(hargaModal);
        validasiGrupMenu(grupMenu);

        this.idMenu = idMenu.trim();
        this.nama = nama.trim();
        this.hargaRupiah = hargaRupiah;
        this.hargaModal = hargaModal;
        this.grupMenu = grupMenu.trim();
        this.bestSeller = bestSeller;
        this.gambarPath = gambarPath;
        this.tersedia = tersedia;
    }

    public final void ubahInfo(String nama, long harga) {
        validasiNamaDanHarga(nama, harga);
        this.nama = nama.trim();
        this.hargaRupiah = harga;
    }

    public void ubahHargaModal(long hargaModal) {
        validasiHargaModal(hargaModal);
        this.hargaModal = hargaModal;
    }

    public void ubahGrupMenu(String grupMenu) {
        validasiGrupMenu(grupMenu);
        this.grupMenu = grupMenu.trim();
    }

    public void setBestSeller(boolean bestSeller) {
        this.bestSeller = bestSeller;
    }

    public void setGambarPath(String gambarPath) {
        this.gambarPath = gambarPath;
    }

    public void setTersedia(boolean tersedia) {
        this.tersedia = tersedia;
    }

    public String getIdMenu() {
        return idMenu;
    }

    public String getNama() {
        return nama;
    }

    public long getHargaRupiah() {
        return hargaRupiah;
    }

    public long getHargaModal() {
        return hargaModal;
    }

    public String getGrupMenu() {
        return grupMenu;
    }

    public boolean isBestSeller() {
        return bestSeller;
    }

    public String getGambarPath() {
        return gambarPath;
    }

    public boolean isTersedia() {
        return tersedia;
    }

    public long hitungMarginUnit() {
        return hargaRupiah - hargaModal;
    }

    public abstract String getJenis();

    public abstract String getDetail();

    private static void validasiNamaDanHarga(String nama, long harga) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama menu tidak boleh kosong.");
        }
        if (harga <= 0) {
            throw new IllegalArgumentException("Harga menu harus lebih besar dari 0.");
        }
    }

    private static void validasiHargaModal(long hargaModal) {
        if (hargaModal < 0) {
            throw new IllegalArgumentException("Harga modal tidak boleh negatif.");
        }
    }

    private static void validasiGrupMenu(String grupMenu) {
        if (grupMenu == null || !GRUP_VALID.contains(grupMenu.trim())) {
            throw new IllegalArgumentException("Grup menu tidak valid: " + grupMenu);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MenuItem menuItem)) {
            return false;
        }
        return Objects.equals(idMenu, menuItem.idMenu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idMenu);
    }
}
