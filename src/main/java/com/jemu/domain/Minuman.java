package com.jemu.domain;

/**
 * Subkelas {@link MenuItem} untuk menu bertipe Minuman (Coffee maupun Non-Coffee, Dingin/Panas).
 */
public class Minuman extends MenuItem {

    private String penyajian;

    public Minuman(
            String idMenu,
            String nama,
            long hargaRupiah,
            long hargaModal,
            String grupMenu,
            String penyajian,
            boolean bestSeller,
            String gambarPath,
            boolean tersedia) {
        super(idMenu, nama, hargaRupiah, hargaModal, grupMenu, bestSeller, gambarPath, tersedia);
        validasiPenyajian(penyajian);
        this.penyajian = penyajian.trim();
    }

    public Minuman(
            String idMenu,
            String nama,
            long hargaRupiah,
            long hargaModal,
            String grupMenu,
            String penyajian) {
        this(idMenu, nama, hargaRupiah, hargaModal, grupMenu, penyajian, false, null, true);
    }

    public String getPenyajian() {
        return penyajian;
    }

    public void ubahPenyajian(String penyajianBaru) {
        validasiPenyajian(penyajianBaru);
        this.penyajian = penyajianBaru.trim();
    }

    @Override
    public String getJenis() {
        return "Minuman";
    }

    @Override
    public String getDetail() {
        return penyajian;
    }

    private static void validasiPenyajian(String penyajian) {
        if (penyajian == null || penyajian.isBlank()) {
            throw new IllegalArgumentException("Penyajian minuman (Dingin/Panas) wajib diisi.");
        }
    }
}
