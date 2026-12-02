package com.kai.model;

import com.kai.interfaces.Cetak;

public class Tiket implements Cetak {
    private String kodeBooking;
    private String status;
    private String channelPemesanan;
    private String tglTransaksi;
    private String nomorKursi;
    private double hargaJual;
    private Penumpang penumpang;
    private Kereta kereta;

    public Tiket(String kodeBooking, String status, String channelPemesanan,
                 String tglTransaksi, String nomorKursi, double hargaJual,
                 Penumpang penumpang, Kereta kereta) {
        this.kodeBooking = kodeBooking;
        this.status = status;
        this.channelPemesanan = channelPemesanan;
        this.tglTransaksi = tglTransaksi;
        this.nomorKursi = nomorKursi;
        this.hargaJual = hargaJual;
        this.penumpang = penumpang;
        this.kereta = kereta;
    }

    public Tiket() {
    }

    public void setKodeBooking(String kodeBooking) {
        this.kodeBooking = kodeBooking;
    }

    public String getKodeBooking() {
        return kodeBooking;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setChannelPemesanan(String channelPemesanan) {
        this.channelPemesanan = channelPemesanan;
    }

    public String getChannelPemesanan() {
        return channelPemesanan;
    }

    public void setTglTransaksi(String tglTransaksi) {
        this.tglTransaksi = tglTransaksi;
    }

    public String getTglTransaksi() {
        return tglTransaksi;
    }

    public void setNomorKursi(String nomorKursi) {
        this.nomorKursi = nomorKursi;
    }

    public String getNomorKursi() {
        return nomorKursi;
    }

    public void setHargaJual(double hargaJual) {
        this.hargaJual = hargaJual;
    }

    public double getHargaJual() {
        return hargaJual;
    }

    public void setPenumpang(Penumpang penumpang) {
        this.penumpang = penumpang;
    }

    public Penumpang getPenumpang() {
        return penumpang;
    }

    public void setKereta(Kereta kereta) {
        this.kereta = kereta;
    }

    public Kereta getKereta() {
        return kereta;
    }

    public void ubahKursi(String nomorKursi) {
        if (nomorKursi != null && !nomorKursi.trim().isEmpty()) {
            this.nomorKursi = nomorKursi.trim();
        }
    }

    public void ubahStatus(String status) {
        if (status != null && !status.trim().isEmpty()) {
            this.status = status.trim();
        }
    }

    public void batalkan() {
        this.status = "DIBATALKAN";
    }

    public String toFileFormat() {
        String kodePnp = penumpang != null ? penumpang.getKode() : "";
        String namaKr = kereta != null ? kereta.getNamaKereta() : "";
        return kodeBooking + ";" + status + ";" + channelPemesanan + ";" + tglTransaksi + ";"
                + nomorKursi + ";" + hargaJual + ";" + kodePnp + ";" + namaKr;
    }

    @Override
    public void cetakTiket() {
        System.out.println("=== E-TIKET (" + PERUSAHAAN + ") ===");
        System.out.println("Kode Booking : " + kodeBooking);
        System.out.println("Status       : " + status);
        System.out.println("No. Kursi    : " + nomorKursi);
        System.out.println("Harga Jual   : " + hargaJual);
    }

    @Override
    public void cetakStruk() {
        System.out.println("=== STRUK PEMBAYARAN (" + PERUSAHAAN + ") ===");
        System.out.println("Kode Booking : " + kodeBooking);
        System.out.println("Tanggal      : " + tglTransaksi);
        System.out.println("Channel      : " + channelPemesanan);
        System.out.println("Total Bayar  : " + hargaJual);
    }
}