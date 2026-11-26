<div align="center">

# jemu COFFEE
### Coffee Shop Management & Point of Sale Desktop System

<p>
  <strong>Satu Ruang Kerja untuk Setiap Seduhan.</strong><br/>
  Aplikasi desktop kasir (POS) dan manajemen operasional kafe modern berbasis <strong>Java Swing</strong> (murni <em>hand-coded</em> tanpa <code>.form</code>) dengan antarmuka editorial minimalis, arsitektur PBO/OOP solid, dan persistensi <strong>SQLite ACID</strong>.
</p>

<p>
  <img src="https://img.shields.io/badge/Java-17-165B49?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17" />
  <img src="https://img.shields.io/badge/Swing_+_FlatLaf-3.5.4-1D6F5A?style=for-the-badge" alt="FlatLaf 3.5.4" />
  <img src="https://img.shields.io/badge/MigLayout-11.4.2-165B49?style=for-the-badge" alt="MigLayout" />
  <img src="https://img.shields.io/badge/SQLite_JDBC-3.46.1.3-0F3D31?style=for-the-badge&logo=sqlite&logoColor=white" alt="SQLite" />
  <img src="https://img.shields.io/badge/JUnit_5-15%2F15_Passed-15803D?style=for-the-badge&logo=junit5&logoColor=white" alt="JUnit 5" />
  <img src="https://img.shields.io/badge/Apache_NetBeans-Ready-1B6AC6?style=for-the-badge&logo=apachenetbeanside&logoColor=white" alt="Apache NetBeans Ready" />
</p>

</div>

---

## Tentang Proyek

**jemu COFFEE POS** dibangun untuk menjawab kebutuhan operasional kedai kopi harian secara menyeluruh — mulai dari pencatatan pesanan pelanggan di meja kasir, penerapan voucher diskon otomatis, pembayaran tunai & simulasi QRIS, pencetakan struk fisik/PDF, hingga analitik omzet, HPP (harga modal), profit bersih, dan performa menu bagi manajemen kafe.

Seluruh sistem dirancang mengikuti prinsip **Pemrograman Berorientasi Objek (PBO)** yang ketat dengan **17 Class Inti + 1 Interface**, pengamanan sandi berbasis `PBKDF2WithHmacSHA256` bersalt, penegakan **Role-Based Access Control (RBAC)** di lapisan *service*, serta penyimpanan transaksi atomik (`commit`/`rollback`) pada **6 tabel SQLite**.

---

## Fitur Unggulan

<table>
<tr>
<td width="50%" valign="top">

### Workspace Admin (Manajer Kafe)
- **Dashboard Analitik Real-Time** — Filter periode *Hari Ini*, *Seminggu*, dan *Sebulan* langsung dari SQLite.
- **4 Kartu KPI Transparan** — Omzet Bersih, Profit & Margin %, Total Kerugian (rincian Pesanan Batal + Potongan Diskon), dan Statistik Transaksi/Menu.
- **Grafik Tren Custom (`Graphics2D`)** — Visualisasi perbandingan Omzet vs Profit bersih beserta proporsi metode pembayaran Tunai vs QRIS.
- **Analitik Performa Menu** — Peringkat *Top 5 Best Seller* dan *Bottom 5 Menu Kurang Peminat* (termasuk menu `0 terjual`).
- **Kelola Katalog Menu & Diskon** — Pencarian instan, filter kapsul kategori, thumbnail foto menu lokal, dialog dinamis `Makanan`/`Minuman`, serta pengaturan voucher diskon.
- **Laporan & Ekspor CSV** — Filter rentang tanggal kustom lengkap dengan ekspor laporan terformat ke file `.csv`.

</td>
<td width="50%" valign="top">

