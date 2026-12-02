package com.kai.model;

public class KeretaEkonomi extends Kereta {

    private String jenisKursi;
    private String posisiKursi;

    public KeretaEkonomi() {
        super();
    }

    public KeretaEkonomi(String namaKereta, String stasiunAsal, String stasiunTujuan,
                         String waktuBerangkat, String waktuTiba, String durasi, double hargaDasar,
                         String jenisKursi, String posisiKursi) {
        super(namaKereta, stasiunAsal, stasiunTujuan, waktuBerangkat, waktuTiba, durasi, hargaDasar);
        this.jenisKursi = jenisKursi;
        this.posisiKursi = posisiKursi;
    }

    public String getJenisKursi() {
        return jenisKursi;
    }

    public void setJenisKursi(String jenisKursi) {
        this.jenisKursi = jenisKursi;
    }

    public String getPosisiKursi() {
        return posisiKursi;
    }

    public void setPosisiKursi(String posisiKursi) {
        this.posisiKursi = posisiKursi;
    }

    @Override
    public double hitungHargaTotal() {
        return getHargaDasar();
    }

    @Override
    public String getJenisKereta() {
        return "Ekonomi";
    }

    @Override
    public String getInfoFasilitas() {
        return "Kursi " + jenisKursi + " (" + posisiKursi + ")";
    }
}