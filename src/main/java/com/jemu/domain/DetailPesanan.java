package com.jemu.domain;

import com.jemu.util.FormatUtil;

/**
 * Baris rincian item pada {@link Pesanan} yang menyimpan snapshot nama, harga jual, dan harga modal
 * pada saat pemesanan agar histori transaksi kebal terhadap perubahan harga menu di masa depan.
 */
public class DetailPesanan {

    private MenuItem menu;
    private String namaSaatPesan;
    private long hargaSaatPesan;
    private long modalSaatPesan;
    private int jumlah;

    public DetailPesanan(MenuItem menu, int jumlah) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        validasiJumlah(jumlah);
        this.menu = menu;
        this.namaSaatPesan = menu.getNama();
        this.hargaSaatPesan = menu.getHargaRupiah();
        this.modalSaatPesan = menu.getHargaModal();
        this.jumlah = jumlah;
    }

    public DetailPesanan(
            MenuItem menu,
            String namaSaatPesan,
            long hargaSaatPesan,
            long modalSaatPesan,
            int jumlah) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        if (namaSaatPesan == null || namaSaatPesan.isBlank()) {
            throw new IllegalArgumentException("Nama snapshot saat pesan wajib diisi.");
        }
        if (hargaSaatPesan <= 0) {
            throw new IllegalArgumentException("Harga saat pesan harus > 0.");
        }
        if (modalSaatPesan < 0) {
            throw new IllegalArgumentException("Modal saat pesan tidak boleh negatif.");
        }
        validasiJumlah(jumlah);

        this.menu = menu;
        this.namaSaatPesan = namaSaatPesan.trim();
        this.hargaSaatPesan = hargaSaatPesan;
        this.modalSaatPesan = modalSaatPesan;
        this.jumlah = jumlah;
    }

    public long getSubtotal() {
        return hargaSaatPesan * jumlah;
    }

    public long getTotalModal() {
        return modalSaatPesan * jumlah;
    }

    public void ubahJumlah(int jumlahBaru) {
        validasiJumlah(jumlahBaru);
        this.jumlah = jumlahBaru;
    }

    public String getRingkasan() {
        return String.format("%s x%d (%s)", namaSaatPesan, jumlah, FormatUtil.formatRupiah(getSubtotal()));
    }

    public MenuItem getMenu() {
        return menu;
    }

    public String getNamaSaatPesan() {
        return namaSaatPesan;
    }

    public long getHargaSaatPesan() {
        return hargaSaatPesan;
    }

    public long getModalSaatPesan() {
        return modalSaatPesan;
    }

    public int getJumlah() {
        return jumlah;
    }

    private static void validasiJumlah(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah item harus lebih besar dari 0.");
        }
    }
}