### Workspace Kasir (Point of Sale)
- **Slim Icon Rail & Dashboard Shift** — Sapaan dinamis sesuai kasir yang login, jam lokal *live*, ringkasan performa shift, dan **Meja Draft Aktif**.
- **POS Split-Screen Modern** — Katalog grid 3 kolom dengan foto menu *aspect-fill*, filter kategori, dan keranjang belanja interaktif `380px`.
- **Keranjang Cerdas & Evaluasi Diskon** — Penggabungan otomatis item yang sama, stepper jumlah, serta pelepasan voucher otomatis + notifikasi bila subtotal turun di bawah minimum belanja.
- **Pembayaran Tunai & Simulasi QRIS** — Chip nominal cepat, kalkulasi kembalian *real-time*, visual QR demo (`Graphics2D`), validasi nomor referensi wajib, serta proteksi anti-duplikasi pembayaran.
- **Struk & Cetak Ulang Aman** — Pratinjau kertas struk *monospace*, cetak fisik / *Save as PDF* via `PrinterJob`, dan mode cetak ulang tanpa menambah omzet.
- **Riwayat Terisolasi per Kasir** — Filter `Semua | DRAFT | LUNAS | BATAL`, lanjutkan draft, detail *snapshot* historis, dan cetak ulang struk.

</td>
</tr>
</table>

---

## Arsitektur Sistem & Relasi Database

### Alur Arsitektur Berlapis

```mermaid
flowchart LR
    UI["Lapisan Antarmuka<br/>(Java Swing + FlatLaf + MigLayout)"]
    SVC["Lapisan Layanan & RBAC<br/>(SistemKafe • pastikanHak)"]
    DOM["Model Domain PBO<br/>(14 Class + 1 Interface)"]
    DB["Lapisan Persistensi ACID<br/>(Penyimpanan • SQLite JDBC)"]

    UI --> SVC
    SVC --> DOM
    SVC --> DB
    DB --> DOM
```

### Skema 6 Tabel SQLite (`data/jemu_kafe.db`)

```mermaid
erDiagram
    PENGGUNA ||--o{ PESANAN : "melayani"
    DISKON ||--o{ PESANAN : "diterapkan"
    PESANAN ||--|{ DETAIL_PESANAN : "memiliki (CASCADE)"
    MENU ||--o{ DETAIL_PESANAN : "dirujuk"
    PESANAN ||--o| TRANSAKSI : "dibayar (UNIQUE)"

    PENGGUNA {
        TEXT id_pengguna PK
        TEXT nama
        TEXT username UK
        TEXT password_hash
        TEXT peran
        INTEGER aktif
    }
    MENU {
        TEXT id_menu PK
        TEXT nama
        TEXT jenis
        TEXT detail_jenis
        TEXT grup_menu
        INTEGER harga_rupiah
        INTEGER harga_modal
        INTEGER best_seller
        TEXT gambar_path
        INTEGER tersedia
    }
    DISKON {
        TEXT kode PK
        INTEGER persentase
        INTEGER min_subtotal
        INTEGER aktif
    }
    PESANAN {
        TEXT id_pesanan PK
        TEXT waktu
        TEXT id_kasir FK
        TEXT kode_diskon FK
        TEXT status
    }
    DETAIL_PESANAN {
        INTEGER id_detail PK
        TEXT id_pesanan FK
        TEXT id_menu FK
        TEXT nama_saat_pesan
        INTEGER harga_saat_pesan
        INTEGER modal_saat_pesan
        INTEGER jumlah
    }
    TRANSAKSI {
        TEXT id_transaksi PK
        TEXT id_pesanan UK
        TEXT waktu_bayar
        TEXT metode
        INTEGER subtotal
        INTEGER diskon
        INTEGER total
        INTEGER uang_diterima
        INTEGER kembalian
        TEXT no_referensi
    }
```

---

## Rancangan PBO (17 Class Inti + 1 Interface)

