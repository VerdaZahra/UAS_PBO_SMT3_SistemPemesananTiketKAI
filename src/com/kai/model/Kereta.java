package com.kai.model;

public abstract class Kereta {

    private int id;
    private String namaKereta;
    private String stasiunAsal;
    private String stasiunTujuan;
    private String waktuBerangkat;
    private String waktuTiba;
    private String durasi;
    private double hargaDasar;

    public Kereta() {
    }

    public Kereta(String namaKereta, String stasiunAsal, String stasiunTujuan,
                  String waktuBerangkat, String waktuTiba, String durasi, double hargaDasar) {
        this.namaKereta = namaKereta;
        this.stasiunAsal = stasiunAsal;
        this.stasiunTujuan = stasiunTujuan;
        this.waktuBerangkat = waktuBerangkat;
        this.waktuTiba = waktuTiba;
        this.durasi = durasi;
        this.hargaDasar = hargaDasar;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNamaKereta() {
        return namaKereta;
    }

    public void setNamaKereta(String namaKereta) {
        this.namaKereta = namaKereta;
    }

    public String getStasiunAsal() {
        return stasiunAsal;
    }

    public void setStasiunAsal(String stasiunAsal) {
        this.stasiunAsal = stasiunAsal;
    }

    public String getStasiunTujuan() {
        return stasiunTujuan;
    }

    public void setStasiunTujuan(String stasiunTujuan) {
        this.stasiunTujuan = stasiunTujuan;
    }

    public String getWaktuBerangkat() {
        return waktuBerangkat;
    }

    public void setWaktuBerangkat(String waktuBerangkat) {
        this.waktuBerangkat = waktuBerangkat;
    }

    public String getWaktuTiba() {
        return waktuTiba;
    }

    public void setWaktuTiba(String waktuTiba) {
        this.waktuTiba = waktuTiba;
    }

    public String getDurasi() {
        return durasi;
    }

    public void setDurasi(String durasi) {
        this.durasi = durasi;
    }

    public double getHargaDasar() {
        return hargaDasar;
    }

    public void setHargaDasar(double hargaDasar) {
        this.hargaDasar = hargaDasar;
    }

    public abstract double hitungHargaTotal();

    public abstract String getJenisKereta();

    public abstract String getInfoFasilitas();

    public String getRingkasanDetail() {
        return "Kereta: " + namaKereta
                + "\nRute: " + stasiunAsal + " -> " + stasiunTujuan
                + "\nBerangkat: " + waktuBerangkat + " | Tiba: " + waktuTiba
                + "\nDurasi: " + durasi
                + "\nFasilitas: " + getInfoFasilitas();
    }
}