package com.jemu.domain;

import com.jemu.util.FormatUtil;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Analitik dan rekapitulasi penjualan kafe dalam rentang tanggal tertentu:
 * omzet bersih, HPP/modal, profit, rincian kerugian (voucher diskon + pesanan batal),
 * performa menu Best Seller, Menu Kurang Peminat, serta ekspor CSV.
 */
public class LaporanPenjualan {

    /**
     * Representasi ringkas performa penjualan per item menu pada periode laporan.
     */
    public record ItemPerforma(
            String idMenu,
            String namaMenu,
            String grupMenu,
            boolean tersedia,
            int jumlahTerjual,
            long omzetKotor,
            long totalModal,
            long estimasiProfit) {

        public String getIdMenu() {
            return idMenu;
        }

        public String getNamaMenu() {
            return namaMenu;
        }

        public String getGrupMenu() {
            return grupMenu;
        }

        public boolean isTersedia() {
            return tersedia;
        }

        public int getJumlahTerjual() {
            return jumlahTerjual;
        }

        public long getOmzetKotor() {
            return omzetKotor;
        }

        public long getTotalModal() {
            return totalModal;
        }

        public long getEstimasiProfit() {
            return estimasiProfit;
        }
    }

    /**
     * Rincian transparan komponen kerugian / pengurang potensi pendapatan.
     */
    public record RincianKerugian(
            long totalPotonganDiskon,
            long nilaiPesananBatal,
            int jumlahPesananBatal,
            long totalKerugian) {
    }

    private LocalDate awal;
    private LocalDate akhir;
    private List<Transaksi> transaksi;
    private List<Pesanan> pesananBatal;
    private List<MenuItem> semuaMenu;

