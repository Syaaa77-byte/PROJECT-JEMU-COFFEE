package com.jemu.domain;

/**
 * Subkelas {@link MenuItem} untuk menu bertipe Makanan (Hidangan Utama maupun Side Dish/Camilan).
 */
public class Makanan extends MenuItem {

    private String kategori;

    public Makanan(
            String idMenu,
            String nama,
            long hargaRupiah,
            long hargaModal,
            String grupMenu,
            String kategori,
            boolean bestSeller,
            String gambarPath,
            boolean tersedia) {
        super(idMenu, nama, hargaRupiah, hargaModal, grupMenu, bestSeller, gambarPath, tersedia);
        validasiKategori(kategori);
        this.kategori = kategori.trim();
    }

    public Makanan(
            String idMenu,
            String nama,
            long hargaRupiah,
            long hargaModal,
            String grupMenu,
            String kategori) {
        this(idMenu, nama, hargaRupiah, hargaModal, grupMenu, kategori, false, null, true);
    }

    public String getKategori() {
        return kategori;
    }

    public void ubahKategori(String kategoriBaru) {
        validasiKategori(kategoriBaru);
        this.kategori = kategoriBaru.trim();
    }

    @Override
    public String getJenis() {
        return "Makanan";
    }

    @Override
    public String getDetail() {
        return kategori;
    }

    private static void validasiKategori(String kategori) {
        if (kategori == null || kategori.isBlank()) {
            throw new IllegalArgumentException("Kategori makanan wajib diisi.");
        }
    }
}
