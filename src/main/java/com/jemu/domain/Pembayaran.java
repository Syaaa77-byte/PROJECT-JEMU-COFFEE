package com.jemu.domain;

/**
 * Kontrak polimorfik untuk berbagai metode pembayaran di jemu COFFEE.
 */
public interface Pembayaran {

    Transaksi proses(Pesanan pesanan);

    String getMetode();
}