    public LaporanPenjualan(
            LocalDate awal,
            LocalDate akhir,
            List<Transaksi> daftarTransaksi,
            List<Pesanan> daftarPesananBatal,
            List<MenuItem> semuaMenu) {
        if (awal == null || akhir == null) {
            throw new IllegalArgumentException("Tanggal awal dan akhir laporan wajib diisi.");
        }
        if (akhir.isBefore(awal)) {
            throw new IllegalArgumentException("Tanggal akhir laporan tidak boleh mendahului tanggal awal.");
        }
        this.awal = awal;
        this.akhir = akhir;

        List<Transaksi> trxLunasPeriode = new ArrayList<>();
        if (daftarTransaksi != null) {
            for (Transaksi t : daftarTransaksi) {
                if (t != null
                        && t.getPesanan() != null
                        && Pesanan.STATUS_LUNAS.equals(t.getPesanan().getStatus())
                        && dalamPeriode(t.getWaktuBayar().toLocalDate())) {
                    trxLunasPeriode.add(t);
                }
            }
        }
        this.transaksi = Collections.unmodifiableList(trxLunasPeriode);

        List<Pesanan> batalPeriode = new ArrayList<>();
        if (daftarPesananBatal != null) {
            for (Pesanan p : daftarPesananBatal) {
                if (p != null
                        && Pesanan.STATUS_BATAL.equals(p.getStatus())
                        && dalamPeriode(p.getWaktu().toLocalDate())) {
                    batalPeriode.add(p);
                }
            }
        }
        this.pesananBatal = Collections.unmodifiableList(batalPeriode);

        this.semuaMenu = (semuaMenu == null)
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(semuaMenu));
    }

    public LocalDate getAwal() {
        return awal;
    }

    public LocalDate getAkhir() {
        return akhir;
    }

    public List<Transaksi> getTransaksi() {
        return transaksi;
    }

    public List<Pesanan> getPesananBatal() {
        return pesananBatal;
    }

    public List<MenuItem> getSemuaMenu() {
        return semuaMenu;
    }

    public long hitungOmzet() {
        long total = 0L;
        for (Transaksi t : transaksi) {
            total += t.getTotal();
        }
        return total;
    }

    public long hitungTotalModal() {
        long modal = 0L;
        for (Transaksi t : transaksi) {
            for (DetailPesanan detail : t.getPesanan().getItem()) {
                modal += detail.getTotalModal();
            }
        }
        return modal;
    }

    public long hitungTotalProfit() {
        return hitungOmzet() - hitungTotalModal();
    }

    public long hitungTotalDiskon() {
        long diskon = 0L;
        for (Transaksi t : transaksi) {
            diskon += t.getDiskon();
        }
        return diskon;
    }

    public long hitungNilaiBatal() {
        long batal = 0L;
        for (Pesanan p : pesananBatal) {
            batal += p.hitungSubtotal();
        }
        return batal;
    }

    public long hitungTotalKerugian() {
        return hitungTotalDiskon() + hitungNilaiBatal();
    }

    public RincianKerugian getRincianKerugian() {
        long diskon = hitungTotalDiskon();
        long batal = hitungNilaiBatal();
        return new RincianKerugian(diskon, batal, pesananBatal.size(), diskon + batal);
    }

    public int hitungJumlahTransaksi() {
        return transaksi.size();
    }

    public Map<String, Long> hitungPerMetode() {
        Map<String, Long> peta = new LinkedHashMap<>();
        for (Transaksi t : transaksi) {
            peta.merge(t.getMetode(), t.getTotal(), Long::sum);
        }
        return Collections.unmodifiableMap(peta);
    }

    public Map<String, Integer> hitungItemTerjual() {
        Map<String, Integer> peta = new LinkedHashMap<>();
        for (Transaksi t : transaksi) {
            for (DetailPesanan detail : t.getPesanan().getItem()) {
                peta.merge(detail.getNamaSaatPesan(), detail.getJumlah(), Integer::sum);
            }
        }
        return Collections.unmodifiableMap(peta);
    }

    public List<ItemPerforma> getMenuBestSeller(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Map<String, AkumulatorPerforma> peta = kumpulkanPerformaMenu();
        return peta.values().stream()
                .filter(a -> a.jumlahTerjual > 0)
                .map(AkumulatorPerforma::toRecord)
                .sorted(Comparator
                        .comparingInt(ItemPerforma::jumlahTerjual).reversed()
                        .thenComparing(Comparator.comparingLong(ItemPerforma::omzetKotor).reversed())
                        .thenComparing(ItemPerforma::idMenu))
                .limit(limit)
                .toList();
    }

    public List<ItemPerforma> getMenuKurangPeminat(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Map<String, AkumulatorPerforma> peta = kumpulkanPerformaMenu();
        return peta.values().stream()
                .filter(a -> a.tersedia)
                .map(AkumulatorPerforma::toRecord)
                .sorted(Comparator
                        .comparingInt(ItemPerforma::jumlahTerjual)
                        .thenComparingLong(ItemPerforma::omzetKotor)
                        .thenComparing(ItemPerforma::idMenu))
                .limit(limit)
                .toList();
    }

    public void eksporCSV(Path lokasi) {
        if (lokasi == null) {
            throw new IllegalArgumentException("Lokasi ekspor CSV tidak boleh null.");
        }
        try {
            Path parent = lokasi.toAbsolutePath().getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }

            try (BufferedWriter writer = Files.newBufferedWriter(lokasi, StandardCharsets.UTF_8)) {
                writer.write("LAPORAN PENJUALAN jemu COFFEE\n");
                writer.write(String.format("Periode,%s,%s\n\n",
                        csv(awal.toString()), csv(akhir.toString())));

                writer.write("RINGKASAN UTAMA\n");
                writer.write("Metrik,Nominal Rupiah / Nilai,Terformat\n");
                writer.write(String.format("Jumlah Transaksi Lunas,%d,%d Transaksi\n",
                        hitungJumlahTransaksi(), hitungJumlahTransaksi()));
                writer.write(String.format("Omzet Bersih (Lunas),%d,%s\n",
                        hitungOmzet(), csv(FormatUtil.formatRupiah(hitungOmzet()))));
                writer.write(String.format("Total Modal (HPP),%d,%s\n",
                        hitungTotalModal(), csv(FormatUtil.formatRupiah(hitungTotalModal()))));
                writer.write(String.format("Total Profit Bersih,%d,%s\n",
                        hitungTotalProfit(), csv(FormatUtil.formatRupiah(hitungTotalProfit()))));
                writer.write(String.format("Potongan Diskon,%d,%s\n",
                        hitungTotalDiskon(), csv(FormatUtil.formatRupiah(hitungTotalDiskon()))));
                writer.write(String.format("Nilai Pesanan Batal (%d pesanan),%d,%s\n",
                        pesananBatal.size(), hitungNilaiBatal(), csv(FormatUtil.formatRupiah(hitungNilaiBatal()))));
                writer.write(String.format("Total Kerugian (Diskon + Batal),%d,%s\n\n",
                        hitungTotalKerugian(), csv(FormatUtil.formatRupiah(hitungTotalKerugian()))));

                writer.write("PER METODE PEMBAYARAN\n");
                writer.write("Metode,Total Rupiah\n");
                for (Map.Entry<String, Long> entry : hitungPerMetode().entrySet()) {
                    writer.write(String.format("%s,%d\n", csv(entry.getKey()), entry.getValue()));
                }
                writer.write("\n");

                writer.write("ITEM TERJUAL\n");
                writer.write("Nama Menu,Qty Terjual\n");
                for (Map.Entry<String, Integer> entry : hitungItemTerjual().entrySet()) {
                    writer.write(String.format("%s,%d\n", csv(entry.getKey()), entry.getValue()));
                }
                writer.write("\n");

                writer.write("MENU BEST SELLER\n");
                writer.write("ID Menu,Nama Menu,Grup,Qty Terjual,Omzet Kotor,Total Modal,Estimasi Profit\n");
                for (ItemPerforma item : getMenuBestSeller(10)) {
                    writer.write(String.format("%s,%s,%s,%d,%d,%d,%d\n",
                            csv(item.idMenu()),
                            csv(item.namaMenu()),
                            csv(item.grupMenu()),
                            item.jumlahTerjual(),
                            item.omzetKotor(),
                            item.totalModal(),
                            item.estimasiProfit()));
                }
                writer.write("\n");

                writer.write("MENU KURANG PEMINAT\n");
                writer.write("ID Menu,Nama Menu,Grup,Qty Terjual,Omzet Kotor,Total Modal,Estimasi Profit\n");
                for (ItemPerforma item : getMenuKurangPeminat(10)) {
                    writer.write(String.format("%s,%s,%s,%d,%d,%d,%d\n",
                            csv(item.idMenu()),
                            csv(item.namaMenu()),
                            csv(item.grupMenu()),
                            item.jumlahTerjual(),
                            item.omzetKotor(),
                            item.totalModal(),
                            item.estimasiProfit()));
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Gagal mengekspor laporan penjualan ke file CSV: " + lokasi, ex);
        }
    }

    private boolean dalamPeriode(LocalDate tanggal) {
        return tanggal != null && !tanggal.isBefore(awal) && !tanggal.isAfter(akhir);
    }

    private Map<String, AkumulatorPerforma> kumpulkanPerformaMenu() {
        Map<String, AkumulatorPerforma> peta = new LinkedHashMap<>();
        for (MenuItem m : semuaMenu) {
            peta.put(m.getIdMenu(), new AkumulatorPerforma(
                    m.getIdMenu(), m.getNama(), m.getGrupMenu(), m.isTersedia()));
        }
        for (Transaksi t : transaksi) {
            for (DetailPesanan detail : t.getPesanan().getItem()) {
                MenuItem menu = detail.getMenu();
                AkumulatorPerforma ak = peta.computeIfAbsent(
                        menu.getIdMenu(),
                        id -> new AkumulatorPerforma(
                                id, detail.getNamaSaatPesan(), menu.getGrupMenu(), menu.isTersedia()));
                ak.jumlahTerjual += detail.getJumlah();
                ak.omzetKotor += detail.getSubtotal();
                ak.totalModal += detail.getTotalModal();
            }
        }
        return peta;
    }

    private static String csv(String nilai) {
        if (nilai == null) {
            return "";
        }
        if (nilai.contains(",") || nilai.contains("\"") || nilai.contains("\n") || nilai.contains("\r")) {
            return "\"" + nilai.replace("\"", "\"\"") + "\"";
        }
        return nilai;
    }

    private static final class AkumulatorPerforma {
        private final String idMenu;
        private final String namaMenu;
        private final String grupMenu;
        private final boolean tersedia;
        private int jumlahTerjual;
        private long omzetKotor;
        private long totalModal;

        private AkumulatorPerforma(String idMenu, String namaMenu, String grupMenu, boolean tersedia) {
            this.idMenu = idMenu;
            this.namaMenu = namaMenu;
            this.grupMenu = grupMenu;
            this.tersedia = tersedia;
        }

        private ItemPerforma toRecord() {
            return new ItemPerforma(
                    idMenu,
                    namaMenu,
                    grupMenu,
                    tersedia,
                    jumlahTerjual,
                    omzetKotor,
                    totalModal,
                    omzetKotor - totalModal);
        }
    }
}