| Paket | Komponen | Konsep PBO / Tanggung Jawab |
| :--- | :--- | :--- |
| `com.jemu` | `AplikasiKafe` | Jendela utama `JFrame` (`CardLayout`) pengendali navigasi Login, Admin, & Kasir. |
| `com.jemu.domain` | `Pengguna` *(abstract)*, `Admin`, `Kasir` | Pewarisan & polimorfisme hak akses (`getPeran()`, `boleh(aksi)`), verifikasi password bersalt. |
| `com.jemu.domain` | `MenuItem` *(abstract)*, `Makanan`, `Minuman` | Pewarisan item menu dengan validasi harga/HPP dan polimorfisme `getDetail()` (`kategori` / `penyajian`). |
| `com.jemu.domain` | `Pesanan`, `DetailPesanan`, `Diskon`, `Transaksi` | Enkapsulasi ketat, siklus `DRAFT -> LUNAS/BATAL`, *snapshot* harga/modal historis, & evaluasi diskon otomatis. |
| `com.jemu.domain` | `Pembayaran` *(interface)*, `PembayaranTunai`, `PembayaranQRIS` | Polimorfisme strategi pembayaran (`proses(Pesanan)`, `getMetode()`). |
| `com.jemu.domain` | `Struk`, `LaporanPenjualan` | Generasi struk cetak/PDF (`PrinterJob`) & analitik omzet, HPP, profit, kerugian, performa menu, serta ekspor CSV. |
| `com.jemu.service` | `SistemKafe` | Orkestrasi bisnis & penegakan RBAC (`pastikanHak(aksi)`) di seluruh method layanan. |
| `com.jemu.storage` | `Penyimpanan` | DAO SQLite (`PRAGMA foreign_keys = ON`), *auto-seed* data awal, & `simpanPembayaran` atomik (`commit`/`rollback`). |
| `com.jemu.util` | `PasswordUtil`, `FormatUtil` | Hashing `PBKDF2WithHmacSHA256` + pemformatan `Rp 25.000` dan tanggal Bahasa Indonesia. |
| `com.jemu.ui.*` | `ThemeConfig`, `LoginPanel`, `components/*`, `admin/*`, `kasir/*` | Design System Deep Emerald (`#165B49`), komponen custom `Graphics2D`, serta modul UI Admin & Kasir. |

---

## Struktur Direktori

```text
SISTEM POS CAFE/
├── pom.xml                                  # Konfigurasi Maven (Java 17, FlatLaf, MigLayout, SQLite, JUnit 5)
├── README.md
├── data/
│   └── jemu_kafe.db                         # Dibuat & di-seed otomatis saat aplikasi pertama dijalankan
└── src/
    ├── main/
    │   ├── java/com/jemu/
    │   │   ├── AplikasiKafe.java            # Main Class (entry point)
    │   │   ├── domain/                      # 14 Class Domain + 1 Interface Pembayaran
    │   │   ├── service/                     # SistemKafe (RBAC & logika bisnis)
    │   │   ├── storage/                     # Penyimpanan (SQLite JDBC + transaksi atomik)
    │   │   ├── util/                        # PasswordUtil & FormatUtil
    │   │   └── ui/                          # ThemeConfig, LoginPanel, components/, admin/, kasir/
    │   └── resources/images/
    │       ├── login_hero.jpg               # Foto editorial hero halaman Login
    │       └── menu/mnu_01.jpg .. mnu_20.jpg # 20 aset foto lokal menu kafe
    └── test/java/com/jemu/                  # 15 pengujian otomatis JUnit 5
```

---

## Akun Demo & Kode Voucher Awal

Database `data/jemu_kafe.db` terisi (*auto-seed*) secara otomatis saat aplikasi pertama kali dibuka, lengkap dengan **8 akun pengguna**, **20 menu kafe**, **3 voucher diskon**, serta **histori transaksi demo** agar Dashboard dan Laporan langsung terisi data nyata.

### Daftar Akun Login

