package com.jemu.domain;

import com.jemu.util.FormatUtil;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Entitas pesanan pelanggan yang dikelola oleh {@link Kasir} dengan siklus status
 * {@code DRAFT -> LUNAS} atau {@code DRAFT -> BATAL}.
 */
public class Pesanan {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_LUNAS = "LUNAS";
    public static final String STATUS_BATAL = "BATAL";
    private static final Set<String> STATUS_VALID = Set.of(STATUS_DRAFT, STATUS_LUNAS, STATUS_BATAL);

    private String idPesanan;
    private LocalDateTime waktu;
    private Kasir kasir;
    private List<DetailPesanan> daftarItem;
    private Diskon diskon;
    private String status;
    private String pesanNotifikasiDiskon;

    public Pesanan(String idPesanan, Kasir kasir) {
        this(idPesanan, LocalDateTime.now().withNano(0), kasir);
    }

    public Pesanan(String idPesanan, LocalDateTime waktu, Kasir kasir) {
        if (idPesanan == null || idPesanan.isBlank()) {
            throw new IllegalArgumentException("ID pesanan wajib diisi.");
        }
        if (waktu == null) {
            throw new IllegalArgumentException("Waktu pesanan wajib diisi.");
        }
        if (kasir == null) {
            throw new IllegalArgumentException("Kasir penanggung jawab pesanan wajib diisi.");
        }
        this.idPesanan = idPesanan.trim();
        this.waktu = waktu;
        this.kasir = kasir;
        this.daftarItem = new ArrayList<>();
        this.diskon = null;
        this.status = STATUS_DRAFT;
        this.pesanNotifikasiDiskon = null;
    }

    /**
     * Konstruktor rekonstruksi dari penyimpanan database.
     */
    public Pesanan(
            String idPesanan,
            LocalDateTime waktu,
            Kasir kasir,
            List<DetailPesanan> itemTersimpan,
            Diskon diskon,
            String status) {
        this(idPesanan, waktu, kasir);
        if (status == null || !STATUS_VALID.contains(status)) {
            throw new IllegalArgumentException("Status pesanan tidak valid: " + status);
        }
        if (itemTersimpan != null) {
            this.daftarItem.addAll(itemTersimpan);
        }
        this.diskon = diskon;
        this.status = status;
    }

    public void tambahItem(MenuItem menu, int jumlah) {
        pastikanDraft();
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah item harus lebih besar dari 0.");
        }
        if (!menu.isTersedia()) {
            throw new IllegalStateException("Menu '" + menu.getNama() + "' sedang tidak tersedia.");
        }

