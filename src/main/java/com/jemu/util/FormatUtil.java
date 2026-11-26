package com.jemu.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Utilitas pemformatan mata uang Rupiah ({@code Rp 25.000}) dan tanggal/waktu Bahasa Indonesia.
 */
public final class FormatUtil {

    public static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");

    public static final DateTimeFormatter DB_DATETIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final DateTimeFormatter TANGGAL_PANJANG_ID =
            DateTimeFormatter.ofPattern("dd MMMM yyyy", LOCALE_ID);

    private static final DateTimeFormatter TANGGAL_SINGKAT_ID =
            DateTimeFormatter.ofPattern("dd MMM yyyy", LOCALE_ID);

    private static final DateTimeFormatter TANGGAL_WAKTU_ID =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", LOCALE_ID);

    private static final DateTimeFormatter TANGGAL_WAKTU_LENGKAP_ID =
            DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy HH:mm:ss", LOCALE_ID);

    private FormatUtil() {
        // Kelas utilitas tidak untuk diinstansiasi
    }

    /**
     * Memformat angka ke format mata uang Rupiah standar, contoh: {@code Rp 25.000}.
     *
     * @param nominal nilai dalam Rupiah
     * @return string terformat seperti {@code Rp 25.000} atau {@code -Rp 5.000}
     */
    public static String formatRupiah(long nominal) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(LOCALE_ID);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');

        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        if (nominal < 0) {
            return "-Rp " + df.format(Math.abs(nominal));
        }
        return "Rp " + df.format(nominal);
    }

    /**
     * Overload {@link #formatRupiah(long)} untuk tipe {@code int}.
     */
    public static String formatRupiah(int nominal) {
        return formatRupiah((long) nominal);
    }

    /**
     * Mengurai teks nominal Rupiah (misal {@code "Rp 25.000"} atau {@code "25.000"}) menjadi {@code int}.
     *
     * @param teksRupiah teks input
     * @return nilai integer Rupiah, atau 0 jika kosong
     */
    public static int parseRupiah(String teksRupiah) {
        if (teksRupiah == null || teksRupiah.isBlank()) {
            return 0;
        }
        String trimmed = teksRupiah.trim();
        boolean negative = trimmed.startsWith("-");
        String digitsOnly = trimmed.replaceAll("[^0-9]", "");
        if (digitsOnly.isEmpty()) {
            return 0;
        }
        int val = Integer.parseInt(digitsOnly);
        return negative ? -val : val;
    }

    /**
     * Memformat {@link LocalDateTime} ke format penyimpanan SQLite ({@code yyyy-MM-dd HH:mm:ss}).
     */
    public static String formatWaktuDb(LocalDateTime waktu) {
        if (waktu == null) {
            throw new IllegalArgumentException("Waktu tidak boleh null.");
        }
        return waktu.format(DB_DATETIME_FORMAT);
    }

    /**
     * Mengurai string waktu dari SQLite ({@code yyyy-MM-dd HH:mm:ss} maupun ISO-8601) menjadi {@link LocalDateTime}.
     */
    public static LocalDateTime parseWaktuDb(String waktuDb) {
        if (waktuDb == null || waktuDb.isBlank()) {
            throw new IllegalArgumentException("String waktu DB tidak boleh kosong.");
        }
        String bersih = waktuDb.trim();
        try {
            return LocalDateTime.parse(bersih, DB_DATETIME_FORMAT);
        } catch (DateTimeParseException ex) {
            return LocalDateTime.parse(bersih);
        }
    }

    /**
     * Contoh hasil: {@code 26 November 2026}.
     */
    public static String formatTanggalIndonesia(LocalDate tanggal) {
        if (tanggal == null) {
            return "-";
        }
        return tanggal.format(TANGGAL_PANJANG_ID);
    }

    /**
     * Contoh hasil: {@code 26 Nov 2026}.
     */
    public static String formatTanggalSingkat(LocalDate tanggal) {
        if (tanggal == null) {
            return "-";
        }
        return tanggal.format(TANGGAL_SINGKAT_ID);
    }

    /**
     * Contoh hasil: {@code 26 Nov 2026, 14:30}.
     */
    public static String formatTanggalWaktuIndonesia(LocalDateTime waktu) {
        if (waktu == null) {
            return "-";
        }
        return waktu.format(TANGGAL_WAKTU_ID);
    }

    /**
     * Memformat langsung teks waktu SQLite ke tampilan Bahasa Indonesia ({@code 26 Nov 2026, 14:30}).
     */
    public static String formatTanggalWaktuIndonesia(String waktuDb) {
        if (waktuDb == null || waktuDb.isBlank()) {
            return "-";
        }
        try {
            return formatTanggalWaktuIndonesia(parseWaktuDb(waktuDb));
        } catch (DateTimeParseException ex) {
            return waktuDb;
        }
    }

    /**
     * Contoh hasil: {@code Kamis, 26 November 2026 14:30:05}.
     */
    public static String formatTanggalWaktuLengkap(LocalDateTime waktu) {
        if (waktu == null) {
            return "-";
        }
        return waktu.format(TANGGAL_WAKTU_LENGKAP_ID);
    }
}