| Peran | Username | Password | Nama Tampilan | Status | Keterangan |
| :--- | :--- | :--- | :--- | :---: | :--- |
| **Admin** | `admin` | `admin123` | Manajer Jemu | Aktif | Akses penuh Dashboard Analitik, Kelola Menu, Diskon, & Laporan CSV |
| **Kasir** | `kasir` | `kasir123` | Raka Pratama | Aktif | Kasir default (memiliki 1 draft & histori transaksi demo awal) |
| **Kasir** | `ilman` | `kasir123` | Ilman Dewantara | Aktif | Akses operasional Kasir POS (sesi & riwayat terisolasi) |
| **Kasir** | `isya` | `kasir123` | Isya | Aktif | Akses operasional Kasir POS (sesi & riwayat terisolasi) |
| **Kasir** | `fikri` | `kasir123` | Fikri Firdaus | Aktif | Akses operasional Kasir POS (sesi & riwayat terisolasi) |
| **Kasir** | `dimas` | `kasir123` | Dimas Amanullah | Aktif | Akses operasional Kasir POS (sesi & riwayat terisolasi) |
| **Kasir** | `ihsan` | `kasir123` | Ihsan Luthfi | Aktif | Akses operasional Kasir POS (sesi & riwayat terisolasi) |
| **Kasir** | `kasir_nonaktif` | `kasir123` | Sinta Dewi | Nonaktif | Khusus pengujian penolakan login akun yang dinonaktifkan |

### Kode Voucher Diskon Awal

| Kode Voucher | Potongan | Minimum Subtotal | Status Awal |
| :--- | :---: | :---: | :---: |
| `HEMAT10` | **10%** | `Rp 50.000` | Aktif |
| `JEMU15` | **15%** | `Rp 80.000` | Aktif |
| `PROMO20` | **20%** | `Rp 120.000` | Nonaktif |

---

## Cara Menjalankan Aplikasi

### Prasyarat
- **JDK 17** atau lebih baru (teruji pada JDK 17 & JDK 22)
- **Apache NetBeans** (versi 17 / 20 / 22+) atau **Apache Maven 3.8+**

### 1. Melalui Apache NetBeans *(Disarankan)*
1. Buka **Apache NetBeans**.
2. Pilih menu **File → Open Project...**
3. Pilih folder proyek ini (terdeteksi otomatis sebagai proyek Maven **jemu COFFEE — Point of Sale**), lalu klik **Open Project**.
4. Tekan **F6 (Run Project)** — Maven akan mengunduh dependensi secara otomatis lalu membuka aplikasi desktop **jemu COFFEE**.
5. Untuk menjalankan seluruh *unit test* JUnit 5 di NetBeans, klik kanan proyek → **Test (`Alt + F6`)**.

### 2. Melalui Terminal / PowerShell

```powershell
# 1. Kompilasi proyek
mvn compile

# 2. Jalankan seluruh 15 unit test JUnit 5
mvn clean test

# 3. Jalankan aplikasi desktop jemu COFFEE POS
mvn exec:java
```

---

## Cakupan Pengujian Otomatis (`JUnit 5`)

Seluruh logika inti telah diverifikasi melalui **15 test case otomatis** (`0 failures, 0 errors`):
- Hashing & verifikasi `PBKDF2WithHmacSHA256` bersalt acak + pemformatan Rupiah & tanggal Indonesia.
- Penegakan skema 6 tabel SQLite (`PRAGMA foreign_keys = ON`) dan idempotensi *seed*.
- Autentikasi login, penolakan akun nonaktif, serta pembatasan RBAC Kasir vs Admin di `SistemKafe`.
- Validasi menu, polimorfisme `Makanan`/`Minuman`, serta kekebalan *snapshot* harga & modal historis.
- Penggabungan item keranjang, `unmodifiableList`, dan pelepasan diskon otomatis saat subtotal turun.
- Pembayaran Tunai, validasi Simulasi QRIS wajib referensi & konfirmasi, atomisitas *rollback* DB, dan anti-duplikasi pembayaran.
- Cetak ulang struk tanpa menambah omzet, analitik profit/kerugian/Best Seller/Kurang Peminat, periode kosong (`Rp 0`), ekspor CSV, serta validasi seluruh 20 aset gambar menu.

---

<div align="center">
  <sub>Dibangun dengan Java 17 • Java Swing • FlatLaf • MigLayout • SQLite</sub>
</div>