        for (DetailPesanan detail : daftarItem) {
            if (detail.getMenu().getIdMenu().equals(menu.getIdMenu())) {
                detail.ubahJumlah(detail.getJumlah() + jumlah);
                return;
            }
        }
        daftarItem.add(new DetailPesanan(menu, jumlah));
    }

    public void ubahJumlah(String idMenu, int jumlahBaru) {
        pastikanDraft();
        if (idMenu == null || idMenu.isBlank()) {
            throw new IllegalArgumentException("ID menu wajib diisi.");
        }
        if (jumlahBaru <= 0) {
            throw new IllegalArgumentException("Jumlah baru harus lebih besar dari 0.");
        }
        DetailPesanan target = cariDetail(idMenu);
        target.ubahJumlah(jumlahBaru);
        evaluasiUlangDiskon();
    }

    public void ubahJumlah(MenuItem menu, int jumlahBaru) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        ubahJumlah(menu.getIdMenu(), jumlahBaru);
    }

    public void hapusItem(String idMenu) {
        pastikanDraft();
        if (idMenu == null || idMenu.isBlank()) {
            throw new IllegalArgumentException("ID menu wajib diisi.");
        }
        boolean ditemukan = false;
        Iterator<DetailPesanan> it = daftarItem.iterator();
        while (it.hasNext()) {
            if (it.next().getMenu().getIdMenu().equals(idMenu)) {
                it.remove();
                ditemukan = true;
                break;
            }
        }
        if (!ditemukan) {
            throw new IllegalArgumentException("Item dengan ID menu '" + idMenu + "' tidak ada dalam pesanan.");
        }
        evaluasiUlangDiskon();
    }

    public void hapusItem(MenuItem menu) {
        if (menu == null) {
            throw new IllegalArgumentException("Menu tidak boleh null.");
        }
        hapusItem(menu.getIdMenu());
    }

    public void pasangDiskon(Diskon diskonBaru) {
        pastikanDraft();
        if (diskonBaru == null) {
            this.diskon = null;
            this.pesanNotifikasiDiskon = null;
            return;
        }
        if (!diskonBaru.isAktif()) {
            throw new IllegalArgumentException("Kode diskon '" + diskonBaru.getKode() + "' tidak aktif.");
        }
        long sub = hitungSubtotal();
        if (!diskonBaru.isBerlaku(sub)) {
            throw new IllegalArgumentException(
                    "Subtotal pesanan (" + FormatUtil.formatRupiah(sub) + ") belum memenuhi minimum "
                            + FormatUtil.formatRupiah(diskonBaru.getMinSubtotal()) + " untuk diskon "
                            + diskonBaru.getKode() + ".");
        }
        this.diskon = diskonBaru;
        this.pesanNotifikasiDiskon = null;
    }

    public void lepasDiskon() {
        pastikanDraft();
        this.diskon = null;
        this.pesanNotifikasiDiskon = null;
    }

    public long hitungSubtotal() {
        long total = 0L;
        for (DetailPesanan detail : daftarItem) {
            total += detail.getSubtotal();
        }
        return total;
    }

    public long hitungTotalModal() {
        long modal = 0L;
        for (DetailPesanan detail : daftarItem) {
            modal += detail.getTotalModal();
        }
        return modal;
    }

    public long hitungDiskon() {
        if (diskon == null) {
            return 0L;
        }
        return diskon.hitung(hitungSubtotal());
    }

    public long hitungTotal() {
        return Math.max(0L, hitungSubtotal() - hitungDiskon());
    }

    public void tandaiLunas() {
        pastikanDraft();
        if (daftarItem.isEmpty()) {
            throw new IllegalStateException("Pesanan kosong tidak dapat ditandai lunas.");
        }
        evaluasiUlangDiskon();
        this.status = STATUS_LUNAS;
    }

    public void batalkan() {
        pastikanDraft();
        this.status = STATUS_BATAL;
    }

    /**
     * Mengembalikan status ke DRAFT hanya apabila transaksi penyimpanan database mengalami rollback.
     */
    public void kembalikanKeDraftSaatRollback() {
        if (STATUS_LUNAS.equals(this.status)) {
            this.status = STATUS_DRAFT;
        }
    }

    public List<DetailPesanan> getItem() {
        return Collections.unmodifiableList(daftarItem);
    }

    public String getIdPesanan() {
        return idPesanan;
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    public Kasir getKasir() {
        return kasir;
    }

    public Diskon getDiskon() {
        return diskon;
    }

    public String getStatus() {
        return status;
    }

    public boolean isDraft() {
        return STATUS_DRAFT.equals(status);
    }

    public String getPesanNotifikasiDiskon() {
        return pesanNotifikasiDiskon;
    }

    public void bersihkanPesanNotifikasiDiskon() {
        this.pesanNotifikasiDiskon = null;
    }

    private DetailPesanan cariDetail(String idMenu) {
        for (DetailPesanan detail : daftarItem) {
            if (detail.getMenu().getIdMenu().equals(idMenu)) {
                return detail;
            }
        }
        throw new IllegalArgumentException("Item dengan ID menu '" + idMenu + "' tidak ditemukan pada pesanan.");
    }

    private void evaluasiUlangDiskon() {
        if (this.diskon != null) {
            long subtotalSekarang = hitungSubtotal();
            if (!this.diskon.isBerlaku(subtotalSekarang)) {
                String kodeLama = this.diskon.getKode();
                long minSub = this.diskon.getMinSubtotal();
                this.diskon = null;
                this.pesanNotifikasiDiskon = String.format(
                        "Diskon %s otomatis dilepas karena subtotal (%s) turun di bawah minimum %s.",
                        kodeLama,
                        FormatUtil.formatRupiah(subtotalSekarang),
                        FormatUtil.formatRupiah(minSub));
            }
        }
    }

    private void pastikanDraft() {
        if (!STATUS_DRAFT.equals(this.status)) {
            throw new IllegalStateException(
                    "Pesanan " + idPesanan + " tidak dapat diubah karena sudah berstatus " + status + ".");
        }
    }
}
